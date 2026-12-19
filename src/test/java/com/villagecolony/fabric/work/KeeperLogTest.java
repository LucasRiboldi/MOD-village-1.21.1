package com.villagecolony.fabric.work;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 570: o diário do Zelador diz por que a fila do nivelamento não deu coluna. */
class KeeperLogTest {

    private static final List<int[]> WAITING = List.of(new int[] {1}, new int[] {2});

    private static String reason(List<int[]> waiting, int firstBeyond, Set<Long> givenUp) {
        return KeeperLog.gradeReason(waiting, item -> item[0] < firstBeyond, givenUp, item -> item[0]);
    }

    @Test
    void eachCauseHasItsOwnReason() {
        assertEquals("grade_no_column", reason(List.of(), 9, Set.of()));
        assertEquals("grade_beyond_active_area", reason(WAITING, 0, Set.of()));
        assertEquals("grade_given_up_today", reason(WAITING, 9, Set.of(1L, 2L)));
        assertEquals("grade_given_up_today", reason(WAITING, 2, Set.of(1L)), "a de fora da área não conta");
        assertEquals("grade_refused_by_terrain", reason(WAITING, 9, Set.of(1L)));
    }
}
