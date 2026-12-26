package com.villagecolony.core.construction.model;

import com.villagecolony.core.construction.model.GradeCorridors.Room;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntBinaryOperator;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 592: entre estruturas próximas, patamares na altura das entradas e uma escada curta no meio. */
class GradeTerracesTest {

    private static final int WIDTH = 26;
    private static final int DEPTH = 9;

    /** Duas casas com {@code gap} colunas livres entre elas, ao longo do x. */
    private static List<Room> houses(int gap, int left, int right) {
        return List.of(new Room(0, 2, 4, 6, left), new Room(5 + gap, 2, 9 + gap, 6, right));
    }

    private static int[][] ground(IntBinaryOperator height) {
        int[][] grid = new int[WIDTH][DEPTH];

        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                grid[x][z] = height.applyAsInt(x, z);
            }
        }

        return grid;
    }

    private static GradePlan.Kind[][] kinds(List<Room> rooms) {
        GradePlan.Kind[][] kinds = new GradePlan.Kind[WIDTH][DEPTH];

        for (GradePlan.Kind[] row : kinds) {
            Arrays.fill(row, GradePlan.Kind.FREE);
        }
        for (Room room : rooms) {
            for (int x = room.minX(); x <= room.maxX(); x++) {
                Arrays.fill(kinds[x], room.minZ(), room.maxZ() + 1, GradePlan.Kind.OUT);
            }
        }

        return kinds;
    }

    private static int[][] settle(int[][] natural, List<Room> rooms) {
        return GradeTerraces.settle(natural, natural, kinds(rooms), new boolean[WIDTH][DEPTH],
                GradeTerraces.levels(WIDTH, DEPTH, rooms));
    }

    private static int[] row(int[][] grid, int from, int to) {
        int[] row = new int[to - from + 1];

        for (int x = from; x <= to; x++) {
            row[x - from] = grid[x][4];
        }

        return row;
    }

    @Test
    void theLumpBetweenTwoHousesOfTheSameLevelGoesFlat() {
        int[][] settled = settle(ground((x, z) -> x >= 8 && x <= 13 ? 72 : 70), houses(12, 70, 70));

        for (int x = 5; x <= 16; x++) {
            assertEquals(70, settled[x][4], "a coluna " + x + " do vão não ficou no patamar");
        }
    }

    /** A encosta que descia aos poucos vira dois patamares com os degraus juntos no meio. */
    @Test
    void theDifferenceBetweenTwoHousesBecomesAShortStairInTheMiddle() {
        int[][] natural = ground((x, z) -> 66 - Math.clamp((x - 4) / 3, 0, 4));

        assertArrayEquals(new int[] {66, 66, 66, 65, 65, 64, 63, 63, 62, 62, 62, 62},
                row(settle(natural, houses(12, 66, 62)), 5, 16));
    }

    @Test
    void theLevelIsTheOneOfTheNearestHouseAndTheLowerInTheMiddle() {
        int[][] levels = GradeTerraces.levels(WIDTH, DEPTH, houses(11, 66, 62));
        int[][] swapped = GradeTerraces.levels(WIDTH, DEPTH, houses(11, 62, 66));

        assertEquals(66, levels[9][4]);
        assertEquals(62, levels[10][4], "no meio exato vale a mais baixa");
        assertEquals(62, levels[11][4]);
        assertEquals(62, swapped[10][4], "a ordem das casas mudou o meio");
        assertEquals(66, swapped[11][4]);
        assertEquals(GradeTerraces.NONE, levels[2][4], "dentro da pegada não há patamar");
    }

    @Test
    void aGapWiderThanTheLimitHasNoTerrace() {
        int[][] twelve = GradeTerraces.levels(WIDTH, DEPTH, houses(12, 70, 70));
        int[][] thirteen = GradeTerraces.levels(WIDTH, DEPTH, houses(13, 70, 70));

        assertEquals(70, twelve[10][4]);
        assertEquals(70, twelve[5][4]);
        assertTrue(Arrays.stream(thirteen).flatMapToInt(Arrays::stream).allMatch(level -> level == GradeTerraces.NONE),
                "o vão de 13 virou patamar");
        assertTrue(Arrays.stream(GradeTerraces.levels(WIDTH, DEPTH, houses(12, 70, 70).subList(0, 1)))
                .flatMapToInt(Arrays::stream).allMatch(level -> level == GradeTerraces.NONE), "uma casa só abriu patamar");
    }

    /** Regra 556: o morro alto entre as casas perde no máximo 3 blocos por coluna, e a cova funda ganha no máximo 3. */
    @Test
    void theTerraceCutsAndFillsAtMostThreeBlocks() {
        int[][] hill = settle(ground((x, z) -> 80), houses(12, 70, 70));
        int[][] hole = settle(ground((x, z) -> 60), houses(12, 70, 70));

        for (int x = 5; x <= 16; x++) {
            assertEquals(77, hill[x][4]);
            assertEquals(63, hole[x][4]);
        }
    }

    @Test
    void theHeldColumnAsksForNoTerraceAndTheTargetPassedInDoesNotChange() {
        List<Room> rooms = houses(12, 70, 70);
        int[][] natural = ground((x, z) -> 71);
        boolean[][] held = new boolean[WIDTH][DEPTH];

        for (boolean[] row : held) {
            Arrays.fill(row, true);
        }

        int[][] settled = GradeTerraces.settle(natural, natural, kinds(rooms), held, GradeTerraces.levels(WIDTH, DEPTH, rooms));

        assertEquals(71, settled[10][4]);
        assertEquals(70, settle(natural, rooms)[10][4]);
        assertEquals(71, natural[10][4], "o alvo recebido foi mudado");
    }

    /** Regra 613: até 3 blocos em volta de cada casa, na altura dela; à mesma distância de duas, a mais baixa. */
    @Test
    void theYardIsThreeBlocksAroundEachHouse() {
        Room high = new Room(6, 3, 8, 4, 70);
        Room low = new Room(14, 3, 16, 4, 66);

        for (List<Room> rooms : List.of(List.of(high, low), List.of(low, high))) {
            int[][] yard = GradeTerraces.yard(WIDTH, DEPTH, rooms);

            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    int toHigh = GradeTerraces.distance(high, x, z);
                    int toLow = GradeTerraces.distance(low, x, z);
                    int level = Math.min(toHigh, toLow) > GradeTerraces.MOST ? GradeTerraces.NONE : toHigh < toLow ? 70 : 66;

                    assertEquals(level, yard[x][z], "coluna " + x + ", " + z);
                }
            }
        }
    }

    @Test
    void theGroundBesideTheStreetFollowsItInStepsOfOne() {
        int[][] settled = ground((x, z) -> 70);
        int[][] road = CutLimit.noAccess(WIDTH, DEPTH);
        Arrays.fill(road[10], 74);

        int[][] followed = GradeTerraces.follow(settled, kinds(List.of()), road);

        assertArrayEquals(new int[] {70, 71, 72, 73, 74, 73, 72, 71, 70}, row(followed, 6, 14));
        assertEquals(70, settled[10][4], "o alvo recebido foi mudado");
    }
}
