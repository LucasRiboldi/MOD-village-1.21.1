package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * As ruas da vila medidas como rede de caminhos conectados — item 4 do autor, 2026-10-13:
 * <i>"criar um método de medir as ruas considerando o ciclo de caminhos conectados"</i>.
 *
 * <p>Parte dos blocos de calçamento perto do centro e segue de bloco em bloco pelos quatro lados,
 * subindo ou descendo um bloco, até {@link #MARGIN} além da caixa e no máximo {@link #MAX_COLUMNS}
 * colunas. O resultado é o índice de ruas da busca de lote: ela anda direto pelas ruas, sem a
 * varredura em anéis que levava ~20 minutos por volta (reanálise de 13-10, C4). Caminho solto,
 * sem ligação com a vila, fica de fora.
 */
public final class RoadNetwork {

    static {
        ServerMemory.register(RoadNetwork.class, RoadNetwork::clearAll);
    }

    /** Até quantas colunas a rede tem. */
    public static final int MAX_COLUMNS = 6_000;

    /** Até quantos blocos além da caixa a rede segue. */
    static final int MARGIN = 32;

    /** Até quantos blocos do centro se procura o primeiro calçamento. */
    static final int SEED_RADIUS = 24;

    /** De quanto em quanto tempo uma colônia pode traçar a rede de novo. */
    static final long RETRACE_EVERY = 600;

    private static final Map<UUID, Long> TRACED_AT = new HashMap<>();
    private static final Map<UUID, Map<Long, Set<Integer>>> MARKED_HEIGHTS = new HashMap<>();

    private RoadNetwork() {
    }

    /**
     * O índice desta colônia pela rede de caminhos, se ela ainda não tem um.
     *
     * @return o índice novo, quando foi traçado agora
     */
    public static Optional<ColonyRoads> indexIfMissing(ServerWorld world, UUID colonyId) {
        if (SweepState.ROADS.containsKey(colonyId)
                || world.getTime() - TRACED_AT.getOrDefault(colonyId, Long.MIN_VALUE / 2) < RETRACE_EVERY) {
            return Optional.empty();
        }

        TRACED_AT.put(colonyId, world.getTime());

        Optional<ColonyRoads> roads = VillageColonyMod.COLONIES.find(colonyId).flatMap(colony -> trace(world, colony));

        roads.ifPresent(found -> {
            SweepState.ROADS.put(colonyId, found);
            SweepState.ROAD_CURSOR.remove(colonyId);
            VillageColonyMod.LOGGER.info("Colony {} traced its road network — {} connected path columns",
                    colonyId.toString().substring(0, 8), found.columns().size());
        });

        return roads;
    }

    /** A rede de caminhos conectados desta colônia; vazia sem calçamento perto do centro. */
    static Optional<ColonyRoads> trace(ServerWorld world, Colony colony) {
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        VillageBounds box = colony.bounds().orElse(null);
        Deque<BlockPos> frontier = new ArrayDeque<>();
        Set<Long> seen = new LinkedHashSet<>();

        for (BlockPos column : BlockPos.iterateOutwards(center.withY(0), SEED_RADIUS, 0, SEED_RADIUS)) {
            surfacePaving(world, column.getX(), column.getZ()).ifPresent(seed -> {
                if (seen.add(ColonyRoads.column(seed.getX(), seed.getZ()))) {
                    frontier.add(seed);
                }
            });
        }

        while (!frontier.isEmpty() && seen.size() < MAX_COLUMNS) {
            BlockPos at = frontier.poll();

            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos next = at.offset(side);
                long column = ColonyRoads.column(next.getX(), next.getZ());

                if (seen.contains(column) || (box != null && !box.containsColumn(next.getX(), next.getZ(), MARGIN))
                        || !world.isChunkLoaded(next)) {
                    continue;
                }

                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos step = next.up(dy);

                    if (isPaving(world, step)) {
                        seen.add(column);
                        frontier.add(step);
                        break;
                    }
                }
            }
        }

        if (seen.isEmpty()) {
            return Optional.empty();
        }

        List<Long> columns = new ArrayList<>(seen);

        return Optional.of(new ColonyRoads(colony.id(), colony.center(), columns));
    }

    private static Optional<BlockPos> surfacePaving(ServerWorld world, int x, int z) {
        if (!world.isChunkLoaded(new BlockPos(x, 0, z))) {
            return Optional.empty();
        }

        BlockPos ground = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);

        return isPaving(world, ground) ? Optional.of(ground) : Optional.empty();
    }

    private static boolean isPaving(ServerWorld world, BlockPos at) {
        return VillageRoad.isPaving(world, at) && world.getBlockState(at.up()).isReplaceable();
    }

    static void clearAll() {
        TRACED_AT.clear();
        MARKED_HEIGHTS.clear();
    }

    /**
     * A rede da vila: as linhas do grafo, para quem pergunta por onde se anda e o que está perto da rua — Regra 216. Enquanto
     * não houve releitura, o índice físico responde; ele continua sendo a memória de cada coluna de caminho.
     */
    public static Optional<ColonyRoads> of(UUID colonyId) {
        ColonyRoads network = colonyId == null ? null : SweepState.NETWORK.get(colonyId);

        return network != null ? Optional.of(network) : RoadIndex.roadsOf(colonyId);
    }

    /** ADR-007: as ruas conhecidas pelos dois lados continuam disponíveis até a releitura da vila. */
    public static int merge(Colony survivor, UUID absorbed) {
        UUID id = survivor.id();
        Set<Long> physical = new LinkedHashSet<>();
        RoadIndex.roadsOf(id).ifPresent(roads -> physical.addAll(roads.columns()));
        RoadIndex.roadsOf(absorbed).ifPresent(roads -> physical.addAll(roads.columns()));

        Set<Long> network = new LinkedHashSet<>();
        of(id).ifPresent(roads -> network.addAll(roads.columns()));
        of(absorbed).ifPresent(roads -> network.addAll(roads.columns()));

        if (!physical.isEmpty()) {
            SweepPersistence.restore(new ColonyRoads(id, survivor.center(), List.copyOf(physical)));
        }
        SweepState.ROADS.remove(absorbed);
        SweepState.ROAD_CURSOR.remove(absorbed);
        SweepState.NETWORK.remove(absorbed);
        TRACED_AT.remove(absorbed);
        Map<Long, Set<Integer>> absorbedHeights = MARKED_HEIGHTS.remove(absorbed);
        if (absorbedHeights != null) {
            Map<Long, Set<Integer>> survivorHeights = MARKED_HEIGHTS.computeIfAbsent(id, ignored -> new HashMap<>());
            absorbedHeights.forEach((column, heights) ->
                    survivorHeights.computeIfAbsent(column, ignored -> new HashSet<>()).addAll(heights));
        }
        publishColumns(id, survivor.center(), List.copyOf(network));
        return network.size();
    }

    /** O grafo publicou estas linhas. */
    public static void publish(UUID colonyId, ColonyPos from, List<Long> columns) {
        publish(colonyId, from, columns, Set.of());
    }

    /** Regra 482: preserva a altura do piso físico dos ramais com marcador para os trechos do aldeão. */
    public static void publish(UUID colonyId, ColonyPos from, List<Long> columns, Set<ColonyPos> markedFloors) {
        publishColumns(colonyId, from, columns);
        MARKED_HEIGHTS.remove(colonyId);
        if (!markedFloors.isEmpty()) {
            Map<Long, Set<Integer>> heights = new HashMap<>();
            for (ColonyPos floor : markedFloors) {
                long column = ColonyRoads.column(floor.x(), floor.z());
                heights.computeIfAbsent(column, ignored -> new HashSet<>()).add(floor.y());
            }
            MARKED_HEIGHTS.put(colonyId, heights);
        }
    }

    static Set<Integer> markedHeights(UUID colonyId, int x, int z) {
        if (!SweepState.NETWORK.containsKey(colonyId)) {
            return Set.of();
        }
        Map<Long, Set<Integer>> heights = MARKED_HEIGHTS.get(colonyId);
        return heights == null ? Set.of() : heights.getOrDefault(ColonyRoads.column(x, z), Set.of());
    }

    private static void publishColumns(UUID colonyId, ColonyPos from, List<Long> columns) {
        if (columns.isEmpty()) {
            SweepState.NETWORK.remove(colonyId);
        } else {
            SweepState.NETWORK.put(colonyId, new ColonyRoads(colonyId, from, columns));
        }
    }
}
