package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Set;

/**
 * A guarda da rede inteira (Regra 428, ADR-076 parte 3): além da escada, as fileiras já abertas de cada corredor e
 * galeria gravados no mapa da mina são conferidas com ela ({@link MineStairKeeper#check}) — chão furado é tapado, e o
 * bloco que surgiu no caminho vira o próximo corte.
 *
 * <p>Fileira aberta é a do começo da galeria em diante enquanto o caminho do meio está livre na altura dos pés e da
 * cabeça; a primeira fechada encerra a galeria. Assim a caverna que cruza uma galeria ainda não cavada não vira
 * conserto, e a galeria por abrir continua pela ordem dela.
 */
final class MineNetworkKeeper {

    private MineNetworkKeeper() {
    }

    /** O chão das fileiras abertas da rede desta mina, fora do que já é passagem de alguma galeria. */
    static Set<ColonyPos> openedFloors(ServerWorld world, Mine mine) {
        Set<ColonyPos> floors = new HashSet<>();

        for (MineRound round : mine.graph().rounds()) {
            for (MineRound.Gallery gallery : round.galleries()) {
                for (int row = 1; row <= gallery.length() && isOpened(world, round, gallery, row); row++) {
                    for (int lane = -1; lane <= 1; lane++) {
                        floors.add(gallery.cell(round.feet(), row, lane, -1));
                    }
                }
            }
        }

        floors.removeIf(floor -> mine.graph().rounds().stream().anyMatch(round -> round.contains(floor)));

        return floors;
    }

    /** Se a fileira já foi aberta: o meio dela livre nos pés e na cabeça. */
    private static boolean isOpened(ServerWorld world, MineRound round, MineRound.Gallery gallery, int row) {
        for (int height = 0; height <= 1; height++) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(gallery.cell(round.feet(), row, 0, height));

            if (!MineRounds.loaded(world, at) || !MineRock.isOpenSpace(world, at, world.getBlockState(at))) {
                return false;
            }
        }

        return true;
    }
}
