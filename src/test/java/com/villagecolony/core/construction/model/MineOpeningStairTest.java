package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A boca da mina desce por uma escada reta de 10 degraus, e o salão fica no fim dela — Regra 426, ADR-076. */
class MineOpeningStairTest {

    private static final ColonyPos MOUTH = new ColonyPos(100, 70, -40);

    @Test
    void theFirstDescentIsTenStraightStepsAwayFromTheVillage() {
        for (Side descent : Side.values()) {
            MineShaft opening = MineShaft.straightOpening(MOUTH, descent);
            Side sideways = descent.clockwise().opposite();

            for (int row = 1; row <= MineShaft.DESCENT; row++) {
                for (int lane = 0; lane < MineShaft.STAIR_LANES; lane++) {
                    ColonyPos feet = opening.positionAt((row - 1) * MineShaft.STAIR_STEP_BLOCKS
                            + lane * MineShaft.STAIR_HEADROOM);
                    assertEquals(new ColonyPos(
                            MOUTH.x() + descent.offsetX() * row + sideways.offsetX() * lane,
                            MOUTH.y() + 1 - Math.min(row, MineShaft.OPENING_STEPS),
                            MOUTH.z() + descent.offsetZ() * row + sideways.offsetZ() * lane), feet,
                            descent + ": fileira " + row + ", pista " + lane);
                }
            }
            assertEquals(MOUTH.y() + 1 - MineShaft.OPENING_STEPS,
                    opening.positionAt(MineShaft.CARVED - MineShaft.STAIR_STEP_BLOCKS).y(), "10 blocos de descida");
        }
    }

    @Test
    void theHallOpensAtTheEndOfTheStairFromItsMiddleLane() {
        for (Side descent : Side.values()) {
            MineShaft opening = MineShaft.straightOpening(MOUTH, descent);
            ColonyPos last = opening.positionAt(MineShaft.CARVED - MineShaft.STAIR_STEP_BLOCKS + MineShaft.STAIR_HEADROOM);
            ColonyPos first = opening.positionAt(MineShaft.CARVED);

            assertEquals(new ColonyPos(last.x() + descent.offsetX(), last.y(), last.z() + descent.offsetZ()), first,
                    descent + ": a primeira célula do salão encosta na pista do meio do último degrau");
            assertEquals(MOUTH.y() - MineShaft.OPENING_STEPS, opening.hallFloor().y());
        }
    }

    @Test
    void onlyTheMouthIsStraightAndItKeepsItsShapeWhenTurnedOrRerouted() {
        MineShaft opening = MineShaft.straightOpening(MOUTH, Side.NORTH);

        assertTrue(opening.turned().straight());
        assertTrue(opening.rerouted().straight());
        assertFalse(opening.deepened().straight());
        assertTrue(opening.deepened().landings());
        assertFalse(opening.levelLandings(), "a escada reta não tem dobra nem patamar");
        assertEquals(MineShaft.ARM_END + MineShaft.HELIX_LANDING_BLOCKS, opening.plannedCells().size());
    }

    @Test
    void theStepToTheNextLevelTellsTheStraightMouthFromAnySpiral() {
        Set<ColonyPos> spirals = new HashSet<>();
        for (Side descent : Side.values()) {
            for (Side gallery : Side.values()) {
                spirals.add(new MineShaft(new ColonyPos(0, 0, 0), descent, gallery).deepened().entry());
            }
        }
        for (Side descent : Side.values()) {
            ColonyPos step = MineShaft.straightOpening(new ColonyPos(0, 0, 0), descent).deepened().entry();
            assertFalse(spirals.contains(step), descent + ": o passo da boca reta é igual ao de um caracol: " + step);
            assertNotEquals(0, step.y());
        }
    }
}
