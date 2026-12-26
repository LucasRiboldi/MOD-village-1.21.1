package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.core.construction.model.LevelledSides;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.Side;
import com.villagecolony.data.save.LevelledSidesSavedData;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.world.ColonyDay;
import com.villagecolony.gametest.GeneratedPiece;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;
import java.util.function.IntBinaryOperator;

/**
 * O chão que o plano de alturas não mexe — Regras 753 a 755: a praça da vila gerada segura o terreno ao lado dela em
 * degraus de 1, a folga da mina desce em degraus a partir da casa cortada, e a coluna que a árvore deixou reabre o lado dela.
 */
public class GradeKeptGroundGameTest implements FabricGameTest {

    /** A praça desce a encosta; a casa funda ao lado dela pede chão 4 blocos abaixo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_kept_plaza", tickLimit = 60)
    public void theGroundBesideThePlazaGoesInSteps(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        IntBinaryOperator ground = (x, z) -> Math.clamp(26 - z, 10, 14);
        BlockPos base = GradeRampGameTest.arena(context, 2_650_000, ground);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID house = GradeRampGameTest.house(world, colonyId, base, 17, 5, 10);
        GeneratedPiece plaza = new GeneratedPiece(world, "village/taiga/town_centers/taiga_meeting_point_1",
                BlockBox.create(base.add(2, 8, 2), base.add(12, 16, 20)));

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);

                for (int z = 3; z <= 19; z++) {
                    int inside = GradeRampGameTest.top(world, base.getX() + 12, base.getZ() + z) - base.getY();
                    int outside = GradeRampGameTest.top(world, base.getX() + 13, base.getZ() + z) - base.getY();

                    context.assertTrue(inside == ground.applyAsInt(12, z), "o plano mexeu na praça em z=" + z);
                    context.assertTrue(Math.abs(inside - outside) <= 1, "Regra 753: em z=" + z + " a praça está em " + inside
                            + " e o chão encostado nela em " + outside);
                }
            } finally {
                plaza.close();
                VillageColonyMod.BUILDINGS.remove(house);
                GradeWork.clearAll();
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    /** A casa do mineiro cortada 3 blocos no morro, dentro da folga da boca: o chão sobe dela em degraus de 1. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_kept_mine", tickLimit = 60)
    public void theCutBesideTheMineGoesUpInSteps(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_660_000, (x, z) -> z <= 9 ? 10 : 13);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID house = GradeRampGameTest.house(world, colonyId, base, 13, 10, 10);
        BlockPos mouth = base.add(15, 11, 9);

        VillageColonyMod.MINES.open(colonyId, MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth), Side.NORTH));
        MineMouths.remember(colonyId, mouth, Direction.NORTH);

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);

                context.assertTrue(row(world, base.add(15, 0, 15), Direction.SOUTH).startsWith("10 11 12 "),
                        "Regra 754: na frente da casa o chão ficou em " + row(world, base.add(15, 0, 15), Direction.SOUTH));
                context.assertTrue(row(world, base.add(12, 0, 14), Direction.WEST).startsWith("10 11 12 "),
                        "Regra 754: ao lado da casa o chão ficou em " + row(world, base.add(12, 0, 14), Direction.WEST));

                // Fora da folga o plano decide, também sem degrau.
                for (int z = 15; z < 24; z++) {
                    int step = Math.abs(GradeRampGameTest.top(world, base.getX() + 15, base.getZ() + z)
                            - GradeRampGameTest.top(world, base.getX() + 15, base.getZ() + z + 1));

                    context.assertTrue(step <= 1, "Regra 754: degrau de " + step + " em z=" + z);
                }
            } finally {
                VillageColonyMod.BUILDINGS.remove(house);
                MineMouths.forget(colonyId);
                VillageColonyMod.MINES.removeOfColony(colonyId);
                GradeWork.clearAll();
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    /** A altura do chão em cinco colunas, a partir de {@code from}. */
    private static String row(ServerWorld world, BlockPos from, Direction way) {
        StringBuilder row = new StringBuilder();

        for (int step = 0; step < 5; step++) {
            BlockPos at = from.offset(way, step);

            row.append(GradeRampGameTest.top(world, at.getX(), at.getZ()) - from.getY()).append(' ');
        }

        return row.toString();
    }

    /** O calombo debaixo da árvore fica enquanto ela está de pé; quando ela sai, o lado pronto volta à fila no mesmo dia. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_kept_tree", tickLimit = 60)
    public void theFelledTreeReopensTheSide(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_670_000, (x, z) -> x == 20 && z == 13 ? 12 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID house = GradeRampGameTest.house(world, colonyId, base, 12, 11, 10);
        LevelledSides.Side east = new LevelledSides.Side(base.getX() + 12, base.getZ() + 11, base.getX() + 16, base.getZ() + 15,
                base.getY() + 10, GradeSides.Face.EAST);
        LevelledSides sides = LevelledSidesSavedData.get(world.getServer()).sides();

        for (int y = 13; y <= 16; y++) {
            world.setBlockState(base.add(20, y, 13), Blocks.OAK_LOG.getDefaultState());
        }

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey before = GradeSurvey.read(world, colony).orElseThrow();

                context.assertTrue(before.kind(base.getX() + 20, base.getZ() + 13) == GradePlan.Kind.OUT,
                        "controle: a coluna da árvore entrou no plano");
                sides.finish(colonyId, east, ColonyDay.of(world));
                GradeSideJobs.open(world, colonyId, before, before, null);
                context.assertTrue(sides.isResting(colonyId, east, ColonyDay.of(world)), "controle: o lado não descansa");

                for (int y = 13; y <= 16; y++) {
                    world.setBlockState(base.add(20, y, 13), Blocks.AIR.getDefaultState());
                }

                List<int[]> work = GradeSideJobs.open(world, colonyId, GradeSurvey.read(world, colony).orElseThrow(), before, null);

                context.assertTrue(work.stream().anyMatch(item -> item[0] == base.getX() + 20 && item[1] == base.getZ() + 13),
                        "Regra 755: a árvore saiu, e o calombo dela ficou fora da fila");
            } finally {
                sides.forget(colonyId);
                VillageColonyMod.BUILDINGS.remove(house);
                GradeWork.clearAll();
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }
}
