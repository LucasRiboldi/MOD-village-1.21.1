package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 454 (G6 C do jogo da 0.4.209: "nós azuis de crescimento da vila não podem estar dentro da vila"): só a ponta de
 * crescimento, na borda da vila, é fim de braço; o braço que não passa um lago o contorna, e o que não chega à borda não
 * deixa fim solto no meio da vila.
 */
class ArmEndsAtTheTipTest {

    private static final int Y = 64;
    private static final int[] WIDE = {-500, -500, 500, 500};
    private static final int[] EDGE = {-30, -25, 40, 35};

    private final Set<Long> lake = new HashSet<>();

    private final PathTerrain terrain = new PathTerrain() {
        @Override
        public OptionalInt groundY(int x, int z, int nearY) {
            return lake.contains(ColonyRoads.column(x, z)) ? OptionalInt.empty() : OptionalInt.of(Y);
        }

        @Override
        public boolean blocked(int x, int z) {
            return lake.contains(ColonyRoads.column(x, z));
        }
    };

    private static ColonyPos at(int x, int z) {
        return new ColonyPos(x, Y, z);
    }

    private void lake(int minX, int maxX, int minZ, int maxZ) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                lake.add(ColonyRoads.column(x, z));
            }
        }
    }

    private RoadGraph graph() {
        return NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(20, 0)), terrain,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, new boolean[4], EDGE).graph().orElseThrow();
    }

    private List<ColonyPos> looseEnds() {
        return graph().nodes().stream()
                .filter(node -> node.roles().contains(RoadGraph.Role.ENDPOINT) && !node.roles().contains(RoadGraph.Role.ENTRANCE))
                .map(RoadGraph.Node::position)
                .filter(end -> end.x() > EDGE[0] && end.x() < EDGE[2] && end.z() > EDGE[1] && end.z() < EDGE[3])
                .toList();
    }

    @Test
    void theArmGoesAroundASmallLakeToTheTip() {
        lake(-6, 6, 24, 27);

        assertTrue(RoadRegions.columnsOf(graph()).stream().anyMatch(at -> at.x() == 0 && at.z() == 36),
                "o braço sul não contornou o lago até a ponta");
        assertEquals(List.of(), looseEnds(), "o braço sul parou antes do lago");
    }

    @Test
    void anArmThatCannotReachTheEdgeLeavesNoLooseEndInside() {
        lake(-60, 60, 24, 27);

        List<ColonyPos> ends = looseEnds();
        assertTrue(ends.isEmpty(), "fim de braço solto dentro da vila: " + ends);
    }
}
