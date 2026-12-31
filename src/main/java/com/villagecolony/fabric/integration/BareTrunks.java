package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ServerMemory;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Os troncos sem copa da vila inteira, numa olhada só (Regra 553). O tronco pelado é o topo da coluna dele: lê-se um bloco
 * por coluna, e a varredura em anéis do lenhador, que anda mil colunas por vez, não precisa chegar lá.
 */
public final class BareTrunks {

    /** Com menos toras que isto o tronco recusado não vira linha no log. */
    private static final int WORTH_A_LINE = 4;

    private static final Set<BlockPos> REPORTED = new HashSet<>();

    private static final Map<UUID, Known> KNOWN = new HashMap<>();

    static {
        ServerMemory.register(BareTrunks.class, () -> {
            REPORTED.clear();
            KNOWN.clear();
        });
    }

    private BareTrunks() {
    }

    /** A base do tronco sem copa mais perto de {@code from} que {@code accepts} aceita; o recusado diz o motivo no log, uma vez. */
    public static Optional<BlockPos> nearest(ServerWorld world, UUID colonyId, VillageBounds box, BlockPos from,
                                             Predicate<BlockPos> accepts) {
        BlockPos best = null;

        for (BlockPos base : known(world, colonyId, box)) {
            if (best != null && compare(from, base, best) >= 0) {
                continue;
            }

            String refusal = TreeShape.leftoverRefusal(world, base);

            if (refusal == null && accepts.test(base)) {
                best = base;
            } else {
                report(world, base, refusal == null ? "taken, out of reach or protected" : refusal);
            }
        }

        return Optional.ofNullable(best);
    }

    /**
     * As bases de tronco da vila. A primeira vez lê todas as colunas; depois, só as que mudaram e as de pedaço do mapa que
     * ainda não estava na memória (Regra 828).
     */
    private static Collection<BlockPos> known(ServerWorld world, UUID colonyId, VillageBounds box) {
        LongSet changed = ColumnChanges.take(new UUID(colonyId.getMostSignificantBits() ^ 553L,
                colonyId.getLeastSignificantBits()), box);
        Known known = changed == null ? null : KNOWN.get(colonyId);

        if (changed == null || known == null) {
            known = new Known();
            KNOWN.put(colonyId, known);

            for (int chunkX = box.minX() >> 4; chunkX <= box.maxX() >> 4; chunkX++) {
                for (int chunkZ = box.minZ() >> 4; chunkZ <= box.maxZ() >> 4; chunkZ++) {
                    known.unread.add(ChunkPos.toLong(chunkX, chunkZ));
                }
            }
        } else {
            for (long column : changed) {
                known.read(world, ChunkPos.getPackedX(column), ChunkPos.getPackedZ(column));
            }
        }

        known.readTheUnread(world, box);
        return known.bases.values();
    }

    private static final class Known {

        final Map<Long, BlockPos> bases = new HashMap<>();
        final LongOpenHashSet unread = new LongOpenHashSet();

        void read(ServerWorld world, int x, int z) {
            BlockPos base = baseOf(world, x, z);

            if (base == null) {
                bases.remove(ChunkPos.toLong(x, z));
            } else {
                bases.put(ChunkPos.toLong(x, z), base);
            }
        }

        void readTheUnread(ServerWorld world, VillageBounds box) {
            for (LongIterator chunks = unread.iterator(); chunks.hasNext(); ) {
                long chunk = chunks.nextLong();
                int startX = ChunkPos.getPackedX(chunk) << 4;
                int startZ = ChunkPos.getPackedZ(chunk) << 4;

                if (!world.isChunkLoaded(startX >> 4, startZ >> 4)) {
                    continue;
                }

                for (int x = Math.max(box.minX(), startX); x <= Math.min(box.maxX(), startX + 15); x++) {
                    for (int z = Math.max(box.minZ(), startZ); z <= Math.min(box.maxZ(), startZ + 15); z++) {
                        read(world, x, z);
                    }
                }

                chunks.remove();
            }
        }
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

    /** Menor que zero se a primeira base fica mais perto de {@code from}; no empate, a de menor x e depois de menor z. */
    private static int compare(BlockPos from, BlockPos one, BlockPos other) {
        int byDistance = Long.compare(squared(from, one), squared(from, other));
        int byX = Integer.compare(one.getX(), other.getX());

        return byDistance != 0 ? byDistance : byX != 0 ? byX : Integer.compare(one.getZ(), other.getZ());
    }

    private static long squared(BlockPos from, BlockPos to) {
        long dx = (long) to.getX() - from.getX();
        long dz = (long) to.getZ() - from.getZ();

        return dx * dx + dz * dz;
    }
}
