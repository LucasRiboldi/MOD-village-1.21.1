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
}
