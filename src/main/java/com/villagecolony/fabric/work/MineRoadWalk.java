package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Regra 574: usa trechos curtos da rua quando a navegação não alcança a mina no alto de uma vez. */
final class MineRoadWalk {

    private static final int CLIMB = 8;
    private static final int JOIN = 8;
    private static final int LEG = 12;

    private MineRoadWalk() {
    }

    static boolean isHigh(BlockPos origin, BlockPos mouth) {
        return mouth.getY() - origin.getY() >= CLIMB;
    }

    /** A rua a céu aberto abaixo e ao lado do arco ainda é caminho de chegada (Regra 574). */
    static boolean onSurfaceRoad(ServerWorld world, BlockPos miner, BlockPos mouth) {
        int arrive = MineEntrance.ARRIVE;
        if (miner.getY() >= mouth.getY() - arrive
                || (Math.abs(miner.getX() - mouth.getX()) <= arrive && Math.abs(miner.getZ() - mouth.getZ()) <= arrive)
                || !world.isChunkLoaded(miner)) {
            return false;
        }
        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, miner.getX(), miner.getZ());
        if (miner.getY() < top - 1 || miner.getY() > top + 2) {
            return false;
        }
        var roads = ColonySavedData.get(world.getServer()).roadGraphs();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (roads.laidByAColony(miner.getX() + dx, miner.getZ() + dz)) {
                    return true;
                }
            }
        }
        return false;
    }

    static Optional<BlockPos> next(ServerWorld world, EntityNavigation navigation, BlockPos origin,
                                   UUID colonyId, BlockPos mouth) {
        return ColonySavedData.get(world.getServer()).roadGraphs().graph(colonyId)
                .flatMap(graph -> next(world, navigation, graph, origin, mouth));
    }

    private static Optional<BlockPos> next(ServerWorld world, EntityNavigation navigation, RoadGraph graph,
                                           BlockPos origin, BlockPos mouth) {
        Optional<BlockPos> gate = graph.nodes().stream().filter(node -> node.roles().contains(RoadGraph.Role.ENTRANCE))
                .map(node -> feet(node.position()))
                .filter(at -> Math.abs(at.getY() - mouth.getY()) <= 2 && at.isWithinDistance(mouth, JOIN))
                .min(Comparator.comparingDouble(mouth::getSquaredDistance));
        if (gate.isEmpty()) {
            return Optional.empty();
        }

        Map<BlockPos, List<BlockPos>> streets = streetsOf(graph);
        Map<BlockPos, BlockPos> towardGate = new HashMap<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        towardGate.put(gate.get(), gate.get());
        open.add(gate.get());

        while (!open.isEmpty()) {
            BlockPos current = open.removeFirst();
            for (BlockPos next : streets.getOrDefault(current, List.of())) {
                if (towardGate.putIfAbsent(next, current) == null) {
                    open.add(next);
                }
            }
        }

        List<BlockPos> entries = towardGate.keySet().stream().filter(at -> at.isWithinDistance(origin, JOIN))
                .sorted(Comparator.<BlockPos>comparingDouble(origin::getSquaredDistance).thenComparing(BlockPos::compareTo))
                .limit(3).toList();
        for (BlockPos entry : entries) {
            BlockPos at = entry;
            List<BlockPos> legs = new ArrayList<>();
            for (int step = 0; step <= LEG; step++) {
                if (!ReachMap.standable(world, at)) {
                    break;
                }
                legs.add(at);
                if (at.equals(gate.get())) {
                    break;
                }
                at = towardGate.get(at);
            }
            for (BlockPos leg : legs.reversed()) {
                if (leg.isWithinDistance(origin, 2.0)) {
                    continue;
                }
                Path path = navigation.findPathTo(leg, 0);
                if (path != null && path.reachesTarget()) {
                    return Optional.of(leg);
                }
            }
        }
        return Optional.empty();
    }

    private static Map<BlockPos, List<BlockPos>> streetsOf(RoadGraph graph) {
        Map<BlockPos, List<BlockPos>> streets = new HashMap<>();
        for (RoadGraph.Edge edge : graph.edges()) {
            if (edge.roadClass() != RoadGraph.RoadClass.PRIMARY) {
                continue;
            }
            List<ColonyPos> columns = edge.columns();
            for (int index = 1; index < columns.size(); index++) {
                BlockPos a = feet(columns.get(index - 1));
                BlockPos b = feet(columns.get(index));
                streets.computeIfAbsent(a, ignored -> new ArrayList<>()).add(b);
                streets.computeIfAbsent(b, ignored -> new ArrayList<>()).add(a);
            }
        }
        return streets;
    }

    private static BlockPos feet(ColonyPos column) {
        return MinecraftTypeAdapter.toBlockPos(column).up();
    }
}
