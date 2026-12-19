package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras 320 e 389 (ADR-057, ADR-065, modo 3): toda entrada ligada, A* com custo de terreno e ligação guardada. */
class NeighborhoodRoadsTest {

    private static final int Y = 64;

    private static final PathTerrain FLAT = terrain(Set.of());

    /** Sem crescimento: o limite fica nos próprios nós. */
    private static final int[] NO_GROWTH = {0, 0, -1, -1};

    /** Chão plano, com água (sem chão) nas colunas dadas. */
    private static PathTerrain terrain(Set<Long> water) {
        return new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return water.contains(ColonyRoads.column(x, z)) ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };
    }

    private static ColonyPos at(int x, int z) {
        return new ColonyPos(x, Y, z);
    }

    private static Set<ColonyPos> columnsOf(RoadLines.Result result) {
        return RoadRegions.columnsOf(result.graph().orElseThrow());
    }

    /** Regra 571: cada traçado conta o que deu e quantas vezes a mesma ligação voltou a ser traçada. */
    @Test
    void theBuildCountsWhichLinksAreTracedAgain() {
        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        Set<ColonyPos> fronts = Set.of(at(12, 0));
        Set<Long> everywhere = new HashSet<>();

        for (int x = -64; x <= 64; x++) {
            for (int z = -64; z <= 64; z++) {
                everywhere.add(RoadRegions.regionOf(x, z));
            }
        }

        NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, FLAT, routes, Set.of(), NO_GROWTH, 0);
        assertTrue(routes.outcome(NeighborhoodRoutes.Trace.NEW) > 0, "a primeira montagem traça ligação nova");
        assertTrue(routes.mostTraced(3).isEmpty(), "nada se repetiu ainda");

        NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, FLAT, routes, everywhere, NO_GROWTH, 0);
        assertEquals(routes.routed(), routes.outcome(NeighborhoodRoutes.Trace.SAME), "o chão não mudou: o traçado repete");
        assertTrue(routes.routed() > 0 && routes.mostTraced(1).getFirst().getValue() == 2,
                "a ligação traçada duas vezes: " + routes.mostTraced(3));

        NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, FLAT, routes, Set.of(), NO_GROWTH, 0);
        assertEquals(0, routes.outcome(NeighborhoodRoutes.Trace.SAME), "cada montagem conta do zero");
        assertEquals(2, routes.mostTraced(1).getFirst().getValue());
    }

    /** Regra 494 (jogo da 0.4.244): o Zelador tirou o calombo, e a linha guardada desce com o chão, sem refazer o traçado. */
    @Test
    void theStoredLineFollowsTheLevelledGround() {
        PathTerrain bumpy = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return OptionalInt.of(x == 5 || x == 6 ? Y + 1 : Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return z != 0;
            }
        };
        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        Set<ColonyPos> fronts = Set.of(at(12, 0));

        assertTrue(columnsOf(NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, bumpy, routes, Set.of(), NO_GROWTH, 0))
                .contains(new ColonyPos(5, Y + 1, 0)), "o teste precisa de uma linha que suba no calombo");

        Set<ColonyPos> after = columnsOf(NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, FLAT, routes, Set.of(),
                NO_GROWTH, 0));

        assertTrue(after.contains(at(5, 0)) && after.contains(at(6, 0)), "a linha ficou no ar onde o chão desceu: " + after);
    }

    @Test
    void everyEntranceGetsLinkedToTheCenter() {
        RoadLines.Result result = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(12, 0), at(0, 15), at(-10, -6)), FLAT,
                new NeighborhoodRoutes(), Set.of(), NO_GROWTH, 0);
        Set<ColonyPos> columns = columnsOf(result);

        assertTrue(result.loose().isEmpty(), "entrada sem ligação: " + result.loose());
        assertTrue(columns.containsAll(Set.of(at(12, 0), at(0, 15), at(-10, -6))), "entrada fora do grafo: " + columns);
        assertFalse(result.toPave().isEmpty(), "nada a calçar num chão sem caminho");
    }

    @Test
    void theRouteGoesAroundWaterAndPrefersTheExistingPath() {
        Set<Long> water = new HashSet<>();

        for (int z = -3; z <= 3; z++) {
            water.add(ColonyRoads.column(5, z));
        }

        List<ColonyPos> around = NeighborhoodRoads.route(at(0, 0), at(10, 0), Map.of(), terrain(water)).orElseThrow();

        assertTrue(around.stream().noneMatch(c -> water.contains(ColonyRoads.column(c.x(), c.z()))), "a ligação pisou na água");

        Map<Long, Integer> path = new java.util.HashMap<>();

        for (int x = 0; x <= 10; x++) {
            path.put(ColonyRoads.column(x, 1), Y);
        }

        List<ColonyPos> reused = NeighborhoodRoads.route(at(0, 0), at(10, 0), path, FLAT).orElseThrow();

        // Ir reto custa 10; pelo caminho a 1 bloco, 1 + 11 × 0,3 + 1 + 2 curvas ≈ 7,3.
        assertTrue(reused.stream().filter(c -> c.z() == 1).count() >= 8,
                "a ligação não reaproveitou o caminho que já existe a 1 bloco: " + reused);
    }

    @Test
    void aStoredRouteIsReusedUntilADirtySquareCrossesIt() {
        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        Set<ColonyPos> fronts = Set.of(at(30, 0));

        NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, FLAT, routes, Set.of(), NO_GROWTH, 0);
        assertEquals(1, routes.size());

        RoadLines.Result again = NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, terrain(Set.of(ColonyRoads.column(15, 0))),
                routes, Set.of(), NO_GROWTH, 0);

        assertTrue(columnsOf(again).contains(at(15, 0)), "sem quadrado sujo, a ligação guardada devia ficar como estava");

        RoadLines.Result dirty = NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, terrain(Set.of(ColonyRoads.column(15, 0))),
                routes, Set.of(RoadRegions.regionOf(15, 0)), NO_GROWTH, 0);

        assertFalse(columnsOf(dirty).contains(at(15, 0)), "com o quadrado sujo, a ligação devia desviar da água nova");
        assertSame(dirty.loose().isEmpty(), true);
    }

    @Test
    void anEntranceBeyondTheNeighborhoodReachStillGetsLinked() {
        RoadLines.Result result = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(10, 0), at(150, 0)), FLAT,
                new NeighborhoodRoutes(), Set.of(), NO_GROWTH, 0);

        assertTrue(result.loose().isEmpty(), "Regra 320: entrada a 150 blocos ficou solta: " + result.loose());
        assertTrue(columnsOf(result).contains(at(150, 0)), "Regra 320: a entrada distante não entrou no grafo");
    }
}
