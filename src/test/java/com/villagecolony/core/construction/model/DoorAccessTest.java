package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 617: a porta sem caminho a pé é achada, e só o chão que a liga à rua passa na frente. */
class DoorAccessTest {

    private static final int DEPTH = 5;

    private static int[][] rows(int... heights) {
        int[][] grid = new int[heights.length][DEPTH];

        for (int x = 0; x < heights.length; x++) {
            java.util.Arrays.fill(grid[x], heights[x]);
        }

        return grid;
    }

    private static boolean[][] all(int width) {
        boolean[][] grid = new boolean[width][DEPTH];

        for (boolean[] row : grid) {
            java.util.Arrays.fill(row, true);
        }

        return grid;
    }

    private static boolean[][] only(int width, int x, int z) {
        boolean[][] grid = new boolean[width][DEPTH];
        grid[x][z] = true;

        return grid;
    }

    private static DoorAccess.Reading read(int[][] today, int[][] target, boolean[][] walked) {
        return new DoorAccess(today, target, walked, all(today.length)).read(only(today.length, 0, 2), only(today.length, today.length - 1, 2));
    }

    @Test
    void aDoorReachedInStepsOfOneIsOpen() {
        int[][] stairs = rows(0, 1, 2, 3);

        assertTrue(read(stairs, stairs, all(4)).closed().isEmpty());
    }

    @Test
    void theWayToAClosedDoorComesFirstWithWhatItNeedsBeside() {
        DoorAccess.Reading reading = read(rows(0, 0, 3, 3, 3), rows(0, 0, 1, 2, 3), all(5));

        assertEquals(1, reading.closed().size());
        assertArrayEquals(new int[] {4, 2}, reading.closed().getFirst());
        assertTrue(reading.isFirst(2, 2) && reading.isFirst(3, 2), "a escada inteira passa na frente");
        assertTrue(reading.isFirst(2, 1) && reading.isFirst(2, 3), "a coluna que desce 2 leva as do lado");
        assertFalse(reading.isFirst(2, 0) || reading.isFirst(3, 0), "o resto do morro espera a vez dele");
    }

    @Test
    void aDoorBehindWaterStaysClosedWithoutAWay() {
        boolean[][] walked = all(4);
        walked[2] = new boolean[DEPTH];

        DoorAccess.Reading reading = read(rows(0, 0, 0, 0), rows(0, 0, 0, 0), walked);

        assertEquals(1, reading.closed().size());
        for (int x = 0; x < 4; x++) {
            for (int z = 0; z < DEPTH; z++) {
                assertFalse(reading.isFirst(x, z), "sem ligação possível nada passa na frente");
            }
        }
    }

    /** Regra 652: chega-se à frente, mas dela não se sobe à porta. */
    @Test
    void aSunkFrontIsClosedEvenWhenItIsReached() {
        DoorAccess access = new DoorAccess(rows(0, 0, 0), rows(0, 1, 2), all(3), all(3));
        DoorAccess.Reading reading = access.read(only(3, 0, 2), only(3, 2, 2), only(3, 2, 2));

        assertEquals(1, reading.closed().size());
        assertTrue(reading.isFirst(2, 2) && reading.isFirst(1, 2), "o aterro da porta e a rampa dela vêm primeiro");
    }

    @Test
    void withoutAnyStreetNoDoorCounts() {
        DoorAccess access = new DoorAccess(rows(0, 5), rows(0, 5), all(2), all(2));

        assertTrue(access.read(new boolean[2][DEPTH], only(2, 1, 2)).closed().isEmpty());
    }
}
