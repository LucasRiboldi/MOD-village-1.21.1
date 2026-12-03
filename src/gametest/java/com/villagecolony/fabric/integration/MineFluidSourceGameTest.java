package com.villagecolony.fabric.integration;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

/**
 * Regra 405: a escada que espera por líquido diz onde ele está. No jogo da 0.4.160 a escada ficou 12 minutos esperando
 * "holds back water or lava" sem dizer qual bloco, e não deu para saber se era água do jogador ou de nascente.
 */
public class MineFluidSourceGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_fluid_source", tickLimit = 20)
    public void theStairNamesTheFluidItWaitsOn(TestContext context) {
        BlockPos stone = new BlockPos(2, 2, 2);

        context.setBlockState(stone, Blocks.STONE.getDefaultState());
        context.setBlockState(stone.east(), Blocks.STONE.getDefaultState());

        context.assertTrue(MineFlooding.fluidBeside(context.getWorld(), context.getAbsolutePos(stone)).isEmpty(),
                "pedra sem líquido em volta acusou líquido");

        context.setBlockState(stone.north(), Blocks.WATER.getDefaultState());

        Optional<BlockPos> water = MineFlooding.fluidBeside(context.getWorld(), context.getAbsolutePos(stone));

        context.assertTrue(water.equals(Optional.of(context.getAbsolutePos(stone.north()))),
                "Regra 405: a escada não disse onde está a água: " + water);
        context.assertTrue(MineFlooding.holdsBackFluid(context.getWorld(), context.getAbsolutePos(stone)),
                "a pedra com água ao lado deixou de segurar o líquido");
        context.complete();
    }
}
