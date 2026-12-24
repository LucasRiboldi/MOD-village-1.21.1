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

    /** Regra 597: o anel de fora só abre quando o de dentro está pronto ou sem acesso. */
    @Test
    void theOuterRingWaitsForTheInnerOne() {
        int inner = GradeOrder.FAR_REST;
        int outer = GradeOrder.RING_SPAN + GradeOrder.ROAD;
        List<int[]> queue = List.of(new int[] {60, 0, 64, inner, 0}, new int[] {3, 0, 64, outer, 0});

        assertEquals(0, GradePick.nearest(queue, 0, 0, 0, item -> false, item -> true), "ele ficou no anel de fora");
        assertEquals(0, GradePick.nearest(queue, 0, 0, 0, item -> item[0] == 3, item -> true), "a rua de fora furou a fila");
        assertEquals(-1, GradePick.atHand(queue, 0, 0, 0, 4, item -> true), "o anel de fora veio pela mão");
        assertEquals(1, GradePick.atHand(queue, 0, 0, 0, 4, item -> item[0] == 3), "sem acesso ao de dentro, o de fora abre");
        assertEquals(1, GradePick.nearest(queue, 1, 0, 0, item -> false, item -> true));
        assertEquals(-1, GradePick.atHand(queue, 2, 0, 0, 4, item -> true), "a fila acabou");
    }

    /** Dentro do anel, a margem ao lado dele é feita antes de ele atravessar o anel (Regra 546). */
    @Test
    void insideTheRingWhatIsAtHandGoesFirst() {
        List<int[]> queue = List.of(new int[] {30, 0, 64, GradeOrder.NEAR, 0}, new int[] {3, 0, 64, GradeOrder.FAR, 0});

        assertEquals(1, GradePick.nearest(queue, 0, 0, 0, item -> false, item -> true));
    }
}
