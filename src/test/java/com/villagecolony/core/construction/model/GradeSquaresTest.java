package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 599: a borda dos patamares segue a grade de 4 em 4, onde isso não cria degrau de 2. */
class GradeSquaresTest {

    private static final int N = 16;

    @Test
    void theDiagonalEdgeBecomesStraight() {
        // Um degrau só, em diagonal: nenhuma borda reta.
        int[][] target = grid((x, z) -> x + z < 15 ? 64 : 65);
        int[][] straight = straighten(target, 0, 0);

        assertTrue(flat(straight, 0, 0) > flat(target, 0, 0), "nenhuma quadra ficou lisa");
        assertEquals(16, flat(straight, 0, 0));
    }

    @Test
    void theGridFollowsTheWorldAndNotTheCornerOfTheReading() {
        int[][] straight = straighten(grid((x, z) -> x + z < 15 ? 64 : 65), -3, 2);

        assertEquals(flat(straight, -3, 2), quads(-3, 2), "a grade não acompanhou a coordenada do mundo");
    }

    @Test
    void itNeverMakesAStepOfTwo() {
        java.util.Random random = new java.util.Random(4);

        for (int round = 0; round < 50; round++) {
            int[][] target = GradeSpread.spread(grid((x, z) -> 60 + random.nextInt(9)), kinds(), 1);

            assertEquals(0, walls(straighten(target, round, -round)));
        }
    }

    @Test
    void theSecondReadingAsksTheSameHeights() {
        int[][] once = straighten(grid((x, z) -> 60 + (x + z) / 5), 0, 0);

        assertArrayEquals(once, straighten(once, 0, 0), "o alvo mudou de uma leitura para a outra");
    }

    /** O pátio na altura da casa não encolhe: o quadrado da borda fica com o patamar dela, mesmo com menos colunas (Regra 592). */
    @Test
    void theSquareOnTheEdgeOfATerraceTakesItsLevel() {
        int[][] target = grid((x, z) -> x < 5 ? 65 : 64);
        int[][] terrace = grid((x, z) -> x < 8 ? 65 : GradeTerraces.NONE);
        int[][] straight = GradeSquares.straighten(target, kinds(), grid((x, z) -> 0), grid((x, z) -> 200), terrace, 0, 0);

        assertArrayEquals(grid((x, z) -> x < 8 ? 65 : 64), straight);
        assertArrayEquals(grid((x, z) -> x < 4 ? 65 : 64), straighten(target, 0, 0), "sem patamar, a altura mais comum");
    }

    @Test
    void whatMayNotMoveStays() {
        int[][] target = grid((x, z) -> x + z < 15 ? 64 : 65);
        int[][] low = GradeRamps.none(N, N);
        int[][] high = GradeRamps.none(N, N);

        for (int x = 0; x < N; x++) {
            for (int z = 0; z < N; z++) {
                low[x][z] = target[x][z];
                high[x][z] = target[x][z];
            }
        }

        assertArrayEquals(target, GradeSquares.straighten(target, kinds(), low, high, GradeRamps.none(N, N), 0, 0));
    }

    private static int[][] straighten(int[][] target, int atX, int atZ) {
        return GradeSquares.straighten(target, kinds(), grid((x, z) -> 0), grid((x, z) -> 200), GradeRamps.none(N, N), atX, atZ);
    }

    private static int walls(int[][] height) {
        int walls = 0;

        for (int x = 0; x < N; x++) {
            for (int z = 0; z < N; z++) {
                walls += x + 1 < N && Math.abs(height[x + 1][z] - height[x][z]) > 1 ? 1 : 0;
                walls += z + 1 < N && Math.abs(height[x][z + 1] - height[x][z]) > 1 ? 1 : 0;
            }
        }

        return walls;
    }

    private static int flat(int[][] height, int atX, int atZ) {
        java.util.Map<Long, java.util.Set<Integer>> seen = new java.util.HashMap<>();

        for (int x = 0; x < N; x++) {
            for (int z = 0; z < N; z++) {
                seen.computeIfAbsent(((long) Math.floorDiv(x + atX, 4) << 32) ^ (Math.floorDiv(z + atZ, 4) & 0xFFFFFFFFL),
                        ignored -> new java.util.HashSet<>()).add(height[x][z]);
            }
        }

        return (int) seen.values().stream().filter(levels -> levels.size() == 1).count();
    }

    private static int quads(int atX, int atZ) {
        return (Math.floorDiv(N - 1 + atX, 4) - Math.floorDiv(atX, 4) + 1)
                * (Math.floorDiv(N - 1 + atZ, 4) - Math.floorDiv(atZ, 4) + 1);
    }

    private static int[][] grid(java.util.function.IntBinaryOperator height) {
        int[][] grid = new int[N][N];

        for (int x = 0; x < N; x++) {
            for (int z = 0; z < N; z++) {
                grid[x][z] = height.applyAsInt(x, z);
            }
        }

        return grid;
    }

    private static GradePlan.Kind[][] kinds() {
        GradePlan.Kind[][] kinds = new GradePlan.Kind[N][N];

        for (GradePlan.Kind[] row : kinds) {
            java.util.Arrays.fill(row, GradePlan.Kind.FREE);
        }

        return kinds;
    }
}
