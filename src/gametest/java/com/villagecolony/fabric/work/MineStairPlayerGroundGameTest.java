package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.PlayerGround;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;

/**
 * Regra 334 na boca da mina (jogo da 0.4.184: o jogador pôs grama sobre a escada em 652,72,-368..-370 e a limpeza da
 * mina a tirou 28 vezes em um minuto, {@code VC_PLAYER_INSIST system=mina}): o chão que o jogador pôs na escada ou por
 * cima da boca fica como ele deixou.
 */
public final class MineStairPlayerGroundGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_player_ground", tickLimit = 20)
    public void thePlayersGrassOnTheStairStays(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(8, 4, 8));
        BlockPos cell = MineMouths.stairCells(mouth, Direction.NORTH).stream()
                .filter(at -> at.getY() == mouth.getY() - 1).findFirst().orElse(null);

        context.assertTrue(cell != null, "nenhuma célula do caracol no nível do pátio: o teste não mede nada");
        try {
            placeByPlayer(world, cell);
            MineStairClearing.clear(world, mouth, Direction.NORTH, 16);
            context.assertTrue(world.getBlockState(cell).isOf(Blocks.GRASS_BLOCK),
                    "Regra 334: a limpeza da escada tirou a grama que o jogador pôs em " + cell.toShortString());
        } finally {
            world.setBlockState(cell, Blocks.AIR.getDefaultState());
            forget(List.of(cell));
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_sky_player_ground", tickLimit = 20)
    public void thePlayersGrassOverTheMouthStays(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(8, 4, 8));
        BlockPos above = mouth.up();

        try {
            placeByPlayer(world, above);
            MineStairClearing.clearSky(world, mouth, Direction.EAST, 16);
            context.assertTrue(world.getBlockState(above).isOf(Blocks.GRASS_BLOCK),
                    "Regra 334: o céu da boca tirou a grama que o jogador pôs em " + above.toShortString());
        } finally {
            world.setBlockState(above, Blocks.AIR.getDefaultState());
            forget(List.of(above));
        }
        context.complete();
    }

    /** O que o gancho do jogador faz ao pôr grama: o bloco e a marca da coluna (Regra 334). */
    private static void placeByPlayer(ServerWorld world, BlockPos at) {
        world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState());
        PlayerGround.placed(at, Blocks.AIR.getDefaultState(), Blocks.GRASS_BLOCK.getDefaultState());
    }

    /** A marca fica para sempre; sai daqui para não valer no teste seguinte da arena reaproveitada. */
    private static void forget(List<BlockPos> spots) {
        List<Long> kept = PlayerGround.snapshot().stream()
                .filter(column -> spots.stream().noneMatch(at -> column == (((long) at.getX() << 32) | (at.getZ() & 0xFFFFFFFFL))))
                .toList();
        PlayerGround.restore(kept);
    }
}
