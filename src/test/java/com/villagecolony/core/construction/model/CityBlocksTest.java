package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Os quarteirões: que rua paralela nasce, até onde, a fila das ligações e o ramal casa–mina (Regras 386, 388 e 442). */
class CityBlocksTest {

    private static final int Y = 64;
    private static final ColonyPos HUB = new ColonyPos(100, Y, -50);
    private static final int[] WIDE = {-500, -500, 500, 500};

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

    private static ColonyPos from(int dx, int dz) {
        return new ColonyPos(HUB.x() + dx, Y, HUB.z() + dz);
    }

    private static Map<List<Integer>, int[]> plan(int[] need, ColonyPos... fronts) {
        return CityStreets.parallelsFor(HUB, List.of(fronts), need);
    }

    private static void assertOneParallel(int axis, int offset, int[] span, int[] need, ColonyPos... fronts) {
        int[] seen = new int[4];
        Map<List<Integer>, int[]> lines = plan(seen, fronts);

        assertEquals(Set.of(List.of(axis, offset)), lines.keySet());
        assertArrayEquals(span, lines.get(List.of(axis, offset)));
        assertArrayEquals(need, seen, "comprimento pedido a leste, oeste, sul e norte");
    }

    @Test
    void aHouseFarFromTheArmsOpensTheNearestGridLine() {
        assertOneParallel(0, 24, new int[] {0, 40}, new int[] {0, 0, 24, 0}, from(40, 26));
        assertOneParallel(0, -24, new int[] {-40, 0}, new int[] {0, 0, 0, 24}, from(-40, -26));
        assertOneParallel(1, 24, new int[] {0, 40}, new int[] {24, 0, 0, 0}, from(26, 40));
        assertOneParallel(1, -24, new int[] {-40, 0}, new int[] {0, 24, 0, 0}, from(-26, -40));
        assertOneParallel(0, 48, new int[] {0, 60}, new int[] {0, 0, 48, 0}, from(60, 50));
    }

    @Test
    void inATieTheStreetRunsAlongTheX() {
        assertOneParallel(0, 24, new int[] {0, 22}, new int[] {0, 0, 24, 0}, from(22, 22));
    }

    /** A 12 blocos do braço a casa ainda liga direto nele; a 13, nasce a rua paralela. */
    @Test
    void halfABlockIsTheLongestSpur() {
        int[] need = new int[4];

        assertTrue(plan(need, from(40, 12)).isEmpty());
        assertArrayEquals(new int[] {40, 0, 0, 0}, need);
        assertOneParallel(1, 48, new int[] {0, 13}, new int[] {48, 0, 0, 0}, from(40, 13));
    }

    @Test
    void theNextHouseUsesTheStreetThatAlreadyExists() {
        assertOneParallel(0, 24, new int[] {-50, 40}, new int[] {0, 0, 24, 0}, from(40, 26), from(-50, 31));
        assertOneParallel(1, 24, new int[] {-50, 40}, new int[] {24, 0, 0, 0}, from(26, 40), from(31, -50));
    }

    @Test
    void aHouseNearerToTheArmDoesNotStretchTheParallel() {
        int[] need = new int[4];
        Map<List<Integer>, int[]> lines = plan(need, from(40, 26), from(60, 12));

        assertArrayEquals(new int[] {0, 40}, lines.get(List.of(0, 24)), "a 12 da paralela e a 12 do braço, fica o braço");
        assertArrayEquals(new int[] {60, 0, 24, 0}, need);
    }

    @Test
    void theHouseOnTheCenterAsksForNothing() {
        int[] need = new int[4];

        assertTrue(plan(need, HUB).isEmpty());
        assertArrayEquals(new int[4], need);
        assertEquals(-1, CityStreets.sideOf(0, 0));
    }

    private static ColonyPos at(int x, int z) {
        return new ColonyPos(x, Y, z);
    }

    private static Set<ColonyPos> columnsOf(RoadLines.Result result) {
        return RoadRegions.columnsOf(result.graph().orElseThrow());
    }

    private static RoadLines.Result build(Set<ColonyPos> fronts, NeighborhoodRoutes routes, Set<Long> dirty,
                                          PathTerrain terrain, MineHomeWay.Ends way) {
        return NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, terrain, routes, dirty, WIDE, 0, new boolean[4], null,
                Optional.ofNullable(way));
    }

    /** Cada montagem traça 16 ligações; as outras esperam, e a entrada que espera não é entrada solta. */
    @Test
    void theLinksBeyondTheTurnWaitInTheQueue() {
        Set<ColonyPos> fronts = new HashSet<>();

        for (int x = 4; x <= 80; x += 4) {
            fronts.add(at(x, 3));
        }

        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        RoadLines.Result first = build(fronts, routes, Set.of(), FLAT, null);

        assertEquals(NeighborhoodRoads.ROUTES_PER_BUILD, routes.size());
        assertEquals(8, routes.queued(), "4 braços e 20 ramais, com 16 por montagem");
        assertTrue(first.loose().isEmpty(), "a entrada na fila não é solta: " + first.loose());

        RoadLines.Result second = build(fronts, routes, Set.of(), FLAT, null);

        assertEquals(0, routes.queued());
        assertTrue(columnsOf(second).containsAll(fronts), "a segunda montagem liga o resto");
    }

    /** A casa a 10 blocos a leste da mina: sem o ramal, cada uma desce ao braço; com ele, as duas se ligam em reta. */
    @Test
    void theMinersHouseIsLinkedToTheMine() {
        ColonyPos house = at(20, 9);
        ColonyPos gate = at(30, 9);
        Set<ColonyPos> fronts = Set.of(house, gate);
        MineHomeWay.Ends way = new MineHomeWay.Ends(house, gate);

        assertFalse(columnsOf(build(fronts, new NeighborhoodRoutes(), Set.of(), FLAT, null)).contains(at(25, 9)));

        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        Set<ColonyPos> columns = columnsOf(build(fronts, routes, Set.of(), FLAT, way));

        for (int x = 20; x <= 30; x++) {
            assertTrue(columns.contains(at(x, 9)), "Regra 386: o ramal casa–mina falta em x=" + x + ": " + columns);
        }
        assertTrue(routes.links().containsKey(List.of(ColonyRoads.column(20, 9), ColonyRoads.column(30, 9))));
    }

    @Test
    void theWayIsIgnoredWhenOneEndIsNoEntranceOrBothAreTheSame() {
        ColonyPos house = at(20, 9);
        Set<ColonyPos> fronts = Set.of(house, at(30, 9));
        Set<ColonyPos> plain = columnsOf(build(fronts, new NeighborhoodRoutes(), Set.of(), FLAT, null));

        for (MineHomeWay.Ends way : List.of(new MineHomeWay.Ends(house, at(26, 9)), new MineHomeWay.Ends(at(26, 9), house),
                new MineHomeWay.Ends(house, house))) {
            NeighborhoodRoutes routes = new NeighborhoodRoutes();

            assertEquals(plain, columnsOf(build(fronts, routes, Set.of(), FLAT, way)), way.toString());
            assertEquals(6, routes.size(), "4 braços e 2 ramais: " + way);
        }
    }

    /** A casa cercada por água de todo lado, menos o da mina, só entra na malha pelo ramal casa–mina. */
    @Test
    void theHouseThatCannotReachTheStreetJoinsThroughTheMine() {
        ColonyPos house = at(60, 40);
        ColonyPos gate = at(60, 6);
        PathTerrain island = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                boolean corridor = x == 60 && z >= 1 && z <= 40;

                return z >= 1 && !corridor ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };

        for (MineHomeWay.Ends way : List.of(new MineHomeWay.Ends(house, gate), new MineHomeWay.Ends(gate, house))) {
            NeighborhoodRoutes routes = new NeighborhoodRoutes();
            RoadLines.Result result = build(Set.of(house, gate), routes, Set.of(), island, way);

            assertTrue(columnsOf(result).containsAll(Set.of(house, gate)), "Regra 386: " + result.loose());
        }
    }

    @Test
    void aFailedLinkSaysWhyTheDoorIsLoose() {
        PathTerrain moat = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return Math.max(Math.abs(x - 20), Math.abs(z - 20)) == 2 ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };
        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        RoadLines.Result result = build(Set.of(at(20, 20), at(30, 0)), routes, Set.of(), moat, null);

        assertEquals(List.of("door@20,64,20:closed"), result.loose());
        assertTrue(columnsOf(result).contains(at(30, 0)));
    }

    /** Três montagens iguais travam a ligação; com o caminho no chão, ela conta como calçada (Regra 388). */
    @Test
    void theLinkIsPavedWhenEveryColumnOfItIsAPath() {
        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        Set<ColonyPos> fronts = Set.of(at(6, 0));

        for (int read = 0; read < RoadStability.READS; read++) {
            build(fronts, routes, Set.of(), FLAT, null);
        }

        List<Long> arm = List.of(ColonyRoads.column(0, 0), ColonyRoads.column(7, 0));

        assertEquals(RoadEdgeState.LOCKED, routes.links().get(arm).state());

        List<ColonyPos> path = new ArrayList<>(routes.links().get(arm).columns());

        path.removeLast();
        NeighborhoodRoads.build(Set.copyOf(path), at(0, 0), fronts, FLAT, routes, Set.of(), WIDE, 0, new boolean[4]);
        assertEquals(RoadEdgeState.LOCKED, routes.links().get(arm).state(), "falta calçar a última coluna");

        NeighborhoodRoads.build(Set.copyOf(routes.links().get(arm).columns()), at(0, 0), fronts, FLAT, routes, Set.of(), WIDE,
                0, new boolean[4]);
        assertEquals(RoadEdgeState.PAVED, routes.links().get(arm).state());
    }

    /** Uma vila longe da origem do mundo, com a borda a distâncias diferentes de cada lado (Regra 444). */
    @Test
    void theTipsFollowTheEdgeOfAVillageAnywhereInTheWorld() {
        int[] edge = {HUB.x() - 30, HUB.z() - 25, HUB.x() + 40, HUB.z() + 35};
        Set<Long> closed = Set.of(ColonyRoads.column(HUB.x() + 41, HUB.z()), ColonyRoads.column(HUB.x(), HUB.z() + 36));
        PathTerrain terrain = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return blocked(x, z) ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return closed.contains(ColonyRoads.column(x, z));
            }
        };

        assertEquals(Set.of(from(41, 0), from(-31, 0), from(0, 36), from(0, -26)), tipsOf(edge, FLAT));
        assertEquals(Set.of(from(41, -1), from(-31, 0), from(-1, 36), from(0, -26)), tipsOf(edge, terrain),
                "a ponta fechada desvia um bloco, sem recuar para dentro da vila");
    }

    private static Set<ColonyPos> tipsOf(int[] edge, PathTerrain terrain) {
        Set<ColonyPos> tips = new HashSet<>();

        NeighborhoodRoads.build(Set.of(), HUB, Set.of(from(20, 0)), terrain, new NeighborhoodRoutes(), Set.of(), WIDE, 0,
                new boolean[4], edge).graph().orElseThrow().nodes().stream()
                .filter(node -> node.roles().contains(RoadGraph.Role.ENDPOINT)).forEach(node -> tips.add(node.position()));
        return tips;
    }
}
