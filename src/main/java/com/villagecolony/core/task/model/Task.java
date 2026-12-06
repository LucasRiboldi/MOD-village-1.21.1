package com.villagecolony.core.task.model;

import org.jspecify.annotations.Nullable;

import com.villagecolony.core.type.Capability;
import com.villagecolony.core.type.ResourceType;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Uma coisa a fazer, criada pela colônia.
 *
 * <p>Simulation-Loop.md §"Regras Importantes": a colônia nunca executa,
 * só cria tarefas; o aldeão nunca cria, só executa. Esta classe é o
 * papel que passa de uma mão para a outra.
 *
 * <p>Guarda estado e valida transição. Não escolhe executor, não decide
 * prioridade e não sabe se o recurso existe — quem decide é a colônia,
 * quem executa é o trabalhador.
 *
 * <p>A colônia e o trabalhador são referenciados por id, e não por
 * objeto: um domínio do Core não importa outro. É também por isso que a
 * tarefa exige uma {@link Capability} e não uma profissão — a capacidade
 * mora em {@code core.type}, e o domínio worker responde quem a tem.
 * Ver ADR-006 §6.
 */
public final class Task {

    private final UUID id;

    private UUID colonyId;

    private final TaskType type;

    private TaskPriority priority;

    private final ResourceType targetResource;

    private final int amount;

    private TaskState state;

    private @Nullable UUID executorId;

    private String releaseReason = "";
    private String cancelReason = "";

    private Task(
            UUID id,
            UUID colonyId,
            TaskType type,
            TaskPriority priority,
            ResourceType targetResource,
            int amount,
            TaskState state,
            @Nullable UUID executorId) {

        this.id = id;
        this.colonyId = colonyId;
        this.type = type;
        this.priority = priority;
        this.targetResource = targetResource;
        this.amount = amount;
        this.state = state;
        this.executorId = executorId;
    }

    /**
     * Cria uma tarefa disponível, sem executor.
     *
     * <p>Nasce {@link TaskState#AVAILABLE} porque criar e atribuir são
     * dois passos do loop, §5 e §6. Uma tarefa que já nascesse com dono
     * apagaria a diferença.
     *
     * @param targetResource o recurso em jogo. Uma tarefa de coleta
     *     traz madeira; uma de construção gasta tábua. Qual dos dois
     *     sentidos vale é o {@link TaskType} que diz.
     * @param amount quanto. Precisa ser positivo: uma tarefa de zero
     *     unidades ocuparia um trabalhador para nada
     */
    public static Task create(
            UUID colonyId,
            TaskType type,
            TaskPriority priority,
            ResourceType targetResource,
            int amount) {

        if (amount <= 0) {
            throw new IllegalArgumentException("Task amount must be positive: " + amount);
        }

        Task task = new Task(
                UUID.randomUUID(),
                Objects.requireNonNull(colonyId, "colonyId"),
                Objects.requireNonNull(type, "type"),
                Objects.requireNonNull(priority, "priority"),
                Objects.requireNonNull(targetResource, "targetResource"),
                amount,
                TaskState.AVAILABLE,
                null);
        TaskTransitions.queued(task);
        return task;
    }

    public UUID id() {
        return id;
    }

    /**
     * Passa para a colônia que absorveu a sua — ADR-007 §3.
     *
     * <p>Só a fusão chama isto. Os registros guardam o objeto pelo próprio
     * id, e não pelo da colônia, então trocar o dono não desloca nada.
     */
    public void joinColony(UUID colonyId) {
        this.colonyId = Objects.requireNonNull(colonyId, "colonyId");
    }

    public UUID colonyId() {
        return colonyId;
    }

    public TaskType type() {
        return type;
    }

    public TaskPriority priority() {
        return priority;
    }

    /** Atualiza a urgência de uma tarefa que ainda aguarda trabalhador. */
    public void reprioritize(TaskPriority priority) {
        Objects.requireNonNull(priority, "priority");
        if (state == TaskState.AVAILABLE) {
            this.priority = priority;
        }
    }

    public ResourceType targetResource() {
        return targetResource;
    }

    public int amount() {
        return amount;
    }

    public TaskState state() {
        return state;
    }

    /** A capacidade que o executor precisa ter. Atalho para o tipo. */
    public Capability requiredCapability() {
        return type.required();
    }

    /** Vazio enquanto ninguém tiver assumido a tarefa. */
    public Optional<UUID> executor() {
        return Optional.ofNullable(executorId);
    }

    public boolean isOpen() {
        return state.isOpen();
    }

    /**
     * Entrega a tarefa a um trabalhador.
     *
     * <p>Simulation-Loop.md §"Uma tarefa possui apenas um executor":
     * reservar o que já está reservado é conflito, não substituição.
     * Deixar passar em silêncio poria dois aldeões a cortar a mesma
     * árvore, e cada um contaria a madeira do outro como sua.
     */
    public void reserveFor(UUID workerId) {
        Objects.requireNonNull(workerId, "workerId");

        require(TaskState.AVAILABLE, "reserve");

        this.executorId = workerId;
        this.state = TaskState.RESERVED;
        TaskTransitions.moved(this, TaskState.AVAILABLE, TaskState.RESERVED, workerId);
    }

    /** O trabalhador chegou e começou. */
    public void start() {
        require(TaskState.RESERVED, "start");

        this.state = TaskState.EXECUTING;
        TaskTransitions.moved(this, TaskState.RESERVED, TaskState.EXECUTING, executorId);
    }

    /** Terminou. A colônia reavalia depois disto — §8 e §9. */
    public void complete() {
        require(TaskState.EXECUTING, "complete");

        this.state = TaskState.COMPLETED;
        TaskTransitions.moved(this, TaskState.EXECUTING, TaskState.COMPLETED, executorId);
    }

    /**
     * Se a tarefa está na mão de alguém — reservada ou em execução.
     *
     * <p>São <b>exatamente</b> os dois estados que {@link #release()}
     * aceita, e é por isso que a pergunta mora aqui: quem for devolver
     * uma tarefa à fila precisa fazê-la antes, e ela não pode ser
     * reescrita do lado de fora.
     *
     * <p>Foi essa reescrita que derrubou o servidor em 2026-08-25. O
     * construtor guardava o {@code release} com "esta tarefa não está
     * encerrada?" — que é outra pergunta, e {@code AVAILABLE} passava
     * por ela. Um construtor morto por zumbi deixava a tarefa na fila,
     * e vinte ciclos depois a obra desistia e chamava {@code release}
     * numa tarefa que já estava lá.
     */
    public boolean isHeld() {
        return state == TaskState.RESERVED || state == TaskState.EXECUTING;
    }

    /**
     * Devolve a tarefa à fila, sem executor.
     *
     * <p>É o que acontece quando o trabalhador morre no meio: a tarefa
     * continua fazendo sentido, só perdeu quem a faria. Cancelar seria
     * errado — a colônia ainda precisa de madeira.
     */
    public void release() {
        release("");
    }

    /**
     * Devolve a tarefa à fila dizendo por quê — AUD-25.
     *
     * <p>O motivo fica só em memória, até a próxima soltura, para o diário de
     * ações ({@code TASK_RELEASED}) dizer a causa e não só o estado anterior.
     */
    public void release(String why) {
        if (!isHeld()) {
            throw new IllegalStateException(
                    "Cannot release a task that is " + state + ": " + id);
        }

        @Nullable UUID had = executorId;
        TaskState from = state;
        this.executorId = null;
        this.state = TaskState.AVAILABLE;
        this.releaseReason = java.util.Objects.requireNonNull(why, "why");
        TaskTransitions.moved(this, from, TaskState.AVAILABLE, had);
    }

    /** O motivo da última soltura, ou vazio se quem soltou não disse. */
    public String releaseReason() {
        return releaseReason;
    }

    /**
     * Abandona a tarefa.
     *
     * <p>Para quando ela deixou de fazer sentido — construção removida,
     * recurso que não é mais necessário. Ver Simulation-Loop.md
     * §"Tarefas podem ser canceladas".
     *
     * <p>Uma tarefa já concluída não pode ser cancelada: o trabalho foi
     * feito, e desfazer o registro faria a colônia recontar o que já
     * entrou no baú.
     */
    public void cancel() {
        cancel("");
    }

    /** Cancela a tarefa e registra o motivo para o diário de ações. */
    public void cancel(String why) {
        if (state == TaskState.COMPLETED) {
            throw new IllegalStateException("Cannot cancel a completed task: " + id);
        }

        @Nullable UUID had = executorId;
        TaskState from = state;
        this.cancelReason = java.util.Objects.requireNonNull(why, "why");
        this.executorId = null;
        this.state = TaskState.CANCELLED;
        TaskTransitions.moved(this, from, TaskState.CANCELLED, had);
    }

    public String cancelReason() {
        return cancelReason;
    }

    public boolean belongsTo(UUID colonyId) {
        return this.colonyId.equals(colonyId);
    }

    private void require(TaskState expected, String action) {
        if (state != expected) {
            throw new IllegalStateException(
                    "Cannot " + action + " a task that is " + state + ": " + id);
        }
    }

    /** Duas tarefas são a mesma quando têm o mesmo id. */
    @Override
    public boolean equals(Object other) {
        return other instanceof Task task && id.equals(task.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Task[" + type
                + " " + amount + "x" + targetResource
                + ", " + priority
                + ", " + state
                + ", executor=" + (executorId == null ? "none" : executorId)
                + "]";
    }
}
