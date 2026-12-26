package com.villagecolony.core.coordination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 740: quanto custa ao servidor cada trabalho da vila. */
class WorkCostTest {

    private static final long MICRO = 1_000L;

    @AfterEach
    void clear() {
        WorkCost.clearAll();
    }

    @Test
    @DisplayName("a linha sai do mais caro ao mais barato, com total, maior vez e quantas vezes")
    void theLineGoesFromTheDearestToTheCheapest() {
        WorkCost.add("MinerWork", 40 * MICRO);
        WorkCost.add("FarmerWork", 100 * MICRO);
        WorkCost.add("FarmerWork", 300 * MICRO);

        assertEquals("VC_COST_TICK version=1 ticks=6000 workers=14 FarmerWork=400:300:2 MinerWork=40:40:1 rule=740",
                WorkCost.line(6_000, 14));
    }

    @Test
    @DisplayName("a linha sai no fim da janela, e a conta recomeça")
    void theWindowClosesAndStartsOver() {
        assertEquals(Optional.empty(), WorkCost.lineIfDue(100, 14));
        WorkCost.add("MinerWork", 40 * MICRO);
        assertEquals(Optional.empty(), WorkCost.lineIfDue(100 + WorkCost.WINDOW - 1, 14));

        String first = WorkCost.lineIfDue(100 + WorkCost.WINDOW, 14).orElseThrow();
        String second = WorkCost.lineIfDue(100 + 2L * WorkCost.WINDOW, 14).orElseThrow();

        assertTrue(first.contains(" MinerWork=40:40:1 "), first);
        assertTrue(!second.contains("MinerWork"), "a janela seguinte repetiu a conta da anterior: " + second);
    }

    @Test
    @DisplayName("o trabalho que falha também é cobrado")
    void theWorkThatFailsIsCharged() {
        assertThrows(IllegalStateException.class, () -> WorkCost.run("MinerWork", () -> {
            throw new IllegalStateException("caiu");
        }));
        assertTrue(WorkCost.line(6_000, 1).contains(" MinerWork="), WorkCost.line(6_000, 1));
    }
}
