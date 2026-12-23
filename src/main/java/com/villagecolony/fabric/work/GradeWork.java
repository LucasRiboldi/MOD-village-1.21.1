package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.worker.service.GradeCrew;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.util.math.BlockPos;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.Heightmap;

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
 * ({@link GradeOrder}, Regra 593). Corta e aterra pela coluna segura de
 * sempre ({@link GroundSmoothing#column}, com as recusas das Regras 156 e 356); a coluna sem acesso fica de fora até o próximo dia (Regra 441). O orçamento do dia cresce com o atraso ({@link GradeCrew#perDay}).
 */
final class GradeWork {

    /** Quantas colunas o Zelador leva ao alvo por passada. */
    static final int PER_PASS = 16;

    /** O que a colônia está executando: a fila lida, onde parou, e o que fez hoje. */
    private static final class State {
        private final List<int[]> queue;
        private final GradeSurvey.Survey survey;
        private final long readAt;
        private final int buildings;
        private final @org.jspecify.annotations.Nullable Object open;
        private final int budget;
        private int next;
        private long day = -1;
        private int doneToday;

        State(List<int[]> queue, GradeSurvey.Survey survey, long readAt, int buildings,
              @org.jspecify.annotations.Nullable Object open, int budget) {
            this.queue = queue;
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

    /** Colônia → as colunas da linha do grafo que esperam o nivelamento para serem calçadas, primeiras da fila (Regra 441). */
    private static final Map<UUID, java.util.Set<Long>> LINE = new HashMap<>();

    /** A desistência dura até o dia seguinte, mesmo se outra obra provocar nova leitura (Regra 441). */
    private record Refusals(long day, Set<Long> columns) {
    }

    private static final Map<UUID, Refusals> GAVE_UP = new HashMap<>();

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
    static int walk(ServerWorld world, Colony colony, net.minecraft.entity.passive.VillagerEntity keeper) {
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

        if (target != null && (!matchesPlan(state.survey, target) || !doable(world, target))) {
            release(colony.id(), keeper.getUuid());
            target = null;
        }

        if (target == null) {
            target = nearest(world, colony.id(), state, keeper.getBlockPos());

            if (target == null) {
                return 0;
            }

            mine.put(keeper.getUuid(), target);
            KeeperLog.picked(colony.id(), keeper, "grade", target[0], target[1], state.queue.size() - state.next);
        }

        net.minecraft.util.math.BlockPos at = new net.minecraft.util.math.BlockPos(target[0], topOf(world, target[0], target[1]),
                target[1]);

        if (!beside(keeper.getBlockPos(), at)) {
            target[3] += GroundKeeper.EVERY;

            if (target[3] > GIVE_UP_AFTER
                    || GradePick.stalled(target, keeper.getBlockX(), keeper.getBlockZ(), GroundKeeper.EVERY, STALL_AFTER)) {
                GAVE_UP.compute(colony.id(), (id, refusals) -> {
                    Refusals current = refusals != null && refusals.day() == today ? refusals : new Refusals(today, new HashSet<>());
                    current.columns().add(column(at.getX(), at.getZ()));
                    return current;
                });
                release(colony.id(), keeper.getUuid());
                KeeperLog.gaveUp(keeper.getUuid(), "grade_out_of_reach");
                return 0;
            }
            WorkTargets.set(keeper.getUuid(),
                    WalkLegs.towards(world, keeper.getBlockPos(), at.up()).orElse(at.up()), 2);
            return -1;
        }

        release(colony.id(), keeper.getUuid());

        if (GroundSmoothing.column(world, target[0], target[1], at.getY(), target[2], "plano_alturas", onLine(target))) {
            state.doneToday++;
            atHand(world, colony.id(), state, keeper);
            return 1;
        }

        return 0;
    }

    static void release(UUID colonyId, UUID keeperId) {
        Map<UUID, int[]> jobs = TARGETS.get(colonyId);
        int[] target = jobs == null ? null : jobs.remove(keeperId);

        if (target != null) {
            lineDone(colonyId, target[0], target[1]);
            WorkTargets.clear(keeperId);
        }
    }

    private static boolean matchesPlan(GradeSurvey.Survey survey, int[] target) {
        int x = target[0];
        int z = target[1];
        return survey.kind(x, z) != GradePlan.Kind.OUT && survey.carriesPath(x, z) == onLine(target)
                && survey.targets()[x - survey.minX()][z - survey.minZ()] == target[2];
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
    static boolean arrived(ServerWorld world, UUID colonyId, net.minecraft.entity.passive.VillagerEntity keeper) {
        return targetOf(colonyId, keeper.getUuid())
                .map(target -> beside(keeper.getBlockPos(), new net.minecraft.util.math.BlockPos(target[0],
                        topOf(world, target[0], target[1]), target[1])))
                .orElse(false);
    }

    /** Por que o nivelamento não deu coluna agora (Regras 458 e 570). */
    static String idleReason(ServerWorld world, Colony colony) {
        return stateOf(world, colony)
                .map(state -> state.doneToday >= state.budget ? "grade_budget_spent" : KeeperLog.gradeReason(state.queue.stream()
                        .filter(item -> pending(world, item)).toList(), item -> com.villagecolony.fabric.integration.ActiveArea.covers(world, item[0], item[1]),
                        refusalsOn(colony.id(), state.day), item -> column(item[0], item[1])))
                .orElse("grade_no_plan");
    }

    /**
     * Se o Zelador está ao lado da coluna: a até {@code REACH + 1} na horizontal, e a até o mesmo tanto acima ou abaixo, porque
     * o chão em volta da coluna a nivelar é de outra altura.
     */
    static boolean beside(net.minecraft.util.math.BlockPos keeper, net.minecraft.util.math.BlockPos column) {
        int reach = PathPaving.REACH + 1;
        long dx = (long) keeper.getX() - column.getX();
        long dz = (long) keeper.getZ() - column.getZ();

        return dx * dx + dz * dz <= (long) reach * reach && Math.abs(keeper.getY() - column.getY()) <= reach;
    }

    private static boolean pending(ServerWorld world, int[] target) {
        return world.isChunkLoaded(target[0] >> 4, target[1] >> 4) && topOf(world, target[0], target[1]) != target[2];
    }

    /**
     * A coluna fora do alvo que o nivelamento aceita: chão natural no topo e nenhuma recusa da Regra 156. A frente de porta
     * marcada na parede e a coluna que ganhou um bloco depois da leitura ficam de fora antes de o Zelador andar (Regra 441).
     */
    private static boolean doable(ServerWorld world, int[] item) {
        if (!pending(world, item) || !com.villagecolony.fabric.integration.ActiveArea.covers(world, item[0], item[1])) { // Regra 567
            return false;
        }

        int top = topOf(world, item[0], item[1]);

        return GroundSmoothing.movable(world.getBlockState(new net.minecraft.util.math.BlockPos(item[0], top, item[1])), onLine(item))
                && GroundSmoothing.refusal(world, item[0], item[1], top, item[2]) == null;
    }

    /** Se o item da fila é coluna de rua, que anda com o caminho em cima (Regras 443 e 543). */
    private static boolean onLine(int[] item) {
        return item.length > 4 && item[4] == 1;
    }

    private static long column(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static void lineDone(UUID colonyId, int x, int z) {
        java.util.Set<Long> line = LINE.get(colonyId);

        if (line != null) {
            line.remove(column(x, z));
        }
    }

    /**
     * Se a coluna da linha do grafo espera o nivelamento antes da calçada — Regras 441 e 443 (escolha C do autor no jogo
     * da 0.4.199: o que funcionou no deserto vale em todo bioma): a coluna de chão livre do plano fora da altura-alvo, que
     * o Zelador pode nivelar e da qual ele não desistiu. A coluna que espera vai para a frente da fila do plano.
     */
    static boolean awaitsGrade(ServerWorld world, UUID colonyId, int x, int z) {
        long today = Math.floorDiv(world.getTimeOfDay(), WorkClock.DAY);
        if (refusalsOn(colonyId, today).contains(column(x, z))) {
            return false;
        }

        Optional<State> found = VillageColonyMod.COLONIES.find(colonyId).flatMap(colony -> stateOf(world, colony));

        if (found.isEmpty() || found.get().survey.kind(x, z) != com.villagecolony.core.construction.model.GradePlan.Kind.FREE) {
            return false;
        }

        GradeSurvey.Survey survey = found.get().survey;
        int target = survey.targets()[x - survey.minX()][z - survey.minZ()];

        if (!doable(world, new int[] {x, z, target, 0, survey.carriesPath(x, z) ? 1 : 0})) {
            return false;
        }

        LINE.computeIfAbsent(colonyId, ignored -> new java.util.HashSet<>()).add(column(x, z));

        return true;
    }

    private static Set<Long> refusalsOn(UUID colonyId, long day) {
        Refusals refusals = GAVE_UP.get(colonyId);
        return refusals != null && refusals.day() == day ? refusals.columns() : Set.of();
    }

    private static boolean canTake(ServerWorld world, int[] item, Set<Long> skipped) {
        return !skipped.contains(column(item[0], item[1])) && doable(world, item);
    }

    private static int topOf(ServerWorld world, int x, int z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    /**
     * Feita a coluna, a próxima ao alcance da mão já fica com ele (Regra 525, escolha em {@link GradePick#atHand}): o
     * Zelador trabalha de novo em até 1 s (Regra 458), sem andar nem esperar a passada de 10 s.
     */
    private static void atHand(ServerWorld world, UUID colonyId, State state, net.minecraft.entity.passive.VillagerEntity keeper) {
        if (state.doneToday >= state.budget || PathPaving.isPaving(keeper.getUuid())) {
            return;
        }

        Set<Long> skipped = taken(colonyId, state);
        net.minecraft.util.math.BlockPos from = keeper.getBlockPos();
        int best = GradePick.atHand(state.queue, state.next, from.getX(), from.getZ(), PathPaving.REACH + 1,
                item -> canTake(world, item, skipped)
                        && beside(from, new net.minecraft.util.math.BlockPos(item[0], topOf(world, item[0], item[1]), item[1])));

        if (best >= 0) {
            int[] target = take(state, best);
            TARGETS.computeIfAbsent(colonyId, ignored -> new HashMap<>()).put(keeper.getUuid(), target);
            KeeperLog.picked(colonyId, keeper, "grade", target[0], target[1], state.queue.size() - state.next);
        }
    }

    /** A coluna mais perto de {@code from} na fila ({@link GradePick#nearest}), tirada da fila; nula no fim dela. */
    private static int @org.jspecify.annotations.Nullable [] nearest(ServerWorld world, UUID colonyId, State state,
                                                                      net.minecraft.util.math.BlockPos from) {
        Set<Long> skipped = taken(colonyId, state);

        while (state.next < state.queue.size() && !canTake(world, state.queue.get(state.next), skipped)) {
            state.next++;
        }

        if (state.next >= state.queue.size()) {
            return null;
        }

        java.util.Set<Long> line = LINE.getOrDefault(colonyId, java.util.Set.of());

        return take(state, GradePick.nearest(state.queue, state.next, from.getX(), from.getZ(),
                item -> line.contains(column(item[0], item[1])), item -> canTake(world, item, skipped)));
    }

    /** As colunas que ninguém deve pegar agora: as largadas hoje e as dos outros Zeladores. */
    private static Set<Long> taken(UUID colonyId, State state) {
        Set<Long> skipped = new HashSet<>(refusalsOn(colonyId, state.day));
        TARGETS.getOrDefault(colonyId, Map.of()).values().forEach(item -> skipped.add(column(item[0], item[1])));
        return skipped;
    }

    /** Tira da fila a coluna escolhida e devolve o alvo do Zelador: {x, z, alvo, tiques, linha, menor distância, parado}. */
    private static int[] take(State state, int index) {
        // O resto da fila continua na ordem: a margem distante depende dela (Regra 593).
        int[] item = state.queue.remove(index);

        state.queue.add(state.next++, item);

        return new int[] {item[0], item[1], item[2], 0, onLine(item) ? 1 : 0, Integer.MAX_VALUE, 0};
    }

    /** Leva até {@code columns} colunas ao alvo, sem orçamento: a passada do Zelador e a bateria. */
    static int apply(ServerWorld world, Colony colony, int columns) {
        return stateOf(world, colony).map(state -> work(world, state, columns)).orElse(0);
    }

    /** Quantas colunas o Zelador levou ao alvo hoje nesta colônia. */
    static int doneToday(UUID colonyId, long day) {
        State state = STATES.get(colonyId);

        return state == null || state.day != day ? 0 : state.doneToday;
    }

    /** O plano desta colônia, lido agora se preciso, tem colunas de terreno para o Zelador (Regra 441). */
    static boolean hasPending(ServerWorld world, UUID colonyId) {
        return VillageColonyMod.COLONIES.find(colonyId).flatMap(colony -> stateOf(world, colony))
                .filter(state -> state.next < state.queue.size()).isPresent();
    }

    /** O plano já lido tem colunas de terreno para o Zelador (DEC-103a). */
    static boolean hasPending(UUID colonyId) {
        State state = STATES.get(colonyId);
        return state != null && state.next < state.queue.size();
    }

    /** O Zelador deixa a terra que já atende à altura do plano (Regras 357 e 391). */
    static boolean keepsHeight(ServerWorld world, Colony colony, BlockPos at) {
        return stateOf(world, colony).map(state -> {
            GradeSurvey.Survey survey = state.survey;
            int x = at.getX();
            int z = at.getZ();
            return survey.kind(x, z) != GradePlan.Kind.OUT
                    && survey.targets()[x - survey.minX()][z - survey.minZ()] >= at.getY();
        }).orElse(false);
    }

    /**
     * Se o plano de alturas cobre esta coluna — Regra 391 (L3 🅱️ do jogo da 0.4.150): o plano é a única régua, e o vão entre
     * as casas ({@link BuildingGaps}) não mexe na coluna dele. Sem plano lido, nenhuma.
     */
    static boolean covers(ServerWorld world, Colony colony, int x, int z) {
        return stateOf(world, colony).filter(state -> state.survey.kind(x, z) != com.villagecolony.core.construction.model.GradePlan.Kind.OUT).isPresent();
    }

    static void forget(UUID colonyId) {
        STATES.remove(colonyId);
        TARGETS.remove(colonyId);
        LINE.remove(colonyId);
        GAVE_UP.remove(colonyId);
        GradeMemory.forget(colonyId);
    }

    static void clearAll() {
        STATES.clear();
        TARGETS.clear();
        LINE.clear();
        GAVE_UP.clear();
    }

    private static int work(ServerWorld world, State state, int columns) {
        int done = 0;

        while (done < columns && state.next < state.queue.size()) {
            int[] item = state.queue.get(state.next++);
            int x = item[0];
            int z = item[1];

            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }

            int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;

            if (top != item[2] && GroundSmoothing.column(world, x, z, top, item[2], "plano_alturas", onLine(item))) {
                done++;
            }
        }

        return done;
    }

    private static Optional<State> stateOf(ServerWorld world, Colony colony) {
        State known = STATES.get(colony.id());
        int buildings = VillageColonyMod.BUILDINGS.ofColony(colony.id()).size();
        // A obra que abre entra no plano já: a volta dela é do Zelador desde a abertura (Regra 364).
        Object open = VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).map(project -> (Object) project.origin()).orElse(null);

        long today = Math.floorDiv(world.getTimeOfDay(), WorkClock.DAY);

        if (known != null && world.getTime() - known.readAt < WorkClock.DAY && known.buildings == buildings
                && known.day == today
                && java.util.Objects.equals(known.open, open)) {
            return Optional.of(known);
        }

        Optional<GradeSurvey.Survey> survey = GradeSurvey.read(world, colony);

        if (survey.isEmpty()) {
            STATES.remove(colony.id());
            return Optional.empty();
        }

        State fresh = new State(survey.get().work(), survey.get(), world.getTime(), buildings, open,
                GradeCrew.perDay(survey.get().pending()));

        GradeMemory.keep(colony.id(), survey.get());
        fresh.day = today;
        if (known != null && known.day == today) {
            fresh.doneToday = known.doneToday;
        }

        STATES.put(colony.id(), fresh);

        return Optional.of(fresh);
    }
}
