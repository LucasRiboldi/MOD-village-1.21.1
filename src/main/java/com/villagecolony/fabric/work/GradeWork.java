package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.coordination.WorkSectors;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.world.ColonyDay;
import net.minecraft.util.math.BlockPos;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O Zelador executa o plano de alturas — Regra 357, ADR-063 §3. Lê o plano ({@link GradeSurvey}) uma vez por dia de jogo,
 * ou de novo quando as construções da colônia mudam (o alvo já planejado fica, Regra 588), em pedaços que não travam o servidor
 * ({@link GradeRefresh}, Regra 739), e leva cada coluna ao alvo na ordem da fila
 * ({@link GradeQueue}): anel por anel, do centro para fora ({@link GradeOrder}, Regras 593 e 597). Corta e aterra pela coluna
 * segura de sempre ({@link GroundSmoothing#column}, com as recusas das Regras 156 e 356), em camadas de um bloco
 * ({@link GradeColumns}, Regra 600); a coluna sem acesso fica de fora até o próximo dia (Regra 441). Não há cota do dia: quem está
 * livre nivela enquanto a fila tiver coluna (Regra 726).
 */
final class GradeWork {

    /** O que a colônia está executando: a fila lida, onde parou, e o que fez hoje. */
    private static final class State {
        private final GradeQueue queue;
        private final GradeSurvey.Survey survey;
        private final long readAt;
        private final GradeRefresh.Seen seen;
        private final UUID colonyId;
        private int ring;
        private long day = -1;
        private int doneToday;
        private boolean crowded;

        State(UUID colonyId, List<int[]> queue, GradeSurvey.Survey survey, long readAt, GradeRefresh.Seen seen) {
            this.colonyId = colonyId;
            this.queue = new GradeQueue(colonyId, queue);
            this.survey = survey;
            this.readAt = readAt;
            this.seen = seen;
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** Quanto o Zelador anda até uma coluna antes de desistir dela, em tiques. */
    static final int GIVE_UP_AFTER = 1_200;

    /** Quanto o Zelador anda sem chegar mais perto da coluna antes de largá-la, em tiques (Regra 525). */
    static final int STALL_AFTER = 400;

    /** Colônia → Zelador → a coluna dele agora: {x, z, alvo, tiques, linha, menor distância², parado} (Regras 391, 458, 525). */
    private static final Map<UUID, Map<UUID, int[]>> TARGETS = new HashMap<>();

    static {
        ServerMemory.register(GradeWork.class, GradeWork::clearAll);
    }

    private GradeWork() {
    }

    /**
     * Uma passada do Zelador ao lado do bloco — Regra 391 (L3 do jogo da 0.4.150, com o pedido do K3: "o Zelador fica ao lado
     * do bloco e põe ou tira um por um"): entre as colunas da fila da mesma prioridade da primeira, a mais perto dele; ele
     * anda até ela e leva uma coluna ao alvo por passada, só quando não está calçando. Feita a
     * coluna, ele já fica com a próxima ao alcance da mão, e larga a que não fica mais perto em 20 s (Regra 525). Devolve 1
     * com a coluna feita, -1 enquanto anda e 0 sem nada a fazer.
     */
    static int walk(ServerWorld world, Colony colony, VillagerEntity keeper) {
        return walk(world, colony, keeper, GroundKeeper.EVERY);
    }

    /** O mesmo, com os tiques desde a passada anterior dele: é o que conta para largar a coluna longe. */
    static int walk(ServerWorld world, Colony colony, VillagerEntity keeper, int elapsed) {
        Optional<State> found = PathPaving.isPaving(keeper.getUuid()) ? Optional.empty() : stateOf(world, colony);

        if (found.isEmpty()) {
            if (!PathPaving.isPaving(keeper.getUuid())) {
                release(colony.id(), keeper.getUuid());
            }
            return 0;
        }

        State state = found.get();
        long today = ColonyDay.of(world);

        if (state.day != today) {
            state.day = today;
            state.doneToday = 0;
        }

        // Cada Zelador tem a coluna dele: dois não andam atrás da mesma (Regra 458).
        Map<UUID, int[]> mine = TARGETS.computeIfAbsent(colony.id(), ignored -> new HashMap<>());
        int[] target = mine.get(keeper.getUuid());

        if (target != null && (!matchesPlan(state.survey, target) || !GradeColumns.doable(world, state.survey, planned(target)))) {
            GradeReadings.changed(target[0], target[1]);
            release(colony.id(), keeper.getUuid());
            target = null;
        }

        if (target == null) {
            target = nearest(world, colony.id(), state, keeper);

            if (target == null) {
                WorkSectors.release(colony.id(), WorkSectors.Craft.GRADE, keeper.getUuid());
                GradeSideJobs.release(colony.id(), keeper.getUuid());
                return 0;
            }

            assign(world, colony.id(), state, keeper, target);
        }

        BlockPos at = new BlockPos(target[0], GradeColumns.topOf(world, target[0], target[1]),
                target[1]);

        if (!GroundReach.canTouch(keeper.getBlockPos(), at)) {
            target[3] += elapsed;

            if (target[3] > GIVE_UP_AFTER
                    || GradePick.stalled(target, keeper.getBlockX(), keeper.getBlockZ(), elapsed, STALL_AFTER)) {
                GradeNotes.giveUp(colony.id(), today, at.getX(), at.getZ());
                GroundReach.leave(today, keeper.getUuid(), at.getX(), at.getZ());
                release(colony.id(), keeper.getUuid());
                KeeperLog.gaveUp(keeper.getUuid(), "grade_out_of_reach");
                return 0;
            }
            WorkTargets.set(keeper.getUuid(),
                    WalkLegs.towards(world, keeper.getBlockPos(), at.up()).orElse(at.up()), 2);
            return -1;
        }

        release(colony.id(), keeper.getUuid());

        if (GradeColumns.step(world, state.survey, planned(target))) {
            GradeColumns.finish(world, state.queue, target);
            state.doneToday++;
            atHand(world, colony.id(), state, keeper);
            return 1;
        }

        return 0;
    }

    /** A coluna fica com este Zelador, e o lado de construção dela também (Regra 689). */
    private static void assign(ServerWorld world, UUID colonyId, State state, VillagerEntity keeper, int[] target) {
        GradeSideJobs.claim(colonyId, keeper.getUuid(), state.survey, target, world.getTime());
        TARGETS.computeIfAbsent(colonyId, ignored -> new HashMap<>()).put(keeper.getUuid(), target);
        WorkSectors.claim(colonyId, WorkSectors.Craft.GRADE, keeper.getUuid(), target[0], target[1], world.getTime());
        KeeperLog.picked(colonyId, keeper, "grade", target[0], target[1], state.queue.left());
    }

    static void release(UUID colonyId, UUID keeperId) {
        Map<UUID, int[]> jobs = TARGETS.get(colonyId);
        int[] target = jobs == null ? null : jobs.remove(keeperId);

        if (target != null) {
            GradeNotes.lineDone(colonyId, target[0], target[1]);
            WorkTargets.clear(keeperId);
        }
    }

    /** O item da fila de um alvo do Zelador: {x, z, alvo, ordem, linha}. */
    private static int[] planned(int[] target) {
        return new int[] {target[0], target[1], target[2], 0, target[4]};
    }

    private static boolean matchesPlan(GradeSurvey.Survey survey, int[] target) {
        int x = target[0];
        int z = target[1];
        return survey.kind(x, z) != GradePlan.Kind.OUT && survey.carriesPath(x, z) == GradeColumns.onLine(target)
                && survey.target(x, z) == target[2];
    }

    /** Uma coluna em que um Zelador trabalha agora nesta colônia, para o teste e o log. */
    static Optional<int[]> targetOf(UUID colonyId) {
        return TARGETS.getOrDefault(colonyId, Map.of()).values().stream().findFirst().map(int[]::clone);
    }

    /** A coluna em que este Zelador trabalha agora (Regra 458). */
    static Optional<int[]> targetOf(UUID colonyId, UUID keeperId) {
        return Optional.ofNullable(TARGETS.getOrDefault(colonyId, Map.of()).get(keeperId)).map(int[]::clone);
    }

    /** Se este Zelador já está ao lado da coluna dele: a passada não espera os 10 s (Regra 458). */
    static boolean arrived(ServerWorld world, UUID colonyId, VillagerEntity keeper) {
        return targetOf(colonyId, keeper.getUuid())
                .map(target -> GroundReach.canTouch(keeper.getBlockPos(), new BlockPos(target[0],
                        GradeColumns.topOf(world, target[0], target[1]), target[1])))
                .orElse(false);
    }

    /** Se ele chegou ao fim de um trecho da caminhada longa ({@link WalkLegs}) e a coluna ainda está à frente (Regra 764). */
    static boolean endedTheLeg(UUID colonyId, VillagerEntity keeper) {
        return targetOf(colonyId, keeper.getUuid()).isPresent() && WorkTargets.of(keeper.getUuid())
                .filter(leg -> leg.isWithinDistance(keeper.getPos(), 3)).isPresent();
    }

    /** Por que o nivelamento não deu coluna agora (Regras 458, 570 e 611). */
    static String idleReason(ServerWorld world, Colony colony) {
        return stateOf(world, colony)
                .map(state -> state.crowded ? "grade_sector_taken"
                        : KeeperLog.gradeReason(state.queue.items().stream()
                        .filter(item -> GradeColumns.pending(world, item)).toList(), item -> com.villagecolony.fabric.integration.ActiveArea.covers(world, item[0], item[1]),
                        GradeNotes.refusalsOn(colony.id(), state.day), item -> GradeNotes.column(item[0], item[1])))
                .orElse("grade_no_plan");
    }

    /**
     * Se a coluna da linha do grafo espera o nivelamento antes da calçada — Regras 441 e 443 (escolha C do autor no jogo
     * da 0.4.199: o que funcionou no deserto vale em todo bioma): a coluna de chão livre do plano fora da altura-alvo, que
     * o Zelador pode nivelar agora e da qual ele não desistiu. A coluna que espera vai para a frente do anel aberto; a de
     * um anel de fora é calçada já, e sobe ou desce depois com o caminho em cima (Regra 597).
     */
    static boolean awaitsGrade(ServerWorld world, UUID colonyId, int x, int z) {
        long today = ColonyDay.of(world);
        if (GradeNotes.refusalsOn(colonyId, today).contains(GradeNotes.column(x, z))) {
            return false;
        }

        Optional<State> found = VillageColonyMod.COLONIES.find(colonyId).flatMap(colony -> stateOf(world, colony));

        if (found.isEmpty() || found.get().survey.kind(x, z) != GradePlan.Kind.FREE) {
            return false;
        }

        GradeSurvey.Survey survey = found.get().survey;

        if (survey.ring(x, z) > found.get().ring || GradeSideJobs.rests(world, colonyId, survey, x, z) || !GradeColumns.doable(world, survey,
                new int[] {x, z, survey.target(x, z), 0, survey.carriesPath(x, z) ? 1 : 0})) {
            return false;
        }

        GradeNotes.awaitPaving(colonyId, x, z);

        return true;
    }

    private static boolean canTake(ServerWorld world, State state, int[] item, Set<Long> skipped) {
        return !skipped.contains(GradeNotes.column(item[0], item[1])) && GradeReadings.doable(state.colonyId, world.getTime(), item,
                () -> GradeColumns.doable(world, state.survey, item));
    }

    /**
     * Feita a coluna, a próxima ao alcance da mão já fica com ele (Regra 525, escolha em {@link GradePick#atHand}): o
     * Zelador trabalha de novo em até 1 s (Regra 458), sem andar nem esperar a passada de 10 s.
     */
    private static void atHand(ServerWorld world, UUID colonyId, State state, VillagerEntity keeper) {
        if (PathPaving.isPaving(keeper.getUuid())) {
            return;
        }

        Set<Long> skipped = taken(colonyId, state);
        BlockPos from = keeper.getBlockPos();
        int best = GradePick.atHand(state.queue.items(), state.queue.next(), from.getX(), from.getZ(), PathPaving.REACH + 1,
                item -> GradeSectors.allows(colonyId, keeper.getUuid(), state.survey, item, world.getTime())
                        && canTake(world, state, item, skipped) && GroundReach.canTouch(from, new BlockPos(item[0],
                        GradeColumns.topOf(world, item[0], item[1]), item[1])));

        if (best >= 0) {
            assign(world, colonyId, state, keeper, GradePick.take(state.queue.items().get(best)));
        }
    }

    /** A coluna deste Zelador no anel aberto ({@link GradeSectors#choose}); nula sem nenhuma a fazer agora. */
    private static int @org.jspecify.annotations.Nullable [] nearest(ServerWorld world, UUID colonyId, State state,
                                                                      VillagerEntity keeper) {
        Set<Long> skipped = taken(colonyId, state);

        // A coluna largada hoje e a recusada pelo terreno saem do começo da fila; a que espera as vizinhas fica.
        state.queue.skip(item -> !GradeColumns.pending(world, item) || GradeNotes.refusalsOn(colonyId, state.day).contains(GradeNotes.column(item[0],
                item[1])) || GradeColumns.refused(world, state.survey, item));

        GradeSideJobs.leaveWhenDone(world, colonyId, keeper.getUuid(), state.survey, state.queue, item -> canTake(world, state, item, skipped));

        int first = state.queue.first(item -> canTake(world, state, item, skipped));

        state.crowded = false;

        if (first < 0) {
            if (TARGETS.getOrDefault(colonyId, Map.of()).isEmpty()) {
                state.queue.close();
            }
            return null;
        }

        List<int[]> items = state.queue.items();

        state.ring = Math.max(state.ring, GradeOrder.ringOf(items.get(first)[3]));

        BlockPos from = keeper.getBlockPos();
        boolean street = GroundReach.staysByTheStreet(world, colonyId, keeper);
        int picked = GradeSectors.choose(colonyId, keeper.getUuid(), state.survey, state.queue, first, from, world.getTime(),
                item -> GradeNotes.awaitsPaving(colonyId, item[0], item[1]), item -> (!street || GroundReach.isBeside(from, item[0], item[1]))
                        && !GroundReach.isLeft(state.day, keeper.getUuid(), item[0], item[1]) && canTake(world, state, item, skipped));

        state.crowded = picked < 0;

        if (state.crowded && street) {
            KeeperLog.gaveUp(keeper.getUuid(), "grade_far_from_street");
        }

        return picked < 0 ? null : GradePick.take(items.get(picked));
    }

    /** As colunas que ninguém deve pegar agora: as largadas hoje e as dos outros Zeladores. */
    private static Set<Long> taken(UUID colonyId, State state) {
        Set<Long> skipped = new HashSet<>(GradeNotes.refusalsOn(colonyId, state.day));
        TARGETS.getOrDefault(colonyId, Map.of()).values().forEach(item -> skipped.add(GradeNotes.column(item[0], item[1])));
        return skipped;
    }

    /** Leva até {@code columns} colunas ao alvo de uma vez, pelo plano lido agora se preciso: a bateria. */
    static int apply(ServerWorld world, Colony colony, int columns) {
        return Optional.ofNullable(STATES.get(colony.id())).filter(state -> isFresh(world, colony.id(), state))
                .or(() -> readNow(world, colony))
                .map(state -> GradeColumns.apply(world, state.survey, state.queue, columns, item -> true)).orElse(0);
    }

    /**
     * Leva ao alvo até {@code columns} colunas a até {@code margin} blocos da obra — Regra 616: o chão em volta dela vai direto à
     * altura do plano da vila, a mesma do Zelador. Vazio sem plano.
     */
    static java.util.OptionalInt applyAround(ServerWorld world, Colony colony, com.villagecolony.core.construction.model.ConstructionProject project,
                                             int margin, int columns) {
        java.util.function.Predicate<int[]> near = GradeRefresh.inside(GradeRefresh.around(project, margin));

        return stateOf(world, colony)
                .map(state -> java.util.OptionalInt.of(GradeColumns.apply(world, state.survey, state.queue, columns, near)))
                .orElse(java.util.OptionalInt.empty());
    }

    /**
     * O chão em volta da obra que abriu vai à altura do plano que a conhece: já, com o plano lido agora, ou assim que a releitura
     * chegar (Regra 739).
     *
     * @return falso sem plano
     */
    static boolean levelOpened(ServerWorld world, Colony colony, com.villagecolony.core.construction.model.ConstructionProject project,
                               int margin) {
        Optional<State> state = stateOf(world, colony);

        if (state.isPresent() && GradeRefresh.isReading(colony.id())) {
            GradeRefresh.after(colony.id(), GradeRefresh.around(project, margin));
        } else {
            state.ifPresent(plan -> GradeColumns.apply(world, plan.survey, plan.queue, Integer.MAX_VALUE,
                    GradeRefresh.inside(GradeRefresh.around(project, margin))));
        }

        return state.isPresent();
    }

    /** Quantas colunas o Zelador levou ao alvo hoje nesta colônia. */
    static int doneToday(UUID colonyId, long day) {
        State state = STATES.get(colonyId);

        return state == null || state.day != day ? 0 : state.doneToday;
    }

    /** O plano desta colônia, lido agora se preciso, tem colunas de terreno para o Zelador (Regra 441). */
    static boolean hasPending(ServerWorld world, UUID colonyId) {
        return VillageColonyMod.COLONIES.find(colonyId).flatMap(colony -> stateOf(world, colony))
                .filter(state -> state.queue.left() > 0).isPresent();
    }

    /** Se alguma coluna do anel aberto que ele pode nivelar agora fica a até {@code reach} blocos deste lugar (Regra 741). */
    static boolean hasPendingBeside(ServerWorld world, UUID colonyId, BlockPos at, int reach) {
        if (!hasPending(world, colonyId)) {
            return false;
        }

        State state = STATES.get(colonyId);
        int open = Math.max(state.ring, GradeOrder.ringOf(state.queue.items().get(state.queue.next())[3]));

        return state.queue.items().stream().skip(state.queue.next()).filter(item -> GradeOrder.ringOf(item[3]) <= open
                        && Math.max(Math.abs(item[0] - at.getX()), Math.abs(item[1] - at.getZ())) <= reach)
                .anyMatch(item -> GradeColumns.pending(world, item) && GradeColumns.doable(world, state.survey, item));
    }

    /** O plano já lido tem colunas de terreno para o Zelador (DEC-103a). */
    static boolean hasPending(UUID colonyId) {
        State state = STATES.get(colonyId);
        return state != null && state.queue.left() > 0;
    }

    /** O Zelador deixa a terra que já atende à altura do plano (Regras 357 e 391). */
    static boolean keepsHeight(ServerWorld world, Colony colony, BlockPos at) {
        return stateOf(world, colony).map(state -> {
            GradeSurvey.Survey survey = state.survey;
            int x = at.getX();
            int z = at.getZ();
            return survey.kind(x, z) != GradePlan.Kind.OUT
                    && survey.target(x, z) >= at.getY();
        }).orElse(false);
    }

    /**
     * Se o plano de alturas cobre esta coluna — Regra 391 (L3 🅱️ do jogo da 0.4.150): o plano é a única régua, e o vão entre
     * as casas ({@link BuildingGaps}) não mexe na coluna dele. Sem plano lido, nenhuma.
     */
    static boolean covers(ServerWorld world, Colony colony, int x, int z) {
        return stateOf(world, colony).filter(state -> state.survey.kind(x, z) != GradePlan.Kind.OUT).isPresent();
    }

    static void forget(UUID colonyId) {
        STATES.remove(colonyId);
        TARGETS.remove(colonyId);
        GradeRefresh.forget(colonyId);
        GradeSideJobs.forget(colonyId);
        GradeNotes.forget(colonyId);
        GradeMemory.forget(colonyId);
    }

    static void clearAll() {
        STATES.clear();
        TARGETS.clear();
    }

    /**
     * O plano desta colônia. O que envelheceu (obra nova ou terminada, ou o dia virou) vale até a releitura ficar pronta
     * ({@link GradeRefresh}, Regra 739); só o primeiro da sessão é lido de uma vez.
     */
    private static Optional<State> stateOf(ServerWorld world, Colony colony) {
        State known = STATES.get(colony.id());

        if (known == null) {
            return readNow(world, colony);
        }

        if (!isFresh(world, colony.id(), known)) {
            GradeRefresh.Seen seen = GradeRefresh.Seen.of(colony.id());

            GradeRefresh.start(world, colony, survey -> accept(world, colony, survey, seen));
        }

        return Optional.of(known);
    }

    private static boolean isFresh(ServerWorld world, UUID colonyId, State known) {
        return world.getTime() - known.readAt < WorkClock.DAY && known.day == ColonyDay.of(world)
                && known.seen.equals(GradeRefresh.Seen.of(colonyId));
    }

    private static Optional<State> readNow(ServerWorld world, Colony colony) {
        GradeRefresh.Seen seen = GradeRefresh.Seen.of(colony.id());

        GradeRefresh.forget(colony.id());
        GradeRefresh.cleanAll(world, colony);

        Optional<GradeSurvey.Survey> survey = GradeSurvey.read(world, colony);

        if (survey.isEmpty()) {
            STATES.remove(colony.id());
        }

        return survey.map(read -> accept(world, colony, read, seen));
    }

    /** O plano lido passa a valer, com a fila dele, e a volta das obras que o esperavam é nivelada em pedaços. */
    private static State accept(ServerWorld world, Colony colony, GradeSurvey.Survey survey, GradeRefresh.Seen seen) {
        State known = STATES.get(colony.id());
        ColonyPos before = known == null || java.util.Objects.equals(known.seen.open(), seen.open()) ? null : known.seen.open();
        List<int[]> work = GradeSideJobs.open(world, colony.id(), survey, known == null ? null : known.survey, before);
        State fresh = new State(colony.id(), work, survey, world.getTime(), seen);

        GradeMemory.keep(colony.id(), survey);
        fresh.day = ColonyDay.of(world);

        if (known != null && known.day == fresh.day) {
            fresh.doneToday = known.doneToday;
        }

        STATES.put(colony.id(), fresh);
        GradeReadings.forget(colony.id());

        // A obra que abriu durante a leitura não está neste plano: a volta dela espera a seguinte.
        if (seen.equals(GradeRefresh.Seen.of(colony.id()))) {
            GradeRefresh.takeWaiting(colony.id()).forEach(area -> com.villagecolony.core.coordination.TickSlices.add("GradeWork",
                    () -> Optional.ofNullable(STATES.get(colony.id()))
                            .map(state -> GradeColumns.apply(world, state.survey, state.queue, GradeRefresh.COLUMNS_PER_SLICE,
                                    GradeRefresh.inside(area))).orElse(0) == 0));
        } else {
            stateOf(world, colony);
        }

        return fresh;
    }
}
