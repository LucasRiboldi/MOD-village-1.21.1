package com.villagecolony.fabric.work;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;

/** Regra 452: o animal na corda parado 30 s perto do curral salta para dentro e a corda solta. */
public class PenJumpGameTest implements FabricGameTest {

    /** Regra 479: a guia curta puxa entre dois blocos e o alcance Vanilla. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_jump")
    public void theShortLeashPullsBeyondTwoBlocks(TestContext context) {
        var shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 2, 5));
        var sheep = context.spawnEntity(EntityType.SHEEP, new BlockPos(3, 2, 8));
        BlockPos gate = context.getAbsolutePos(new BlockPos(3, 2, 4));
        BlockPos inside = context.getAbsolutePos(new BlockPos(3, 2, 3));
        BlockPos outside = context.getAbsolutePos(new BlockPos(3, 2, 5));
        context.getWorld().setBlockState(gate, Blocks.OAK_FENCE_GATE.getDefaultState());
        var herd = new ShepherdHerding.Herd(sheep.getUuid(), gate, context.getWorld().getTime());
        herd.pen = new ShepherdPens.Pen(gate, inside, outside, Set.of(inside), false);
        herd.phase = ShepherdHerding.Phase.LEAD;
        sheep.attachLeash(shepherd, true);
        sheep.setVelocity(0, 0, 0.15);

        ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd);
        context.assertTrue(herd.phase == ShepherdHerding.Phase.JUMP_IN,
                "o pastor deve iniciar a travessia enquanto a guia encurta");
        Vec3d towardShepherd = shepherd.getPos().subtract(sheep.getPos()).normalize();
        context.assertTrue(sheep.getVelocity().dotProduct(towardShepherd) > 0,
                "a guia encurtada deve puxar o animal mesmo abaixo do alcance da guia Vanilla");

        Vec3d near = shepherd.getPos().add(0, 0, 2);
        sheep.setPosition(near);
        sheep.setVelocity(Vec3d.ZERO);
        ShepherdLead.shortenLeash(shepherd, sheep);
        context.assertTrue(sheep.getVelocity().equals(Vec3d.ZERO), "a guia a dois blocos deve ficar frouxa");
        context.assertTrue(sheep.getLeashHolder() == shepherd, "o animal deve permanecer na mesma guia");
        context.complete();
    }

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
        BlockPos alternate = context.getAbsolutePos(new BlockPos(2, 2, 3));
        world.setBlockState(into, Blocks.STONE.getDefaultState());
        world.setBlockState(alternate.down(), Blocks.STONE.getDefaultState());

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
            context.assertTrue(sheep.getBlockPos().equals(alternate),
                    "o animal não usou o chão livre dentro do curral: " + sheep.getBlockPos());
            context.assertFalse(sheep.isLeashed(), "a corda não soltou");
            world.setBlockState(into, Blocks.AIR.getDefaultState());
            world.setBlockState(alternate.down(), Blocks.AIR.getDefaultState());
            sheep.discard();
            shepherd.discard();
            context.complete();
        });
    }
}
