package com.villagecolony.core.coordination;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 724: a hora que volta por comando é a aurora de um dia novo. */
class DayCountTest {

    @Test
    void theClockThatOnlyGrowsKeepsTheDayOfTheGame() {
        DayCount count = new DayCount(0);

        for (long time : new long[] {0, 23_999, 24_000, 71_000}) {
            assertFalse(count.observe(time));
            assertEquals(time, count.timeOf(time));
        }
    }

    @Test
    void theHourSetBackStartsTheNextDayAndKeepsTheHour() {
        DayCount count = new DayCount(0);

        count.observe(13_000);
        assertTrue(count.observe(1_000), "a hora voltou e o dia não virou");
        assertEquals(1, count.dayOf(1_000));
        assertEquals(1_000, Math.floorMod(count.timeOf(1_000), WorkClock.DAY));

        count.observe(9_000);
        assertTrue(count.observe(1_000));
        assertEquals(2, count.dayOf(1_000), "a segunda volta não virou o dia");
        assertEquals(3, count.dayOf(25_000), "o dia seguinte do jogo não segue a conta");
    }

    @Test
    void theDayNeverGoesBackWhenTheClockIsSetToAnEarlierDay() {
        DayCount count = new DayCount(0);

        count.observe(240_500);
        count.observe(1_000);
        assertEquals(11, count.dayOf(1_000), "do dia 10 a conta segue para o 11");
    }

    @Test
    void theCountSavedWithTheWorldGoesOn() {
        DayCount count = new DayCount(4);

        assertFalse(count.observe(500), "a primeira leitura depois de abrir o mundo não é volta");
        assertEquals(4, count.dayOf(500));
        assertEquals(4, count.added());
    }
}
