package com.villagecolony.core.coordination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 777, ADR-108: o tempo que os ofícios usam em cada tique tem um limite só. */
class TickBudgetTest {

    private static final long NOW = 1_000;

    @BeforeEach
    void start() {
        TickBudget.clearAll();
        TickBudget.limitTo(100);
    }

    @AfterEach
    void end() {
        TickBudget.clearAll();
        TickBudget.restoreLimit();
    }

    @Test
    void theWorkStartsWhileTheTickHasTime() {
        assertTrue(TickBudget.mayStart(NOW, "a"));
        TickBudget.spend(NOW, 99);
        assertTrue(TickBudget.mayStart(NOW, "b"));
        TickBudget.spend(NOW, 1);
        assertFalse(TickBudget.mayStart(NOW, "c"));
    }

    @Test
    void theNextTickStartsFromZero() {
        TickBudget.spend(NOW, 500);
        assertFalse(TickBudget.mayStart(NOW, "a"));
        assertTrue(TickBudget.mayStart(NOW + 1, "a"));
    }

    @Test
    void theClockThatGoesBackAlsoStartsFromZero() {
        TickBudget.spend(NOW, 500);
        assertTrue(TickBudget.mayStart(NOW - 1, "a"));
    }

    @Test
    void theClockThatGoesBackRestartsTheWait() {
        TickBudget.spend(NOW, 100);
        assertFalse(TickBudget.mayStart(NOW, "a"));

        for (long back = 10; back < 10 + TickBudget.LONGEST_WAIT; back++) {
            TickBudget.spend(back, 100);
            assertFalse(TickBudget.mayStart(back, "a"));
        }

        TickBudget.spend(10 + TickBudget.LONGEST_WAIT, 100);
        assertTrue(TickBudget.mayStart(10 + TickBudget.LONGEST_WAIT, "a"));
    }

    @Test
    void whoWaitedTooLongGoesAnyway() {
        for (long tick = NOW; tick < NOW + TickBudget.LONGEST_WAIT; tick++) {
            TickBudget.spend(tick, 100);
            assertFalse(TickBudget.mayStart(tick, "a"), "tique " + tick);
        }

        long due = NOW + TickBudget.LONGEST_WAIT;
        TickBudget.spend(due, 100);
        assertTrue(TickBudget.mayStart(due, "a"));
        assertFalse(TickBudget.mayStart(due, "a"), "a vez dada recomeça a espera");
    }

    @Test
    void theTurnTakenInTimeRestartsTheWait() {
        TickBudget.spend(NOW, 100);
        assertFalse(TickBudget.mayStart(NOW, "a"));
        assertTrue(TickBudget.mayStart(NOW + 1, "a"));

        long later = NOW + TickBudget.LONGEST_WAIT;
        TickBudget.spend(later, 100);
        assertFalse(TickBudget.mayStart(later, "a"));
    }

    @Test
    void theWorkIsChargedToTheTickAndTheRefusedOneDoesNotRun() {
        int[] ran = new int[1];
        long[] clock = {0};

        assertTrue(TickBudget.run(NOW, "a", () -> clock[0], () -> {
            ran[0]++;
            clock[0] += 100;
        }));
        assertFalse(TickBudget.run(NOW, "b", () -> clock[0], () -> ran[0]++));
        assertEquals(1, ran[0]);
    }

    @Test
    void theTimeOfTheWorkThatFailsIsAlsoCharged() {
        long[] clock = {0};

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> TickBudget.run(NOW, "a", () -> clock[0], () -> {
                    clock[0] += 100;
                    throw new IllegalStateException();
                }));
        assertFalse(TickBudget.mayStart(NOW, "b"));
    }

    @Test
    void theGameLimitIsAFractionOfTheTick() {
        TickBudget.restoreLimit();
        TickBudget.spend(NOW, TickBudget.LIMIT - 1);
        assertTrue(TickBudget.mayStart(NOW, "a"));
        TickBudget.spend(NOW, 1);
        assertFalse(TickBudget.mayStart(NOW, "a"));
    }
}
