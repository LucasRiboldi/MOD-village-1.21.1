package com.villagecolony.fabric.work;

import com.villagecolony.fabric.brain.WorkTargets.Purpose;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O tempo dos aldeões — Regra 50, 2026-10-02.
 */
class WorkTimeTest {

    @Test
    void classifiesDocumentedSignalsInsteadOfGuessingFromMovement() {
        assertEquals(WorkTime.MeasuredState.WORK,
                WorkTime.classifyMeasured(false, true, null, true, true, false));
        assertEquals(WorkTime.MeasuredState.WORK,
                WorkTime.classifyMeasured(false, false, Purpose.PRODUCTIVE, false, false, false));
        assertEquals(WorkTime.MeasuredState.PROFESSIONAL_TRAVEL,
                WorkTime.classifyMeasured(false, false, Purpose.WORKPLACE, false, false, false));
        assertEquals(WorkTime.MeasuredState.LOGISTICS_TRAVEL,
                WorkTime.classifyMeasured(false, false, Purpose.RESTOCK, false, false, false));
        assertEquals(WorkTime.MeasuredState.PRODUCTIVE_BLOCKED,
                WorkTime.classifyMeasured(false, false, null, true, false, false));
        assertEquals(WorkTime.MeasuredState.IDLE,
                WorkTime.classifyMeasured(false, false, null, false, false, false));
        assertEquals(WorkTime.MeasuredState.NAVIGATION_FAILURE,
                WorkTime.classifyMeasured(true, true, Purpose.RESTOCK, true, true, true));
        assertEquals(WorkTime.MeasuredState.BEHAVIOR_FAILURE,
                WorkTime.classifyMeasured(false, false, Purpose.WORKPLACE, false, true, false));
        assertEquals(WorkTime.MeasuredState.NO_DEMAND,
                WorkTime.classifyMeasured(false, false, null, false, false, true));
    }

    @Test
    void detectsRepeatedBacktrackingButClearsOnProgressOrAChangedDestination() {
        WorkTime.RepeatedRoute route = new WorkTime.RepeatedRoute();
        BlockPos target = new BlockPos(120, 0, 0);
        for (int second = 0; second < 5; second++) {
            assertFalse(route.sample(target, new BlockPos(second % 2, 0, 0), 20L * second));
        }
        assertTrue(route.sample(target, new BlockPos(1, 0, 0), 100));
        assertFalse(route.sample(target, new BlockPos(2, 0, 0), 120));
        assertFalse(route.sample(target.north(), new BlockPos(1, 0, 0), 140));
        assertFalse(route.sample(null, BlockPos.ORIGIN, 160));
    }

    @Test
    void strandedComesBeforeEverything() {
        assertEquals(WorkTime.State.STRANDED, WorkTime.classify(true, true, true, true, true, 9));
    }

    @Test
    void withoutATaskItIsIdleWhateverItDoes() {
        assertEquals(WorkTime.State.IDLE, WorkTime.classify(false, false, true, true, true, 0));
    }

    @Test
    void theSwingingArmIsWork() {
        assertEquals(WorkTime.State.WORK, WorkTime.classify(false, true, true, false, false, 7));
    }

    @Test
    void movingIsWalking() {
        assertEquals(WorkTime.State.WALK, WorkTime.classify(false, true, false, true, true, 0));
    }

    @Test
    void standingWithATargetIsBlockedOnlyAfterThreeSeconds() {
        assertEquals(WorkTime.State.WALK, WorkTime.classify(false, true, false, false, true, 2));
        assertEquals(WorkTime.State.BLOCKED,
                WorkTime.classify(false, true, false, false, true, WorkTime.BLOCKED_AFTER));
    }

    @Test
    void standingWithATaskAndNoTargetIsWaiting() {
        assertEquals(WorkTime.State.WAIT, WorkTime.classify(false, true, false, false, false, 30));
    }

    @Test
    void theLineGivesTheShareOfEachState() {
        Map<WorkTime.State, Integer> seconds = new EnumMap<>(WorkTime.State.class);

        seconds.put(WorkTime.State.WORK, 30);
        seconds.put(WorkTime.State.WALK, 10);
        seconds.put(WorkTime.State.IDLE, 10);

        assertEquals("MINER[s=50 work=60 walk=20 wait=0 blocked=0 idle=20 stranded=0]",
                WorkTime.describe("MINER", seconds));
    }

    /**
     * A regra do ócio é a abrangente: ocioso + bloqueado + encalhado, como no
     * time_ledger.py — ADR-041 #3. Espera e caminhada não entram.
     */
    @Test
    void theIdleRuleCountsIdleBlockedAndStranded() {
        EnumMap<WorkTime.State, Integer> window = new EnumMap<>(WorkTime.State.class);
        window.put(WorkTime.State.WORK, 40);
        window.put(WorkTime.State.WALK, 10);
        window.put(WorkTime.State.WAIT, 10);
        window.put(WorkTime.State.IDLE, 10);
        window.put(WorkTime.State.BLOCKED, 20);
        window.put(WorkTime.State.STRANDED, 10);

        assertEquals(40, WorkTime.idleRuleShare(window));
    }

    @Test
    void anEmptyWindowHasNoIdleShare() {
        assertEquals(0, WorkTime.idleRuleShare(new EnumMap<>(WorkTime.State.class)));
    }

    /** O nome fica vermelho só depois de 30 s travado; antes disso, a cor da ajuda ou do ócio. */
    @Test
    void theNameTurnsRedOnlyAfterThirtySecondsStuck() {
        java.util.UUID id = java.util.UUID.randomUUID();

        try {
            assertEquals(WorkTime.Badge.HELP, WorkTime.badgeFor(id, WorkTime.State.BLOCKED, 1_000));
            assertEquals(WorkTime.Badge.HELP, WorkTime.badgeFor(id, WorkTime.State.BLOCKED, 1_000 + WorkTime.STUCK_AFTER - 1));
            assertEquals(WorkTime.Badge.STUCK, WorkTime.badgeFor(id, WorkTime.State.BLOCKED, 1_000 + WorkTime.STUCK_AFTER));
            assertEquals(WorkTime.Badge.HELP, WorkTime.badgeFor(id, WorkTime.State.WALK, 2_000));
            assertEquals(WorkTime.Badge.HELP, WorkTime.badgeFor(id, WorkTime.State.STRANDED, 2_001));
            assertEquals(WorkTime.Badge.IDLE, WorkTime.badgeFor(id, WorkTime.State.IDLE, 2_002));
        } finally {
            WorkTime.clearAll();
        }
    }

    @org.junit.jupiter.api.Test
    void aWorkerWhoLevelledTheGroundThisMinuteIsWorking() {
        assertEquals(WorkTime.State.WORK, WorkTime.classify(false, true, false, false, false, false, 0),
                "nivelar o chão sem tarefa contou como ócio (Regra 246)");
        assertEquals(WorkTime.State.STRANDED, WorkTime.classify(true, true, false, false, false, false, 0));
        assertEquals(WorkTime.State.IDLE, WorkTime.classify(false, false, false, false, false, false, 0));
    }
}
