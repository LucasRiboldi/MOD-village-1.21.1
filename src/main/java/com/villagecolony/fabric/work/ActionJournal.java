package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskTransitions;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.Worker;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O diário de ações: uma linha JSON por ação de cada aldeão, em
 * {@code logs/villagecolony-actions-<sessão>.jsonl} — pedido do autor,
 * 2026-10-08, para diagnosticar e avaliar o mod sem ler frase solta do log.
 *
 * <p>Duas fontes: toda transição de tarefa ({@link TaskTransitions}, as oito
 * profissões pelo mesmo caminho) e as ações concretas ({@link #action}: bloco
 * posto, pedra tirada, árvore derrubada, peça feita, colheita, tosquia,
 * encalhe). {@code scripts/action_report.py} lê o arquivo.
 *
 * <p>Grava em lote a cada {@link #FLUSH_EVERY} tiques e ao parar o servidor;
 * {@code -Dvillagecolony.actions=false} desliga.
 */
public final class ActionJournal {

    static {
        ServerMemory.register(ActionJournal.class, ActionJournal::clearAll);
    }

    /** De quanto em quanto tempo o lote vai para o disco: 10 s. */
    static final int FLUSH_EVERY = 200;

    /** Teto do lote em memória: passa disto e grava antes da hora. */
    static final int MAX_PENDING = 2_000;

    private static final DateTimeFormatter SESSION = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final List<String> PENDING = new ArrayList<>();

    /** Quando cada tarefa foi pega, para a linha de fim dizer quanto durou. */
    private static final Map<UUID, Long> TAKEN_AT = new HashMap<>();

    /** A tarefa que cada aldeão segura agora: o número dela vai em cada ação dele (Regra 344, telemetria T1). */
    private static final Map<UUID, UUID> HOLDING = new HashMap<>();

    /** Tarefas cujo primeiro deslocamento da tentativa já saiu no diário (Regra 344, telemetria T7). */
    private static final Set<UUID> TRAVEL_RECORDED = new HashSet<>();

    private static @Nullable Path file;

    private static long now;

    private ActionJournal() {
    }

    public static void register() {
        if (!Boolean.parseBoolean(System.getProperty("villagecolony.actions", "true"))) {
            return;
        }

        ServerLifecycleEvents.SERVER_STARTED.register(ActionJournal::open);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> flush());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            now = server.getOverworld().getTime();

            if (now % FLUSH_EVERY == 0) {
                flush();
            }
        });
        TaskTransitions.observe(ActionJournal::onTask, ActionJournal::queued);
    }

    private static void open(MinecraftServer server) {
        now = server.getOverworld().getTime();
        Path logs = server.getRunDirectory().resolve("logs");

        try {
            Files.createDirectories(logs);
            file = logs.resolve("villagecolony-actions-" + LocalDateTime.now(ZoneId.systemDefault()).format(SESSION) + ".jsonl");
        } catch (IOException failure) {
            VillageColonyMod.LOGGER.warn("The action journal is off — cannot create {}", logs, failure);
            file = null;
        }
    }

    private static void queued(Task task) {
        append(null, "TASK_QUEUED", task.type().name(), task.targetResource().name(), task.amount(), null,
                -1, "", task.id(), task.colonyId());
    }

    /** Cada passo de tarefa: pegou, começou, terminou, soltou, cancelou. */
    static void onTask(Task task, TaskState from, TaskState to, UUID worker) {
        String action = switch (to) {
            case RESERVED -> "TASK_TAKEN";
            case EXECUTING -> "TASK_STARTED";
            case COMPLETED -> "TASK_DONE";
            case AVAILABLE -> "TASK_RELEASED";
            case CANCELLED -> "TASK_CANCELLED";
        };

        if (to == TaskState.RESERVED) {
            TAKEN_AT.put(task.id(), now);
        }

        Long since = to == TaskState.RESERVED || to == TaskState.EXECUTING
                ? null
                : TAKEN_AT.remove(task.id());

        // A soltura e o cancelamento registram o motivo informado ou o estado anterior — AUD-25.
        String reason = switch (to) {
            case AVAILABLE -> task.releaseReason();
            case CANCELLED -> task.cancelReason();
            default -> "";
        };
        String detail = reason.isBlank() ? from.name() : reason;

        if (to == TaskState.RESERVED || to == TaskState.EXECUTING) {
            HOLDING.put(worker, task.id());
        } else {
            HOLDING.remove(worker, task.id());
            TRAVEL_RECORDED.remove(task.id());
        }

        append(worker, action, task.type().name(), task.targetResource().name(), task.amount(), null,
                since == null ? -1 : now - since, detail, task.id(), task.colonyId());
    }

    /**
     * Uma ação concreta de um aldeão.
     *
     * @param action o verbo, em maiúsculas: {@code PLACED}, {@code MINED}, {@code CRAFTED}…
     * @param what o bloco ou item
     * @param at onde, ou nulo
     * @param detail uma frase curta, ou vazio
     */
    public static void action(UUID worker, String action, String what, int amount, @Nullable BlockPos at,
            String detail) {
        append(worker, action, "", what, amount, at, -1, detail, HOLDING.get(worker), null);
        BedChoice.worked(worker, action, at);
        BlockLedger.action(worker, action, what, amount);
        switch (action) {
            case "CLEARED_PASSAGE", "DUG_STAIRS", "FELLED", "FELLED_TREE", "HARVESTED", "LEVELLED",
                    "MINED", "PAVED", "PLACED", "SHEARED", "SHORED" -> VillagerStuck.progressed(worker);
            default -> { }
        }
    }

    /** Registra a entrega física com o identificador do pedido, mesmo quando a entrega é parcial. */
    static void taskDeposit(UUID worker, Task task, String action, String item, int count, String detail) {
        append(worker, action, task.type().name(), item, count, null, -1, detail, task.id(), task.colonyId());
        BlockLedger.action(worker, action, item, count);
    }

    /**
     * Uma mudança de estado firmada (Regra 344, telemetria T2): {@code what} é o estado novo, {@code ticks} quanto o de
     * antes durou, {@code detail} o de antes e o motivo.
     */
    static void state(UUID worker, String from, String to, long ticks, BlockPos at, String reason) {
        append(worker, "STATE", "", to, 0, at, ticks, "from " + from + (reason.isEmpty() ? "" : " " + reason),
                HOLDING.get(worker), null);
    }

    /** Primeiro movimento observado com destino de trabalho nesta tentativa (Regra 344, telemetria T7). */
    static void travel(UUID worker, BlockPos at) {
        UUID taskId = HOLDING.get(worker);
        if (file != null && taskId != null && TRAVEL_RECORDED.add(taskId)) {
            append(worker, "TASK_TRAVEL_STARTED", "", "", 0, at, -1, "", taskId, null);
        }
    }

    /** O nome curto de um item, para a coluna {@code what}. */
    public static String idOf(net.minecraft.item.Item item) {
        return net.minecraft.registry.Registries.ITEM.getId(item).getPath();
    }

    /** As ações que dizem por que algo não andou: soltar, desistir, adiar, recusar, encalhar. */
    private static final java.util.Set<String> FAILURES = java.util.Set.of(
            "TASK_RELEASED", "GAVE_UP", "SET_ASIDE", "TARGET_REJECTED", "STRANDED", "SKIPPED", "REFUSED");

    private static void append(@Nullable UUID worker, String action, String task, String what, int amount,
            @Nullable BlockPos at, long ticks, String detail, @Nullable UUID taskId, @Nullable UUID taskColony) {

        if (file == null) {
            return;
        }

        Optional<Worker> found = worker == null ? Optional.empty() : VillageColonyMod.WORKERS.find(worker);
        String profession = found
                .flatMap(Worker::profession)
                .map(Enum::name)
                .orElse("NONE");
        UUID colony = taskColony != null ? taskColony : found.map(Worker::colonyId).orElse(null);

        StringBuilder line = new StringBuilder(160)
                .append("{\"t\":").append(now)
                .append(",\"colony\":\"").append(shortId(colony))
                .append("\",\"worker\":\"").append(shortId(worker))
                .append("\",\"prof\":\"").append(profession)
                .append("\",\"action\":\"").append(action).append('"');

        field(line, "task", task);

        if (taskId != null) {
            line.append(",\"id\":\"").append(taskId.toString(), 0, 8).append('"');
        }

        field(line, "what", what.toLowerCase(Locale.ROOT));

        if (amount != 0) {
            line.append(",\"n\":").append(amount);
        }

        if (at != null) {
            line.append(",\"x\":").append(at.getX()).append(",\"y\":").append(at.getY())
                    .append(",\"z\":").append(at.getZ());
        }

        if (ticks >= 0) {
            line.append(",\"ticks\":").append(ticks);
        }

        field(line, "detail", detail);

        // O código único de bloqueio (Regra 112), para o relatório contar junto o que cada ofício diz de um jeito.
        if (FAILURES.contains(action) && !detail.isEmpty()) {
            field(line, "code", com.villagecolony.core.coordination.BlockCode.classify(detail).name());
        }

        PENDING.add(line.append('}').toString());

        if (PENDING.size() >= MAX_PENDING) {
            flush();
        }
    }

    private static String shortId(@Nullable UUID id) {
        return id == null ? "" : id.toString().substring(0, 8);
    }

    private static void field(StringBuilder line, String name, String value) {
        if (value.isEmpty()) {
            return;
        }

        line.append(",\"").append(name).append("\":\"");

        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);

            if (c == '"' || c == '\\') {
                line.append('\\').append(c);
            } else if (c >= ' ') {
                line.append(c);
            }
        }

        line.append('"');
    }

    /** O lote vai para o disco; falha de disco desliga o diário, nunca o jogo. */
    public static void flush() {
        Path target = file;

        if (target == null || PENDING.isEmpty()) {
            return;
        }

        try {
            Files.write(target, PENDING, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException failure) {
            VillageColonyMod.LOGGER.warn("The action journal stopped — cannot write {}", target, failure);
            file = null;
        }

        PENDING.clear();
    }

    /** Para o teste: a linha montada, sem disco. */
    static List<String> pending() {
        return List.copyOf(PENDING);
    }

    /** Para o teste: o arquivo de agora, para devolvê-lo depois. */
    static @Nullable Path file() {
        return file;
    }

    /** Para o teste: grava neste arquivo em vez do da sessão. */
    static void writeTo(@Nullable Path target) {
        file = target;
    }

    /** Grava o que falta antes de esquecer: a troca de mundo não perde o último lote. */
    static void clearAll() {
        flush();
        PENDING.clear();
        TAKEN_AT.clear();
        HOLDING.clear();
        TRAVEL_RECORDED.clear();
    }
}
