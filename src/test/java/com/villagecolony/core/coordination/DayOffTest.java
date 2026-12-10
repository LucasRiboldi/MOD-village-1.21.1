package com.villagecolony.core.coordination;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 435: um dia de folga em sete, escalonado por mineiro. */
class DayOffTest {

    @Test
    void eachMinerRestsOnceAWeekAndNeverTwoOnTheSameDay() {
        for (int day = 0; day < 21; day++) {
            int resting = 0;
            for (int index = 0; index < DayOff.EVERY; index++) {
                if (DayOff.isDayOff(day * (long) WorkClock.DAY + 2_000, index)) {
                    resting++;
                }
            }
            assertEquals(1, resting, "dia " + day);
        }
        for (int index = 0; index < 3; index++) {
            int days = 0;
            for (int day = 0; day < DayOff.EVERY; day++) {
                days += DayOff.isDayOff(day * (long) WorkClock.DAY, index) ? 1 : 0;
            }
            assertEquals(1, days, "mineiro " + index);
        }
    }

    @Test
    void theFirstMinerRestsOnTheSeventhDayForTheWholeDay() {
        assertFalse(DayOff.isDayOff(0, 0));
        assertTrue(DayOff.isDayOff(6L * WorkClock.DAY, 0));
        assertTrue(DayOff.isDayOff(6L * WorkClock.DAY + 23_999, 0));
        assertFalse(DayOff.isDayOff(7L * WorkClock.DAY, 0));
        assertTrue(DayOff.isDayOff(5L * WorkClock.DAY + 100, 1));
    }
}
