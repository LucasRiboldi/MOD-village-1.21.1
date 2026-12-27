package com.villagecolony.fabric.work;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 742: a busca de árvore que não achou nada descansa antes da seguinte. */
class TreeSearchRestTest {

    private final TreeSearchRest rest = new TreeSearchRest();

    @Test
    void eachEmptySearchRestsATickLongerUpToASecond() {
        assertFalse(rest.isResting(1_000));

        for (int search = 1; search < TreeSearchRest.WHOLE_AREA; search++) {
            rest.foundNothing(1_000);

            int expected = Math.min(search, TreeSearchRest.SHORT);

            assertTrue(rest.isResting(1_000 + expected - 1));
            assertFalse(rest.isResting(1_000 + expected));
        }
    }

    @Test
    void afterTheWholeAreaWithoutATreeTheRestGrows() {
        long now = 1_000;

        for (int search = 1; search < TreeSearchRest.WHOLE_AREA; search++) {
            rest.foundNothing(now += TreeSearchRest.SHORT);
        }

        assertFalse(rest.isResting(now + TreeSearchRest.SHORT));

        rest.foundNothing(now);

        assertTrue(rest.isResting(now + TreeSearchRest.LONG - 1));
        assertFalse(rest.isResting(now + TreeSearchRest.LONG));
    }

    @Test
    void aTreeInHandStartsTheCountOver() {
        for (int search = 0; search < TreeSearchRest.WHOLE_AREA; search++) {
            rest.foundNothing(1_000);
        }

        rest.foundOne();

        assertFalse(rest.isResting(1_001));

        rest.foundNothing(1_001);

        assertFalse(rest.isResting(1_002));
    }
}
