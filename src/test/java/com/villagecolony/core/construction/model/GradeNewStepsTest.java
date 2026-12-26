package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 745 (ADR-104): o plano de alturas não cria degrau onde o chão de hoje não tem. */
class GradeNewStepsTest {

    private static final int SIDE = 24;

    private final int[][] natural = filled(80);
    private final int[][] target = filled(80);
    private final boolean[][] ground = new boolean[SIDE][SIDE];
    private final boolean[][] fixed = new boolean[SIDE][SIDE];
    private final boolean[][] street = new boolean[SIDE][SIDE];

    GradeNewStepsTest() {
        for (boolean[] row : ground) {
            Arrays.fill(row, true);
        }
    }

    private static int[][] filled(int y) {
        int[][] grid = new int[SIDE][SIDE];

        for (int[] row : grid) {
            Arrays.fill(row, y);
        }

        return grid;
    }

    private int[][] settled() {
        return GradeNewSteps.without(target, natural, ground, fixed, street);
    }

    /** Quantos degraus de 2 ou mais há entre colunas que contam. */
    private int steps(int[][] heights) {
        int steps = 0;

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                steps += x + 1 < SIDE && ground[x][z] && ground[x + 1][z] && Math.abs(heights[x][z] - heights[x + 1][z]) > 1 ? 1 : 0;
                steps += z + 1 < SIDE && ground[x][z] && ground[x][z + 1] && Math.abs(heights[x][z] - heights[x][z + 1]) > 1 ? 1 : 0;
            }
        }

        return steps;
    }

    /** O aterro de 4 que acaba num barranco (neve do jogo da 0.4.332) vira subida de um bloco por coluna. */
    @Test
    void theFillThatEndsInABankBecomesASlope() {
        for (int x = 8; x < 16; x++) {
            Arrays.fill(target[x], 8, 16, 84);
        }

        int[][] settled = settled();

        assertEquals(0, steps(settled), "sobrou degrau que o chão não tinha: " + Arrays.toString(settled[12]));
        assertEquals(84, settled[12][12], "o meio do aterro continua na altura do plano");
    }

    @Test
    void theStepThePlanTakesAwayStaysAway() {
        for (int x = 12; x < SIDE; x++) {
            Arrays.fill(natural[x], 83);
            Arrays.fill(target[x], 83);
        }
        Arrays.fill(target[11], 82);
        Arrays.fill(target[10], 81);

        assertArrayEquals(target, settled());
    }

    /** Regra 687: sem espaço para a escada entre duas bases, voltar ao chão de hoje daria dois muros no lugar de um. */
    @Test
    void theWallBetweenTwoBasesIsNotSplitInTwo() {
        int[] gap = {84, 83, 79, 78};

        for (int x = 0; x < SIDE; x++) {
            Arrays.fill(ground[x], x >= 10 && x <= 13);
            Arrays.fill(fixed[x], x == 10 || x == 13);

            if (x >= 10 && x <= 13) {
                Arrays.fill(target[x], gap[x - 10]);
            }
        }

        assertArrayEquals(target, settled());
    }

    @Test
    void theStreetIsTheLastToMove() {
        Arrays.fill(target[11], 82);
        Arrays.fill(street[11], true);
        Arrays.fill(target[12], 84);

        int[][] settled = settled();

        assertEquals(81, settled[11][12], "a rua só desce o que o chão ao lado dela, que não muda, pede");
        assertEquals(81, settled[12][12]);
        assertEquals(0, steps(settled));
    }

    /** Em terreno qualquer: nunca mais degraus que o plano, nenhuma coluna fixa muda, e nada passa do plano nem do chão. */
    @Test
    void itNeverMakesThePlanWorse() {
        Random random = new Random(745);

        for (int round = 0; round < 300; round++) {
            GradeNewStepsTest fresh = new GradeNewStepsTest();

            for (int x = 0; x < SIDE; x++) {
                for (int z = 0; z < SIDE; z++) {
                    fresh.natural[x][z] = 80 + (x * (round % 4) + z * (round % 3)) / 3 + random.nextInt(2);
                    fresh.target[x][z] = random.nextInt(3) == 0 ? fresh.natural[x][z] : 78 + random.nextInt(12);
                    fresh.fixed[x][z] = random.nextInt(8) == 0;
                    fresh.ground[x][z] = random.nextInt(10) != 0;
                }
            }

            int[][] settled = fresh.settled();

            assertTrue(fresh.steps(settled) <= fresh.steps(fresh.target), "rodada " + round);

            for (int x = 0; x < SIDE; x++) {
                for (int z = 0; z < SIDE; z++) {
                    int low = Math.min(fresh.natural[x][z], fresh.target[x][z]);
                    int high = Math.max(fresh.natural[x][z], fresh.target[x][z]);

                    assertTrue(settled[x][z] >= low && settled[x][z] <= high, "rodada " + round);
                    assertTrue(!fresh.fixed[x][z] || settled[x][z] == fresh.target[x][z], "a coluna fixa mudou, rodada " + round);
                }
            }
        }
    }
}
