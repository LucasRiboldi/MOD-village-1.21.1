package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** ADR-063 §1: o espalhamento de alturas por passos, que contorna o que fica fora do plano. */
class GradeSpreadTest {

    private static final GradePlan.Kind F = GradePlan.Kind.FREE;
    private static final GradePlan.Kind O = GradePlan.Kind.OUT;

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** Um muro fora do plano com uma passagem: a altura sobe um por passo pelo caminho em volta, não por cima do muro. */
    @Test
    void theSpreadGoesAroundTheOutColumns() {
        GradePlan.Kind[][] kinds = new GradePlan.Kind[5][5];
        int[][] up = new int[5][5];
        int[][] down = new int[5][5];

        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                kinds[x][z] = x == 2 && z < 4 ? O : F;
                up[x][z] = GradeSpread.FAR;
                down[x][z] = -GradeSpread.FAR;
            }
        }

        up[0][0] = 0;
        down[0][0] = 0;

        int[][] climbed = GradeSpread.spread(up, kinds, 1);
        int[][] fell = GradeSpread.spread(down, kinds, -1);

        assertEquals(12, climbed[4][0], "o caminho em volta do muro tem 12 passos");
        assertEquals(-12, fell[4][0]);
        assertEquals(1, climbed[1][0]);
        assertEquals(GradeSpread.FAR, climbed[2][0], "a coluna fora do plano não recebe altura");
    }

    /** O menor de muitas sementes vence ao subir; o maior, ao descer. */
    @Test
    void theNearestSeedWins() {
        GradePlan.Kind[][] kinds = {{F}, {F}, {F}, {F}, {F}};
        int[][] seed = {{0}, {GradeSpread.FAR}, {GradeSpread.FAR}, {GradeSpread.FAR}, {1}};

        assertArrayEquals(new int[] {0, 1, 2, 2, 1}, column(GradeSpread.spread(seed, kinds, 1)));

        int[][] low = {{0}, {-GradeSpread.FAR}, {-GradeSpread.FAR}, {-GradeSpread.FAR}, {1}};

        assertArrayEquals(new int[] {0, -1, -1, 0, 1}, column(GradeSpread.spread(low, kinds, -1)));
    }

    /** A semente tem a altura das âncoras e {@code empty} no resto. */
    @Test
    void theSeedHoldsTheAnchorsOnly() {
        GradePlan.Kind[][] kinds = {{GradePlan.Kind.ANCHOR}, {F}, {GradePlan.Kind.PATH}};
        int[][] anchors = {{7}, {8}, {9}};

        assertArrayEquals(new int[] {7, -1, -1}, column(GradeSpread.seed(kinds, anchors, -1)));
    }

    /** Conflito é a coluna do plano com o piso acima do teto; a de fora não conta. */
    @Test
    void conflictsCountOnlyPlannedColumnsWhoseFloorPassesTheCeiling() {
        GradePlan.Kind[][] kinds = {{F}, {O}, {F}, {F}};
        int[][] low = {{5}, {9}, {1}, {3}};
        int[][] high = {{4}, {0}, {3}, {3}};

        assertEquals(1, GradeSpread.conflicts(kinds, low, high));
    }

    /** Regra 739: em terreno sorteado, com coluna fora do plano e sem altura, dá o mesmo que a conta simples. */
    @Test
    void matchesTheSlowCount() {
        Random random = new Random(739);

        for (int round = 0; round < 400; round++) {
            int width = 1 + random.nextInt(14);
            int depth = 1 + random.nextInt(14);
            int step = random.nextBoolean() ? 1 : -1;
            int empty = random.nextInt(4);
            int[][] seed = new int[width][depth];
            GradePlan.Kind[][] kinds = new GradePlan.Kind[width][depth];

            for (int x = 0; x < width; x++) {
                for (int z = 0; z < depth; z++) {
                    // A coluna sem altura tem o valor que nunca vence: o maior ao espalhar o menor, e o contrário.
                    seed[x][z] = random.nextInt(4) < empty ? step * CutLimit.NONE : random.nextInt(60) - 30;
                    kinds[x][z] = random.nextInt(5) == 0 ? GradePlan.Kind.OUT : GradePlan.Kind.FREE;
                }
            }

            assertArrayEquals(slowly(seed, kinds, step), GradeSpread.spread(seed, kinds, step), "rodada " + round + ", passo " + step);
        }
    }

    /** A conta mais simples: repete a volta inteira até nada mudar. */
    private static int[][] slowly(int[][] seed, GradePlan.Kind[][] kinds, int step) {
        int[][] value = new int[seed.length][];

        for (int x = 0; x < seed.length; x++) {
            value[x] = seed[x].clone();
        }

        for (boolean changed = true; changed;) {
            changed = false;

            for (int x = 0; x < seed.length; x++) {
                for (int z = 0; z < seed[0].length; z++) {
                    for (int[] side : SIDES) {
                        int fromX = x + side[0];
                        int fromZ = z + side[1];

                        if (kinds[x][z] == GradePlan.Kind.OUT || fromX < 0 || fromZ < 0 || fromX >= seed.length || fromZ >= seed[0].length
                                || kinds[fromX][fromZ] == GradePlan.Kind.OUT || Math.abs(value[fromX][fromZ]) >= GradeSpread.FAR) {
                            continue;
                        }

                        int next = value[fromX][fromZ] + step;

                        if (step > 0 ? next < value[x][z] : next > value[x][z]) {
                            value[x][z] = next;
                            changed = true;
                        }
                    }
                }
            }
        }

        return value;
    }

    private static int[] column(int[][] grid) {
        int[] column = new int[grid.length];

        for (int x = 0; x < grid.length; x++) {
            column[x] = grid[x][0];
        }

        return column;
    }
}
