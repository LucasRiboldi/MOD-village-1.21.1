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
