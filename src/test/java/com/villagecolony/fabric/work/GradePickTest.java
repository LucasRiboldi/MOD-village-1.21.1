package com.villagecolony.fabric.work;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradePickTest {

    private static final List<int[]> QUEUE = List.of(
            new int[] {90, 0, 64, 1, 1},
            new int[] {8, 0, 64, 4, 0},
            new int[] {3, 0, 64, 4, 0});

    /** Nota 20 do jogo da 0.4.268: o Zelador andava 71% do dia, de uma ponta da vila à outra. */
    @Test
    void whatIsAroundHimComesBeforeCrossingTheVillage() {
        assertEquals(2, GradePick.nearest(QUEUE, 0, 0, 0, item -> false, item -> true),
                "Regra 546: ele atravessou a vila com coluna por nivelar ao lado");
        assertEquals(0, GradePick.nearest(QUEUE, 0, 50, 0, item -> false, item -> true),
                "sem nada em volta, a ordem do plano");
    }

    @Test
    void theBlockedDoorStillComesFirst() {
        List<int[]> queue = List.of(new int[] {90, 0, 64, 0, 0}, new int[] {3, 0, 64, 4, 0});

        assertEquals(0, GradePick.nearest(queue, 0, 0, 0, item -> false, item -> true), "a frente de porta perdeu a vez");
    }

    /** Regra 593: a margem distante ao lado dele espera enquanto a fila tem rua, volta de casa ou vão a fazer. */
    @Test
    void theFarMarginWaitsWhileThereIsAnythingBeforeIt() {
        List<int[]> queue = List.of(new int[] {60, 0, 64, GradeOrder.NEAR, 0}, new int[] {3, 0, 64, GradeOrder.FAR, 0});

        assertEquals(0, GradePick.nearest(queue, 0, 0, 0, item -> false, item -> true), "Regra 593: ele ficou na margem");
        assertEquals(-1, GradePick.atHand(queue, 0, 0, 0, 4, item -> true), "Regra 593: a margem veio pela mão");
        assertEquals(1, GradePick.nearest(queue, 1, 0, 0, item -> false, item -> true), "só resta a margem: ela é feita");
        assertEquals(1, GradePick.atHand(queue, 1, 0, 0, 4, item -> true));
        assertEquals(-1, GradePick.atHand(queue, 2, 0, 0, 4, item -> true), "a fila acabou");
    }
}
