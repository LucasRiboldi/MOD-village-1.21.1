package com.villagecolony.fabric.brain;

import com.villagecolony.core.coordination.WorkClock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 429: quem conversa com quem, e quando. */
class WorkHoursSocialTest {

    @Test
    void theColonyTalksOnlyAtTheGatheringAndOnlyAmongItself() {
        assertFalse(WorkHours.mayMeet(true, true, WorkClock.WORK_END - 1), "no expediente a colônia não conversa");
        assertTrue(WorkHours.mayMeet(true, true, WorkClock.WORK_END), "na reunião da praça a colônia conversa");
        assertTrue(WorkHours.mayMeet(true, true, WorkClock.DUSK - 1), "até o fim da reunião");
        assertFalse(WorkHours.mayMeet(true, true, WorkClock.DUSK), "depois da reunião não");
        assertFalse(WorkHours.mayMeet(true, true, WorkClock.DAY + 1_000), "de manhã cedo não");
        assertFalse(WorkHours.mayMeet(true, false, WorkClock.WORK_END), "da colônia com o de fora, nunca");
        assertFalse(WorkHours.mayMeet(false, true, WorkClock.WORK_END), "do de fora com o da colônia, nunca");
    }

    @Test
    void outsidersTalkAmongThemselvesAtAnyHour() {
        for (long hour = 0; hour < WorkClock.DAY; hour += 500) {
            assertTrue(WorkHours.mayMeet(false, false, hour), "dois de fora conversam como no Vanilla: " + hour);
        }
    }
}
