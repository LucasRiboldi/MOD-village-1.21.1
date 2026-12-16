package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** As tochas da mina em caracol: no chão dos salões e na parede dos patamares (Regras 254 e 353). */
class MineShaftLightsTest {

    private static final MineShaft LEVEL = MineShaft.from(new ColonyPos(0, 70, 0), Side.SOUTH);

    private static MineShaft.WallLight light(int x, int y, int z, Side wall) {
        return new MineShaft.WallLight(new ColonyPos(x, y, z), wall);
    }

    /** O salão do nível tem o meio em (5, 0) e o do ramal, um caracol abaixo, em (-4, -8). */
    @Test
    void eachHallHasFourTorchesThreeBlocksFromItsMiddle() {
        assertEquals(new ColonyPos(5, 58, 0), LEVEL.hallCenter());
        assertEquals(new ColonyPos(-4, 46, -8), LEVEL.armHallCenter());

        List<ColonyPos> spots = LEVEL.lightSpots();

        assertEquals(8, spots.size());
        assertEquals(Set.of(new ColonyPos(2, 59, -3), new ColonyPos(2, 59, 3), new ColonyPos(8, 59, -3),
                new ColonyPos(8, 59, 3), new ColonyPos(-1, 47, -5), new ColonyPos(-1, 47, -11), new ColonyPos(-7, 47, -5),
                new ColonyPos(-7, 47, -11)), Set.copyOf(spots));
    }

    @Test
    void theRampHasNoHallToLight() {
        assertTrue(MineShaft.ramp(new ColonyPos(0, 40, 0), Side.EAST, 6).lightSpots().isEmpty());
    }

    @Test
    void armZeroLightsItsOwnLandingsAndTheOnesOfTheLevel() {
        List<MineShaft.WallLight> arm = List.of(light(0, 57, -9, Side.NORTH), light(6, 54, -8, Side.EAST),
                light(5, 51, -2, Side.SOUTH));
        List<MineShaft.WallLight> level = List.of(light(1, 69, 5, Side.SOUTH), light(-5, 66, 4, Side.WEST),
                light(-4, 63, -2, Side.NORTH));
        List<MineShaft.WallLight> both = new java.util.ArrayList<>(arm);

        both.addAll(level);
        assertEquals(both, LEVEL.landingLights());
        assertEquals(3, LEVEL.turned().landingLights().size(), "os outros ramais só têm os patamares deles");
    }

    @Test
    void aMineWithoutLandingsHasNoLandingTorch() {
        assertTrue(new MineShaft(new ColonyPos(0, 70, 0), Side.SOUTH, Side.NORTH).landingLights().isEmpty());
    }
}
