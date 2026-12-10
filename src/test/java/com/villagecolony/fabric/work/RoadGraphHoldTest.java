package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.construction.model.RoadLines;
import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 453: o grafo novo que solta uma entrada que ainda existe, por falta de vez, não troca o guardado. */
class RoadGraphHoldTest {

    private static final ColonyPos HUB = new ColonyPos(0, 64, 0);
    private static final ColonyPos DOOR = new ColonyPos(0, 64, 3);
    private static final ColonyPos OTHER = new ColonyPos(3, 64, 0);

    private static RoadGraph graph(List<ColonyPos> doors) {
        List<RoadGraph.Node> nodes = new java.util.ArrayList<>(List.of(new RoadGraph.Node(HUB, Set.of(RoadGraph.Role.HUB))));
        List<RoadGraph.Edge> edges = new java.util.ArrayList<>();
        for (ColonyPos door : doors) {
            nodes.add(new RoadGraph.Node(door, Set.of(RoadGraph.Role.ENTRANCE, RoadGraph.Role.ENDPOINT)));
            List<ColonyPos> columns = new java.util.ArrayList<>();
            for (int k = 0; k <= Math.abs(door.x()) + Math.abs(door.z()); k++) {
                columns.add(new ColonyPos(Integer.signum(door.x()) * k, 64, Integer.signum(door.z()) * k));
            }
            edges.add(new RoadGraph.Edge(HUB, door, columns, RoadGraph.RoadClass.SECONDARY));
        }
        return new RoadGraph(nodes, edges);
    }

    private static RoadLines.Result result(RoadGraph graph, List<String> loose) {
        return new RoadLines.Result(Optional.of(graph), List.of(), 0, List.of(), loose);
    }

    @Test
    void aGraphThatDropsAWaitingDoorIsHeld() {
        var stored = Optional.of(graph(List.of(DOOR, OTHER)));
        var next = result(graph(List.of(OTHER)), List.of());

        assertEquals(List.of(DOOR), RoadGraphHold.lostDoors(stored.get(), next.graph().get(), Set.of(DOOR, OTHER)));
        assertTrue(RoadGraphHold.holds(java.util.UUID.randomUUID(), stored, next, Set.of(DOOR, OTHER)), "trocou o grafo");
    }

    @Test
    void aDoorThatFailedOrIsGoneDoesNotHoldTheGraph() {
        var stored = Optional.of(graph(List.of(DOOR, OTHER)));
        var failed = result(graph(List.of(OTHER)), List.of("door@0,64,3:closed"));

        assertEquals(false, RoadGraphHold.holds(java.util.UUID.randomUUID(), stored, failed, Set.of(DOOR, OTHER)),
                "a porta sem passagem congelou o grafo");
        assertEquals(false, RoadGraphHold.holds(java.util.UUID.randomUUID(), stored, result(graph(List.of(OTHER)), List.of()),
                Set.of(OTHER)), "a porta que sumiu segurou o grafo");
    }
}
