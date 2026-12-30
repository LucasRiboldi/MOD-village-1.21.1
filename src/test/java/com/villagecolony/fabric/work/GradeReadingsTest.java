package com.villagecolony.fabric.work;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 778: a resposta de cada coluna da fila do nivelamento é lida uma vez e serve a todos. */
class GradeReadingsTest {

    private static final UUID COLONY = UUID.randomUUID();
    private static final long NOW = 5_000;
    private static final int[] ITEM = {10, -20, 64, 0, 0};

    private int reads;

    @AfterEach
    void end() {
        GradeReadings.clearAll();
    }

    private boolean ask(long now, int[] item, boolean answer) {
        return GradeReadings.doable(COLONY, now, item, () -> {
            reads++;
            return answer;
        });
    }

    @Test
    void theSecondHelperUsesTheReadingOfTheFirst() {
        assertTrue(ask(NOW, ITEM, true));
        assertTrue(ask(NOW + 1, ITEM, false));
        assertEquals(1, reads);
    }

    @Test
    void theRefusalIsAlsoShared() {
        assertFalse(ask(NOW, ITEM, false));
        assertFalse(ask(NOW + 1, ITEM, true));
        assertEquals(1, reads);
    }

    @Test
    void theReadingEndsAndEveryOneIsReadAgain() {
        ask(NOW, ITEM, true);
        ask(NOW + GradeReadings.KEEP, ITEM, true);
        assertEquals(2, reads);
    }

    @Test
    void theReadingsOfTheQueueDoNotAllEndTogether() {
        for (int x = 0; x < 100; x++) {
            ask(NOW, new int[] {x, 0, 64, 0, 0}, true);
        }
        reads = 0;
        for (int x = 0; x < 100; x++) {
            ask(NOW + GradeReadings.KEEP * 3L / 4, new int[] {x, 0, 64, 0, 0}, true);
        }
        assertTrue(reads > 20 && reads < 80, "releu " + reads + " de 100");
    }

    @Test
    void theColumnThatMovedForgetsItselfAndItsNeighbours() {
        int[] beside = {11, -21, 64, 0, 0};
        int[] far = {12, -20, 64, 0, 0};
        ask(NOW, ITEM, true);
        ask(NOW, beside, true);
        ask(NOW, far, true);
        GradeReadings.changed(10, -20);
        reads = 0;
        ask(NOW + 1, ITEM, true);
        ask(NOW + 1, beside, true);
        ask(NOW + 1, far, true);
        assertEquals(2, reads);
    }

    @Test
    void anotherTargetAnotherPlanAndTheClockThatWentBackAreReadAgain() {
        ask(NOW, ITEM, true);
        ask(NOW, new int[] {10, -20, 65, 0, 0}, true);
        assertEquals(2, reads);
        GradeReadings.forget(COLONY);
        ask(NOW, ITEM, true);
        assertEquals(3, reads);
        ask(5, ITEM, true);
        assertEquals(4, reads);
    }
}
