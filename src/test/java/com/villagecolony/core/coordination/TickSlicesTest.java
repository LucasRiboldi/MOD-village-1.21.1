package com.villagecolony.core.coordination;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Regra 739: o trabalho grande do servidor é feito em pedaços, com um teto por tique. */
class TickSlicesTest {

    private final List<String> done = new ArrayList<>();

    private long now;

    @AfterEach
    void clear() {
        TickSlices.clearAll();
        WorkCost.clearAll();
    }

    /** Um trabalho de {@code slices} pedaços, cada um custando {@code cost} no relógio do teste. */
    private TickSlices.Work work(String name, int slices, long cost) {
        int[] left = {slices};

        return () -> {
            now += cost;
            done.add(name + left[0]);
            left[0]--;

            return left[0] == 0;
        };
    }

    private void tick() {
        TickSlices.tick(() -> now, 10);
    }

    @Test
    @DisplayName("cada tique para quando gasta o tempo dele, e o seguinte continua de onde parou")
    void theTickStopsAtTheBudget() {
        TickSlices.add("plano", work("a", 5, 5));

        tick();
        assertEquals(List.of("a5", "a4"), done, "Regra 739: o tique passou do teto, ou parou antes dele");

        tick();
        tick();
        tick();
        assertEquals(List.of("a5", "a4", "a3", "a2", "a1"), done, "o trabalho não continuou de onde parou");
    }

    @Test
    @DisplayName("o pedaço maior que o teto roda sozinho no tique dele")
    void theBigSliceRunsAlone() {
        TickSlices.add("plano", work("a", 2, 50));

        tick();
        assertEquals(List.of("a2"), done);
    }

    @Test
    @DisplayName("os trabalhos saem na ordem de chegada, um de cada vez")
    void theWorksGoInOrder() {
        TickSlices.add("plano", work("a", 2, 1));
        TickSlices.add("plantas", work("b", 1, 1));

        tick();
        assertEquals(List.of("a2", "a1", "b1"), done);
    }

    @Test
    @DisplayName("o trabalho que falha sai da fila, e o seguinte roda")
    void theWorkThatFailsLeaves() {
        TickSlices.add("plano", () -> {
            throw new IllegalStateException("caiu");
        });
        TickSlices.add("plantas", work("b", 1, 1));

        assertThrows(IllegalStateException.class, this::tick);
        tick();
        assertEquals(List.of("b1"), done);
    }
}
