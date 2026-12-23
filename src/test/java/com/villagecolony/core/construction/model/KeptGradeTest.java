package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 588: o alvo já planejado fica, e só muda perto do que mudou de papel. */
class KeptGradeTest {

    private static final int SIDE = 40;

    private static int[][] grid(int value) {
        int[][] grid = new int[SIDE][SIDE];

        for (int[] row : grid) {
            Arrays.fill(row, value);
        }

        return grid;
    }

    @Test
    void theTargetStandsWhenNothingChangedRole() {
        KeptGrade kept = new KeptGrade(100, 200, grid(64), grid(KeptGrade.GROUND));

        assertArrayEquals(grid(64), kept.over(grid(70), grid(KeptGrade.GROUND), 100, 200));
    }

    /** A vila cresceu 3 para trás: a coluna do mundo é a mesma, e a faixa nova usa o alvo de agora. */
    @Test
    void theTargetFollowsTheWorldColumnWhenTheVillageGrows() {
        int[][] before = grid(64);

        before[0][0] = 61;

        int[][] merged = new KeptGrade(100, 200, before, grid(KeptGrade.GROUND)).over(grid(70), grid(KeptGrade.GROUND), 97, 200);

        assertEquals(70, merged[2][0]);
        assertEquals(61, merged[3][0]);
        assertEquals(64, merged[4][0]);
    }

    @Test
    void aNewStructureRemakesOnlyTheGroundAroundIt() {
        int[][] now = grid(KeptGrade.GROUND);

        now[20][20] = KeptGrade.role(66, false);

        int[][] merged = new KeptGrade(0, 0, grid(64), grid(KeptGrade.GROUND)).over(grid(70), now, 0, 0);

        assertEquals(70, merged[20][20]);
        assertEquals(70, merged[20 + KeptGrade.RADIUS][20 - KeptGrade.RADIUS]);
        assertEquals(64, merged[20 + KeptGrade.RADIUS + 1][20]);
        assertEquals(64, merged[20][20 - KeptGrade.RADIUS - 1]);
    }

    /** A árvore que nasce ou cai tira ou põe uma coluna no plano, e o resto fica. */
    @Test
    void aColumnThatEntersOrLeavesThePlanDoesNotRemakeTheRest() {
        int[][] before = grid(KeptGrade.GROUND);
        int[][] now = grid(KeptGrade.GROUND);

        before[10][10] = KeptGrade.OUT;
        now[30][30] = KeptGrade.OUT;

        int[][] merged = new KeptGrade(0, 0, grid(64), before).over(grid(70), now, 0, 0);

        assertEquals(70, merged[10][10]);
        assertEquals(70, merged[30][30]);
        assertEquals(64, merged[10][11]);
        assertEquals(64, merged[29][30]);
    }

    @Test
    void theStreetAndTheHeightOfAStructureAreDifferentRoles() {
        assertEquals(KeptGrade.GROUND, KeptGrade.role(CutLimit.NONE, false));
        assertEquals(6, new java.util.HashSet<>(java.util.List.of(KeptGrade.OUT, KeptGrade.role(CutLimit.NONE, false),
                KeptGrade.role(CutLimit.NONE, true), KeptGrade.role(64, false), KeptGrade.role(64, true),
                KeptGrade.role(65, false))).size());
    }
}
