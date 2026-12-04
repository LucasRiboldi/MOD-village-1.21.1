package com.villagecolony.fabric.work;

import com.villagecolony.fabric.brain.WorkTargets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Set;

/**
 * Regra 418 (opção 8C; autor: "o pastor quando puxar o animal por 10 vezes e ele nao sair do bloco, o animal deve dar
 * um salto [...] na diagonal aleatoria para cima durante o puxao, para tentar destravar"): a cada 10 puxadas com o
 * animal no mesmo bloco, ele salta para cima numa diagonal; depois de 3 saltos sem avançar, é posto ao lado do pastor.
 */
public final class HerdHopGameTest implements FabricGameTest {

    /** Altura própria: os lotes rodam juntos, e o chão de 13 blocos não pode abrir a arena de um vizinho. */
    private static final int Y = 206;

    private static final BlockPos STUCK = new BlockPos(9, Y + 1, 1);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "herd_hop", tickLimit = 20)
    public void aStuckAnimalHopsEveryTenPullsAndEndsBesideTheShepherd(TestContext context) {
        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 3; z++) {
                context.setBlockState(new BlockPos(x, Y + 0, z), Blocks.STONE.getDefaultState());
                context.setBlockState(new BlockPos(x, Y + 1, z), Blocks.AIR.getDefaultState());
                context.setBlockState(new BlockPos(x, Y + 2, z), Blocks.AIR.getDefaultState());
            }
        }
        BlockPos gate = context.getAbsolutePos(new BlockPos(20, Y + 1, 20));
        ShepherdPens.Pen pen = new ShepherdPens.Pen(gate, gate.south(), gate.north(), Set.of(gate.south()), false);
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(1, Y + 1, 1));
        shepherd.setAiDisabled(true);
        CowEntity cow = context.spawnEntity(EntityType.COW, STUCK);
        cow.setAiDisabled(true);
        cow.attachLeash(shepherd, true);
        ShepherdHerding.Herd herd = new ShepherdHerding.Herd(cow.getUuid(), pen.gate(), context.getWorld().getTime());
        herd.pen = pen;
        herd.phase = ShepherdHerding.Phase.LEAD;
        herd.walking = context.getWorld().getTime();
        BlockPos stuck = context.getAbsolutePos(STUCK);

        try {
            int hops = 0;
            for (int pull = 1; pull <= HerdHop.PULLS * (HerdHop.HOPS + 1); pull++) {
                cow.refreshPositionAndAngles(stuck.getX() + 0.5, stuck.getY(), stuck.getZ() + 0.5, 0, 0);
                cow.setVelocity(0, 0, 0);
                ShepherdHerding.step(context.getWorld(), shepherd.getUuid(), herd);
                if (cow.getVelocity().y > 0.5) {
                    hops++;
                    context.assertTrue(pull % HerdHop.PULLS == 0,
                            "Regra 418: o salto veio na puxada " + pull + ", e não a cada " + HerdHop.PULLS);
                }
            }
            context.assertTrue(hops == HerdHop.HOPS, "Regra 418: esperados " + HerdHop.HOPS + " saltos, houve " + hops);
            context.assertTrue(cow.distanceTo(shepherd) <= 1.5,
                    "Regra 418: depois de 3 saltos sem avançar, o animal devia estar ao lado do pastor, e está a "
                            + cow.distanceTo(shepherd));
        } finally {
            WorkTargets.clear(shepherd.getUuid());
            HerdHop.clearAll();
            shepherd.discard();
            cow.discard();
            for (int x = 0; x <= 12; x++) {
                for (int z = 0; z <= 3; z++) {
                    context.setBlockState(new BlockPos(x, Y + 0, z), Blocks.AIR.getDefaultState());
                }
            }
        }
        context.complete();
    }
}
