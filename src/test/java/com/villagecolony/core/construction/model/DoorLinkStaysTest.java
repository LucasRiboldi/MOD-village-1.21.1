package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 453 (ADR-078): a ligação de uma entrada que ainda existe não sai do grafo. Quando a rua muda de lugar e a vez da
 * montagem acaba, a entrada sem ramal novo fica com o ramal guardado até a vez dela chegar.
 */
class DoorLinkStaysTest {

    private static final int Y = 64;

    private static final int[] WIDE = {-500, -500, 500, 500};

    /** Chão plano; as colunas de {@link #closed} ficam fechadas. */
    private final Set<Long> closed = new HashSet<>();

    private final PathTerrain flat = new PathTerrain() {
        @Override
        public OptionalInt groundY(int x, int z, int nearY) {
            return closed.contains(ColonyRoads.column(x, z)) ? OptionalInt.empty() : OptionalInt.of(Y);
        }

        @Override
        public boolean blocked(int x, int z) {
            return closed.contains(ColonyRoads.column(x, z));
        }
    };

    private static ColonyPos at(int x, int z) {
        return new ColonyPos(x, Y, z);
    }

    /** As colunas das arestas: a entrada sem aresta é nó solto, não ligada. */
    private static Set<Long> columnsOf(RoadLines.Result result) {
        Set<Long> columns = new HashSet<>();
        result.graph().orElseThrow().edges().forEach(edge -> edge.columns()
                .forEach(at -> columns.add(ColonyRoads.column(at.x(), at.z()))));
        return columns;
    }

    private RoadLines.Result build(Set<ColonyPos> fronts, NeighborhoodRoutes routes, Set<Long> dirty) {
        return NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, flat, routes, dirty, WIDE, 0, new boolean[4]);
    }

    private static int missing(Set<ColonyPos> fronts, RoadLines.Result result) {
        Set<Long> columns = columnsOf(result);
        return (int) fronts.stream().filter(front -> !columns.contains(ColonyRoads.column(front.x(), front.z()))).count();
    }

    @Test
    void aDoorKeepsItsLinkWhenTheStreetsMoveAndTheTurnRunsOut() {
        Set<ColonyPos> fronts = new HashSet<>();
        for (int i = 0; i < 24; i++) {
            fronts.add(at(5, 4 + 8 * i));
        }
        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        RoadLines.Result result = build(fronts, routes, Set.of());
        for (int read = 0; read < 6 && routes.queued() > 0; read++) {
            result = build(fronts, routes, Set.of());
        }
        assertEquals(0, routes.queued(), "a fila não andou");
        assertEquals(0, missing(fronts, result), "nem toda entrada ligou");

        // O centro fecha: as ruas nascem um bloco ao lado, e o ponto de encontro de cada ramal muda.
        closed.add(ColonyRoads.column(0, 0));
        RoadLines.Result moved = build(fronts, routes, Set.of());

        assertTrue(routes.queued() > 0, "o cenário precisa passar da vez da montagem: " + routes.queued());
        assertEquals(0, missing(fronts, moved), "entrada que existe perdeu a ligação; fila " + routes.queued());
    }
}
