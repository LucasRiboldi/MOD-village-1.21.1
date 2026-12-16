package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O grafo que a vila publica: o nó central, as entradas e o que falta calçar (Regras 214 e 437). */
class RoadLinesGraphTest {

    private static final int Y = 64;

    private static ColonyPos at(int x, int z) {
        return new ColonyPos(x, Y, z);
    }

    private static long column(int x, int z) {
        return ColonyRoads.column(x, z);
    }

    private static Map<Long, Integer> line(int fromX, int fromZ, int toX, int toZ) {
        Map<Long, Integer> columns = new HashMap<>();

        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                columns.put(column(x, z), Y);
            }
        }
        return columns;
    }

    /** Uma rua em z = 0, de x -10 a 10, com um ramal que sobe de {@code x}. */
    private static Map<Long, Integer> streetWithABranchAt(int x) {
        Map<Long, Integer> columns = line(-10, 0, 10, 0);

        columns.putAll(line(x, 1, x, 8));
        return columns;
    }

    private static ColonyPos hubOf(RoadGraph graph) {
        List<ColonyPos> hubs = graph.nodes().stream().filter(node -> node.roles().contains(RoadGraph.Role.HUB))
                .map(RoadGraph.Node::position).toList();

        assertEquals(1, hubs.size(), "a vila tem um centro só: " + hubs);
        return hubs.getFirst();
    }

    private static ColonyPos hubOf(Map<Long, Integer> columns, ColonyPos center) {
        return hubOf(RoadLinesGraph.of(columns, Map.of(), center, Set.of()));
    }

    @Test
    void aCrossingUpToThreeBlocksAwayBecomesTheCenter() {
        assertEquals(at(3, 0), hubOf(streetWithABranchAt(3), at(0, 0)));
        assertEquals(at(-3, 0), hubOf(streetWithABranchAt(-3), at(0, 0)));
        assertEquals(at(0, 0), hubOf(streetWithABranchAt(4), at(0, 0)), "a 4 blocos o cruzamento é outro nó");
    }

    @Test
    void theDistanceToTheCrossingCountsBothAxes() {
        Map<Long, Integer> columns = line(0, -10, 0, 10);

        columns.putAll(line(1, 3, 8, 3));
        assertEquals(at(0, 3), hubOf(columns, at(0, 0)));

        Map<Long, Integer> farther = line(0, -10, 0, 10);

        farther.putAll(line(1, -4, 8, -4));
        assertEquals(at(0, 0), hubOf(farther, at(0, 0)));
    }

    @Test
    void theNearestCrossingWins() {
        Map<Long, Integer> columns = streetWithABranchAt(-3);

        columns.putAll(line(2, 1, 2, 8));
        assertEquals(at(2, 0), hubOf(columns, at(0, 0)));
    }

    @Test
    void theCenterIsTheColumnOfTheNetworkNearestToTheBell() {
        assertEquals(at(4, 0), hubOf(line(-10, 0, 10, 0), at(4, 5)));
        assertEquals(at(0, -4), hubOf(line(0, -10, 0, 10), at(6, -4)));
    }

    @Test
    void anEntranceIsANodeEvenBeforeItsLinkExists() {
        Map<Long, Integer> columns = line(0, 0, 10, 0);
        RoadGraph graph = RoadLinesGraph.of(columns, Map.of(column(5, 0), Y, column(20, 20), Y), at(0, 0),
                Set.of(column(5, 0), column(20, 20)));
        Set<ColonyPos> entrances = new java.util.HashSet<>();

        graph.nodes().stream().filter(node -> node.roles().contains(RoadGraph.Role.ENTRANCE))
                .forEach(node -> entrances.add(node.position()));

        assertEquals(Set.of(at(5, 0), at(20, 20)), entrances);
    }

    @Test
    void theEntranceWithoutALinkIsNeverTheCenter() {
        Map<Long, Integer> columns = line(5, 0, 15, 0);

        assertEquals(at(5, 0), hubOf(RoadLinesGraph.of(columns, Map.of(column(0, 0), Y), at(0, 0), Set.of(column(0, 0)))));
    }

    @Test
    void theDegreeCountsTheFourNeighbours() {
        Map<Long, Integer> cross = line(-2, 0, 2, 0);

        cross.putAll(line(0, -2, 0, 2));
        assertEquals(4, RoadLines.cardinalDegree(cross, 0, 0));
        assertEquals(2, RoadLines.cardinalDegree(cross, 1, 0));
        assertEquals(1, RoadLines.cardinalDegree(cross, 2, 0));
        assertEquals(2, RoadLines.cardinalDegree(cross, 1, 1));
        assertEquals(0, RoadLines.cardinalDegree(cross, 9, 9));
    }

    private static final PathTerrain SQUARE_AT_TWO = new PathTerrain() {
        @Override
        public OptionalInt groundY(int x, int z, int nearY) {
            return OptionalInt.of(Y);
        }

        @Override
        public boolean blocked(int x, int z) {
            return false;
        }

        @Override
        public boolean takesPaving(int x, int z) {
            return x != 2 || z != 0;
        }
    };

    @Test
    void whatIsMissingIsPavedInWalkingOrder() {
        Map<Long, Integer> columns = line(0, 0, 6, 0);

        columns.put(column(6, 0), Y + 1);
        List<PathStep> steps = RoadLines.toPave(columns, Map.of(column(6, 1), Y), Map.of(column(4, 0), Y), SQUARE_AT_TWO);

        assertEquals(List.of("0,64,0", "1,64,0", "3,64,0", "5,64,0", "6,65,0", "6,64,1"),
                steps.stream().map(step -> step.x() + "," + step.floorY() + "," + step.z()).toList(),
                "sem a praça em x = 2 nem o caminho que já existe em x = 4");
    }

    @Test
    void theNextBlockToPaveIsTheNearestOnBothAxes() {
        Map<Long, Integer> columns = new HashMap<>();

        columns.put(column(-5, 0), Y);
        columns.put(column(-4, 7), Y);
        columns.put(column(-1, 0), Y);
        columns.put(column(-1, 5), Y);
        List<PathStep> steps = RoadLines.toPave(columns, Map.of(), Map.of(), SQUARE_AT_TWO);

        assertEquals(List.of("-5,0", "-1,0", "-1,5", "-4,7"), steps.stream().map(step -> step.x() + "," + step.z()).toList());
        assertTrue(RoadLines.toPave(Map.of(), Map.of(), Map.of(), SQUARE_AT_TWO).isEmpty());
        assertFalse(steps.isEmpty());
    }
}
