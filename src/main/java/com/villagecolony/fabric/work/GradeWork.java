package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.worker.service.GradeCrew;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.coordination.WorkSectors;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.fabric.brain.WorkTargets;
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
 * ou de novo quando as construções da colônia mudam (o alvo já planejado fica, Regra 588), e leva cada coluna ao alvo na ordem da fila
 * ({@link GradeQueue}): anel por anel, do centro para fora ({@link GradeOrder}, Regras 593 e 597). Corta e aterra pela coluna
 * segura de sempre ({@link GroundSmoothing#column}, com as recusas das Regras 156 e 356), em camadas de um bloco
 * ({@link GradeColumns}, Regra 600); a coluna sem acesso fica de fora até o próximo dia (Regra 441). O orçamento do dia cresce
 * com o atraso ({@link GradeCrew#perDay}).
 */
final class GradeWork {

    /** Quantas colunas o Zelador leva ao alvo por passada. */
    static final int PER_PASS = 16;

    /** O que a colônia está executando: a fila lida, onde parou, e o que fez hoje. */
    private static final class State {
        private final GradeQueue queue;
        private final GradeSurvey.Survey survey;
        private final long readAt;
        private final int buildings;
        private final @org.jspecify.annotations.Nullable ColonyPos open;
        private final int budget;
        private int ring;
        private long day = -1;
        private int doneToday;
        private boolean crowded;

        State(List<int[]> queue, GradeSurvey.Survey survey, long readAt, int buildings,
              @org.jspecify.annotations.Nullable ColonyPos open, int budget) {
            this.queue = new GradeQueue(queue);
            this.survey = survey;
            this.readAt = readAt;
            this.buildings = buildings;
            this.open = open;
            this.budget = budget;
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

    /** Uma passada do Zelador: até {@value #PER_PASS} colunas, dentro do orçamento do dia. */
    static int pass(ServerWorld world, Colony colony) {
        Optional<State> state = stateOf(world, colony);

        if (state.isEmpty()) {
            return 0;
        }

        long today = Math.floorDiv(world.getTimeOfDay(), WorkClock.DAY);

        if (state.get().day != today) {
            state.get().day = today;
            state.get().doneToday = 0;
        }

        int allowed = Math.min(PER_PASS, state.get().budget - state.get().doneToday);

        if (allowed <= 0) {
            return 0;
        }

        int done = work(world, state.get(), allowed);

        state.get().doneToday += done;

        return done;
    }

    /**
     * Uma passada do Zelador ao lado do bloco — Regra 391 (L3 do jogo da 0.4.150, com o pedido do K3: "o Zelador fica ao lado
     * do bloco e põe ou tira um por um"): entre as colunas da fila da mesma prioridade da primeira, a mais perto dele; ele
     * anda até ela e leva uma coluna ao alvo por passada, dentro do orçamento do dia, só quando não está calçando. Feita a
     * coluna, ele já fica com a próxima ao alcance da mão, e larga a que não fica mais perto em 20 s (Regra 525). Devolve 1
     * com a coluna feita, -1 enquanto anda e 0 sem nada a fazer.
     */
    static int walk(ServerWorld world, Colony colony, VillagerEntity keeper) {
        Optional<State> found = PathPaving.isPaving(keeper.getUuid()) ? Optional.empty() : stateOf(world, colony);

        if (found.isEmpty()) {
            if (!PathPaving.isPaving(keeper.getUuid())) {
                release(colony.id(), keeper.getUuid());
            }
            return 0;
        }

        State state = found.get();
        long today = Math.floorDiv(world.getTimeOfDay(), WorkClock.DAY);

        if (state.day != today) {
            state.day = today;
            state.doneToday = 0;
        }

        if (state.doneToday >= state.budget) {
            release(colony.id(), keeper.getUuid());
            return 0;
        }

        // Cada Zelador tem a coluna dele: dois não andam atrás da mesma (Regra 458).
        Map<UUID, int[]> mine = TARGETS.computeIfAbsent(colony.id(), ignored -> new HashMap<>());
        int[] target = mine.get(keeper.getUuid());

        if (target != null && (!matchesPlan(state.survey, target) || !GradeColumns.doable(world, state.survey, planned(target)))) {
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

        if (!beside(keeper.getBlockPos(), at)) {
            target[3] += GroundKeeper.EVERY;

            if (target[3] > GIVE_UP_AFTER
                    || GradePick.stalled(target, keeper.getBlockX(), keeper.getBlockZ(), GroundKeeper.EVERY, STALL_AFTER)) {
                GradeNotes.giveUp(colony.id(), today, at.getX(), at.getZ());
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
            finish(world, state, target);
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

    /** A coluna que chegou ao alvo sai da fila; a que espera as vizinhas continua nela (Regra 600). */
    private static void finish(ServerWorld world, State state, int[] item) {
        if (!GradeColumns.pending(world, item)) {
            state.queue.finish(item[0], item[1]);
        }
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
                .map(target -> beside(keeper.getBlockPos(), new BlockPos(target[0],
                        GradeColumns.topOf(world, target[0], target[1]), target[1])))
                .orElse(false);
    }

    /** Por que o nivelamento não deu coluna agora (Regras 458, 570 e 611). */
    static String idleReason(ServerWorld world, Colony colony) {
        return stateOf(world, colony)
                .map(state -> state.doneToday >= state.budget ? "grade_budget_spent" : state.crowded ? "grade_sector_taken"
                        : KeeperLog.gradeReason(state.queue.items().stream()
                        .filter(item -> GradeColumns.pending(world, item)).toList(), item -> com.villagecolony.fabric.integration.ActiveArea.covers(world, item[0], item[1]),
                        GradeNotes.refusalsOn(colony.id(), state.day), item -> GradeNotes.column(item[0], item[1])))
                .orElse("grade_no_plan");
    }

    /**
     * Se o Zelador está ao lado da coluna: a até {@code REACH + 1} na horizontal, e a até o mesmo tanto acima ou abaixo, porque
     * o chão em volta da coluna a nivelar é de outra altura.
     */
    static boolean beside(BlockPos keeper, BlockPos column) {
        int reach = PathPaving.REACH + 1;
        long dx = (long) keeper.getX() - column.getX();
        long dz = (long) keeper.getZ() - column.getZ();

        return dx * dx + dz * dz <= (long) reach * reach && Math.abs(keeper.getY() - column.getY()) <= reach;
    }

    /**
     * Se a coluna da linha do grafo espera o nivelamento antes da calçada — Regras 441 e 443 (escolha C do autor no jogo
     * da 0.4.199: o que funcionou no deserto vale em todo bioma): a coluna de chão livre do plano fora da altura-alvo, que
     * o Zelador pode nivelar agora e da qual ele não desistiu. A coluna que espera vai para a frente do anel aberto; a de
     * um anel de fora é calçada já, e sobe ou desce depois com o caminho em cima (Regra 597).
     */
    static boolean awaitsGrade(ServerWorld world, UUID colonyId, int x, int z) {
        long today = Math.floorDiv(world.getTimeOfDay(), WorkClock.DAY);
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
        return !skipped.contains(GradeNotes.column(item[0], item[1])) && GradeColumns.doable(world, state.survey, item);
    }

    /**
     * Feita a coluna, a próxima ao alcance da mão já fica com ele (Regra 525, escolha em {@link GradePick#atHand}): o
     * Zelador trabalha de novo em até 1 s (Regra 458), sem andar nem esperar a passada de 10 s.
     */
    private static void atHand(ServerWorld world, UUID colonyId, State state, VillagerEntity keeper) {
        if (state.doneToday >= state.budget || PathPaving.isPaving(keeper.getUuid())) {
            return;
        }

        Set<Long> skipped = taken(colonyId, state);
        BlockPos from = keeper.getBlockPos();
        int best = GradePick.atHand(state.queue.items(), state.queue.next(), from.getX(), from.getZ(), PathPaving.REACH + 1,
                item -> GradeSectors.allows(colonyId, keeper.getUuid(), state.survey, item, world.getTime())
                        && canTake(world, state, item, skipped) && beside(from, new BlockPos(item[0],
                        GradeColumns.topOf(world, item[0], item[1]), item[1])));

        if (best >= 0) {
            assign(world, colonyId, state, keeper, take(state.queue.items().get(best)));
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

        int picked = GradeSectors.choose(colonyId, keeper.getUuid(), state.survey, state.queue, first, keeper.getBlockPos(), world.getTime(),
                item -> GradeNotes.awaitsPaving(colonyId, item[0], item[1]), item -> canTake(world, state, item, skipped));

        state.crowded = picked < 0;

        return picked < 0 ? null : take(items.get(picked));
    }

    /** As colunas que ninguém deve pegar agora: as largadas hoje e as dos outros Zeladores. */
    private static Set<Long> taken(UUID colonyId, State state) {
        Set<Long> skipped = new HashSet<>(GradeNotes.refusalsOn(colonyId, state.day));
        TARGETS.getOrDefault(colonyId, Map.of()).values().forEach(item -> skipped.add(GradeNotes.column(item[0], item[1])));
        return skipped;
    }

    /** O alvo do Zelador para a coluna escolhida: {x, z, alvo, tiques, linha, menor distância, parado}. */
    private static int[] take(int[] item) {
        return new int[] {item[0], item[1], item[2], 0, GradeColumns.onLine(item) ? 1 : 0, Integer.MAX_VALUE, 0};
    }

    /** Leva até {@code columns} colunas ao alvo, sem orçamento: a passada do Zelador e a bateria. */
    static int apply(ServerWorld world, Colony colony, int columns) {
        return stateOf(world, colony).map(state -> work(world, state, columns)).orElse(0);
    }

    /**
     * Leva ao alvo até {@code columns} colunas a até {@code margin} blocos da obra — Regra 616: o chão em volta dela vai direto à
     * altura do plano da vila, a mesma do Zelador. Vazio sem plano.
     */
    static java.util.OptionalInt applyAround(ServerWorld world, Colony colony, com.villagecolony.core.construction.model.ConstructionProject project,
                                             int margin, int columns) {
        ColonyPos from = project.origin();
        ColonyPos size = project.blueprint().size();

        return stateOf(world, colony).map(state -> java.util.OptionalInt.of(work(world, state, columns,
                item -> item[0] >= from.x() - margin && item[0] < from.x() + size.x() + margin
                        && item[1] >= from.z() - margin && item[1] < from.z() + size.z() + margin)))
                .orElse(java.util.OptionalInt.empty());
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
        GradeSideJobs.forget(colonyId);
        GradeNotes.forget(colonyId);
        GradeMemory.forget(colonyId);
    }

    static void clearAll() {
        STATES.clear();
        TARGETS.clear();
    }

    /** Voltas na fila até as {@code columns} colunas ou até nada mais andar: uma camada libera a seguinte (Regra 600). */
    private static int work(ServerWorld world, State state, int columns) {
        return work(world, state, columns, item -> true);
    }

    private static int work(ServerWorld world, State state, int columns, java.util.function.Predicate<int[]> wanted) {
        int done = 0;
        boolean moved = true;

        while (moved && done < columns) {
            moved = false;

            for (int[] item : List.copyOf(state.queue.items().subList(state.queue.next(), state.queue.items().size()))) {
                if (done >= columns) {
                    break;
                }
                if (wanted.test(item) && GradeColumns.pending(world, item) && GradeColumns.step(world, state.survey, item)) {
                    finish(world, state, item);
                    done++;
                    moved = true;
                }
            }
        }

        return done;
    }

    private static Optional<State> stateOf(ServerWorld world, Colony colony) {
        State known = STATES.get(colony.id());
        int buildings = VillageColonyMod.BUILDINGS.ofColony(colony.id()).size();
        // A obra que abre entra no plano já: a volta dela é do Zelador desde a abertura (Regra 364).
        ColonyPos open = VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).map(project -> project.origin()).orElse(null);

        long today = Math.floorDiv(world.getTimeOfDay(), WorkClock.DAY);

        if (known != null && world.getTime() - known.readAt < WorkClock.DAY && known.buildings == buildings
                && known.day == today
                && java.util.Objects.equals(known.open, open)) {
            return Optional.of(known);
        }

        GroundClutter.clear(world, colony); // Regra 655: o que está solto sai antes de o plano ler as alturas
        Optional<GradeSurvey.Survey> survey = GradeSurvey.read(world, colony);

        if (survey.isEmpty()) {
            STATES.remove(colony.id());
            return Optional.empty();
        }

        List<int[]> work = GradeSideJobs.open(world, colony.id(), survey.get(), known == null ? null : known.survey,
                known == null || java.util.Objects.equals(known.open, open) ? null : known.open);
        State fresh = new State(work, survey.get(), world.getTime(), buildings, open, GradeCrew.perDay(work.size()));

        GradeMemory.keep(colony.id(), survey.get());
        fresh.day = today;
        if (known != null && known.day == today) {
            fresh.doneToday = known.doneToday;
        }

        STATES.put(colony.id(), fresh);

        return Optional.of(fresh);
    }
}
