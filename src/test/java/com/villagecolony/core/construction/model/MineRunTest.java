package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 468, ADR-079: a boca da mina desce reta, 3 x 3, até a escadaria ficar debaixo da rocha, e dali gira; o caminho
 * da boca ao patamar se anda inteiro com 3 blocos de altura livre e degraus de no máximo um bloco.
 */
class MineRunTest {

    private static final ColonyPos MOUTH = new ColonyPos(100, 70, -40);

    @Test
    void theMouthGoesStraightDownThreeWideBeforeTurning() {
        for (Side descent : Side.values()) {
            MineShaft level = MineShaft.opening(MOUTH, descent, 11);
            ColonyPos center = MineCircle.center(level);
            int away = MineStair.OUTER + 1 + 11;
            assertEquals(new ColonyPos(MOUTH.x() + descent.offsetX() * away, MOUTH.y() - 11,
                    MOUTH.z() + descent.offsetZ() * away), center, descent.toString());
            Side across = descent.clockwise();
            for (int step = 1; step <= 11; step++) {
                for (int lane = -1; lane <= 1; lane++) {
                    for (int height = 0; height < MineStair.HEADROOM; height++) {
                        ColonyPos cell = new ColonyPos(
                                MOUTH.x() + descent.offsetX() * step + across.offsetX() * lane, MOUTH.y() - step + height,
                                MOUTH.z() + descent.offsetZ() * step + across.offsetZ() * lane);
                        assertTrue(carved(level).contains(cell), descent + ": falta " + cell + " na descida reta");
                    }
                }
            }
        }
    }

    @Test
    void aWalkerGoesFromTheMouthToTheLandingWithThreeBlocksOfHeadroom() {
        for (Side descent : Side.values()) {
            MineShaft level = MineShaft.opening(MOUTH, descent, MinePlan.MIN_RUN);
            Set<ColonyPos> open = carved(level);
            ColonyPos start = new ColonyPos(MOUTH.x() + descent.offsetX(), MOUTH.y() - 1, MOUTH.z() + descent.offsetZ());
            ColonyPos below = level.deepened().entry();
            ColonyPos landing = new ColonyPos(below.x(), below.y() + 1, below.z());
            assertTrue(reachable(open, start, landing), descent + ": o patamar não se alcança a pé da boca");
        }
    }

    @Test
    void theRunEndsWhereTheRingHasFourBlocksOfRockAbove() {
        // Chão plano na altura da boca: 8 degraus já deixam 4 de rocha acima dos 3 de altura livre.
        assertEquals(MinePlan.MIN_RUN, MinePlan.run(MOUTH, Side.NORTH, (x, z) -> MOUTH.y() - 1));
        assertEquals(MinePlan.MIN_RUN, MinePlan.run(MOUTH, Side.NORTH, (x, z) -> MOUTH.y() - 1 + (MOUTH.z() - z)));

        // Morro que só começa 12 blocos a leste: a descida passa dele até a borda do anel ficar debaixo dele.
        MinePlan.Surface ridge = (x, z) -> x >= MOUTH.x() + 12 ? MOUTH.y() + 10 : MOUTH.y() - 30;
        assertEquals(12 - 1, MinePlan.run(MOUTH, Side.EAST, ridge));

        // Encosta que desce no rumo da descida, e chão sem rocha: a descida reta vai ao máximo.
        MinePlan.Surface slope = (x, z) -> MOUTH.y() - 1 - (x - MOUTH.x());
        assertEquals(MinePlan.MAX_RUN, MinePlan.run(MOUTH, Side.EAST, slope));
        assertEquals(MinePlan.MAX_RUN, MinePlan.run(MOUTH, Side.EAST, (x, z) -> MOUTH.y() - 30));
    }

    private static Set<ColonyPos> carved(MineShaft shaft) {
        Set<ColonyPos> cells = new HashSet<>();
        for (int index = 0; index < shaft.carved(); index++) {
            cells.add(shaft.positionAt(index));
        }
        return cells;
    }

    /** Busca a pé: pés e duas células acima abertas, piso fechado, um bloco no máximo para cima ou para baixo. */
    private static boolean reachable(Set<ColonyPos> open, ColonyPos start, ColonyPos goal) {
        Deque<ColonyPos> queue = new ArrayDeque<>();
        Set<ColonyPos> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            ColonyPos at = queue.poll();
            if (at.equals(goal)) {
                return true;
            }
            for (int[] move : around) {
                for (int dy = -1; dy <= 1; dy++) {
                    ColonyPos next = new ColonyPos(at.x() + move[0], at.y() + dy, at.z() + move[1]);
                    if (standable(open, next) && seen.add(next)) {
                        queue.add(next);
                    }
                }
            }
        }
        return false;
    }

    private static boolean standable(Set<ColonyPos> open, ColonyPos feet) {
        for (int height = 0; height < MineStair.HEADROOM; height++) {
            if (!open.contains(new ColonyPos(feet.x(), feet.y() + height, feet.z()))) {
                return false;
            }
        }
        return !open.contains(new ColonyPos(feet.x(), feet.y() - 1, feet.z()));
    }
}
