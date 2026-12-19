package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

/**
 * Se do lote se chega a pé à vila (Regra 542): a ilha e a margem do outro lado da água não são lote, porque nenhuma
 * rua chega lá.
 *
 * <p>A busca parte das colunas em volta do lote e anda em direção ao centro, sem entrar na água, até uma coluna da rede
 * de ruas ou a {@link #HOME} blocos do centro. O degrau de até {@link #STEP} conta, porque o Zelador nivela. Só a busca
 * que se esgota recusa; o teto de {@link #LIMIT} posições ou o chunk descarregado na beira não provam nada, e o lote
 * passa. A ilha achada fica guardada até o dia seguinte, e os outros lotes dela são recusados sem busca.
 */
final class LotReach {

    static {
        ServerMemory.register(LotReach.class, LotReach::clearAll);
    }

    /** Quantas posições a busca visita antes de desistir de provar que o lote é ilha. */
    static final int LIMIT = 6_000;

    /** O degrau que ainda é caminho. */
    static final int STEP = 2;

    /** A quantos blocos do centro se está na vila. */
    static final int HOME = 8;

    private static final long DAY = 24_000;

    private record Island(Set<Long> columns, long until) {
    }

    private static final Map<UUID, Island> ISLANDS = new HashMap<>();

    private LotReach() {
    }

    /** Falso quando está provado que não há caminho seco do lote à vila. */
    static boolean reachesTheVillage(ServerWorld world, UUID colonyId, int originX, int originZ, int sizeX, int sizeZ,
                                     int baseY) {
        Optional<Colony> colony = VillageColonyMod.COLONIES.find(colonyId);

        if (colony.isEmpty()) {
            return true;
        }

        ColonyPos center = colony.get().center();
        Set<Long> roads = RoadNetwork.of(colonyId).map(found -> Set.copyOf(found.columns())).orElse(Set.of());
        Island island = ISLANDS.get(colonyId);
        Set<BlockPos> seen = new HashSet<>();
        PriorityQueue<BlockPos> open = new PriorityQueue<>(Comparator.comparingInt(at -> flat(at, center)));

        for (int x = originX - 1; x <= originX + sizeX; x++) {
            for (int z = originZ - 1; z <= originZ + sizeZ; z++) {
                if (x >= originX && x < originX + sizeX && z >= originZ && z < originZ + sizeZ) {
                    continue;
                }
                if (island != null && world.getTime() < island.until() && island.columns().contains(ColonyRoads.column(x, z))) {
                    return false;
                }
                feetNear(world, x, baseY + 1, z, LotTerraform.MAX_CUT).filter(seen::add).ifPresent(open::add);
            }
        }

        // Sem chão conhecido em volta, quem responde é o resto do exame do lote.
        if (open.isEmpty()) {
            return true;
        }

        while (!open.isEmpty()) {
            BlockPos at = open.poll();

            if (flat(at, center) <= HOME || roads.contains(ColonyRoads.column(at.getX(), at.getZ()))
                    || seen.size() > LIMIT) {
                return true;
            }

            for (Direction way : Direction.Type.HORIZONTAL) {
                BlockPos next = at.offset(way);

                if (!world.isChunkLoaded(next)) {
                    return true;
                }

                feetNear(world, next.getX(), at.getY(), next.getZ(), STEP).filter(seen::add).ifPresent(open::add);
            }
        }

        Set<Long> columns = new HashSet<>();
        seen.forEach(at -> columns.add(ColonyRoads.column(at.getX(), at.getZ())));
        ISLANDS.put(colonyId, new Island(columns, world.getTime() + DAY));
        VillageColonyMod.LOGGER.info("VC_LOT_ISLAND colony={} lot={},{} columns={} rule=542",
                colonyId.toString().substring(0, 8), originX, originZ, columns.size());

        return false;
    }

    /** Onde se fica de pé na coluna, o mais perto de {@code y}, até {@code reach} blocos acima ou abaixo. */
    private static Optional<BlockPos> feetNear(ServerWorld world, int x, int y, int z, int reach) {
        for (int off = 0; off <= reach; off++) {
            for (int sign : off == 0 ? new int[] {1} : new int[] {1, -1}) {
                BlockPos feet = new BlockPos(x, y + sign * off, z);

                if (passable(world, feet) && passable(world, feet.up()) && floor(world, feet.down())) {
                    return Optional.of(feet);
                }
            }
        }

        return Optional.empty();
    }

    private static boolean passable(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return state.getFluidState().isEmpty() && (state.getCollisionShape(world, at).isEmpty()
                || state.isIn(BlockTags.LEAVES) || state.isIn(BlockTags.WOODEN_DOORS) || state.isIn(BlockTags.FENCE_GATES));
    }

    private static boolean floor(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return state.getFluidState().isEmpty() && !state.isIn(BlockTags.LEAVES)
                && !state.getCollisionShape(world, at).isEmpty();
    }

    private static int flat(BlockPos at, ColonyPos center) {
        return Math.max(Math.abs(at.getX() - center.x()), Math.abs(at.getZ() - center.z()));
    }

    static void clearAll() {
        ISLANDS.clear();
    }
}
