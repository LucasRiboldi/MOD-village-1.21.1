package com.villagecolony.fabric.integration;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.Set;

/**
 * O pasto do curral: capim baixo no piso de grama, para a ovelha comer e a lã voltar (Regra 450).
 *
 * <p>A ovelha Vanilla só come o capim baixo e o bloco de grama ({@code EatGrassGoal}); a grama alta de dois blocos não
 * serve. O capim vai numa grade fixa de um a cada {@value #ONE_IN} lugares do chão de dentro, só onde o lugar está vazio
 * e o bloco de baixo é grama. O que a ovelha come volta na releitura seguinte dos currais.
 */
public final class PenGrass {

    /** Um tufo a cada quatro lugares do chão de dentro. */
    static final int ONE_IN = 4;

    /** Quantos tufos cada curral ganha por releitura. */
    static final int PER_PASS = 4;

    private PenGrass() {
    }

    /** Se este lugar do chão de dentro é da grade do capim. */
    static boolean isTuft(BlockPos at) {
        return Math.floorMod(at.getX() + 2 * at.getZ(), ONE_IN) == 0;
    }

    /**
     * Repõe o capim deste curral.
     *
     * @param reach o chão de dentro do curral: os lugares onde o bicho fica de pé
     * @return quantos tufos nasceram agora
     */
    public static int tend(ServerWorld world, Set<BlockPos> reach) {
        int planted = 0;

        for (BlockPos at : reach.stream().filter(PenGrass::isTuft).sorted(Comparator.comparingLong(BlockPos::asLong))
                .toList()) {
            if (planted >= PER_PASS) {
                break;
            }
            if (!world.isChunkLoaded(at) || !world.getBlockState(at).isAir()
                    || !world.getBlockState(at.down()).isOf(Blocks.GRASS_BLOCK)) {
                continue;
            }

            world.setBlockState(at, Blocks.SHORT_GRASS.getDefaultState());
            EditLedger.mod(world, at, world.getBlockState(at), "capim_curral");
            planted++;
        }

        return planted;
    }
}
