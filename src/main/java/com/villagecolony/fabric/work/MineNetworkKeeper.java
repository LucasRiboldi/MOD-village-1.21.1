package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A guarda da rede inteira (Regra 428, ADR-076 parte 3): além da escada, as fileiras já abertas de cada corredor e
 * galeria gravados no mapa da mina são conferidas com ela ({@link MineStairKeeper#check}) — chão furado é tapado, e o
 * bloco que surgiu no caminho vira o próximo corte.
 *
 * <p>Fileira aberta é a do começo da galeria em diante enquanto ela é túnel: o caminho do meio livre nos pés e na
 * cabeça, com parede dos dois lados e teto. Depois da primeira, a fileira seguida com o meio livre conta também: é a que
 * perdeu piso, parede ou teto para uma caverna, e ela é fechada de novo (Regra 659, {@link #seal}). A caverna e o céu na
 * boca de uma galeria ainda não cavada não viram conserto, e a galeria por abrir continua pela ordem dela.
 */
final class MineNetworkKeeper {

    private MineNetworkKeeper() {
    }

    /** O chão das fileiras abertas da rede desta mina, fora do que já é passagem de alguma galeria. */
    static Set<ColonyPos> openedFloors(ServerWorld world, Mine mine) {
        Set<ColonyPos> floors = new HashSet<>();

        for (MineRound round : mine.graph().rounds()) {
            for (MineRound.Gallery gallery : round.galleries()) {
                for (int row = 1; row <= opened(world, round, gallery); row++) {
                    for (int lane = -1; lane <= 1; lane++) {
                        floors.add(gallery.cell(round.feet(), row, lane, -1));
                    }
                }
            }
        }

        floors.removeIf(floor -> mine.graph().rounds().stream().anyMatch(round -> round.contains(floor)));

        return floors;
    }

    /** Fecha piso, paredes e teto das fileiras abertas; o trecho perto de quem se perdeu na caverna espera (Regra 565). */
    static int seal(ServerWorld world, Mine mine) {
        List<? extends VillagerEntity> lost = null;
        int sealed = 0;

        for (MineRound round : mine.graph().rounds()) {
            for (MineRound.Gallery gallery : round.galleries()) {
                int opened = opened(world, round, gallery);

                for (int row = 1; row <= opened; row++) {
                    if (!hasGap(world, round, gallery, row)) {
                        continue;
                    }

                    if (lost == null) {
                        lost = MineCeilings.lostOf(world, mine);
                    }

                    if (!MineCeilings.isNear(lost, MinecraftTypeAdapter.toBlockPos(gallery.cell(round.feet(), row, 0, 0)))
                            && MineCaveCrossing.wall(world, round.feet(), gallery, row, mine.graph().stairFloors())) {
                        sealed++;
                    }
                }
            }
        }

        return sealed;
    }

    /** Se falta piso, parede ou teto nesta fileira. */
    private static boolean hasGap(ServerWorld world, MineRound round, MineRound.Gallery gallery, int row) {
        for (int step = 0; step < MineShaft.HEADROOM; step++) {
            if (isGap(world, gallery.cell(round.feet(), row, -2, step)) || isGap(world, gallery.cell(round.feet(), row, 2, step))
                    || isGap(world, gallery.cell(round.feet(), row, step - 1, -1))
                    || isGap(world, gallery.cell(round.feet(), row, step - 1, MineShaft.HEADROOM))) {
                return true;
            }
        }

        return false;
    }

    private static boolean isGap(ServerWorld world, ColonyPos cell) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);

        return MineRounds.loaded(world, at) && (world.getBlockState(at).isAir() || !world.getFluidState(at).isEmpty());
    }

    /** Quantas fileiras seguidas desta galeria já estão abertas. */
    private static int opened(ServerWorld world, MineRound round, MineRound.Gallery gallery) {
        int row = 0;

        while (row < gallery.length() && isFree(world, round, gallery, row + 1)
                && (row > 0 || isTunnel(world, round, gallery, row + 1))) {
            row++;
        }

        return row;
    }

    private static boolean isFree(ServerWorld world, MineRound round, MineRound.Gallery gallery, int row) {
        return isOpen(world, gallery.cell(round.feet(), row, 0, 0)) && isOpen(world, gallery.cell(round.feet(), row, 0, 1));
    }

    /** Se há parede nos lados e no teto. */
    private static boolean isTunnel(ServerWorld world, MineRound round, MineRound.Gallery gallery, int row) {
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
