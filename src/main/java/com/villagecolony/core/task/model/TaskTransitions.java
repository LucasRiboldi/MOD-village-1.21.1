package com.villagecolony.core.task.model;

import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Quem quiser saber de cada passo de uma tarefa — o diário de ações
 * ({@code ActionJournal}), pedido do autor em 2026-10-08.
 *
 * <p>Um observador só, e por padrão nenhum: o núcleo não sabe de arquivo nem
 * de relógio de jogo, só avisa quando a tarefa entra na fila ou muda de estado.
 */
public final class TaskTransitions {

    /** Uma mudança de estado; {@code worker} é quem a tinha (ou passa a ter). */
    @FunctionalInterface
    public interface Listener {
        void moved(Task task, TaskState from, TaskState to, UUID worker);
    }

    private record Observer(Listener transitions, Consumer<Task> queued) { }

    private static final Observer NONE = new Observer((task, from, to, worker) -> { }, TaskTransitions::ignoreQueue);

    private static volatile Observer observer = NONE;

    private TaskTransitions() {
    }

    /** Liga o observador; {@link #stopObserving()} volta a nenhum. */
    public static void observe(Listener next) {
        observe(next, TaskTransitions::ignoreQueue);
    }

    private static void ignoreQueue(Task task) { }

    /** Liga o observador de transições e de entrada inicial na fila. */
    public static void observe(Listener next, Consumer<Task> queued) {
        observer = new Observer(Objects.requireNonNull(next, "next"), Objects.requireNonNull(queued, "queued"));
    }

    public static void stopObserving() {
        observer = NONE;
    }

    /** A tarefa nova fica disponível antes de ter um trabalhador. */
    static void queued(Task task) {
        try {
            observer.queued().accept(task);
        } catch (RuntimeException ignored) {
            // O diário nunca derruba o jogo.
        }
    }

    /** Avisa sem deixar o observador derrubar a tarefa. */
    static void moved(Task task, TaskState from, TaskState to, @Nullable UUID worker) {
        if (worker == null) {
            return;
        }

        try {
            observer.transitions().moved(task, from, to, worker);
        } catch (RuntimeException ignored) {
            // O diário nunca derruba o jogo.
        }
    }
}
