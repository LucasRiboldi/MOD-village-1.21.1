package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.RoadGraphStore;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.fabric.content.RoadMarkerBlock;
import com.villagecolony.fabric.integration.RoadNetwork;
import com.villagecolony.fabric.integration.SnapshotHistory;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Liga a entrada manual com passos físicos, sem pedir calçamento (ADR-065 §11). */
final class RoadMarkers {
    private static final int MAX_STEPS = 32;
    private static final int[] STEPS = {0, 1, -1};
    private static final Comparator<BlockPos> BY_POSITION = Comparator.comparingInt(BlockPos::getX)
            .thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY);

    private record Reading(RoadGraph graph, Set<ColonyPos> linked) {
    }

    private record Step(BlockPos at, Step previous, int length) {
        List<ColonyPos> path() {
            List<ColonyPos> path = new ArrayList<>(length + 1);
            for (Step step = this; step != null; step = step.previous()) {
                path.add(MinecraftTypeAdapter.toColonyPos(step.at()));
            }
            return path;
        }
    }

    private final ServerWorld world;
    private final VillageBounds bounds;
    private final WorldPathTerrain terrain;
    private final Map<BlockPos, Boolean> walkable = new HashMap<>();

    private RoadMarkers(ServerWorld world, VillageBounds bounds, WorldPathTerrain terrain) {
        this.world = world;
        this.bounds = bounds;
        this.terrain = terrain;
    }

    static Set<ColonyPos> publish(ServerWorld world, Colony colony, RoadGraphStore store, Optional<RoadGraph> base,
            Set<ColonyPos> fronts, Set<BlockPos> markers, boolean baseChanged) {
        UUID id = colony.id();
        if (markers.isEmpty() || colony.bounds().isEmpty()) {
            boolean removed = store.hasMarkers(id);
            store.publishMarkers(id, Optional.empty());
            if (baseChanged || removed) {
                publishNetwork(colony, base.orElseGet(RoadMarkers::emptyGraph), Set.of());
            }
            if (removed) {
                log(colony, 0, 0);
            }
            return Set.of();
        }
        // O piso do jogador pode servir de passagem mesmo quando o Zelador o recusa para calçar.
        WorldPathTerrain terrain = new WorldPathTerrain(world, id);
        terrain.floorAnywhereAt(fronts);
        RoadMarkers reader = new RoadMarkers(world, colony.bounds().orElseThrow(), terrain);
        Reading marked = reader.connect(base.orElseGet(RoadMarkers::emptyGraph), markers);
        if (!store.graph(id).equals(Optional.of(marked.graph()))) {
            log(colony, markers.size(), marked.linked().size());
        }
        store.publishMarkers(id, Optional.of(marked.graph()));
        publishNetwork(colony, marked.graph(), marked.linked());
        return marked.linked();
    }

    private static RoadGraph emptyGraph() {
        return new RoadGraph(List.of(), List.of());
    }

    private static void log(Colony colony, int markers, int linked) {
        SnapshotHistory.info(colony.id(), "VC_ROAD_MARKERS colony={} marked={} connectedColumns={}",
                colony.id().toString().substring(0, 8), markers, linked);
    }

    /** As arestas viram rede de passagem. Uma entrada solta ainda não faz parte da rede (Regra 216). */
    private static void publishNetwork(Colony colony, RoadGraph graph, Set<ColonyPos> markedFloors) {
        Set<Long> lines = new TreeSet<>();
        graph.edges().forEach(edge -> edge.columns().forEach(at -> lines.add(ColonyRoads.column(at.x(), at.z()))));
        RoadNetwork.publish(colony.id(), colony.center(), List.copyOf(lines), markedFloors);
    }

    /** A superfície e o mesmo alcance abaixo de cobertura usado pela leitura das ruas (Regra 231). */
    static void readColumn(ServerWorld world, BlockPos top, Set<BlockPos> markers) {
        BlockPos.Mutable at = top.mutableCopy().move(Direction.UP);
        for (int depth = 0; depth <= RoadGraphRefresh.MAX_OVERHANG; depth++, at.move(Direction.DOWN)) {
            if (world.getBlockState(at).isOf(ModContent.ROAD_MARKER)) {
                markers.add(at.toImmutable());
            }
        }
    }

    private Reading connect(RoadGraph base, Set<BlockPos> markers) {
        RoadMarkerGraph graph = new RoadMarkerGraph(base, reachableRoads(base));
        Set<ColonyPos> linked = new HashSet<>();
        List<ColonyPos> pending = new ArrayList<>();

        for (BlockPos marker : markers.stream().sorted(BY_POSITION).toList()) {
            BlockPos floor = marker.down();
            ColonyPos at = MinecraftTypeAdapter.toColonyPos(floor);
            if (!world.getBlockState(marker).isOf(ModContent.ROAD_MARKER)
                    || !walkable(floor) || (terrain.blocked(at.x(), at.z()) && !graph.connected(at))) {
                continue;
            }
            List<ColonyPos> path = find(floor, graph);
            if (path.isEmpty()) {
                pending.add(at);
            } else {
                graph.attach(path);
                linked.addAll(path);
            }
        }
        for (ColonyPos at : pending) {
            if (graph.connected(at)) {
                graph.attach(List.of(at));
                linked.add(at);
            } else {
                graph.markPending(at);
            }
        }
        return new Reading(graph.build(), Set.copyOf(linked));
    }

    /** Só alcança a rede que tem passagem física contínua até o centro, mesmo em um plano retido. */
    private Set<ColonyPos> reachableRoads(RoadGraph base) {
        Map<ColonyPos, List<ColonyPos>> neighbors = new HashMap<>();
        for (RoadGraph.Edge edge : base.edges()) {
            if (edge.roadClass() != RoadGraph.RoadClass.PRIMARY) {
                continue;
            }
            List<ColonyPos> columns = edge.columns();
            for (int i = 1; i < columns.size(); i++) {
                ColonyPos from = columns.get(i - 1);
                ColonyPos to = columns.get(i);
                BlockPos a = MinecraftTypeAdapter.toBlockPos(from);
                BlockPos b = MinecraftTypeAdapter.toBlockPos(to);
                if (walkable(a) && walkable(b) && clearanceBetween(a, b)) {
                    neighbors.computeIfAbsent(from, ignored -> new ArrayList<>()).add(to);
                    neighbors.computeIfAbsent(to, ignored -> new ArrayList<>()).add(from);
                }
            }
        }

        Set<ColonyPos> reachable = new HashSet<>();
        ArrayDeque<ColonyPos> queue = new ArrayDeque<>();
        for (RoadGraph.Node node : base.nodes()) {
            if (node.roles().contains(RoadGraph.Role.HUB) && walkable(MinecraftTypeAdapter.toBlockPos(node.position()))) {
                reachable.add(node.position());
                queue.add(node.position());
            }
        }
        while (!queue.isEmpty()) {
            for (ColonyPos neighbor : neighbors.getOrDefault(queue.remove(), List.of())) {
                if (reachable.add(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }
        return reachable;
    }

    /** Primeiro piso ligado ao centro alcançado em até 32 passos cardinais. */
    private List<ColonyPos> find(BlockPos floor, RoadMarkerGraph graph) {
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<Step> queue = new ArrayDeque<>();
        visited.add(floor);
        queue.add(new Step(floor, null, 0));

        while (!queue.isEmpty()) {
            Step step = queue.remove();
            ColonyPos current = MinecraftTypeAdapter.toColonyPos(step.at());
            if (graph.connected(current)) {
                return step.path();
            }
            if (graph.occupied(current) || step.length() == MAX_STEPS) {
                continue;
            }
            for (Direction direction : Direction.Type.HORIZONTAL) {
                BlockPos neighbor = step.at().offset(direction);
                if (!bounds.containsColumn(neighbor.getX(), neighbor.getZ())) {
                    continue;
                }
                for (int height : STEPS) {
                    BlockPos next = neighbor.up(height);
                    if (!visited.contains(next) && canStep(step.at(), next, graph)) {
                        visited.add(next);
                        queue.add(new Step(next, step, step.length() + 1));
                    }
                }
            }
        }
        return List.of();
    }

    private boolean canStep(BlockPos from, BlockPos to, RoadMarkerGraph graph) {
        if (!graph.connected(MinecraftTypeAdapter.toColonyPos(to)) && terrain.blocked(to.getX(), to.getZ())) {
            return false;
        }
        return walkable(to) && clearanceBetween(from, to);
    }

    private boolean clearanceBetween(BlockPos from, BlockPos to) {
        if (from.getY() == to.getY()) {
            return true;
        }
        BlockPos lower = from.getY() < to.getY() ? from : to;
        return clear(lower.up(3));
    }

    private boolean walkable(BlockPos floor) {
        return walkable.computeIfAbsent(floor, at -> !world.isOutOfHeightLimit(at)
                && world.isChunkLoaded(at.getX() >> 4, at.getZ() >> 4)
                && RoadMarkerBlock.supports(world, at) && clear(at.up()) && clear(at.up(2)) && dryBelow(at));
    }

    private boolean clear(BlockPos at) {
        var state = world.getBlockState(at);
        return state.getCollisionShape(world, at).isEmpty() && state.getFluidState().isEmpty()
                && !state.isIn(BlockTags.FIRE) && !state.isOf(Blocks.POWDER_SNOW);
    }

    /** A Regra 264 também vale para água embaixo de um tabuleiro suspenso. */
    private boolean dryBelow(BlockPos floor) {
        BlockPos.Mutable below = floor.mutableCopy().move(Direction.DOWN);
        while (below.getY() >= world.getBottomY()) {
            var state = world.getBlockState(below);
            if (!state.getFluidState().isEmpty()) {
                return false;
            }
            if (state.isSideSolidFullSquare(world, below, Direction.UP)) {
                return true;
            }
            below.move(Direction.DOWN);
        }
        return true;
    }
}
