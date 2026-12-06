package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** A rampa escolhe um ponto seco fora da vila (ADR-042 D7). */
public class MineRampGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_ramp", tickLimit = 40)
    public void aRampEmergesOnDryLandBeyondTheVillage(TestContext context) {
        BlockPos floor = context.getAbsolutePos(new BlockPos(2, 3, 5));
        BlockPos center = floor.west(3);
        int steps = 7;
        VillageBounds bounds = new VillageBounds(center.getX() - 4, floor.getY() - 2, floor.getZ() - 5,
                floor.getX() + 5, floor.getY() + 10, floor.getZ() + 3);
        BlockPos from = floor.add(1, 0, -2);
        BlockPos to = floor.add(steps, steps - 1, 0);

        for (BlockPos cell : BlockPos.iterate(from, to)) {
            context.getWorld().setBlockState(cell, Blocks.STONE.getDefaultState());
        }

        try {
            ColonyPos start = MinecraftTypeAdapter.toColonyPos(floor);
            MineShaft ramp = MineExit.find(context.getWorld(), start, center, bounds).orElseThrow();
            context.assertTrue(ramp.descent() == Side.EAST && ramp.ascent() == steps,
                    "A rampa deve alcançar a superfície a leste, além da vila.");
            ColonyPos exit = MineExit.landing(ramp);
            context.assertTrue(exit.y() == floor.getY() + steps
                            && !bounds.containsColumn(exit.x(), exit.z(), 0),
                    "A saída deve ficar acima do chão, fora da vila.");

            context.getWorld().setBlockState(floor.east(steps).north().up(steps), Blocks.WATER.getDefaultState());
            context.assertTrue(MineExit.find(context.getWorld(), start, center, bounds).isEmpty(),
                    "A rampa não deve aceitar uma saída alagada.");
        } finally {
            context.getWorld().setBlockState(floor.east(steps).north().up(steps), Blocks.AIR.getDefaultState());
            for (BlockPos cell : BlockPos.iterate(from, to)) {
                context.getWorld().setBlockState(cell, Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }
}
