package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O trabalho de quem espera a escada — Regra 669: com a escada ocupada por outro, alagada ou barrada, o mineiro cava os
 * salões, as redes e as extensões dos níveis prontos ({@link MineStoneLevels}, {@link MineExtensions}) e, sem nenhum
 * deles, alarga o salão ({@link MineSideWork}). Primeiro vem o nível do pedido dele ({@link MineOreLevels}).
 */
final class MineWaiting {

    /** Sem nada a cavar, a coleta fica suspensa por este prazo e a mina é olhada de novo. */
    static final long LOOK_AGAIN = 100;

    private static final Map<UUID, Long> EMPTY_UNTIL = new HashMap<>();

    static {
        ServerMemory.register(MineWaiting.class, EMPTY_UNTIL::clear);
    }

    private MineWaiting() {
    }

    static Optional<BlockPos> next(ServerWorld world, UUID workerId, UUID colonyId, Mine mine) {
        Optional<BlockPos> stone = MineOreLevels.next(world, mine, workerId)
                .or(() -> MineStoneLevels.dig(world, mine, workerId))
                .or(() -> MineExtensions.inReadyLevels(world, mine, workerId))
                .or(() -> MineSideWork.nextCut(world, workerId, colonyId, mine));
        if (stone.isPresent()) {
            EMPTY_UNTIL.remove(mine.id());
        } else {
            EMPTY_UNTIL.put(mine.id(), world.getTime() + LOOK_AGAIN);
        }
        return stone;
    }

    /** Se a escada espera, nenhuma ronda do nível tem pedra e quem olhou os níveis prontos há pouco não achou nada. */
    static boolean idles(ServerWorld world, Mine mine) {
        return world.getTime() < EMPTY_UNTIL.getOrDefault(mine.id(), Long.MIN_VALUE)
                && MineRounds.stairIdles(world, mine);
    }
}
