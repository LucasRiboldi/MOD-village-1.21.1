package com.villagecolony.fabric.work;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** A areia da vila do deserto serve de viveiro a céu aberto. */
public class VillageLevelsGameTest implements FabricGameTest {

    /** A areia da vila a céu aberto serve de viveiro perto do baú; debaixo de teto, não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_levels")
    public void theNurseryTakesOpenSandButNotSandUnderARoof(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos open = context.getAbsolutePos(new BlockPos(1, 4, 1)).add(1_000_000, 0, 2_400_000);
        BlockPos roofed = open.add(6, 0, 0);
        world.getChunk(open);

        world.setBlockState(open, Blocks.SAND.getDefaultState());
        world.setBlockState(roofed, Blocks.SAND.getDefaultState());
        world.setBlockState(roofed.up(4), Blocks.SMOOTH_SANDSTONE.getDefaultState());

        try {
            context.assertTrue(LumberjackNursery.isOpenNaturalGround(world, open),
                    "a areia a céu aberto não serviu de viveiro");
            context.assertFalse(LumberjackNursery.isOpenNaturalGround(world, roofed),
                    "controle: a areia debaixo do teto serviu de viveiro");
        } finally {
            for (BlockPos pos : BlockPos.iterate(open, roofed.up(4))) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState());
            }
        }

        context.complete();
    }
}
