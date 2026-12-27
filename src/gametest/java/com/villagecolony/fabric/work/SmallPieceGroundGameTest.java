package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.gametest.GeneratedPiece;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.UUID;

/** Regra 729: o bloco colado no poste, no monte de feno e no canteiro de rua fica na altura do chão deles. */
public class SmallPieceGroundGameTest implements FabricGameTest {

    /** O poste num montinho de 2: em volta dele o chão sobe à altura dele, em degraus. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "small_piece_lamp", tickLimit = 60)
    public void theGroundAroundTheLampIsFlat(TestContext context) {
        around(context, 2_610_000, 1, "village/savanna/savanna_lamp_post_01", (world, base) -> {
            world.setBlockState(base.add(14, 11, 14), Blocks.DIRT.getDefaultState());
            world.setBlockState(base.add(14, 12, 14), Blocks.DIRT.getDefaultState());
            world.setBlockState(base.add(14, 13, 14), Blocks.ACACIA_FENCE.getDefaultState());

            return BlockBox.create(base.add(14, 12, 14), base.add(14, 15, 14));
        });
    }

    /** O canteiro de rua um bloco acima do chão, com a água dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "small_piece_bed", tickLimit = 60)
    public void theGroundAroundTheStreetBedIsFlat(TestContext context) {
        around(context, 2_620_000, 1, "village/savanna/streets/straight_11", (world, base) -> {
            world.setBlockState(base.add(14, 11, 14), Blocks.DIRT.getDefaultState());
            world.setBlockState(base.add(14, 12, 14), Blocks.FARMLAND.getDefaultState());

            return BlockBox.create(base.add(10, 9, 10), base.add(18, 14, 18));
        });
    }

    /** Regra 733: em volta da fonte sozinha com terra arada, o chão fica na altura da terra arada até três blocos da água. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "small_piece_watered_bed", tickLimit = 60)
    public void theGroundAroundTheWateredBedIsFlatForThreeBlocks(TestContext context) {
        around(context, 2_640_000, 3, "village/savanna/streets/straight_11", (world, base) -> {
            for (BlockPos at : BlockPos.iterate(base.add(13, 11, 13), base.add(15, 11, 15))) {
                world.setBlockState(at.toImmutable(), Blocks.DIRT.getDefaultState());
                world.setBlockState(at.up(), Blocks.FARMLAND.getDefaultState());
            }

            world.setBlockState(base.add(14, 12, 14), Blocks.WATER.getDefaultState());

            return BlockBox.create(base.add(10, 9, 10), base.add(18, 14, 18));
        });
    }

    /** A folga da boca da mina, 2 blocos acima do chão: ela não muda, e o chão de fora sobe até ela em degraus de 1. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "small_piece_mouth", tickLimit = 60)
    public void theGroundReachesTheMineMouthInSteps(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_630_000,
                (x, z) -> Math.max(Math.abs(x - 15), Math.abs(z - 15)) <= GroundSmoothing.MINE_GUARD ? 12 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        BlockPos mouth = base.add(15, 13, 15);

        VillageColonyMod.MINES.open(colonyId, MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH));
        MineMouths.remember(colonyId, mouth, Direction.SOUTH);

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);

                StringBuilder row = new StringBuilder();

                for (int x = 23; x <= 27; x++) {
                    row.append(GradeRampGameTest.top(world, base.getX() + x, base.getZ() + 15) - base.getY()).append(' ');
                }

                context.assertTrue(row.toString().equals("12 12 11 10 10 "), "Regra 729: da folga da mina para fora o chão ficou em " + row);
            } finally {
                MineMouths.forget(colonyId);
                VillageColonyMod.MINES.removeOfColony(colonyId);
                GradeWork.clearAll();
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    private interface Piece {
        BlockBox build(ServerWorld world, BlockPos base);
    }

    private static void around(TestContext context, int away, int reach, String template, Piece build) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, away, (x, z) -> 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        GeneratedPiece piece = new GeneratedPiece(world, template, build.build(world, base));

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey plan = GradeSurvey.read(world, colony).orElseThrow();

                GradeRampGameTest.apply(world, colony);

                for (int x = 14 - reach; x <= 14 + reach; x++) {
                    for (int z = 14 - reach; z <= 14 + reach; z++) {
                        int height = GradeRampGameTest.top(world, base.getX() + x, base.getZ() + z) - base.getY();

                        context.assertTrue((x == 14 && z == 14) || height == 12,
                                "Regras 729 e 733: a até " + reach + " da peça, em " + x + ", " + z + ", o chão ficou em " + height + " e não em 12");
                    }
                }

                String wall = GradeRampGameTest.wall(world, plan, base);

                context.assertTrue(wall == null, "Regra 586: sobrou " + wall);
            } finally {
                piece.close();
                GradeWork.clearAll();
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }
}
