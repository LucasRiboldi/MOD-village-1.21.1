package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras 526 e 527: o patamar local e o corredor reto entre estruturas da mesma altura. */
class GradeLevelsTest {

    private static final int SIDE = 24;

    /** Regra 526: o calombo largo, que passa do tamanho do calombo pequeno, vai ao chão em volta. */
    @Test
    void aWideLowMoundIsLevelled() {
        GradePlan plan = new GradePlan(SIDE, SIDE);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                plan.ground(x, z, x >= 9 && x <= 14 && z >= 9 && z <= 14 ? 11 : 10);
            }
        }

        int[][] target = plan.plan().target();

        for (int x = 9; x <= 14; x++) {
            for (int z = 9; z <= 14; z++) {
                assertEquals(10, target[x][z], "Regra 526: o calombo de 6x6 ficou em " + x + "," + z);
            }
        }
    }

    /** Regra 526: a rampa reta, que sobe 1 a cada 2 colunas, fica como está: a média simétrica dela é a própria altura. */
    @Test
    void aStraightRampKeepsItsSlope() {
        GradePlan plan = new GradePlan(SIDE, SIDE);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                plan.ground(x, z, 10 + x / 2);
            }
        }

        GradePlan.Result result = plan.plan();

        assertEquals(0, result.pending(), "a rampa mexeu: " + Arrays.toString(result.target()[12]));
    }

    /** Regra 527: entre duas casas da mesma altura, a lomba larga entre elas some e o acesso fica reto. */
    @Test
    void theGapBetweenTwoStructuresOfTheSameLevelIsFlat() {
        int[][] target = corridorPlan(10, 10, true).plan().target();

        for (int x = 3; x <= 7; x++) {
            for (int z = 9; z <= 14; z++) {
                assertEquals(10, target[x][z], "Regra 527: o corredor entre as casas ficou em " + target[x][z] + " em " + x
                        + "," + z);
            }
        }
    }

    /** Regra 527: casas de alturas diferentes não abrem corredor. */
    @Test
    void structuresOfDifferentLevelsOpenNoCorridor() {
        int[][] marked = corridorPlan(10, 12, true).plan().target();
        int[][] plain = corridorPlan(10, 12, false).plan().target();

        assertTrue(Arrays.deepEquals(marked, plain), "casas de 10 e de 12 abriram corredor");
    }

    /** Regra 526: a coluna a 2 do patamar vai a ele; a 3, fica. */
    @Test
    void theColumnGoesToTheLevelAroundOnlyWithinTwoBlocks() {
        assertEquals(10, GradeLevels.wanted(spike(9, 4, 4, 12), free(9))[4][4], "a 2 do patamar");
        assertEquals(13, GradeLevels.wanted(spike(9, 4, 4, 13), free(9))[4][4], "a 3 do patamar");
    }

    /** Regra 526: âncora e caminho não vão ao patamar. */
    @Test
    void anAnchoredColumnKeepsItsHeight() {
        GradePlan.Kind[][] kinds = free(9);
        kinds[4][4] = GradePlan.Kind.ANCHOR;

        assertEquals(12, GradeLevels.wanted(spike(9, 4, 4, 12), kinds)[4][4]);
    }

    /** Regra 526: o quadrado não passa da borda; na borda a coluna fica, uma para dentro já vai. */
    @Test
    void theSquareStopsAtTheBorder() {
        assertEquals(12, GradeLevels.wanted(spike(9, 0, 4, 12), free(9))[0][4], "na borda");
        assertEquals(12, GradeLevels.wanted(spike(9, 8, 4, 12), free(9))[8][4], "na borda do outro lado");
        assertEquals(10, GradeLevels.wanted(spike(9, 1, 4, 12), free(9))[1][4], "uma para dentro");
        assertEquals(10, GradeLevels.wanted(spike(9, 7, 4, 12), free(9))[7][4], "uma para dentro do outro lado");
    }

    /** Regra 526: o quadrado não chega à coluna fora do plano, nem na diagonal; a altura dela não entra na média. */
    @Test
    void theSquareStopsBeforeTheOutColumns() {
        GradePlan.Kind[][] kinds = free(9);
        int[][] base = spike(9, 4, 4, 12);

        kinds[3][3] = GradePlan.Kind.OUT;
        base[3][3] = 100;
        assertEquals(12, GradeLevels.wanted(base, kinds)[4][4], "ao lado da coluna fora");

        int[][] far = spike(9, 6, 6, 12);

        far[3][3] = 100;
        assertEquals(10, GradeLevels.wanted(far, kinds)[6][6], "a 3 da coluna fora, sem a altura dela na média");
    }

    private static int[][] spike(int side, int x, int z, int y) {
        int[][] base = new int[side][side];

        for (int[] row : base) {
            Arrays.fill(row, 10);
        }

        base[x][z] = y;

        return base;
    }

    private static GradePlan.Kind[][] free(int side) {
        GradePlan.Kind[][] kinds = new GradePlan.Kind[side][side];

        for (GradePlan.Kind[] row : kinds) {
            Arrays.fill(row, GradePlan.Kind.FREE);
        }

        return kinds;
    }

    /**
     * Duas casas, uma ao norte e outra ao sul, com a faixa de 1 em volta ancorada na entrada, e uma lomba de 13 de largura
     * inteira entre elas: larga demais para calombo pequeno, alta demais para o patamar.
     */
    private static GradePlan corridorPlan(int north, int south, boolean mark) {
        GradePlan plan = new GradePlan(SIDE, SIDE);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                plan.ground(x, z, z >= 9 && z <= 14 ? 13 : 10);
            }
        }

        room(plan, 3, 3, 7, 7, north);
        room(plan, 3, 16, 7, 20, south);

        if (mark) {
            GradeCorridors.mark(plan, SIDE, SIDE, List.of(new GradeCorridors.Room(3, 3, 7, 7, north),
                    new GradeCorridors.Room(3, 16, 7, 20, south)));
        }

        return plan;
    }

    private static void room(GradePlan plan, int minX, int minZ, int maxX, int maxZ, int level) {
        for (int x = minX - 1; x <= maxX + 1; x++) {
            for (int z = minZ - 1; z <= maxZ + 1; z++) {
                if (x >= minX && x <= maxX && z >= minZ && z <= maxZ) {
                    plan.out(x, z);
                } else {
                    plan.anchor(x, z, level);
                }
            }
        }
    }
}
