package com.villagecolony.fabric.work;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Set;

/** Regra 452: o animal na corda parado 30 s perto do curral salta para dentro e a corda solta. */
public class PenJumpGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_jump", tickLimit = 700)
    public void aStillAnimalOnTheLeashJumpsIntoThePen(TestContext context) {
        var world = context.getWorld();
        Set<BlockPos> reach = new HashSet<>();
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                reach.add(context.getAbsolutePos(new BlockPos(x, 2, z)));
            }
        }
        ShepherdPens.Pen pen = new ShepherdPens.Pen(context.getAbsolutePos(new BlockPos(3, 2, 5)),
                context.getAbsolutePos(new BlockPos(3, 2, 4)), context.getAbsolutePos(new BlockPos(3, 2, 6)), reach,
                false);
        BlockPos into = ShepherdPens.deeper(pen);

        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(5, 2, 10));
        shepherd.setAiDisabled(true);
        SheepEntity sheep = context.spawnEntity(EntityType.SHEEP, new BlockPos(3, 2, 10));
        sheep.setAiDisabled(true);
        sheep.attachLeash(shepherd, true);

        context.runAtTick(5, () -> context.assertFalse(PenJump.jumped(world, shepherd.getUuid(), pen, sheep),
                "saltou sem esperar"));
        context.runAtTick(5 + PenJump.STILL_TICKS / 2, () -> context.assertFalse(
                PenJump.jumped(world, shepherd.getUuid(), pen, sheep), "saltou antes dos 30 s"));
        context.runAtTick(6 + PenJump.STILL_TICKS, () -> {
            context.assertTrue(PenJump.jumped(world, shepherd.getUuid(), pen, sheep), "não saltou depois de 30 s parado");
            context.assertTrue(sheep.getBlockPos().equals(into), "o animal não caiu dentro: " + sheep.getBlockPos());
            context.assertFalse(sheep.isLeashed(), "a corda não soltou");
            world.setBlockState(into, Blocks.AIR.getDefaultState());
            sheep.discard();
            shepherd.discard();
            context.complete();
        });
    }
}
