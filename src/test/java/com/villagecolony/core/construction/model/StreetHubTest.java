package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Onde a rua nasce e quais pontas soltas saem do grafo (Regras 436 e 454). */
class StreetHubTest {

    private static final ColonyPos BELL = new ColonyPos(100, 64, -40);

    private static long column(int x, int z) {
        return ColonyRoads.column(x, z);
    }

    /** Só estas colunas, contadas do sino, têm chão; a altura diz qual foi achada. */
    private static ColonyPos hubWithGroundAt(int[]... offsets) {
        Map<Long, Integer> ground = new HashMap<>();

        for (int i = 0; i < offsets.length; i++) {
            ground.put(column(BELL.x() + offsets[i][0], BELL.z() + offsets[i][1]), 60 + i);
        }

        return NeighborhoodRoads.hubOf(BELL, Map.of(), new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                Integer y = ground.get(column(x, z));

                return y == null ? OptionalInt.empty() : OptionalInt.of(y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        });
    }

    @Test
    void theStreetStartsAtTheBellWhenItHasGround() {
        assertEquals(new ColonyPos(100, 60, -40), hubWithGroundAt(new int[] {0, 0}, new int[] {1, 0}));
    }

    @Test
    void theNearestRingWinsAndInsideItTheStraightNeighbour() {
        assertEquals(new ColonyPos(102, 61, -39), hubWithGroundAt(new int[] {3, 0}, new int[] {2, 1}));
        assertEquals(new ColonyPos(100, 61, -38), hubWithGroundAt(new int[] {-2, -2}, new int[] {0, 2}, new int[] {2, 2}));
        assertEquals(new ColonyPos(98, 61, -40), hubWithGroundAt(new int[] {-2, -1}, new int[] {-2, 0}, new int[] {1, 2}));
        assertEquals(new ColonyPos(101, 61, -42), hubWithGroundAt(new int[] {-2, 2}, new int[] {1, -2}, new int[] {2, 2}));
    }

    @Test
    void inATieTheFirstColumnFromTheWestStays() {
        assertEquals(new ColonyPos(97, 60, -40), hubWithGroundAt(new int[] {-3, 0}, new int[] {3, 0}, new int[] {0, 3}));
    }

    @Test
    void theSearchStopsEightBlocksAway() {
        assertEquals(new ColonyPos(92, 60, -32), hubWithGroundAt(new int[] {-8, 8}));
        assertEquals(new ColonyPos(108, 60, -48), hubWithGroundAt(new int[] {8, -8}));
        assertEquals(BELL, hubWithGroundAt(new int[] {9, 0}), "sem chão perto, fica o próprio sino");
    }

    private static Map<Long, Integer> line(int fromX, int fromZ, int toX, int toZ) {
        Map<Long, Integer> columns = new HashMap<>();

        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                columns.put(column(x, z), 64);
            }
        }
        return columns;
    }

    private static Map<Long, Integer> joined(Map<Long, Integer> a, Map<Long, Integer> b) {
        Map<Long, Integer> both = new HashMap<>(a);

        both.putAll(b);
        return both;
    }

    @Test
    void theLooseEndGoesBackToTheFirstCrossing() {
        Map<Long, Integer> street = line(0, 0, 10, 0);
        Map<Long, Integer> south = joined(street, line(5, 1, 5, 6));
        Map<Long, Integer> north = joined(street, line(5, -6, 5, -1));
        Set<Long> keep = Set.of(column(0, 0), column(10, 0));

        NeighborhoodRoads.withoutLooseEnds(south, keep, column(0, 0));
        NeighborhoodRoads.withoutLooseEnds(north, keep, column(0, 0));
        assertEquals(street, south);
        assertEquals(street, north);
    }

    @Test
    void theEntranceAndTheTipHoldTheirLine() {
        Map<Long, Integer> street = joined(line(0, 0, 10, 0), line(5, 1, 5, 6));
        Map<Long, Integer> all = new HashMap<>(street);

        NeighborhoodRoads.withoutLooseEnds(street, Set.of(column(0, 0), column(10, 0), column(5, 6)), column(0, 0));
        assertEquals(all, street);
    }

    /** O centro é fim de linha e fica, menos quando é um toco de um bloco ao lado de um cruzamento, de qualquer lado. */
    @Test
    void theCenterLeavesOnlyWhenItIsAStubBesideACrossing() {
        for (int[] side : CityStreets.SIDES) {
            Map<Long, Integer> crossing = new HashMap<>();
            int x = side[0];
            int z = side[1];

            crossing.put(column(0, 0), 64);
            for (int far = 1; far <= 4; far++) {
                crossing.put(column(x * far, z * far), 64);
                crossing.put(column(x + z * far, z + x * far), 64);
                crossing.put(column(x - z * far, z - x * far), 64);
            }

            Set<Long> keep = Set.of(column(x * 4, z * 4), column(x + z * 4, z + x * 4), column(x - z * 4, z - x * 4));
            Map<Long, Integer> expected = new HashMap<>(crossing);

            expected.remove(column(0, 0));
            NeighborhoodRoads.withoutLooseEnds(crossing, keep, column(0, 0));
            assertEquals(expected, crossing, "o toco do centro ficou, com o cruzamento em " + x + "," + z);
        }

        Map<Long, Integer> street = line(0, 0, 10, 0);

        NeighborhoodRoads.withoutLooseEnds(street, Set.of(column(10, 0)), column(0, 0));
        assertEquals(line(0, 0, 10, 0), street, "o centro no fim da rua fica");
    }
}
