package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradePitsTest {

    private static final int SIDE = 20;

    private final int[][] height = new int[SIDE][SIDE];
    private final boolean[][] mouldable = new boolean[SIDE][SIDE];

    GradePitsTest() {
        for (int x = 0; x < SIDE; x++) {
            Arrays.fill(height[x], 65);
            Arrays.fill(mouldable[x], true);
        }
    }

    private void dig(int minX, int minZ, int maxX, int maxZ, int y) {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                height[x][z] = y;
            }
        }
    }

    /** Nota 10 do jogo da 0.4.268: a cova de 5 por 4 ao lado da casa do mineiro. */
    @Test
    void aWidePitIsFilledToItsLowestExit() {
        dig(5, 5, 9, 8, 63);
        height[4][6] = 64;
        height[3][6] = 66;

        int[][] levels = GradePits.levels(height, mouldable);

        assertEquals(65, levels[5][5], "Regra 545: a cova larga não foi enchida até a beira");
        assertEquals(65, levels[4][6], "o degrau de dentro da cova não foi enchido");
        assertEquals(GradePits.NONE, levels[3][6], "a beira alta virou cova");
        assertEquals(GradePits.NONE, levels[12][12], "o chão plano virou cova");
    }

    @Test
    void aPitWithAWayOutAtItsFloorIsNotAPit() {
        dig(5, 5, 9, 8, 63);
        dig(0, 6, 5, 6, 63);

        assertEquals(GradePits.NONE, GradePits.levels(height, mouldable)[7][7], "a vala com saída foi enchida");
    }

    @Test
    void theLargeValleyAndThePitWithADoorStay() {
        dig(2, 2, 12, 12, 60);
        assertEquals(GradePits.NONE, GradePits.levels(height, mouldable)[7][7], "o vale grande foi enchido");

        dig(2, 2, 12, 12, 65);
        dig(5, 5, 9, 8, 63);
        mouldable[6][6] = false;
        assertEquals(GradePits.NONE, GradePits.levels(height, mouldable)[8][8], "a cova com frente de porta foi enchida");
    }
}
