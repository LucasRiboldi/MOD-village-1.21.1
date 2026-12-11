package com.villagecolony.fabric.content;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * Regra 467, ADR-079 item 9: o anel de luz da tocha da colônia não põe bloco de luz dentro do volume planejado de uma
 * mina; fora dele, o anel acende como sempre. No jogo da 0.4.223 (taiga) a luz caiu no vão de um degrau e o mineiro
 * parou nela.
 */
public class MineLightRingGameTest implements FabricGameTest {

    private static final int RUN = 8;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_light_ring", tickLimit = 40)
    public void theTorchRingPutsNoLightInsideTheMine(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(26, 50, 3));
        BlockPos low = mouth.add(-22, -6, -1);
        BlockPos high = mouth.add(2, 2, 6);
        UUID colonyId = UUID.randomUUID();

        try {
            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at.toImmutable(), Blocks.STONE.getDefaultState(), 18);
            }

            // A descida reta da boca, para o sul: 3 pistas (x-1 a x+1), 3 de altura, um bloco abaixo por passo.
            for (int step = 1; step <= 4; step++) {
                for (BlockPos at : BlockPos.iterate(mouth.add(-1, -step, step), mouth.add(1, -step + 2, step))) {
                    world.setBlockState(at.toImmutable(), Blocks.AIR.getDefaultState(), 18);
                }
            }

            // Um vão fora da mina, 20 blocos a oeste da boca, no alcance do mesmo anel.
            BlockPos pocket = mouth.add(-20, -3, 3);
            for (int height = 0; height < 3; height++) {
                world.setBlockState(pocket.up(height), Blocks.AIR.getDefaultState(), 18);
            }

            VillageColonyMod.MINES.open(colonyId,
                    MineShaft.opening(MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH, RUN));

            // A tocha a 10 blocos dos dois: um ponto do anel cai no 3º degrau, o outro no vão de fora.
            ColonyTorchBlock.lightRing(world, mouth.add(-10, -3, 3));

            BlockPos stepSpot = mouth.add(0, -3, 3);

            context.assertTrue(!world.getBlockState(stepSpot).isOf(Blocks.LIGHT),
                    "Regra 467: o anel de luz pôs bloco de luz no degrau da mina em " + stepSpot.toShortString());
            context.assertTrue(world.getBlockState(pocket).isOf(Blocks.LIGHT),
                    "Regra 127: o anel de luz não acendeu o vão fora da mina em " + pocket.toShortString() + ": "
                            + world.getBlockState(pocket));
        } finally {
            VillageColonyMod.MINES.removeOfColony(colonyId);

            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at.toImmutable(), Blocks.AIR.getDefaultState(), 18);
            }
        }

        context.complete();
    }

    /** A mesma conta, sem mundo: o ponto do degrau está no volume da mina e o vão de fora não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_light_ring", tickLimit = 20)
    public void theStepIsInTheMineVolumeAndThePocketIsNot(TestContext context) {
        BlockPos mouth = context.getAbsolutePos(new BlockPos(26, 50, 3));
        UUID colonyId = UUID.randomUUID();
        ColonyPos mouthAt = MinecraftTypeAdapter.toColonyPos(mouth);

        try {
            VillageColonyMod.MINES.open(colonyId, MineShaft.opening(mouthAt, Side.SOUTH, RUN));

            context.assertTrue(MineVolumes.inAnyMine(mouth.add(0, -3, 3)),
                    "Regra 467: o 3º degrau da descida reta ficou fora do volume da mina");
            context.assertTrue(!MineVolumes.inAnyMine(mouth.add(-20, -3, 3)),
                    "Regra 467: o vão 20 blocos a oeste conta como mina");
        } finally {
            VillageColonyMod.MINES.removeOfColony(colonyId);
        }

        context.complete();
    }
}
