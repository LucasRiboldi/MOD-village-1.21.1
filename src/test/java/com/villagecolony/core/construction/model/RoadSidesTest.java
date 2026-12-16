package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** O lado da vila em que uma coluna fica (Regra 229). */
class RoadSidesTest {

    private static final ColonyPos CENTER = new ColonyPos(100, 64, -50);

    private static Side from(int dx, int dz) {
        return RoadSides.of(CENTER.x() + dx, CENTER.z() + dz, CENTER);
    }

    @Test
    void theSideIsTheAxisFartherFromTheCenter() {
        assertEquals(Side.EAST, from(9, 4));
        assertEquals(Side.WEST, from(-9, -4));
        assertEquals(Side.SOUTH, from(4, 9));
        assertEquals(Side.NORTH, from(-4, -9));
    }

    @Test
    void aTieGoesToTheEastOrToTheWest() {
        assertEquals(Side.EAST, from(5, 5));
        assertEquals(Side.EAST, from(5, -5));
        assertEquals(Side.WEST, from(-5, 5));
        assertEquals(Side.EAST, from(0, 0));
        assertEquals(Side.SOUTH, from(0, 1));
        assertEquals(Side.NORTH, from(0, -1));
    }
}
