package com.villagecolony.fabric.work;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A regra de progresso útil do percurso até a boca — decisão do autor, 2026-10-14: um waypoint só
 * vale quando encurta a distância à boca de verdade, tolerando pequenas oscilações e o waypoint
 * repetido. Lógica pura, sem mundo.
 */
class MineApproachProgressTest {

    @Test
    void blockedApproachWaitsOnlyForThisWorkerAndMine() {
        UUID worker = UUID.randomUUID();
        UUID mine = UUID.randomUUID();
        BlockPos origin = new BlockPos(5, 63, 9);

        try {
            MineApproachPath.blocked(100, worker, mine, origin);
            assertTrue(MineApproachPath.isWaiting(699, worker, mine, origin));
            assertFalse(MineApproachPath.isWaiting(101, UUID.randomUUID(), mine, origin));
            assertFalse(MineApproachPath.isWaiting(101, worker, UUID.randomUUID(), origin));
            assertFalse(MineApproachPath.isWaiting(700, worker, mine, origin));

            MineApproachPath.blocked(800, worker, mine, origin);
            assertFalse(MineApproachPath.isWaiting(801, worker, mine, origin.east(3)));
        } finally {
            MineApproachPath.clearAll();
        }
    }

    @Test
    void closerByTheMarginIsProgress() {
        double closest = 60.0;

        assertTrue(MineApproachPath.usefulProgress(closest - MineApproachPath.PROGRESS_MIN, closest),
                "encurtar pela margem conta como progresso");
        assertTrue(MineApproachPath.usefulProgress(40.0, closest), "bem mais perto é progresso");
    }

    @Test
    void aTinyOscillationIsNotProgress() {
        double closest = 60.0;

        assertFalse(MineApproachPath.usefulProgress(closest - 0.5, closest),
                "meia unidade abaixo da margem não é progresso");
        assertFalse(MineApproachPath.usefulProgress(closest, closest), "igual não é progresso");
        assertFalse(MineApproachPath.usefulProgress(closest + 5, closest), "mais longe não é progresso");
    }

    @Test
    void theFirstWaypointIsAlwaysProgress() {
        // Sem waypoint ainda, o "closest" começa no infinito — qualquer ponto finito avança.
        assertTrue(MineApproachPath.usefulProgress(95.0, Double.MAX_VALUE),
                "o primeiro waypoint de um episódio sempre avança");
    }
}
