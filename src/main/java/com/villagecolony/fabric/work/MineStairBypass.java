package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A espera da escada única pelo líquido que não seca (Regra 421). A escada não desvia de lado (Regra 423): os desvios
 * gravados antes continuam valendo pelo {@code MineGraph}, mas nenhum novo é planejado.
 */
final class MineStairBypass {
    private static final long RECHECK = 100;
    private static final Map<UUID, Obstruction> WAITING = new HashMap<>();

    static {
        ServerMemory.register(MineStairBypass.class, WAITING::clear);
    }

    private record Obstruction(MineShaft shaft, int index, BlockPos at, long nextCheck) { }

    private MineStairBypass() { }

    static boolean needsSeal(ServerWorld world, BlockPos at) {
        return !world.getFluidState(at).isEmpty() || MineFlooding.holdsBackFluid(world, at);
    }

    static void waitAt(ServerWorld world, Mine mine, MineShaft shaft, int index, BlockPos at) {
        Obstruction before = WAITING.put(mine.id(),
                new Obstruction(shaft, index, at.toImmutable(), world.getTime() + RECHECK));
        if (before == null || !before.at().equals(at)) {
            VillageColonyMod.LOGGER.info("VC_MINE_STAIR_WAIT mine={} at={} index={} rule=421",
                    mine.id().toString().substring(0, 8), at.toShortString(), index);
        }
    }

    /** O índice da escada que espera, se esta mina espera (Regra 421). */
    static Optional<Integer> waitingIndex(Mine mine) {
        Obstruction obstruction = WAITING.get(mine.id());
        return obstruction == null || !obstruction.shaft().equals(mine.shaft())
                ? Optional.empty() : Optional.of(obstruction.index());
    }

    /** A fila volta a oferecer coleta quando o obstáculo some. */
    static boolean waits(ServerWorld world, Mine mine) {
        Obstruction obstruction = WAITING.get(mine.id());
        if (obstruction == null) {
            return false;
        }
        if (!mine.shaft().equals(obstruction.shaft())
                || (MineRounds.loaded(world, obstruction.at()) && !needsSeal(world, obstruction.at()))) {
            WAITING.remove(mine.id());
            return false;
        }
        if (world.getTime() < obstruction.nextCheck()) {
            return true;
        }
        waitAt(world, mine, obstruction.shaft(), obstruction.index(), obstruction.at());
        return true;
    }
}
