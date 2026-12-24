package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 600: nivelar não cria degrau de 2, nem por um momento; e Regra 603: o chão do jogador muda o mínimo. */
class GradeStepsTest {

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    @Test
    void theColumnStopsBeforeItLeavesItsNeighbourTwoBehind() {
        assertEquals(63, GradeSteps.reach(64, 60, new int[] {64, 64}, 1), "desceu mais de um bloco ao lado do chão parado");
        assertEquals(65, GradeSteps.reach(64, 70, new int[] {64, 64}, 1));
        assertEquals(64, GradeSteps.reach(64, 60, new int[] {65, 64}, 1), "a vizinha de cima ainda não desceu");
    }

    @Test
    void theBumpAndTheHoleGoAllTheWay() {
        assertEquals(60, GradeSteps.reach(64, 60, new int[] {60, 60, 60, 61}, 1));
        assertEquals(64, GradeSteps.reach(60, 64, new int[] {64, 64, 65, 64}, 1));
    }

    @Test
    void theWallThatAlreadyStandsMayShrinkButNotGrow() {
        assertEquals(66, GradeSteps.reach(70, 66, new int[] {60}, 1), "o paredão que diminui foi recusado");
        assertEquals(70, GradeSteps.reach(70, 72, new int[] {60}, 1), "o paredão cresceu");
    }

    @Test
    void theDoorFrontGoesAsFarAsItsPlanAsks() {
        assertEquals(61, GradeSteps.reach(64, 61, new int[] {64}, 3));
    }

    /** Todo plano de degrau 1 termina, em qualquer ordem, sem que uma coluna fique 2 acima ou abaixo de quem não estava. */
    @Test
    void anyPlanOfOneBlockStepsIsReachedInLayers() {
        Random random = new Random(298);

        for (int round = 0; round < 40; round++) {
            int[][] now = slope(random, 5);
            int[][] target = slope(random, 5);
            boolean moved = true;

            while (moved) {
                moved = false;

                for (int cell = 0; cell < 100; cell++) {
                    int x = random.nextInt(10);
                    int z = random.nextInt(10);

                    now[x][z] = GradeSteps.reach(now[x][z], target[x][z], sides(now, x, z), 1);
                    assertNoWall(now);
                }
                for (int x = 0; x < 10; x++) {
                    for (int z = 0; z < 10; z++) {
                        int next = GradeSteps.reach(now[x][z], target[x][z], sides(now, x, z), 1);

                        moved |= next != now[x][z];
                        now[x][z] = next;
                    }
                }
            }

            for (int x = 0; x < 10; x++) {
                for (int z = 0; z < 10; z++) {
                    assertEquals(target[x][z], now[x][z], "o nivelamento travou em " + x + "," + z);
                }
            }
        }
    }

    @Test
    void thePlayersGroundMovesOnlyUntilItCanBeWalked() {
        assertEquals(63, GradeSteps.least(61, 64, new int[] {64, 64, 63}));
        assertEquals(61, GradeSteps.least(61, 64, new int[] {62, 60}), "já se anda por ali: nada muda");
        assertEquals(64, GradeSteps.least(61, 64, new int[] {70}), "sem altura que resolva, vale o plano");
    }

    @Test
    void onlyTheStepOfTwoOrThreeOnThePlayersGroundIsInTheWay() {
        assertTrue(GradeSteps.blocks(64, new int[] {62, 64}));
        assertTrue(GradeSteps.blocks(61, new int[] {64, 64}));
        assertEquals(false, GradeSteps.blocks(64, new int[] {63, 65}), "degrau de 1 se anda");
        assertEquals(false, GradeSteps.blocks(50, new int[] {64, 64}), "o poço fundo do jogador não é tapado");
        assertEquals(false, GradeSteps.blocks(64, new int[0]));
    }

    private static void assertNoWall(int[][] height) {
        for (int x = 0; x < 10; x++) {
            for (int z = 0; z < 10; z++) {
                for (int side : sides(height, x, z)) {
                    assertTrue(Math.abs(side - height[x][z]) <= 1, "nasceu um degrau de 2 em " + x + "," + z);
                }
            }
        }
    }

    private static int[] sides(int[][] height, int x, int z) {
        return java.util.Arrays.stream(SIDES).filter(side -> x + side[0] >= 0 && z + side[1] >= 0 && x + side[0] < 10
                && z + side[1] < 10).mapToInt(side -> height[x + side[0]][z + side[1]]).toArray();
    }

    /** Um terreno ao acaso com degrau de no máximo 1. */
    private static int[][] slope(Random random, int spread) {
        int[][] seeds = new int[10][10];
        GradePlan.Kind[][] kinds = new GradePlan.Kind[10][10];

        for (int x = 0; x < 10; x++) {
            for (int z = 0; z < 10; z++) {
                seeds[x][z] = 60 + random.nextInt(2 * spread);
                kinds[x][z] = GradePlan.Kind.FREE;
            }
        }

        return GradeSpread.spread(seeds, kinds, 1);
    }
}
