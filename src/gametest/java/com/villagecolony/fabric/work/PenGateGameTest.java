package com.villagecolony.fabric.work;

import com.villagecolony.fabric.brain.WorkTargets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Set;

/**
 * Regra 417 (opção 4B, raio de 8 blocos; jogo 0.4.160: 9 fugas pela porteira que ficava aberta enquanto o pastor pulava
 * a cerca, a mesma ovelha entregue três vezes): a porteira fica fechada enquanto o pastor pula a cerca; só abre com ele
 * dentro e o animal na casa de fora, depois de mandar para o fundo os animais de dentro a até 8 blocos dela; sem
 * entrada em 5 segundos, fecha e tenta de novo.
 */
public final class PenGateGameTest implements FabricGameTest {

    /** Altura própria: os lotes rodam juntos, e a fileira de 14 blocos não pode abrir a arena de um vizinho. */
    private static final int Y = 214;

    /** A porteira em (3, 1, 2); fora, (3, 1, 1); dentro, a fileira (3, 1, 3) a (3, 1, 12). */
    private static ShepherdPens.Pen pen(TestContext context) {
        for (int z = 0; z <= 13; z++) {
            for (int x = 2; x <= 4; x++) {
                context.setBlockState(new BlockPos(x, Y + 0, z), Blocks.STONE.getDefaultState());
                context.setBlockState(new BlockPos(x, Y + 1, z), Blocks.AIR.getDefaultState());
            }
        }
        context.setBlockState(new BlockPos(3, Y + 1, 2), Blocks.OAK_FENCE_GATE.getDefaultState());
        Set<BlockPos> reach = new HashSet<>();
        for (int z = 3; z <= 12; z++) {
            reach.add(context.getAbsolutePos(new BlockPos(3, Y + 1, z)));
        }
        return new ShepherdPens.Pen(context.getAbsolutePos(new BlockPos(3, Y + 1, 2)),
                context.getAbsolutePos(new BlockPos(3, Y + 1, 3)), context.getAbsolutePos(new BlockPos(3, Y + 1, 1)), reach,
                false);
    }

    private static ShepherdHerding.Herd herd(TestContext context, ShepherdPens.Pen pen, CowEntity cow,
                                             ShepherdHerding.Phase phase) {
        ShepherdHerding.Herd herd = new ShepherdHerding.Herd(cow.getUuid(), pen.gate(), context.getWorld().getTime());
        herd.pen = pen;
        herd.phase = phase;
        herd.walking = context.getWorld().getTime();
        return herd;
    }

    /** A porteira e o chão largados virariam curral e chão de outro teste na arena reaproveitada. */
    private static void removeGate(TestContext context) {
        for (int z = 0; z <= 13; z++) {
            for (int x = 2; x <= 4; x++) {
                context.setBlockState(new BlockPos(x, Y + 0, z), Blocks.AIR.getDefaultState());
                context.setBlockState(new BlockPos(x, Y + 1, z), Blocks.AIR.getDefaultState());
            }
        }
    }

    private static boolean open(TestContext context, ShepherdPens.Pen pen) {
        return context.getWorld().getBlockState(pen.gate()).get(FenceGateBlock.OPEN);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_gate_closed_jump", tickLimit = 20)
    public void theGateStaysClosedWhileTheShepherdVaultsTheFence(TestContext context) {
        ShepherdPens.Pen pen = pen(context);
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, Y + 1, 1));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(3, Y + 1, 1));
        cow.attachLeash(shepherd, true);
        ShepherdHerding.Herd herd = herd(context, pen, cow, ShepherdHerding.Phase.LEAD);
        try {
            ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd);
            context.assertTrue(herd.phase == ShepherdHerding.Phase.JUMP_IN, "o pastor devia começar a pular a cerca");
            ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd);
            context.assertFalse(open(context, pen), "Regra 417: a porteira abriu enquanto o pastor pula a cerca");
        } finally {
            removeGate(context);
            WorkTargets.clear(shepherd.getUuid());
            PenTether.release(cow);
            shepherd.discard();
            cow.discard();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_gate_clears_inside", tickLimit = 20)
    public void beforeOpeningTheAnimalsNearTheGateGoToTheBack(TestContext context) {
        ShepherdPens.Pen pen = pen(context);
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, Y + 1, 4));
        shepherd.setAiDisabled(true);
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(3, Y + 1, 1));
        SheepEntity sheep = context.spawnEntity(EntityType.SHEEP, new BlockPos(3, Y + 1, 5));
        cow.attachLeash(shepherd, true);
        ShepherdHerding.Herd herd = herd(context, pen, cow, ShepherdHerding.Phase.ENTER);
        try {
            ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd);
            context.assertTrue(open(context, pen), "com o pastor dentro e o animal na frente, a porteira abre");
            double distance = Math.sqrt(sheep.getBlockPos().getSquaredDistance(pen.gate()));
            context.assertTrue(distance > PenGateGuard.CLEAR_RADIUS && pen.reach().contains(sheep.getBlockPos()),
                    "Regra 417: a ovelha de dentro ficou a " + distance + " blocos da porteira aberta");
        } finally {
            removeGate(context);
            WorkTargets.clear(shepherd.getUuid());
            PenTether.release(cow);
            shepherd.discard();
            cow.discard();
            sheep.discard();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_gate_retry", tickLimit = 160)
    public void aGateWithNoEntryClosesAfterFiveSecondsAndTriesAgain(TestContext context) {
        ShepherdPens.Pen pen = pen(context);
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, Y + 1, 4));
        shepherd.setAiDisabled(true);
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(3, Y + 1, 1));
        cow.setAiDisabled(true);
        cow.attachLeash(shepherd, true);
        ShepherdHerding.Herd herd = herd(context, pen, cow, ShepherdHerding.Phase.ENTER);
        long start = context.getWorld().getTime();
        boolean[] seen = new boolean[3]; // aberta antes; fechada depois de 5 s; aberta de novo

        context.runAtEveryTick(() -> {
            if (seen[2]) {
                return;
            }
            ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd);
            long waited = context.getWorld().getTime() - start;
            boolean isOpen = open(context, pen);
            if (waited < PenGateGuard.ENTRY_WINDOW && isOpen) {
                seen[0] = true;
            } else if (seen[0] && !isOpen && waited >= PenGateGuard.ENTRY_WINDOW) {
                seen[1] = true;
            } else if (seen[1] && isOpen) {
                seen[2] = true;
                removeGate(context);
                WorkTargets.clear(shepherd.getUuid());
                PenTether.release(cow);
                shepherd.discard();
                cow.discard();
                context.complete();
            } else if (waited > PenGateGuard.ENTRY_WINDOW + 40) {
                removeGate(context);
                PenTether.release(cow);
                shepherd.discard();
                cow.discard();
                throw new net.minecraft.test.GameTestException("Regra 417: aberta antes=" + seen[0] + ", fechada depois de 5 s="
                        + seen[1] + ", aberta de novo=" + seen[2]);
            }
        });
    }
}
