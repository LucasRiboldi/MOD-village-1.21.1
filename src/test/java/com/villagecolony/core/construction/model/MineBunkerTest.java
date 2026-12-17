package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 434, ADR-077: onde fica o bunker e o desenho da sala. */
class MineBunkerTest {

    private static final MineBunker BUNKER = new MineBunker(new ColonyPos(10, 20, 30), Side.SOUTH);

    @Test
    void theFirstLevelAndEveryThirdAfterItHaveABunker() {
        assertTrue(MineBunker.atLevel(0));
        assertFalse(MineBunker.atLevel(1));
        assertFalse(MineBunker.atLevel(2));
        assertTrue(MineBunker.atLevel(3));
        assertFalse(MineBunker.atLevel(5));
        assertTrue(MineBunker.atLevel(6));
    }

    @Test
    void theDoorIsTheMiddleLaneRightBehindTheWall() {
        assertEquals(new ColonyPos(10, 20, 31), BUNKER.door().get(0));
        assertEquals(new ColonyPos(10, 21, 31), BUNKER.door().get(1));
        assertFalse(BUNKER.room().contains(new ColonyPos(9, 20, 31)), "o lado da porta fica rocha");
        assertFalse(BUNKER.room().contains(new ColonyPos(10, 22, 31)), "o alto da porta fica rocha");
    }

    @Test
    void theRoomIsThreeWideSixDeepAndThreeHigh() {
        assertEquals(3 * 6 * MineShaft.HEADROOM, BUNKER.room().size());
        assertTrue(BUNKER.room().contains(new ColonyPos(9, 20, 32)));
        assertTrue(BUNKER.room().contains(new ColonyPos(11, 22, 37)));
        assertFalse(BUNKER.room().contains(new ColonyPos(10, 20, 38)));
    }

    @Test
    void theProtectedVolumeHasExactlyOneDoorInEveryOrientation() {
        for (Side side : Side.values()) {
            MineBunker bunker = new MineBunker(BUNKER.wall(), side);
            Set<ColonyPos> cells = new HashSet<>(bunker.shell());
            assertEquals(144, cells.size());
            for (ColonyPos door : bunker.door()) {
                assertTrue(cells.add(door));
            }
            for (ColonyPos air : bunker.room()) {
                assertTrue(cells.add(air));
            }
            for (int row = 0; row <= 9; row++) {
                for (int lane = -3; lane <= 3; lane++) {
                    for (int height = -2; height <= 4; height++) {
                        ColonyPos cell = bunker.asGallery().cell(bunker.wall(), row, lane, height);
                        boolean inside = row >= 1 && row <= 8 && Math.abs(lane) <= 2 && height >= -1 && height <= 3;
                        assertEquals(inside, cells.contains(cell));
                        assertEquals(inside, bunker.protects(cell));
                    }
                }
            }
        }
    }

    @Test
    void fourBedsFitTwoPerSideWithTheHeadTowardTheBack() {
        Set<ColonyPos> used = new HashSet<>();
        for (int slot = 0; slot < MineBunker.BEDS; slot++) {
            ColonyPos foot = BUNKER.bedFoot(slot);
            ColonyPos head = BUNKER.bedHead(slot);
            assertEquals(foot.z() + 1, head.z(), "a cabeceira fica para o fundo");
            assertTrue(BUNKER.room().contains(foot) && BUNKER.room().contains(head));
            assertTrue(foot.x() != 10, "a pista do meio é o corredor");
            assertTrue(used.add(foot) && used.add(head), "duas camas no mesmo lugar");
        }
        assertFalse(used.contains(BUNKER.torch()));
        assertEquals(MineBunker.BEDS, Mine.ARMS);
    }

    @Test
    void theBedsAndTheTorchHaveFixedPlaces() {
        assertEquals(new ColonyPos(11, 20, 36), BUNKER.bedFoot(0));
        assertEquals(new ColonyPos(9, 20, 36), BUNKER.bedFoot(1));
        assertEquals(new ColonyPos(11, 20, 34), BUNKER.bedFoot(2));
        assertEquals(new ColonyPos(9, 20, 34), BUNKER.bedFoot(3));
        assertEquals(new ColonyPos(10, 21, 37), BUNKER.torch());

        MineBunker east = new MineBunker(BUNKER.wall(), Side.EAST);
        assertEquals(new ColonyPos(east.bedFoot(0).x() + 1, 20, east.bedFoot(0).z()), east.bedHead(0));
        for (int slot : new int[] {-1, MineBunker.BEDS}) {
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> BUNKER.bedFoot(slot));
        }
        assertFalse(MineBunker.atLevel(-1));
    }

    @Test
    void theVolumeIsTheRoomTheDoorAndTheRockAround() {
        Set<ColonyPos> volume = new HashSet<>(BUNKER.volume());

        assertEquals(144 + 2 + 54, volume.size());
        for (ColonyPos cell : volume) {
            boolean open = BUNKER.door().contains(cell) || BUNKER.room().contains(cell);

            assertEquals(open, BUNKER.contains(cell), cell.toString());
        }
        assertTrue(BUNKER.contains(BUNKER.torch()));
    }
}
