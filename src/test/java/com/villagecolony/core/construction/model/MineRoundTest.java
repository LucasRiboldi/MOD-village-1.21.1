package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** As peças da rede da mina: forma, células, rocha que as segura e tochas (ADR-042, Regras 423, 425 e 448). */
class MineRoundTest {

    private static final ColonyPos FEET = new ColonyPos(100, 20, 200);

    private static ColonyPos cell(Side side, int length, MineRound.Shape shape, int row, int lane, int height) {
        return new MineRound.Gallery(side, length, shape).cell(FEET, row, lane, height);
    }

    @Test
    void aStraightGalleryRunsAheadWithItsLanesToTheRight() {
        assertEquals(new ColonyPos(100, 20, 195), cell(Side.NORTH, 9, MineRound.Shape.STRAIGHT, 5, 0, 0));
        assertEquals(new ColonyPos(101, 22, 195), cell(Side.NORTH, 9, MineRound.Shape.STRAIGHT, 5, 1, 2));
        assertEquals(new ColonyPos(109, 20, 199), cell(Side.EAST, 9, MineRound.Shape.STRAIGHT, 9, -1, 0));
    }

    @Test
    void aTurnBendsAfterTheFourthRowAndStaysLevel() {
        assertEquals(new ColonyPos(100, 20, 196), cell(Side.NORTH, 8, MineRound.Shape.TURN_LEFT, 4, 0, 0));
        assertEquals(new ColonyPos(99, 20, 196), cell(Side.NORTH, 8, MineRound.Shape.TURN_LEFT, 5, 0, 0));
        assertEquals(new ColonyPos(96, 21, 195), cell(Side.NORTH, 8, MineRound.Shape.TURN_LEFT, 8, 1, 1));
        assertEquals(new ColonyPos(104, 20, 204), cell(Side.EAST, 8, MineRound.Shape.TURN_RIGHT, 8, 0, 0));
        assertEquals(new ColonyPos(103, 20, 204), cell(Side.EAST, 8, MineRound.Shape.TURN_RIGHT, 8, 1, 0));
    }

    @Test
    void aDescentHasALandingBeforeTheFirstStep() {
        assertEquals(20, cell(Side.SOUTH, 14, MineRound.Shape.DOWN_LEFT, 7, 0, 0).y());
        assertEquals(19, cell(Side.SOUTH, 14, MineRound.Shape.DOWN_LEFT, 8, 0, 0).y());
        assertEquals(new ColonyPos(109, 13, 205), cell(Side.SOUTH, 14, MineRound.Shape.DOWN_LEFT, 14, 0, 0));
        assertEquals(20, cell(Side.SOUTH, 16, MineRound.Shape.DOWN_RIGHT, 8, 0, 0).y());
        assertEquals(new ColonyPos(90, 12, 206), cell(Side.SOUTH, 16, MineRound.Shape.DOWN_RIGHT, 16, 0, 0));
        assertTrue(MineRound.Shape.DOWN_LEFT.descends() && MineRound.Shape.DOWN_RIGHT.descends());
        assertFalse(MineRound.Shape.STRAIGHT.descends() || MineRound.Shape.TURN_LEFT.descends()
                || MineRound.Shape.TURN_RIGHT.descends());
    }

    @ParameterizedTest
    @EnumSource(MineRound.Shape.class)
    void aGalleryHasTheLengthItsShapeNeeds(MineRound.Shape shape) {
        int least = switch (shape) {
            case STRAIGHT -> 1;
            case TURN_LEFT, TURN_RIGHT -> 8;
            case DOWN_LEFT -> 14;
            case DOWN_RIGHT -> 16;
        };

        assertEquals(least, shape.minLength());
        assertEquals(least, new MineRound.Gallery(Side.EAST, least, shape).length());
        assertEquals(32, new MineRound.Gallery(Side.EAST, 32, shape).length());
        assertThrows(IllegalArgumentException.class, () -> new MineRound.Gallery(Side.EAST, least - 1, shape));
        assertThrows(IllegalArgumentException.class, () -> new MineRound.Gallery(Side.EAST, 33, shape));
    }

    /** A pergunta pela célula responde o mesmo que a lista das células abertas, em toda forma e todo rumo. */
    @ParameterizedTest
    @EnumSource(MineRound.Shape.class)
    void theRoundKnowsItsCellsAndTheRockThatHoldsThem(MineRound.Shape shape) {
        for (Side side : Side.values()) {
            int length = shape.minLength() + 2;
            MineRound.Gallery gallery = new MineRound.Gallery(side, length, shape);
            MineRound round = new MineRound(FEET, List.of(gallery), false);
            Set<ColonyPos> open = new HashSet<>();
            Set<ColonyPos> rock = new HashSet<>();

            for (int row = 1; row <= length; row++) {
                for (int lane = -1; lane <= 1; lane++) {
                    for (int height = 0; height < 3; height++) {
                        open.add(gallery.cell(FEET, row, lane, height));
                    }
                    rock.add(gallery.cell(FEET, row, lane, -1));
                    rock.add(gallery.cell(FEET, row, lane, 3));
                }
            }
            rock.removeAll(open);

            for (int dx = -20; dx <= 20; dx++) {
                for (int dz = -20; dz <= 20; dz++) {
                    for (int dy = -12; dy <= 5; dy++) {
                        ColonyPos at = new ColonyPos(FEET.x() + dx, FEET.y() + dy, FEET.z() + dz);

                        assertEquals(open.contains(at), round.contains(at), shape + " " + side + " aberta em " + at);
                        assertEquals(rock.contains(at), round.supports(at), shape + " " + side + " rocha em " + at);
                    }
                }
            }
        }
    }

    @Test
    void theTorchesStartHalfASpacingFromTheMouth() {
        MineRound round = new MineRound(FEET, List.of(new MineRound.Gallery(Side.EAST, 9),
                new MineRound.Gallery(Side.WEST, 3), new MineRound.Gallery(Side.NORTH, 2)), false);

        assertEquals(List.of(
                new MineShaft.WallLight(new ColonyPos(103, 21, 201), Side.SOUTH),
                new MineShaft.WallLight(new ColonyPos(109, 21, 201), Side.SOUTH),
                new MineShaft.WallLight(new ColonyPos(97, 21, 199), Side.NORTH)), round.lights());
    }

    @Test
    void eachTorchHasOtherWallsToHangOn() {
        MineRound round = new MineRound(FEET, List.of(new MineRound.Gallery(Side.EAST, 9), new MineRound.Gallery(Side.NORTH, 2)), false);

        assertEquals(List.of(
                List.of(new MineShaft.WallLight(new ColonyPos(103, 21, 199), Side.NORTH),
                        new MineShaft.WallLight(new ColonyPos(102, 21, 201), Side.SOUTH),
                        new MineShaft.WallLight(new ColonyPos(102, 21, 199), Side.NORTH),
                        new MineShaft.WallLight(new ColonyPos(104, 21, 201), Side.SOUTH),
                        new MineShaft.WallLight(new ColonyPos(104, 21, 199), Side.NORTH)),
                List.of(new MineShaft.WallLight(new ColonyPos(109, 21, 199), Side.NORTH),
                        new MineShaft.WallLight(new ColonyPos(108, 21, 201), Side.SOUTH),
                        new MineShaft.WallLight(new ColonyPos(108, 21, 199), Side.NORTH))), round.spareLights());
    }

    @Test
    void aFinishedRoundIsTheSameOneClosed() {
        MineRound round = new MineRound(FEET, List.of(new MineRound.Gallery(Side.EAST, 9)), false);

        assertEquals(new MineRound(FEET, round.galleries(), true), round.finish());
    }
}
