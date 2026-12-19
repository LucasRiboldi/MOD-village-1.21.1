package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Os troncos sem copa da vila inteira, numa olhada só (Regra 553). O tronco pelado é o topo da coluna dele: lê-se um bloco
 * por coluna, e a varredura em anéis do lenhador, que anda mil colunas por vez, não precisa chegar lá.
 */
public final class BareTrunks {

    /** Com menos toras que isto o tronco recusado não vira linha no log. */
    private static final int WORTH_A_LINE = 4;

    private static final Set<BlockPos> REPORTED = new HashSet<>();

    static {
        ServerMemory.register(BareTrunks.class, REPORTED::clear);
    }

    private BareTrunks() {
    }

    /** A base do tronco sem copa mais perto de {@code from} que {@code accepts} aceita; o recusado diz o motivo no log, uma vez. */
    public static Optional<BlockPos> nearest(ServerWorld world, VillageBounds box, BlockPos from, Predicate<BlockPos> accepts) {
        BlockPos best = null;

        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                if (best != null && squared(from, x, z) >= squared(from, best.getX(), best.getZ())) {
                    continue;
                }

                BlockPos base = baseOf(world, x, z);

                if (base == null) {
                    continue;
                }

                String refusal = TreeShape.leftoverRefusal(world, base);

                if (refusal == null && accepts.test(base)) {
                    best = base;
                } else {
                    report(world, base, refusal == null ? "taken, out of reach or protected" : refusal);
                }
            }
        }

        return Optional.ofNullable(best);
    }

    /** A tora mais baixa da coluna, quando o topo dela é tora (a neve em cima não conta); vazio no chunk descarregado. */
    private static @Nullable BlockPos baseOf(ServerWorld world, int x, int z) {
        WorldChunk chunk = world.getChunkManager().getWorldChunk(x >> 4, z >> 4);

        if (chunk == null) {
            return null;
        }

        BlockPos.Mutable at = new BlockPos.Mutable(x, chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING, x & 15, z & 15), z);

        if (!TreeSpecies.isLog(chunk.getBlockState(at)) && !TreeSpecies.isLog(chunk.getBlockState(at.move(0, -1, 0)))) {
            return null;
        }

        while (TreeSpecies.isLog(chunk.getBlockState(at.down()))) {
            at.move(0, -1, 0);
        }

        return at.toImmutable();
    }

    private static void report(ServerWorld world, BlockPos base, String reason) {
        int logs = TreeHarvester.trunkOf(world, base).size();

        if (logs >= WORTH_A_LINE && REPORTED.add(base)) {
            VillageColonyMod.LOGGER.info("VC_LEFT_TRUNK_KEPT at={} logs={} reason={} rule=553", base.toShortString(), logs, reason);
        }
    }

    private static long squared(BlockPos from, int x, int z) {
        long dx = (long) x - from.getX();
        long dz = (long) z - from.getZ();

        return dx * dx + dz * dz;
    }
}
