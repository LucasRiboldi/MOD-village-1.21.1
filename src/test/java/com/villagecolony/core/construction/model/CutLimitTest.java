package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 556: nenhum corte passa da altura do terreno em volta, menos o acesso às estruturas. */
class CutLimitTest {

    private static final int SIDE = 30;

    private static int[][] flat(int y) {
        int[][] grid = new int[SIDE][SIDE];

        for (int[] row : grid) {
            Arrays.fill(row, y);
        }

        return grid;
    }

    private static boolean[][] ground() {
        boolean[][] ground = new boolean[SIDE][SIDE];

        for (boolean[] row : ground) {
            Arrays.fill(row, true);
        }

        return ground;
    }

    /** A rampa de degrau 1 que desce até a ravina, como os nivelamentos pediam no jogo da 0.4.273. */
    private static int[][] rampTo(int bottom, int top, int from, int to) {
        int[][] target = flat(top);

        for (int x = 0; x < SIDE; x++) {
            int away = Math.max(0, Math.max(from - x, x - to));
            Arrays.fill(target[x], Math.min(top, bottom + away));
        }

        return target;
    }

    @Test
    void aRavineDoesNotPullTheVillageGroundDown() {
        int[][] natural = flat(65);

        for (int x = 13; x <= 16; x++) {
            Arrays.fill(natural[x], 46);
        }

        int[][] target = rampTo(46, 65, 13, 16);

        CutLimit.apply(natural, target, ground(), CutLimit.noAccess(SIDE, SIDE));

        assertArrayEquals(natural, target);
    }

    @Test
    void levellingEveryDayNeverDigsTheGroundAroundTheRavine() {
        int[][] natural = flat(65);

        for (int x = 13; x <= 16; x++) {
            Arrays.fill(natural[x], 46);
        }

        for (int day = 0; day < 50; day++) {
            int[][] target = rampTo(46, 65, 13, 16);

            CutLimit.apply(natural, target, ground(), CutLimit.noAccess(SIDE, SIDE));
            natural = target;
        }

        assertEquals(65, natural[12][15]);
        assertEquals(65, natural[17][15]);
        assertEquals(65, natural[25][15]);
    }

    @Test
    void aMoundStillComesDownToTheGroundAroundButNotBelow() {
        int[][] natural = flat(65);
        int[][] target = flat(65);

        for (int x = 14; x <= 17; x++) {
            Arrays.fill(natural[x], 12, 16, 70);
            Arrays.fill(target[x], 12, 16, x == 14 ? 60 : 65);
        }

        CutLimit.apply(natural, target, ground(), CutLimit.noAccess(SIDE, SIDE));

        assertArrayEquals(flat(65), target);
    }

    @Test
    void theAccessToAStructureStillCutsTheHill() {
        int[][] natural = flat(70);
        int[][] target = rampTo(65, 70, 0, 2);
        int[][] wanted = rampTo(65, 70, 0, 2);
        GradePlan.Kind[][] kinds = new GradePlan.Kind[SIDE][SIDE];
        int[][] seeds = CutLimit.noAccess(SIDE, SIDE);

        for (GradePlan.Kind[] row : kinds) {
            Arrays.fill(row, GradePlan.Kind.FREE);
        }

        for (int x = 0; x <= 2; x++) {
            Arrays.fill(seeds[x], 65);
        }

        CutLimit.apply(natural, target, ground(), CutLimit.access(seeds, kinds));

        assertArrayEquals(wanted, target);
    }

    /** Regra 297: o paredão sobre terreno baixo e largo continua a virar encosta. */
    @Test
    void aCliffOverWideLowLandStillBecomesASlope() {
        int[][] natural = flat(70);

        for (int x = 0; x < 15; x++) {
            Arrays.fill(natural[x], 64);
        }

        int[][] target = rampTo(64, 70, 0, 14);
        int[][] wanted = rampTo(64, 70, 0, 14);

        CutLimit.apply(natural, target, ground(), CutLimit.noAccess(SIDE, SIDE));

        assertArrayEquals(wanted, target);
    }

    @Test
    void aRefusedCutOfOneBlockLeavesTheGroundWhereItIs() {
        int[][] natural = flat(65);
        int[][] target = flat(40);

        natural[15][15] = 66;
        natural[20][20] = 68;

        CutLimit.apply(natural, target, ground(), CutLimit.noAccess(SIDE, SIDE));

        assertEquals(66, target[15][15]);
        assertEquals(65, target[20][20]);
        assertEquals(65, target[5][5]);
    }

    /** Duas colunas baixas na ponta: a coluna alta a {@link CutLimit#RADIUS} blocos as vê, a de um bloco além não. */
    @Test
    void theGroundAroundStopsAtTheWindow() {
        assertEquals(60, highColumnAfterTheLimit(CutLimit.RADIUS));
        assertEquals(70, highColumnAfterTheLimit(CutLimit.RADIUS + 1));
    }

    private static int highColumnAfterTheLimit(int x) {
        int[][] natural = new int[x + 1][1];
        int[][] target = new int[x + 1][1];
        boolean[][] ground = new boolean[x + 1][1];

        natural[0][0] = 60;
        natural[1][0] = 60;
        natural[x][0] = 70;
        ground[0][0] = true;
        ground[1][0] = true;
        ground[x][0] = true;

        CutLimit.apply(natural, target, ground, CutLimit.noAccess(x + 1, 1));

        return target[x][0];
    }

    @Test
    void fillingIsNotLimited() {
        int[][] natural = flat(60);
        int[][] target = flat(65);

        CutLimit.apply(natural, target, ground(), CutLimit.noAccess(SIDE, SIDE));

        assertArrayEquals(flat(65), target);
    }

    @Test
    void whatIsNotGroundDoesNotCountAsTheGroundAround() {
        int[][] natural = flat(50);
        int[][] target = flat(50);
        boolean[][] ground = new boolean[SIDE][SIDE];

        natural[10][10] = 65;
        natural[11][10] = 65;
        ground[10][10] = true;
        ground[11][10] = true;

        CutLimit.apply(natural, target, ground, CutLimit.noAccess(SIDE, SIDE));

        assertEquals(65, target[10][10]);
        assertEquals(50, target[12][10]);
    }
}
