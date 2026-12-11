package com.villagecolony.fabric.work;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;

/**
 * O próximo trecho a pé na escadaria circular — Regras 119 e 468.
 *
 * <p>O caminho ({@link MineEntrance#route}) desce da boca pelos trechos curtos de cada nível até o patamar do nível de
 * agora; um nível tem {@value com.villagecolony.core.construction.model.MineStair#LEVEL_DROP} blocos de altura, longe
 * demais para a navegação Vanilla de uma vez. Fora da escada, o mineiro vai primeiro à boca; na escada, ao primeiro
 * trecho abaixo dele que não passa da altura da pedra. Já na altura da pedra, a perna de sempre decide.
 */
final class MineCircleLegs {

    /** Até esta diferença de altura, o mineiro já está no andar da pedra. */
    static final int SAME_FLOOR = 3;

    private MineCircleLegs() {
    }

    /**
     * @param route os pisos do caminho, a boca (o pé) primeiro
     * @param onTheStair se o mineiro já está na escada desta mina
     */
    static Optional<BlockPos> next(
            ServerWorld world, List<BlockPos> route, BlockPos miner, BlockPos target, boolean onTheStair) {
        if (route.size() < 2 || miner.getY() - target.getY() <= SAME_FLOOR) {
            return Optional.empty();
        }

        BlockPos mouth = route.getFirst();

        if (!onTheStair) {
            BlockPos first = MineEntrance.arrived(miner, mouth) ? route.get(1).up() : mouth.up();

            return Optional.of(MineEntrance.footing(world, first));
        }

        for (int index = 1; index < route.size(); index++) {
            BlockPos feet = route.get(index).up();

            if (feet.getY() < miner.getY() - 1 && feet.getY() >= target.getY() - 1) {
                return Optional.of(MineEntrance.footing(world, feet));
            }
        }

        return Optional.empty();
    }
}
