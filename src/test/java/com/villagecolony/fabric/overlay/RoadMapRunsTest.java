package com.villagecolony.fabric.overlay;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 318 (ADR-057): a aresta sai com a cor do modo ligado; o trecho travado segue verde. */
class RoadMapRunsTest {

    @Test
    void theEdgeTakesTheColorOfTheModeAndTheFixedStepStaysGreen() {
        List<RoadMapPayload.Line> lines = new ArrayList<>();

        RoadMapSync.addRuns(List.of(1L, 2L, 3L, 4L), List.of(false, false, true, true), lines,
                RoadMapSync.PLANNED_EDGE);

        assertEquals(List.of(RoadMapSync.PLANNED_EDGE, RoadMapSync.FIXED),
                lines.stream().map(RoadMapPayload.Line::color).toList());
    }

    /** Regra 523 (autor, 18-12): o grafo, aresta e cruzamento, é amarelo no mapa. */
    @Test
    void theGraphIsYellow() {
        for (int color : new int[] {RoadMapSync.PLANNED_EDGE, RoadMapSync.JUNCTION}) {
            int red = color >> 16 & 0xFF;
            int green = color >> 8 & 0xFF;
            int blue = color & 0xFF;

            org.junit.jupiter.api.Assertions.assertTrue(red >= 0xE0 && green >= 0xC0 && blue <= 0x40,
                    "Regra 523: a cor " + Integer.toHexString(color) + " não é amarela");
        }
    }

    @Test
    void withoutAModeTheEdgeStaysYellow() {
        List<RoadMapPayload.Line> lines = new ArrayList<>();

        RoadMapSync.addRuns(List.of(1L, 2L), List.of(false, false), lines);

        assertEquals(RoadMapSync.LINE, lines.getFirst().color());
    }
}
