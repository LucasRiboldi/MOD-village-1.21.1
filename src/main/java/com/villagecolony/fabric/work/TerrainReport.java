package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.TerrainDefects;
import com.villagecolony.core.coordination.TickSlices;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.VillageFocus;
import com.villagecolony.fabric.world.ColonyDay;
import com.villagecolony.fabric.world.TickCost;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A medida diária do terreno da vila — Regra 323: no fim do expediente, uma linha {@code VC_TERRAIN} por colônia com os
 * defeitos que a fila de quadrados ({@link TerrainQueue}) ainda tem na caixa inteira e as colunas que os aldeões mudaram
 * no dia, e a linha {@code VC_GRADE} do plano de alturas ({@link GradeSurvey}, ADR-063), com as vagas de Zelador do dia
 * seguinte. Só lê; quem arruma é o Zelador ({@link GradeWork}).
 */
public final class TerrainReport {

    /** O instante do dia em que a medida sai: o fim do expediente. */
    private static final long AT = WorkClock.WORK_END;

    /** Quantos quadrados cada pedaço mede. */
    private static final int SQUARES = 4;

    private static final Map<UUID, Long> REPORTED_DAY = new HashMap<>();

    static {
        ServerMemory.register(TerrainReport.class, REPORTED_DAY::clear);
    }

    private TerrainReport() {
    }

    public static void register() {
        TickCost.onWorldTick(TerrainReport.class, world -> {
            if (world.getRegistryKey().equals(World.OVERWORLD) && world.getTime() % 100 == 0
                    && Math.floorMod(world.getTimeOfDay(), WorkClock.DAY) >= AT) {
                pass(world);
            }
        });
    }

    private static void pass(ServerWorld world) {
        long day = ColonyDay.of(world);

        for (Colony colony : VillageColonyMod.COLONIES.all()) {
            if (VillageFocus.isWorking(world, colony.id())
                    && !Long.valueOf(day).equals(REPORTED_DAY.put(colony.id(), day))) {
                colony.bounds().ifPresent(box -> TickSlices.add("TerrainReport", of(world, colony, box, day)));
            }
        }
    }

    /** O relatório do dia, em pedaços (Regra 739): os quadrados do terreno, o plano de alturas e, por fim, a foto do terreno. */
    static TickSlices.Work of(ServerWorld world, Colony colony, VillageBounds box, long day) {
        return new Day(world, colony, box, day);
    }

    private static final class Day implements TickSlices.Work {
        private final ServerWorld world;
        private final Colony colony;
        private final VillageBounds box;
        private final long day;
        private final int across;
        private final int count;
        private int index;
        private int isolated;
        private int pathSteps;
        private int steps;
        private @Nullable GradeReading reading;

        private Day(ServerWorld world, Colony colony, VillageBounds box, long day) {
            this.world = world;
            this.colony = colony;
            this.box = box;
            this.day = day;
            across = (box.maxX() - box.minX()) / TerrainQueue.SQUARE + 1;
            count = across * ((box.maxZ() - box.minZ()) / TerrainQueue.SQUARE + 1);
        }

        @Override
        public boolean advance() {
            if (index < count) {
                int until = Math.min(index + SQUARES, count);

                for (; index < until; index++) {
                    TerrainDefects.Survey survey = TerrainQueue.survey(world, colony.id(), box, across, index);

                    isolated += survey.isolated().size();
                    pathSteps += survey.pathSteps();
                    steps += survey.steps();
                }

                return false;
            }
            if (reading == null) {
                ground();
                reading = GradeReading.of(world, colony).orElse(null);

                return reading == null;
            }

            Optional<GradeSurvey.Survey> plan = reading.step(0);

            plan.ifPresent(this::plan);

            return plan.isPresent();
        }

        private void ground() {
            VillageColonyMod.LOGGER.info("VC_TERRAIN version=1 colony={} day={} squares={} isolated={} pathSteps={} steps={} "
                            + "levelled={}", colony.id().toString().substring(0, 8), day, count, isolated, pathSteps, steps,
                    GradeWork.doneToday(colony.id(), day));
            GroundKeeper.report(world, colony, day, steps);
            // Por que os lotes do dia foram recusados, com a conta e onde (Regra 375).
            String refusals = com.villagecolony.fabric.integration.LotRefusals.dayLine(colony.id());

            if (!refusals.isEmpty()) {
                VillageColonyMod.LOGGER.info("VC_LOT_REFUSALS version=1 colony={} day={} {}rule=375",
                        colony.id().toString().substring(0, 8), day, refusals);
            }
        }

        /** O plano de alturas: o que falta mexer e, com o atraso parado, a segunda vaga de Zelador (Regra 357, ADR-063). */
        private void plan(GradeSurvey.Survey survey) {
            VillageColonyMod.LOGGER.info("{} keepers={}", survey.line(colony.id(), day),
                    com.villagecolony.core.worker.service.GradeCrew.endOfDay(colony.id(), survey.pending()));
            // A foto do terreno do dia, com o plano já lido (ADR-064).
            TerrainSnapshot.start(world, colony);
            TerrainSnapshot.day(world, colony, day, Optional.of(survey));
        }
    }
}
