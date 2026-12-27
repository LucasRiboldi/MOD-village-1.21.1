package com.villagecolony.fabric.integration;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** Regra 640: o baú encosta em parede de verdade, e não em móvel. */
public class ChestWallGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(3, 2, 3);
    private static final BlockPos SIDE = CHEST.east();

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "chest_wall", tickLimit = 5)
    public void aPieceOfFurnitureIsNotAWall(TestContext context) {
        assertWall(context, false, "a mesinha de um bloco", Blocks.CUT_SANDSTONE, Blocks.AIR);
        assertWall(context, false, "a mesinha com vaso", Blocks.CUT_SANDSTONE, Blocks.POTTED_DEAD_BUSH);
        assertWall(context, false, "a mesinha com pepino-do-mar", Blocks.CUT_SANDSTONE, Blocks.SEA_PICKLE);
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "chest_wall", tickLimit = 5)
    public void theWallOfTheHouseIsAWallAlsoUnderAWindow(TestContext context) {
        assertWall(context, true, "a parede de dois blocos", Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE);
        assertWall(context, true, "a parede com vidraça", Blocks.OAK_PLANKS, Blocks.GLASS_PANE);

        context.setBlockState(SIDE.up().north(), Blocks.SMOOTH_SANDSTONE);
        context.setBlockState(SIDE.up().south(), Blocks.SMOOTH_SANDSTONE);
        assertWall(context, true, "a parede com janela aberta", Blocks.SMOOTH_SANDSTONE, Blocks.AIR);
        context.setBlockState(SIDE.up().north(), Blocks.AIR);
        context.setBlockState(SIDE.up().south(), Blocks.AIR);
        context.complete();
    }

    private static void assertWall(TestContext context, boolean wall, String what, Block low, Block high) {
        ServerWorld world = context.getWorld();
        context.setBlockState(SIDE, low);
        context.setBlockState(SIDE.up(), high);
        boolean leans = ChestPlacer.leansOnWall(world, context.getAbsolutePos(CHEST));
        context.setBlockState(SIDE.up(), Blocks.AIR);
        context.setBlockState(SIDE, Blocks.AIR);
        context.assertTrue(leans == wall, "Regra 640: " + what + (wall ? " não valeu como parede" : " valeu como parede"));
    }
}
