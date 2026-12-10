package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ligar ao ponto mais perto (Regra 224), ler todo caminho (Regra 224) e travar o trecho que ficou (Regra 225). */
@DisplayName("Grafo estável")
class GraphStabilityTest {

    private static final int Y = 64;

    private static final PathTerrain FLAT = new PathTerrain() {
        @Override
        public OptionalInt groundY(int x, int z, int nearY) {
            return OptionalInt.of(Y);
        }

        @Override
        public boolean blocked(int x, int z) {
            return false;
        }
    };

    /** Uma parede em x=45, de cima a baixo do mapa. */
    private static final PathTerrain WALL = new PathTerrain() {
        @Override
        public OptionalInt groundY(int x, int z, int nearY) {
            return x == 45 ? OptionalInt.empty() : OptionalInt.of(Y);
        }

        @Override
        public boolean blocked(int x, int z) {
            return x == 45;
        }
    };

    private static ColonyPos at(int x, int z) {
        return new ColonyPos(x, Y, z);
    }

    private static Set<ColonyPos> corridor(int fromX, int toX, int fromZ, int toZ) {
        Set<ColonyPos> cells = new HashSet<>();

        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                cells.add(at(x, z));
            }
        }

        return cells;
    }

    private static Set<ColonyPos> lineOf(RoadGraph graph) {
        Set<ColonyPos> line = new HashSet<>();

        graph.nodes().forEach(node -> line.add(node.position()));
        graph.edges().forEach(edge -> line.addAll(edge.columns()));

        return line;
    }

    private static boolean linked(RoadGraph graph, ColonyPos at) {
        return graph.edges().stream().anyMatch(edge -> edge.from().equals(at) || edge.to().equals(at));
    }

    @Test
    @DisplayName("a coluna fica fixa só depois dos dias da trava, e recomeça ao sair da linha")
    void aColumnSettlesAfterTheDaysAndRestartsWhenItLeaves() {
        long column = ColonyRoads.column(3, 4);
        Map<Long, Long> since = RoadSettling.track(Map.of(), Set.of(column), 100);

        assertTrue(RoadSettling.settledColumns(since, 100 + RoadSettling.DAYS - 1).isEmpty(), "travou cedo");
        assertEquals(Set.of(column), RoadSettling.settledColumns(RoadSettling.track(since, Set.of(column), 105), 100 + RoadSettling.DAYS),
                "não travou no dia certo");

        Map<Long, Long> left = RoadSettling.track(since, Set.of(), 105);
        Map<Long, Long> back = RoadSettling.track(left, Set.of(column), 106);

        assertTrue(RoadSettling.settledColumns(back, 100 + RoadSettling.DAYS).isEmpty(), "a volta guardou o dia antigo");
        assertEquals(10, RoadSettling.DAYS, "a trava é de 10 dias, pedido do autor");
    }

    @Test
    @DisplayName("fora da caixa só entra o caminho que encosta no de dentro")
    void onlyThePathTouchingTheInsideEnters() {
        Set<ColonyPos> inside = corridor(0, 10, 0, 0);
        Set<ColonyPos> outside = corridor(11, 20, 0, 0);

        outside.addAll(corridor(40, 45, 0, 0));

        Set<ColonyPos> touching = RoadCells.touching(inside, outside);

        assertTrue(touching.contains(at(20, 0)), "o caminho que segue para fora ficou de fora");
        assertFalse(touching.contains(at(42, 0)), "entrou caminho solto de fora");
    }

    @Test
    @DisplayName("acima do teto, ficam os mais perto do centro")
    void aboveTheCapTheNearestStay() {
        Set<ColonyPos> cells = corridor(0, 99, 0, 0);
        Set<ColonyPos> kept = RoadCells.nearest(cells, at(0, 0), 10);

        assertEquals(10, kept.size());
        assertTrue(kept.contains(at(9, 0)) && !kept.contains(at(10, 0)), "o corte não foi pela distância: " + kept);
    }
}
