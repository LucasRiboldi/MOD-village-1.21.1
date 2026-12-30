package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.core.construction.model.LevelledSides;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.data.save.LevelledSidesSavedData;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Regras 689 a 691, ADR-095 (autor 2026-12-25, jogo da 0.4.312: "a sua zona de trabalho que hoje é um quadrado de blocos, deve ser
 * mudada para um lado de uma estrutura" e "lugar já nivelado pode ser reavaliado a cada 3 dias").
 */
public class GradeSideRestGameTest implements FabricGameTest {

    /** O calombo do lado norte tem 15 blocos, e caberiam dois Zeladores nele: o segundo vai ao lado sul, e cada um fica até o fim. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_side_workers", tickLimit = 60)
    public void eachKeeperFinishesOneSideOfTheHouse(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 1_540_000,
                (x, z) -> x >= 8 && x <= 22 && z >= 3 && z <= 5 || x >= 12 && x <= 18 && z >= 20 && z <= 22 ? 12 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        List<UUID> houses = List.of(GradeRampGameTest.house(world, colonyId, base, 13, 12, 10));
        List<VillagerEntity> keepers = List.of(villager(world, base.add(15, 11, 8)), villager(world, base.add(15, 11, 8)));

        context.waitAndRun(2, () -> {
            try {
                List<List<LevelledSides.Side>> worked = List.of(new ArrayList<>(), new ArrayList<>());

                for (int pass = 0; pass < 160; pass++) {
                    for (int i = 0; i < 2; i++) {
                        VillagerEntity keeper = keepers.get(i);

                        GradeWork.walk(world, colony, keeper);

                        LevelledSides.Side mine = GradeSideJobs.sideOf(colonyId, keeper.getUuid(), world.getTime());
                        LevelledSides.Side other = GradeSideJobs.sideOf(colonyId, keepers.get(1 - i).getUuid(), world.getTime());

                        context.assertTrue(mine == null || !mine.equals(other), "Regra 689: os dois Zeladores no lado " + mine);

                        if (mine != null && (worked.get(i).isEmpty() || !worked.get(i).getLast().equals(mine))) {
                            worked.get(i).add(mine);
                        }

                        GradeWork.targetOf(colonyId, keeper.getUuid()).ifPresent(at -> keeper.refreshPositionAndAngles(at[0] + 0.5,
                                GradeColumns.topOf(world, at[0], at[1]) + 1, at[1] + 0.5, 0, 0));
                    }
                }

                for (List<LevelledSides.Side> sides : worked) {
                    context.assertTrue(!sides.isEmpty() && sides.stream().distinct().count() == sides.size(),
                            "Regra 689: um Zelador largou o lado e voltou a ele: " + sides.stream().map(LevelledSides.Side::face).toList());
                }

                for (GradeSides.Face face : List.of(GradeSides.Face.NORTH, GradeSides.Face.SOUTH)) {
                    context.assertTrue(age(world, colonyId, side(base, 13, 12, 10, face)) == 0,
                            "Regra 690: o lado " + face + " ficou pronto e não entrou no registro");
                }
            } finally {
                keepers.forEach(VillagerEntity::discard);
                forget(world, colonyId, base, houses);
            }

            context.complete();
        });
    }

    /** O calombo que surge num lado pronto há dois dias espera; no terceiro ele sai. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_side_rest", tickLimit = 60)
    public void aLevelledSideIsLookedAtAgainOnTheThirdDay(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 1_550_000, (x, z) -> x >= 20 && x <= 21 && z >= 13 && z <= 14 ? 12 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        List<UUID> houses = List.of(GradeRampGameTest.house(world, colonyId, base, 12, 11, 10));
        LevelledSides.Side east = side(base, 12, 11, 10, GradeSides.Face.EAST);

        context.waitAndRun(2, () -> {
            try {
                registry(world).finish(colonyId, east, today(world) - 2);
                GradeWork.apply(world, colony, 1_000);
                context.assertTrue(height(world, base, 20, 13) == 12, "Regra 690: o lado pronto há 2 dias foi mexido de novo");

                registry(world).finish(colonyId, east, today(world) - LevelledSides.REST_DAYS);
                GradeWork.clearAll();
                GradeWork.apply(world, colony, 1_000);
                context.assertTrue(height(world, base, 20, 13) == 10, "Regra 690: no terceiro dia o calombo ficou em "
                        + height(world, base, 20, 13));

                GradeWork.clearAll();
                GradeWork.apply(world, colony, 1_000);
                context.assertTrue(age(world, colonyId, east) == 0, "Regra 690: o lado sem nada a fazer não entrou no registro");
            } finally {
                forget(world, colonyId, base, houses);
            }

            context.complete();
        });
    }

    /** A casa que nasce ao lado reabre os lados da vizinha, sem esperar os três dias. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_side_reopen", tickLimit = 60)
    public void aNewHouseReopensTheSidesAroundIt(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 1_560_000, (x, z) -> x <= 8 ? 13 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        List<UUID> houses = new ArrayList<>(List.of(GradeRampGameTest.house(world, colonyId, base, 2, 12, 13)));
        LevelledSides.Side east = side(base, 2, 12, 13, GradeSides.Face.EAST);

        context.waitAndRun(2, () -> {
            try {
                GradeWork.apply(world, colony, 0);
                registry(world).finish(colonyId, east, today(world));
                houses.add(GradeRampGameTest.house(world, colonyId, base, 16, 12, 10));
                GradeWork.apply(world, colony, 0);

                context.assertTrue(age(world, colonyId, east) == -1, "Regra 691: a casa nova não reabriu o lado da vizinha");
            } finally {
                forget(world, colonyId, base, houses);
            }

            context.complete();
        });
    }

    /** Regra 790: a coluna pronta há menos de três dias fica como está; a mexida por outro e a da volta da obra nova, não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_column_rest", tickLimit = 60)
    public void aFinishedColumnIsNotMovedAgainForThreeDays(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 1_570_000, (x, z) -> x == 7 && z == 13 ? 12 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        List<UUID> houses = new ArrayList<>(List.of(GradeRampGameTest.house(world, colonyId, base, 1, 11, 10)));
        int x = base.getX() + 7;
        int z = base.getZ() + 13;
        int height = base.getY() + 12;

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey survey = GradeSurvey.read(world, colony).orElseThrow();
                long today = today(world);

                context.assertTrue(isInTheQueue(world, colonyId, survey, null, x, z), "controle: o calombo não está na fila");
                GradeNotes.settled(colonyId, x, z, height, today - 2);
                context.assertFalse(isInTheQueue(world, colonyId, survey, survey, x, z),
                        "Regra 790: a coluna pronta há dois dias voltou à fila");
                GradeNotes.settled(colonyId, x, z, height, today - LevelledSides.REST_DAYS);
                context.assertTrue(isInTheQueue(world, colonyId, survey, survey, x, z), "Regra 790: a coluna não voltou no terceiro dia");
                GradeNotes.settled(colonyId, x, z, height - 1, today);
                context.assertTrue(isInTheQueue(world, colonyId, survey, survey, x, z),
                        "Regra 790: a coluna que outro mexeu ficou de fora da fila");

                GradeNotes.settled(colonyId, x, z, height, today);
                houses.add(GradeRampGameTest.house(world, colonyId, base, 16, 12, 10));
                context.assertTrue(isInTheQueue(world, colonyId, GradeSurvey.read(world, colony).orElseThrow(), survey, x, z),
                        "Regra 790: a obra nova ao lado não acordou a coluna");

                GradeWork.clearAll();
                GradeNotes.forget(colonyId);
                GradeWork.apply(world, colony, 1_000);
                context.assertTrue(GradeNotes.isSettled(colonyId, x, z, base.getY() + height(world, base, 7, 13), today)
                        && height(world, base, 7, 13) == 10, "Regra 790: a coluna nivelada não entrou no descanso");
            } finally {
                forget(world, colonyId, base, houses);
            }

            context.complete();
        });
    }

    private static boolean isInTheQueue(ServerWorld world, UUID colonyId, GradeSurvey.Survey survey, GradeSurvey.Survey before, int x,
                                        int z) {
        registry(world).forget(colonyId);

        return GradeSideJobs.open(world, colonyId, survey, before, null).stream().anyMatch(item -> item[0] == x && item[1] == z);
    }

    private static LevelledSides.Side side(BlockPos base, int minX, int minZ, int level, GradeSides.Face face) {
        return new LevelledSides.Side(base.getX() + minX, base.getZ() + minZ, base.getX() + minX + 4, base.getZ() + minZ + 4,
                base.getY() + level, face);
    }

    private static LevelledSides registry(ServerWorld world) {
        return LevelledSidesSavedData.get(world.getServer()).sides();
    }

    private static int age(ServerWorld world, UUID colonyId, LevelledSides.Side side) {
        return registry(world).age(colonyId, side, today(world));
    }

    private static long today(ServerWorld world) {
        return Math.floorDiv(world.getTimeOfDay(), WorkClock.DAY);
    }

    private static int height(ServerWorld world, BlockPos base, int x, int z) {
        return GradeRampGameTest.top(world, base.getX() + x, base.getZ() + z) - base.getY();
    }

    private static VillagerEntity villager(ServerWorld world, BlockPos at) {
        VillagerEntity villager = EntityType.VILLAGER.create(world);

        if (villager == null) {
            throw new AssertionError("o aldeão do teste não nasceu");
        }

        villager.setAiDisabled(true);
        villager.setNoGravity(true);
        villager.refreshPositionAndAngles(at, 0, 0);
        world.spawnEntity(villager);

        return villager;
    }

    private static void forget(ServerWorld world, UUID colonyId, BlockPos base, List<UUID> houses) {
        houses.forEach(VillageColonyMod.BUILDINGS::remove);
        registry(world).forget(colonyId);
        GradeWork.forget(colonyId);
        GradeRampGameTest.force(world, base, false);
    }
}
