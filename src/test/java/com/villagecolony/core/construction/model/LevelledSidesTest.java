package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras 690 e 691 (ADR-095): o lado pronto descansa três dias, e a obra ao lado o reabre. */
class LevelledSidesTest {

    private static final LevelledSides.Side NORTH = side(10, 20, GradeSides.Face.NORTH);

    private final LevelledSides sides = new LevelledSides();
    private final UUID colony = UUID.randomUUID();

    @Test
    void aFinishedSideRestsForThreeDays() {
        sides.finish(colony, NORTH, 7);

        assertEquals(0, sides.age(colony, NORTH, 7));
        assertEquals(1, sides.age(colony, NORTH, 8));
        assertEquals(2, sides.age(colony, NORTH, 9));
        assertTrue(sides.isResting(colony, NORTH, 9));
        assertFalse(sides.isResting(colony, NORTH, 10), "no terceiro dia seguinte ele é avaliado de novo");
    }

    @Test
    void eachSideOfEachColonyIsItsOwn() {
        sides.finish(colony, NORTH, 7);

        assertFalse(sides.isResting(colony, side(10, 20, GradeSides.Face.EAST), 7));
        assertFalse(sides.isResting(UUID.randomUUID(), NORTH, 7));
    }

    /** O jogador que volta o relógio não prende o lado para sempre. */
    @Test
    void aClockTurnedBackDoesNotLockTheSide() {
        sides.finish(colony, NORTH, 7);

        assertFalse(sides.isResting(colony, NORTH, 2));
    }

    @Test
    void aNewBuildingReopensTheSidesWithinSixteenBlocks() {
        LevelledSides.Side near = side(31, 20, GradeSides.Face.EAST);
        LevelledSides.Side far = side(32, 20, GradeSides.Face.EAST);

        sides.finish(colony, near, 7);
        sides.finish(colony, far, 7);
        sides.reopenAround(colony, side(10, 20, GradeSides.Face.NORTH)); // vai até x = 15: a primeira fica a 16, a segunda a 17

        assertFalse(sides.isResting(colony, near, 7));
        assertTrue(sides.isResting(colony, far, 7));
    }

    /** Regra 755: a árvore que saiu devolve só o lado dela à fila. */
    @Test
    void oneSideIsReopenedAlone() {
        LevelledSides.Side east = side(10, 20, GradeSides.Face.EAST);

        sides.reopen(colony, NORTH);
        sides.finish(colony, NORTH, 7);
        sides.finish(colony, east, 7);
        sides.reopen(colony, NORTH);

        assertFalse(sides.isResting(colony, NORTH, 7));
        assertTrue(sides.isResting(colony, east, 7));
    }

    @Test
    void theSidesOfARemovedBuildingAreForgotten() {
        LevelledSides.Side gone = side(60, 60, GradeSides.Face.WEST);

        sides.finish(colony, NORTH, 7);
        sides.finish(colony, gone, 7);
        sides.keepOnly(colony, Set.of(NORTH));

        assertTrue(sides.isResting(colony, NORTH, 7));
        assertFalse(sides.isResting(colony, gone, 7));
    }

    @Test
    void theStripIsTheRowTouchingTheWall() {
        assertEquals(List.of("10,19", "11,19", "12,19", "13,19", "14,19", "15,19"), strip(NORTH));
        assertEquals(List.of("16,20", "16,21", "16,22", "16,23"), strip(side(10, 20, GradeSides.Face.EAST)));
        assertEquals("10,24", strip(side(10, 20, GradeSides.Face.SOUTH)).getFirst());
        assertEquals("9,20", strip(side(10, 20, GradeSides.Face.WEST)).getFirst());
    }

    private static List<String> strip(LevelledSides.Side side) {
        return side.strip().stream().map(at -> at[0] + "," + at[1]).toList();
    }

    /** O lado de uma casa de 6 por 4. */
    private static LevelledSides.Side side(int x, int z, GradeSides.Face face) {
        return new LevelledSides.Side(x, z, x + 5, z + 3, 64, face);
    }
}
