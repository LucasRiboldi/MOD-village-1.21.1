package com.villagecolony.fabric.work;

import com.villagecolony.fabric.overlay.StateColors;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 463: uma cor por estado e o motivo curto embaixo do nome. */
class ShownStateTest {

    @Test
    void everyStateHasItsOwnColor() {
        Set<Integer> colors = new HashSet<>();

        for (WorkTime.State state : WorkTime.State.values()) {
            assertTrue(StateColors.LEGEND.stream().anyMatch(entry -> entry.state().equals(state.name())), state.name());
        }
        assertTrue(StateColors.LEGEND.stream().anyMatch(entry -> entry.state().equals("SLEEP")));
        assertTrue(StateColors.LEGEND.stream().anyMatch(entry -> entry.state().equals("OFF")));
        StateColors.LEGEND.forEach(entry -> colors.add(entry.color()));

        assertEquals(StateColors.LEGEND.size(), colors.size(), "duas cores iguais na legenda");
        assertEquals(9, StateColors.LEGEND.size());
    }

    @Test
    void theReasonNamesTheHeldItem() {
        Optional<String> planks = Optional.of("minecraft:oak_planks");

        assertEquals("wait:minecraft:oak_planks", ShownState.reasonCode(WorkTime.State.WAIT, planks));
        assertEquals("help", ShownState.reasonCode(WorkTime.State.WAIT, Optional.empty()));
        assertEquals("blocked_for:minecraft:oak_planks", ShownState.reasonCode(WorkTime.State.BLOCKED, planks));
        assertEquals("idle", ShownState.reasonCode(WorkTime.State.IDLE, Optional.empty()));
        assertEquals("stranded", ShownState.reasonCode(WorkTime.State.STRANDED, Optional.empty()));
        assertEquals("", ShownState.reasonCode(WorkTime.State.WORK, planks));
    }
}
