package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.SnapshotHistory;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * O tempo dos aldeões — Regra 50, pedido do autor de 2026-10-02: <i>"esse
 * registro de tempo dos aldeões deve ser uma regra de toda verificação, usar
 * como critério de melhoria e correção"</i>.
 *
 * <p><b>O que mede.</b> Uma vez por segundo, no expediente e com a vila
 * atendida, cada trabalhador cai num estado:
 *
 * <ul>
 *   <li><b>trabalhando</b> — o braço em movimento: cavar, cortar, colher,
 *       tosquiar, fabricar, fundir, assentar;
 *   <li><b>andando</b> — andou desde a amostra anterior;
 *   <li><b>esperando</b> — tem tarefa, está parado, sem destino e sem gesto:
 *       procurando alvo, esperando material, varrendo;
 *   <li><b>bloqueado</b> — tem destino e está parado há {@link #BLOCKED_AFTER}
 *       amostras: quer ir e não vai;
 *   <li><b>ocioso</b> — sem tarefa;
 *   <li><b>encalhado</b> — preso num buraco ou num curral.
 * </ul>
 *
 * <p>A cada {@link #REPORT_EVERY} tiques sai uma linha {@code VC_TIME} por
 * colônia, com segundos exatos por estado da DEC-103/103a. A mesma amostra
 * alimenta a classificação histórica dos badges, diário e guardas de tarefa.
 */
public final class WorkTime {

    static {
        ServerMemory.register(WorkTime.class, WorkTime::clearAll);
    }

    /** O estado de um trabalhador numa amostra. */
    public enum State { WORK, WALK, WAIT, BLOCKED, IDLE, STRANDED }

    enum MeasuredState {
        WORK, PROFESSIONAL_TRAVEL, LOGISTICS_TRAVEL, PRODUCTIVE_BLOCKED,
        IDLE, NAVIGATION_FAILURE, BEHAVIOR_FAILURE, NO_DEMAND
    }

    private static final Set<ProfessionType> DEMAND_DRIVEN = EnumSet.of(ProfessionType.SMELTER,
            ProfessionType.MASON, ProfessionType.SHEPHERD, ProfessionType.GROUNDSKEEPER, ProfessionType.CARPENTER);

    /** De quanto em quanto tempo sai a linha: cinco minutos. */
    static final long REPORT_EVERY = 6_000;

    /** Amostras paradas com destino antes de contar como bloqueado. */
    static final int BLOCKED_AFTER = 3;

    /**
     * A cor do nome sobre a cabeça (autor, 2026-10-27): laranja no ofício, azul na ajuda, vermelho
     * travado há {@link #STUCK_AFTER} tiques, branco à toa no expediente, cinza fora dele.
     */
    public enum Badge { DUTY, HELP, STUCK, IDLE, OFF }

    /** Quanto tempo bloqueado ou encalhado até o nome ficar vermelho: 30 s. */
    static final long STUCK_AFTER = 600;

    private static final Map<UUID, Badge> BADGES = new HashMap<>();

    private static final Map<UUID, Long> STUCK_SINCE = new HashMap<>();

    private static final class Walker {

        BlockPos last;

        int still;

        boolean hasTask;

        boolean productiveSwing;

        final RepeatedRoute route = new RepeatedRoute();
    }

    /** Repetição observada entre dois blocos do mesmo trajeto, sem ação produtiva (DEC-103). */
    static final class RepeatedRoute {
        private static final int REPEATED_RETURNS = 4;

        private BlockPos target;
        private BlockPos previous;
        private BlockPos beforePrevious;
        private int returns;
        private long sampledAt;

        boolean sample(BlockPos destination, BlockPos here, long now) {
            if (destination == null || !destination.equals(target) || now - sampledAt != 20) {
                beforePrevious = null;
                previous = null;
                returns = 0;
            }
            target = destination;
            sampledAt = now;
            if (destination == null || here.equals(previous)) {
                return false;
            }

            returns = here.equals(beforePrevious) ? returns + 1 : 0;
            beforePrevious = previous;
            previous = here;
            return returns >= REPEATED_RETURNS;
        }
    }

    /** Segundos por estado, por profissão, por colônia, na janela atual. */
    private static final Map<UUID, Map<String, EnumMap<State, Integer>>> WINDOW = new HashMap<>();

    private static final Map<UUID, Map<String, EnumMap<MeasuredState, Integer>>> MEASURED = new HashMap<>();

    private static final Map<UUID, Walker> WALKERS = new HashMap<>();

    /** Até quando cada um conta como trabalhando por ter arrumado o chão da vila à distância (Regra 246). */
    private static final Map<UUID, Long> GROUND_WORK = new HashMap<>();

    private static final Map<UUID, Long> PRODUCED = new HashMap<>();

    /** Quanto vale uma passada de chão: o minuto até a próxima ({@code VillageHelpers}). */
    static final long GROUND_WORK_TICKS = 1_200;

    /** A última janela fechada de cada colônia, para o {@code /vc log} — ADR-041 #4. */
    private static final Map<UUID, Map<String, EnumMap<State, Integer>>> LAST = new HashMap<>();

    private static long windowStart = Long.MIN_VALUE;

    private WorkTime() {
    }

    /** Uma amostra: chamada uma vez por segundo. */
    static void sample(ServerWorld world) {
        long now = world.getTime();
        Map<UUID, TradeDemand> demandByColony = new HashMap<>();

        if (windowStart == Long.MIN_VALUE) {
            windowStart = now;
        }

        for (Worker worker : List.copyOf(VillageColonyMod.WORKERS.all())) {
            UUID id = worker.villagerId();
            var entity = world.getEntity(id);
            if (entity instanceof VillagerEntity villager && villager.isAlive()) {
                BedLossLog.sample(world, worker, villager);
                VillagerStuck.sample(world, worker, villager);
            }

            if (!(entity instanceof VillagerEntity villager) || !villager.isAlive()
                    || !PenEscape.isWorking(world, worker.colonyId())
                    || !WorkHours.isWorkTime(world, villager)) {
                BADGES.put(id, Badge.OFF);
                STUCK_SINCE.remove(id);

                if (entity instanceof VillagerEntity off && off.isAlive()) {
                    boolean dayOff = !off.isSleeping() && WorkHours.isDayOff(world, off); // Regra 435
                    ShownState.record(id, off.isSleeping() ? "SLEEP" : dayOff ? "DAY_OFF" : "OFF",
                            dayOff ? "day_off" : ""); // Regra 463
                    VillagerTimeline.sample(id, off.isSleeping() ? "SLEEP" : "OFF", now, off.getBlockPos(), "",
                            off.getNavigation().isFollowingPath() ? off.getNavigation().getTargetPos() : null);
                    VillagerDay.sample(off, false);
                }

                continue;
            }

            // O adulto sem ofício é morador: não entra na conta de ócio nem na espera por trabalho (Regra 788).
            if (worker.profession().isEmpty() && VillageColonyMod.TASKS.assignedTo(id).isEmpty()) {
                BADGES.put(id, Badge.OFF);
                STUCK_SINCE.remove(id);
                ShownState.record(id, "OFF", "resident");
                VillagerDay.sample(villager, false);
                VillagerTimeline.sample(id, "OFF", now, villager.getBlockPos(), "resident",
                        villager.getNavigation().isFollowingPath() ? villager.getNavigation().getTargetPos() : null);
                continue;
            }

            State state = stateOf(id, villager);
            LevelingShift.observe(world, worker, villager, state);
            // Regra 270: o aldeão sem ofício fica fora das contas de expediente.
            worker.profession().ifPresent(profession -> {
                WINDOW.computeIfAbsent(worker.colonyId(), ignored -> new TreeMap<>())
                        .computeIfAbsent(profession.name(), ignored -> new EnumMap<>(State.class))
                        .merge(state, 1, Integer::sum);
                MEASURED.computeIfAbsent(worker.colonyId(), ignored -> new TreeMap<>())
                        .computeIfAbsent(profession.name(), ignored -> new EnumMap<>(MeasuredState.class))
                        .merge(measure(worker, profession, villager, state, now, demandByColony), 1, Integer::sum);
            });
            VillagerDay.sample(villager, true);
            VillagerTimeline.sample(id, state.name(), now, villager.getBlockPos(),
                    WaitReasons.timelineReason(worker, state),
                    villager.getNavigation().isFollowingPath() ? villager.getNavigation().getTargetPos() : null);
            BADGES.put(id, badgeFor(id, state, now));
            ShownState.record(id, state.name(), ShownState.reasonFor(worker, state)); // Regra 463
            IdleWatch.sample(world, id, state);
            TaskProgressWatch.sample(world, id, state);

            if (state == State.WAIT) {
                worker.profession().ifPresent(profession -> WaitReasons.sample(worker.colonyId(), profession.name(), id));
            }
        }

        VillagerStuck.endSample(now);
        if (now - windowStart >= REPORT_EVERY) {
            report(now - windowStart);
            WaitReasons.report(now - windowStart);
            VillageDiary.addWindows(WINDOW);
            LAST.clear();
            WINDOW.forEach((colony, trades) -> LAST.put(colony, copyOf(trades)));
            WINDOW.clear();
            MEASURED.clear();
            windowStart = now;
        }
    }

    private static MeasuredState measure(Worker worker, ProfessionType profession, VillagerEntity villager, State state,
            long now, Map<UUID, TradeDemand> demandByColony) {
        UUID id = worker.villagerId();
        boolean blocked = BuildWait.isWaiting(id) || VillageColonyMod.TASKS.assignedTo(id).stream()
                .anyMatch(task -> SmelterFallback.isWaitingForInput(task.id()));
        BlockPos target = WorkTargets.of(id).orElse(null);
        Walker walker = WALKERS.get(id);
        Long producedAt = PRODUCED.remove(id);
        boolean working = walker.productiveSwing || (producedAt != null && now - producedAt < 20);
        boolean repeating = walker.route.sample(working || blocked || state == State.STRANDED ? null : target,
                villager.getBlockPos(), now);
        WorkTargets.Purpose travel = target != null && walker.still == 0 ? WorkTargets.purposeOf(id) : null;
        boolean free = target == null && !working && !walker.hasTask && DEMAND_DRIVEN.contains(profession);
        TradeDemand.Level demand = free
                ? demandFor((ServerWorld) villager.getWorld(), worker.colonyId(), profession, demandByColony)
                : TradeDemand.Level.OPEN;

        MeasuredState measured = classifyMeasured(state == State.STRANDED, working, travel,
                blocked || demand == TradeDemand.Level.BLOCKED, repeating, demand == TradeDemand.Level.NONE);

        if (measured == MeasuredState.PRODUCTIVE_BLOCKED) {
            WaitReasons.sampleBlocked(worker.colonyId(), profession.name(), blocked ? WaitReasons.reasonOf(id)
                    : demandByColony.get(worker.colonyId()).blockedOrder(profession).orElse("UNKNOWN"));
        }

        return measured;
    }

    /** O serviço que existe para quem está livre agora (Regra 487). */
    private static TradeDemand.Level demandFor(ServerWorld world, UUID colonyId, ProfessionType profession,
            Map<UUID, TradeDemand> demandByColony) {
        if (profession == ProfessionType.GROUNDSKEEPER
                && (GroundKeeper.hasRoadDemand(colonyId) || GradeWork.hasPending(colonyId))) {
            return TradeDemand.Level.OPEN;
        }

        return demandByColony.computeIfAbsent(colonyId, id -> TradeDemand.of(world, id)).levelFor(profession);
    }

    static MeasuredState classifyMeasured(boolean stranded, boolean working, WorkTargets.Purpose travel,
            boolean blocked, boolean repeating, boolean noDemand) {
        if (stranded) {
            return MeasuredState.NAVIGATION_FAILURE;
        }
        if (working) {
            return MeasuredState.WORK;
        }
        if (repeating) {
            return MeasuredState.BEHAVIOR_FAILURE;
        }
        if (blocked) {
            return MeasuredState.PRODUCTIVE_BLOCKED;
        }
        if (travel != null) {
            return switch (travel) {
                case WORKPLACE -> MeasuredState.PROFESSIONAL_TRAVEL;
                case RESTOCK -> MeasuredState.LOGISTICS_TRAVEL;
                case PRODUCTIVE -> MeasuredState.WORK;
            };
        }
        return noDemand ? MeasuredState.NO_DEMAND : MeasuredState.IDLE;
    }

    /** O estado de agora, e a memória de quem está parado. */
    static State stateOf(UUID id, VillagerEntity villager) {
        Walker walker = WALKERS.computeIfAbsent(id, ignored -> new Walker());
        BlockPos here = villager.getBlockPos().toImmutable();
        boolean moved = walker.last != null && !walker.last.equals(here);

        walker.still = moved ? 0 : walker.still + 1;
        walker.last = here;
        walker.hasTask = !VillageColonyMod.TASKS.assignedTo(id).isEmpty() || GroundPickup.isHelping(id)
                || ReserveShift.isWorking(id) || BuilderPaving.isPaving(id) || PathPaving.isPaving(id) || IdleHelps.isHelping(id)
                || ShepherdHerding.isHerding(id) || ShepherdRound.isWalking(id) || ShepherdCull.isWalking(id) || FarmRound.isOnRound(id)
                || BuildingUpkeep.isVisiting(id) || ShepherdPenGrace.isLeaving(id);
        boolean swinging = swungSinceLastSample(villager);
        walker.productiveSwing = walker.hasTask && swinging;

        boolean hasTarget = WorkTargets.of(id).isPresent();
        State state = classify(
                StrandedWorkers.isStranded(id) || (PenEscape.isEscaping(id) && !ShepherdPenGrace.isLeaving(id)), // Regra 568
                GROUND_WORK.getOrDefault(id, Long.MIN_VALUE) > villager.getWorld().getTime(),
                walker.hasTask,
                swinging,
                moved,
                hasTarget,
                walker.still);

        if (moved && hasTarget && state == State.WALK) {
            ActionJournal.travel(id, here);
        }

        return state;
    }

    /**
     * Se o aldeão golpeou desde a amostra anterior. O servidor nunca baixa o
     * braço do aldeão (só o monstro e o jogador chamam {@code tickHandSwing}),
     * então quem lê o braço também o baixa: sem isso, um golpe valia como
     * trabalho para sempre e {@code walk} saía 0%.
     */
    static boolean swungSinceLastSample(VillagerEntity villager) {
        boolean swung = villager.handSwinging;

        villager.handSwinging = false;
        return swung;
    }

    /** Ele nivelou ou calçou o chão da vila agora: conta como trabalho até a próxima passada (Regra 246). */
    public static void groundWork(UUID id, long now) {
        GROUND_WORK.put(id, now + GROUND_WORK_TICKS);
        produced(id, now);
    }

    /** Registra execução produtiva que não depende de uma tarefa ainda aberta (DEC-103). */
    static void produced(UUID id, long now) {
        PRODUCED.put(id, now);
        VillagerStuck.progressed(id);
    }

    /** A regra da classificação, sem o mundo — para o teste. */
    static State classify(
            boolean stranded, boolean hasTask, boolean swinging, boolean moved, boolean hasTarget, int still) {
        return classify(stranded, false, hasTask, swinging, moved, hasTarget, still);
    }

    /** O mesmo, e {@code groundWork}: arrumou o chão da vila na última passada (Regra 246). */
    static State classify(boolean stranded, boolean groundWork, boolean hasTask, boolean swinging, boolean moved,
            boolean hasTarget, int still) {

        if (stranded) {
            return State.STRANDED;
        }

        if (groundWork) {
            return State.WORK;
        }

        if (!hasTask) {
            return State.IDLE;
        }

        if (swinging) {
            return State.WORK;
        }

        if (moved) {
            return State.WALK;
        }

        if (hasTarget) {
            return still >= BLOCKED_AFTER ? State.BLOCKED : State.WALK;
        }

        return State.WAIT;
    }

    private static void report(long ticks) {
        for (Map.Entry<UUID, Map<String, EnumMap<MeasuredState, Integer>>> colony : MEASURED.entrySet()) {
            SnapshotHistory.info(colony.getKey(), line(colony.getKey(), ticks, colony.getValue()));
        }
    }

    public static java.util.Optional<String> currentLine(UUID colony, long now) {
        return java.util.Optional.ofNullable(MEASURED.get(colony)).map(trades -> line(colony, now - windowStart, trades));
    }

    private static String line(UUID colony, long ticks, Map<String, EnumMap<MeasuredState, Integer>> trades) {
        StringBuilder line = new StringBuilder("VC_TIME version=2 colony=")
                .append(colony.toString(), 0, 8).append(" window=").append(ticks / 20).append('s');
        trades.forEach((profession, seconds) -> {
            int total = seconds.values().stream().mapToInt(Integer::intValue).sum();
            line.append(' ').append(profession).append("[s=").append(total);
            for (MeasuredState state : MeasuredState.values()) {
                line.append(' ').append(state.name().toLowerCase(Locale.ROOT)).append('=')
                        .append(seconds.getOrDefault(state, 0));
            }
            line.append(']');
        });
        return line.toString();
    }

    /**
     * Régua histórica de ócio para a janela do diário e do comando (ADR-041 #3).
     * A DEC-103/103a é calculada por {@code time_ledger.py} a partir de {@code VC_TIME version=2}.
     */
    public static int idleRuleShare(Map<State, Integer> window) {
        int total = window.values().stream().mapToInt(Integer::intValue).sum();
        int parked = window.getOrDefault(State.IDLE, 0) + window.getOrDefault(State.BLOCKED, 0)
                + window.getOrDefault(State.STRANDED, 0);

        return total == 0 ? 0 : Math.round(100f * parked / total);
    }

    /** {@code MINER[s=600 work=40 walk=20 wait=10 blocked=5 idle=20 stranded=5]}, em %. */
    static String describe(String profession, Map<State, Integer> seconds) {
        int total = seconds.values().stream().mapToInt(Integer::intValue).sum();
        StringBuilder out = new StringBuilder(profession).append("[s=").append(total);

        for (State state : State.values()) {
            int share = total == 0 ? 0 : Math.round(100f * seconds.getOrDefault(state, 0) / total);

            out.append(' ').append(state.name().toLowerCase(Locale.ROOT)).append('=').append(share);
        }

        return out.append(']').toString();
    }

    /**
     * Segundos de expediente por ofício e estado: a última janela fechada desta
     * colônia, ou a que está em curso se nenhuma fechou ainda — ADR-041 #4.
     */
    public static Map<String, Map<State, Integer>> lastWindowOf(UUID colonyId) {
        Map<String, EnumMap<State, Integer>> window = LAST.getOrDefault(colonyId, WINDOW.get(colonyId));

        return window == null ? Map.of() : Collections.unmodifiableMap(copyOf(window));
    }

    private static Map<String, EnumMap<State, Integer>> copyOf(Map<String, EnumMap<State, Integer>> trades) {
        Map<String, EnumMap<State, Integer>> copy = new TreeMap<>();
        trades.forEach((trade, seconds) -> copy.put(trade, new EnumMap<>(seconds)));
        return copy;
    }

    /** A cor do nome deste aldeão, da última amostra; cinza para quem ainda não foi amostrado. */
    public static Badge badgeOf(UUID id) {
        return BADGES.getOrDefault(id, Badge.OFF);
    }

    /** Travado há {@link #STUCK_AFTER} vence; senão a tarefa do ofício, depois a ajuda, depois à toa. */
    static Badge badgeFor(UUID id, State state, long now) {
        if (state == State.BLOCKED || state == State.STRANDED) {
            long since = STUCK_SINCE.computeIfAbsent(id, ignored -> now);

            if (now - since >= STUCK_AFTER) {
                return Badge.STUCK;
            }
        } else {
            STUCK_SINCE.remove(id);
        }

        if (!VillageColonyMod.TASKS.assignedTo(id).isEmpty()) {
            return Badge.DUTY;
        }

        return state == State.IDLE ? Badge.IDLE : Badge.HELP;
    }

    static void clearAll() {
        BADGES.clear();
        STUCK_SINCE.clear();
        WINDOW.clear();
        MEASURED.clear();
        LAST.clear();
        WALKERS.clear();
        GROUND_WORK.clear();
        PRODUCED.clear();
        windowStart = Long.MIN_VALUE;
    }
}
