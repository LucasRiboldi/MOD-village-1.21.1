package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.VillageBounds;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * As porteiras debaixo de telhado, que a leitura dos currais não alcança — Regra 406. A leitura procura a porteira nos
 * três blocos abaixo do topo sem folhas ({@link ShepherdPens#scan}); a que fica mais funda, sob telhado ou laje, só é
 * contada no {@code VC_PENS}, para o jogo mostrar se o caso existe antes de a leitura descer mais.
 */
final class CoveredGates {

    /** Quantos blocos abaixo da janela da leitura a contagem olha: a altura de um celeiro de um andar. */
    static final int DEPTH = 8;

    private CoveredGates() {
    }

    /** As porteiras entre 4 e 3 + {@value #DEPTH} blocos abaixo do topo sem folhas, na caixa da vila com a margem. */
    static List<BlockPos> of(ServerWorld world, VillageBounds box) {
        List<BlockPos> covered = new ArrayList<>();

        for (int x = box.minX() - ShepherdPens.MARGIN; x <= box.maxX() + ShepherdPens.MARGIN; x++) {
            for (int z = box.minZ() - ShepherdPens.MARGIN; z <= box.maxZ() + ShepherdPens.MARGIN; z++) {
                if (!world.isChunkLoaded(new BlockPos(x, 0, z))) {
                    continue;
                }

                int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);

                for (int y = top - 4; y >= top - 3 - DEPTH; y--) {
                    BlockPos at = new BlockPos(x, y, z);

                    if (world.getBlockState(at).getBlock() instanceof FenceGateBlock) {
                        covered.add(at);
                    }
                }
            }
        }

        return covered;
    }
}
