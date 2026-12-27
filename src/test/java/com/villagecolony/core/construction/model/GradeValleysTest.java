package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 598: longe das casas o vale fica como é; só o buraco pequeno e o aterro de 1 bloco passam. */
class GradeValleysTest {

    private static final int N = 12;

    @Test
    void theFarValleyKeepsItsGround() {
        int[][] natural = row(70, 70, 70, 60, 60, 60, 60, 60, 60, 60, 60, 60);
        int[][] target = row(70, 70, 70, 69, 68, 67, 66, 65, 64, 63, 62, 61);

        assertArrayEquals(row(70, 70, 70, 60, 60, 60, 60, 60, 60, 60, 60, 61),
                GradeValleys.leave(target, natural, free(), new boolean[1][N], new boolean[1][N]));
    }

    @Test
    void nearAHouseTheRampStartsFromTheValleyFloor() {
        int[][] natural = row(70, 60, 60, 60, 60, 60, 60, 60, 60, 60, 60, 60);
        int[][] target = row(70, 69, 68, 67, 66, 65, 64, 63, 62, 62, 62, 62);
        boolean[][] near = new boolean[1][N];

        for (int z = 0; z <= 6; z++) {
            near[0][z] = true;
        }

        int[][] left = GradeValleys.leave(target, natural, free(), near, new boolean[1][N]);

        assertEquals(60, left[0][7]);
        assertEquals(61, left[0][6], "o aterro perto da casa acaba em parede");
        assertEquals(66, left[0][1]);
        assertEquals(70, left[0][0], "o alto foi cortado para encontrar o vale");
    }

    @Test
    void theSmallHoleIsStillFilled() {
        int[][] natural = row(70, 70, 70, 70, 66, 70, 70, 70, 70, 70, 70, 70);
        int[][] target = row(70, 70, 70, 70, 70, 70, 70, 70, 70, 70, 70, 70);
        boolean[][] small = new boolean[1][N];

        small[0][4] = true;

        assertArrayEquals(target, GradeValleys.leave(target, natural, free(), new boolean[1][N], small));
    }

    private static int[][] row(int... heights) {
        return new int[][] {heights};
    }

    private static GradePlan.Kind[][] free() {
        GradePlan.Kind[][] kinds = new GradePlan.Kind[1][N];

        java.util.Arrays.fill(kinds[0], GradePlan.Kind.FREE);

        return kinds;
    }
}
