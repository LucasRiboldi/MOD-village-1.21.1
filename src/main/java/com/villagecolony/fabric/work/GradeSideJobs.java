package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.core.construction.model.LevelledSides;
import com.villagecolony.core.coordination.WorkSectors;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.data.save.LevelledSidesSavedData;
import com.villagecolony.fabric.integration.ActiveArea;
import com.villagecolony.fabric.world.ColonyDay;
import net.minecraft.server.world.ServerWorld;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Quem nivela cada lado de construção, e quais já estão prontos — Regras 689 a 691, ADR-095. A zona de trabalho é um lado, e
 * não um quadrado do mundo: o trabalhador fica nele até não haver mais coluna a fazer, e ninguém mais entra. O lado pronto sai
 * da fila por {@value LevelledSides#REST_DAYS} dias; a frente de porta e o degrau que corta a rua continuam nela.
 */
final class GradeSideJobs {

    private record Job(LevelledSides.Side side, long until) {
    }

    /** Colônia → trabalhador → o lado dele. Vive na memória do servidor: refaz-se sozinho em um ciclo. */
    private static final Map<UUID, Map<UUID, Job>> JOBS = new HashMap<>();

    static {
        ServerMemory.register(GradeSideJobs.class, JOBS::clear);
    }

    private GradeSideJobs() {
    }

    /**
     * A fila da leitura nova sem os lados que descansam. O lado sem nada a fazer já entra no registro, e a construção que
     * apareceu ou mudou desde a leitura anterior reabre os lados em volta dela (Regra 691). A coluna que uma árvore ou outro
     * obstáculo deixou, fora da altura do plano, reabre o lado dela (Regra 755). A coluna pronta há menos de três dias fica como
     * está, menos a frente de porta, o degrau que corta a rua e a volta da obra nova (Regra 790).
     *
     * @param before a leitura anterior; nula na primeira do mundo aberto
     * @param built a obra que terminou ou foi largada desde então; nula sem nenhuma
     */
    static List<int[]> open(ServerWorld world, UUID colony, GradeSurvey.Survey survey, GradeSurvey.@Nullable Survey before,
                            @Nullable ColonyPos built) {
        LevelledSidesSavedData data = LevelledSidesSavedData.get(world.getServer());
        LevelledSides levelled = data.sides();
        Set<LevelledSides.Side> standing = new HashSet<>(survey.sides());
        long today = today(world);

        if (before != null) {
            Set<LevelledSides.Side> known = new HashSet<>(before.sides());

            standing.stream().filter(side -> !known.contains(side) || (built != null && side.covers(built.x(), built.z())))
                    .forEach(side -> {
                        levelled.reopenAround(colony, side);
                        GradeNotes.wake(colony, side, GradeSides.REACH);
                    });
            survey.freedSince(before).stream().map(at -> survey.sideAt(at[0], at[1])).filter(java.util.Objects::nonNull)
                    .distinct().forEach(side -> levelled.reopen(colony, side));
        }

        levelled.keepOnly(colony, standing);

        List<int[]> items = survey.work();
        Set<LevelledSides.Side> toDo = new HashSet<>();

        items.forEach(item -> toDo.add(survey.sideAt(item[0], item[1])));
        standing.stream().filter(side -> !toDo.contains(side) && !levelled.isResting(colony, side, today)
                        && side.strip().stream().anyMatch(at -> survey.kind(at[0], at[1]) != GradePlan.Kind.OUT && ActiveArea.covers(world, at[0], at[1])))
                .forEach(side -> levelled.finish(colony, side, today));
        items.removeIf(item -> item[3] != GradeOrder.FRONT && (rests(levelled, colony, survey, item[0], item[1], today)
                || isSettled(world, colony, item[0], item[1], today)));
        data.markDirty();

        VillageColonyMod.LOGGER.info("VC_GRADE_SIDES colony={} day={} sides={} resting={} columns={}", colony.toString().substring(0, 8),
                today, standing.size(), standing.stream().filter(side -> levelled.isResting(colony, side, today)).count(), items.size());

        return items;
    }

    private static boolean isSettled(ServerWorld world, UUID colony, int x, int z, long today) {
        return world.isChunkLoaded(x >> 4, z >> 4) && GradeNotes.isSettled(colony, x, z, GradeColumns.topOf(world, x, z), today);
    }

    /** Se a coluna é de um lado pronto (Regra 690) ou está pronta ela mesma (Regra 790): ninguém a mexe hoje. */
    static boolean rests(ServerWorld world, UUID colony, GradeSurvey.Survey survey, int x, int z) {
        return isSettled(world, colony, x, z, today(world))
                || rests(LevelledSidesSavedData.get(world.getServer()).sides(), colony, survey, x, z, today(world));
    }

    private static boolean rests(LevelledSides levelled, UUID colony, GradeSurvey.Survey survey, int x, int z, long today) {
        LevelledSides.Side side = survey.sideAt(x, z);

        return side != null && levelled.isResting(colony, side, today);
    }

    /**
     * O trabalhador fica com o lado da coluna que pegou. A frente de porta de outro lado não o tira do dele, e o lado de outro
     * trabalhador continua do outro.
     */
    static void claim(UUID colony, UUID worker, GradeSurvey.Survey survey, int[] item, long now) {
        LevelledSides.Side side = survey.sideAt(item[0], item[1]);
        LevelledSides.Side mine = sideOf(colony, worker, now);
        LevelledSides.Side kept = mine != null && survey.isUrgent(item[0], item[1]) ? mine : side;

        if (kept == null) {
            release(colony, worker);
        } else if (!isTaken(colony, worker, kept, now)) {
            JOBS.computeIfAbsent(colony, ignored -> new HashMap<>()).put(worker, new Job(kept, now + WorkSectors.PATIENCE));
        }
    }

    /** O lado deste trabalhador agora, ou nulo. */
    static LevelledSides.@Nullable Side sideOf(UUID colony, UUID worker, long now) {
        Job job = live(colony, now).get(worker);

        return job == null ? null : job.side();
    }

    /** Se o lado é de outro trabalhador. */
    static boolean isTaken(UUID colony, UUID worker, LevelledSides.Side side, long now) {
        return live(colony, now).entrySet().stream().anyMatch(job -> !job.getKey().equals(worker) && job.getValue().side().equals(side));
    }

    /**
     * Sem coluna que ele possa pegar no lado dele, o trabalhador o larga. O lado entra no registro quando nada mais há a fazer nele:
     * toda coluna no alvo ou recusada pelo terreno. A que ele não alcançou hoje deixa o lado aberto para amanhã.
     */
    static void leaveWhenDone(ServerWorld world, UUID colony, UUID worker, GradeSurvey.Survey survey, GradeQueue queue,
                              Predicate<int[]> takeable) {
        LevelledSides.Side mine = sideOf(colony, worker, world.getTime());

        if (mine == null || queue.first(item -> mine.equals(survey.sideAt(item[0], item[1])) && takeable.test(item)) >= 0) {
            return;
        }

        release(colony, worker);

        if (queue.first(item -> mine.equals(survey.sideAt(item[0], item[1])) && !isOver(world, survey, item)) < 0) {
            LevelledSidesSavedData data = LevelledSidesSavedData.get(world.getServer());

            data.sides().finish(colony, mine, today(world));
            data.markDirty();
            VillageColonyMod.LOGGER.info("VC_GRADE_SIDE colony={} day={} house={},{} side={} worker={}", colony.toString().substring(0, 8),
                    today(world), mine.minX(), mine.minZ(), mine.face(), worker.toString().substring(0, 8));
        }
    }

    private static boolean isOver(ServerWorld world, GradeSurvey.Survey survey, int[] item) {
        return ActiveArea.covers(world, item[0], item[1]) && world.isChunkLoaded(item[0] >> 4, item[1] >> 4)
                && (!GradeColumns.pending(world, item) || GradeColumns.refused(world, survey, item));
    }

    static void release(UUID colony, UUID worker) {
        JOBS.getOrDefault(colony, new HashMap<>()).remove(worker);
    }

    static void forget(UUID colony) {
        JOBS.remove(colony);
    }

    private static long today(ServerWorld world) {
        return ColonyDay.of(world);
    }

    /** Os lados que ainda têm dono; o de quem parou de render sai aqui. */
    private static Map<UUID, Job> live(UUID colony, long now) {
        Map<UUID, Job> jobs = JOBS.getOrDefault(colony, new HashMap<>());

        jobs.values().removeIf(job -> now >= job.until());

        return jobs;
    }
}
