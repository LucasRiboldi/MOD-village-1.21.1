package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A escada única — a do topo e a circular em qualquer nível — veda a nascente antes de esperar (Regras 421 e 668, ADR-073).
 *
 * <p>A escada não desvia de lado (Regra 423): o enchimento da mina (Regra 54) tapa o líquido encostado de fora da
 * passagem, e o líquido dentro da passagem sai ({@link MineFlooding#seal}). Água da vila e da colônia não se toca
 * (Regra 3). Depois de
 * {@value #TRIES} vedações na mesma pedra sem secá-la, a escada espera.
 */
final class MineStairSeal {

    /** Quantas vedações a mesma pedra da escada recebe antes de a escada esperar. */
    static final int TRIES = 3;

    private static final Map<UUID, Map<BlockPos, Integer>> TRIED = new HashMap<>();

    static {
        ServerMemory.register(MineStairSeal.class, TRIED::clear);
    }

    private MineStairSeal() {
    }

    /** Veda a pedra da escada; diz se ela ficou seca e pode ser cortada. */
    static boolean dryUp(ServerWorld world, Mine mine, BlockPos stone) {
        Map<BlockPos, Integer> tried = TRIED.computeIfAbsent(mine.id(), ignored -> new HashMap<>());
        int count = tried.getOrDefault(stone, 0);

        if (count >= TRIES) {
            return false;
        }

        tried.put(stone.toImmutable(), count + 1);
        int drained = MineFlooding.drain(world, mine);
        int faces = MineFlooding.seal(world, stone);

        if (!world.getFluidState(stone).isEmpty()) {
            world.setBlockState(stone, Blocks.AIR.getDefaultState());
        }

        boolean dry = world.getFluidState(stone).isEmpty() && !MineFlooding.holdsBackFluid(world, stone);
        VillageColonyMod.LOGGER.info("VC_MINE_STAIR_SEAL mine={} at={} faces={} drained={} try={} result={} rule=421,490",
                mine.id().toString().substring(0, 8), stone.toShortString(), faces, drained, count + 1, dry ? "dry" : "wet");

        if (dry) {
            tried.remove(stone);
        }

        return dry;
    }
}
