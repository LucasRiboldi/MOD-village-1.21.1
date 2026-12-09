package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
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
 * <p>Fileira aberta é a do começo da galeria em diante enquanto ela é túnel: o caminho do meio livre nos pés e na
 * cabeça, com parede dos dois lados e teto. A primeira que não é encerra a galeria. Assim a caverna e o céu que cruzam
 * uma galeria ainda não cavada não viram conserto, e a galeria por abrir continua pela ordem dela.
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

    /** Se a fileira já foi aberta como túnel: o meio livre nos pés e na cabeça, e parede nos lados e no teto. */
    private static boolean isOpened(ServerWorld world, MineRound round, MineRound.Gallery gallery, int row) {
        for (int height = 0; height <= 1; height++) {
            if (!isOpen(world, gallery.cell(round.feet(), row, 0, height))) {
                return false;
            }
        }

        return isClosed(world, gallery.cell(round.feet(), row, -2, 0))
                && isClosed(world, gallery.cell(round.feet(), row, 2, 0))
                && isClosed(world, gallery.cell(round.feet(), row, 0, MineShaft.HEADROOM));
    }

    private static boolean isOpen(ServerWorld world, ColonyPos cell) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
        return MineRounds.loaded(world, at) && MineRock.isOpenSpace(world, at, world.getBlockState(at));
    }

    private static boolean isClosed(ServerWorld world, ColonyPos cell) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
        return MineRounds.loaded(world, at) && !MineRock.isOpenSpace(world, at, world.getBlockState(at));
    }
}
