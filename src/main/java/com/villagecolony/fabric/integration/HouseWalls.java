package com.villagecolony.fabric.integration;

import net.minecraft.block.BlockState;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * O que vale como parede para encostar o baú — Regra 640: o bloco cheio que continua para cima, ou que fica embaixo de uma
 * janela. A mesinha, o pedestal e o balcão são blocos cheios de um andar só, e o baú encostado neles fica no meio do cômodo.
 */
public final class HouseWalls {

    private HouseWalls() {
    }

    /** Se o bloco cheio em {@code side}, no lado {@code direction} do baú, faz parte de uma parede. */
    public static boolean isWall(ServerWorld world, BlockPos side, Direction direction) {
        BlockPos above = side.up();

        if (closes(world, above)) {
            return true;
        }

        // A janela aberta: a parede segue dos dois lados do vão.
        return closes(world, above.offset(direction.rotateYClockwise()))
                && closes(world, above.offset(direction.rotateYCounterclockwise()));
    }

    /** Se este bloco fecha a casa: cheio, vidro, vidraça, escada, laje ou alçapão; vaso, lanterna e ar não fecham. */
    private static boolean closes(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return state.isFullCube(world, at) || state.getBlock() instanceof PaneBlock || state.getBlock() instanceof StairsBlock
                || state.getBlock() instanceof SlabBlock || state.getBlock() instanceof TrapdoorBlock;
    }
}
