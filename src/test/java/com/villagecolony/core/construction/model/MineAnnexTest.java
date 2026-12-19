package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 558, ADR-087: o trecho de estrutura que a mina absorve é uma caixa cortada no limite da área da mina. */
class MineAnnexTest {

    private static final MineAnnex ROOM = new MineAnnex(new ColonyPos(10, 20, 30), new ColonyPos(14, 22, 36));

    @Test
    void bothCornersBelongToTheAnnexAndTheShellIsOneBlockAround() {
        assertTrue(ROOM.contains(10, 20, 30));
        assertTrue(ROOM.contains(14, 22, 36));
        for (int[] out : new int[][] {{9, 20, 30}, {15, 20, 30}, {10, 19, 30}, {10, 23, 30}, {10, 20, 29}, {10, 20, 37}}) {
            assertFalse(ROOM.contains(out[0], out[1], out[2]));
            assertTrue(ROOM.reaches(out[0], out[1], out[2], 1));
        }
        for (int[] far : new int[][] {{8, 20, 30}, {16, 20, 30}, {10, 18, 30}, {10, 24, 30}, {10, 20, 28}, {10, 20, 38}}) {
            assertFalse(ROOM.reaches(far[0], far[1], far[2], 1));
        }
    }

    @Test
    void theAnnexIsCutAtTheMineArea() {
        assertEquals(Optional.of(new MineAnnex(new ColonyPos(12, 21, 31), new ColonyPos(13, 22, 33))),
                ROOM.within(new ColonyPos(12, 21, 31), new ColonyPos(13, 50, 33)));
        assertEquals(Optional.of(ROOM), ROOM.within(new ColonyPos(0, 0, 0), new ColonyPos(50, 50, 50)));
        assertEquals(Optional.of(new MineAnnex(ROOM.max(), ROOM.max())), ROOM.within(ROOM.max(), new ColonyPos(50, 50, 50)));
        assertEquals(Optional.empty(), ROOM.within(new ColonyPos(15, 0, 0), new ColonyPos(50, 50, 50)));
        assertEquals(Optional.empty(), ROOM.within(new ColonyPos(0, 23, 0), new ColonyPos(50, 50, 50)));
        assertEquals(Optional.empty(), ROOM.within(new ColonyPos(0, 0, 37), new ColonyPos(50, 50, 50)));
    }

    @Test
    void anInvertedBoxIsRefused() {
        ColonyPos corner = new ColonyPos(1, 1, 1);
        assertThrows(IllegalArgumentException.class, () -> new MineAnnex(corner, new ColonyPos(0, 1, 1)));
        assertThrows(IllegalArgumentException.class, () -> new MineAnnex(corner, new ColonyPos(1, 0, 1)));
        assertThrows(IllegalArgumentException.class, () -> new MineAnnex(corner, new ColonyPos(1, 1, 0)));
    }

    @Test
    void theGraphKeepsEachAnnexOnceAndItsMapChangesWithIt() {
        MineGraph graph = new MineGraph();
        assertFalse(graph.annexed(10, 20, 30, 4));

        assertTrue(graph.recordAnnex(ROOM));
        assertEquals(1, graph.revision());
        assertFalse(graph.recordAnnex(new MineAnnex(ROOM.min(), ROOM.max())));
        assertEquals(1, graph.revision());

        assertEquals(List.of(ROOM), List.copyOf(graph.annexes()));
        assertTrue(graph.annexed(12, 21, 33, 0));
        assertFalse(graph.annexed(9, 21, 33, 0));
        assertTrue(graph.annexed(9, 21, 33, 1));
    }

    @Test
    void theMineAreaIsTheBoxOfItsWholePlan() {
        MineVolume volume = MineVolume.of(List.of(new ColonyPos(3, 40, -7), new ColonyPos(-2, 12, 9)));
        assertEquals(new ColonyPos(-2, 12, -7), volume.low());
        assertEquals(new ColonyPos(3, 40, 9), volume.high());
        MineShaft top = MineShaft.opening(new ColonyPos(0, 70, 0), Side.SOUTH, 10);
        assertTrue(MineVolume.circle(top).low().y() < MineVolume.circle(top).high().y());
    }
}
