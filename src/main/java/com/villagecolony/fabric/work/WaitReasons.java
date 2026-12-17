package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.Worker;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * A espera por motivo — Regra 339: cada segundo de espera do {@link WorkTime} conta para o pedido que o aldeão segura
 * parado ({@code TIPO:ALVO}), ou para {@code HELP} quando ele espera numa ajuda sem pedido. A cada janela sai a linha
 * {@code VC_TIME_WAIT} com os {@value #TOP} motivos mais longos de cada ofício; o {@code time_ledger.py} os soma.
 */
final class WaitReasons {

    /** Quantos motivos cada ofício mostra por janela. */
    static final int TOP = 3;

    /** Segundos de espera por motivo, por ofício, por colônia, na janela atual. */
    private static final Map<UUID, Map<String, Map<String, Integer>>> WINDOW = new HashMap<>();

    /** O mesmo para o bloqueio produtivo: o pedido que espera e a trava que o segura (Regra 512). */
    private static final Map<UUID, Map<String, Map<String, Integer>>> BLOCKED = new HashMap<>();

    static {
        ServerMemory.register(WaitReasons.class, () -> {
            WINDOW.clear();
            BLOCKED.clear();
        });
    }

    private WaitReasons() {
    }

    /** Um segundo de espera deste aldeão. */
    static void sample(UUID colonyId, String profession, UUID id) {
        count(WINDOW, colonyId, profession, reasonOf(id));
    }

    /** Um segundo de bloqueio produtivo deste ofício, com o motivo (Regra 512). */
    static void sampleBlocked(UUID colonyId, String profession, String reason) {
        count(BLOCKED, colonyId, profession, reason);
    }

    /** Os motivos de bloqueio da janela aberta, para o teste. */
    static Map<String, Integer> blockedNow(UUID colonyId, String profession) {
        return BLOCKED.getOrDefault(colonyId, Map.of()).getOrDefault(profession, Map.of());
    }

    private static void count(Map<UUID, Map<String, Map<String, Integer>>> window, UUID colonyId, String profession,
            String reason) {
        window.computeIfAbsent(colonyId, ignored -> new TreeMap<>())
                .computeIfAbsent(profession, ignored -> new HashMap<>())
                .merge(reason, 1, Integer::sum);
    }

    /** O pedido que ele segura, ou {@code HELP}. */
    static String reasonOf(UUID id) {
        List<Task> held = VillageColonyMod.TASKS.assignedTo(id);

        if (held.isEmpty()) {
            return "HELP";
        }

        return held.get(0).type().name() + ":" + held.get(0).targetResource().name();
    }

    static String timelineReason(Worker worker, WorkTime.State state) {
        var phase = ShepherdHerding.phaseOf(worker.villagerId());
        if (phase.isPresent()) {
            return "HERD_PHASE=" + phase.get().name();
        }
        if (state == WorkTime.State.WAIT || state == WorkTime.State.BLOCKED) {
            return reasonOf(worker.villagerId());
        }
        if (state != WorkTime.State.IDLE || worker.profession().isEmpty()) {
            return "";
        }
        return switch (worker.profession().get()) {
            case LUMBERJACK -> demandReason(worker.colonyId(), TaskType.COLLECT_WOOD);
            case CARPENTER -> demandReason(worker.colonyId(), TaskType.CRAFT_WOOD_MATERIAL);
            case GROUNDSKEEPER -> PathLinks.planOf(worker.colonyId()).isPresent()
                    ? "PAVING_PENDING" : "NO_ACTIVE_PATH_PLAN";
            default -> "";
        };
    }

    private static String demandReason(UUID colonyId, TaskType type) {
        boolean assigned = false;
        for (Task task : VillageColonyMod.TASKS.ofColony(colonyId)) {
            if (task.type() != type || !task.isOpen()) {
                continue;
            }
            if (task.state() == TaskState.AVAILABLE) {
                return "DEMAND_WAITING_FOR_WORKER";
            }
            assigned = true;
        }
        return assigned ? "DEMAND_ASSIGNED" : "NO_OPEN_REQUEST";
    }

    /** Fecha a janela: a linha de cada colônia, e a conta recomeça. */
    static void report(long ticks) {
        report("VC_TIME_WAIT", WINDOW, ticks);
        report("VC_TIME_BLOCKED", BLOCKED, ticks);
    }

    private static void report(String name, Map<UUID, Map<String, Map<String, Integer>>> window, long ticks) {
        for (Map.Entry<UUID, Map<String, Map<String, Integer>>> colony : window.entrySet()) {
            StringBuilder line = new StringBuilder();

            colony.getValue().forEach((profession, reasons) -> line.append(' ').append(describe(profession, reasons)));

            VillageColonyMod.LOGGER.info("{} version=1 colony={} window={}s{}", name,
                    colony.getKey().toString().substring(0, 8), ticks / 20, line);
        }

        window.clear();
    }

    /** {@code SMELTER[s=88 SMELT_MATERIAL:IRON_INGOT=80 SMELT_MATERIAL:GLASS=5 HELP=2]}: segundos, os mais longos. */
    static String describe(String profession, Map<String, Integer> reasons) {
        int total = reasons.values().stream().mapToInt(Integer::intValue).sum();
        StringBuilder out = new StringBuilder(profession).append("[s=").append(total);

        reasons.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(TOP)
                .forEach(reason -> out.append(' ').append(reason.getKey()).append('=').append(reason.getValue()));

        return out.append(']').toString();
    }
}
