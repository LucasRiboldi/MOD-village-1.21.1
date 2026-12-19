package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Eixo, metade e formato saem na posição da planta (ADR-036 19). */
class ShapeStatesTest {

    @Test
    void maeConnectionsRotateWithTheirValuesAndKeepInvariantProperties() {
        var states = Map.of("north", "true", "east", "false", "south", "false", "west", "true",
                "hinge", "right", "age", "7");
        assertEquals(Map.of("east", "true", "south", "false", "west", "false", "north", "true",
                "hinge", "right", "age", "7"), ShapeStates.turned(states, 1));
        assertEquals(states, ShapeStates.turned(ShapeStates.turned(states, 1), 3));
    }

    @Test
    void maeNumericRotationUsesSixteenSteps() {
        assertEquals(Map.of("rotation", "1"), ShapeStates.turned(Map.of("rotation", "13"), 1));
        assertEquals(Map.of("rotation", "13"), ShapeStates.turned(Map.of("rotation", "13"), 4));
    }

    @Test
    void axisHalfSlabTypeAndStairShapePass() {
        assertEquals(Map.of("axis", "x"), ShapeStates.of(Map.of("axis", "x")));
        assertEquals(Map.of("half", "top", "shape", "outer_left"),
                ShapeStates.of(Map.of("half", "top", "shape", "outer_left", "facing", "east")));
        assertEquals(Map.of("type", "double"), ShapeStates.of(Map.of("type", "double")));
    }

    @Test
    void doorHalvesChestTypesAndOtherStatesStayOut() {
        assertEquals(Map.of(), ShapeStates.of(Map.of("half", "upper")), "metade de porta tem dono próprio");
        assertEquals(Map.of(), ShapeStates.of(Map.of("type", "left")), "tipo de baú tem dono próprio");
        assertEquals(Map.of(), ShapeStates.of(Map.of("waterlogged", "true", "open", "false")));
        assertEquals(Map.of(), ShapeStates.of(Map.of("shape", "ascending_east")), "trilho gira diferente");
    }

    /** Regra 540: o alçapão em pé continua em pé na obra; a porta aberta do molde não passa. */
    @Test
    void theUprightTrapdoorPassesAndTheOpenDoorDoesNot() {
        assertEquals(Map.of("half", "top", "open", "true"), ShapeStates.of(Map.of("half", "top", "open", "true")));
        assertEquals(Map.of("half", "top"), ShapeStates.of(Map.of("half", "top", "open", "false")));
        assertEquals(Map.of(), ShapeStates.of(Map.of("half", "lower", "open", "true")));
    }

    /** Regra 554: o lampião do teto continua pendurado na obra. */
    @Test
    void theHangingLanternPasses() {
        assertEquals(Map.of("hanging", "true"), ShapeStates.of(Map.of("hanging", "true", "waterlogged", "false")));
        assertEquals(Map.of(), ShapeStates.of(Map.of("hanging", "false")));
    }

    @Test
    void theStateTextOfAJigsawIsRead() {
        assertEquals(Map.of("half", "top", "shape", "straight"),
                ShapeStates.parse("minecraft:oak_stairs[facing=east,half=top,shape=straight,waterlogged=false]"));
        assertEquals(Map.of(), ShapeStates.parse("minecraft:stone"));
    }

    @Test
    void aQuarterTurnSwapsTheHorizontalAxis() {
        assertEquals(Map.of("axis", "z"), ShapeStates.turned(Map.of("axis", "x"), 1));
        assertEquals(Map.of("axis", "x"), ShapeStates.turned(Map.of("axis", "x"), 2));
        assertEquals(Map.of("axis", "x"), ShapeStates.turned(Map.of("axis", "z"), 3));
        assertEquals(Map.of("axis", "y"), ShapeStates.turned(Map.of("axis", "y"), 1));
        assertEquals(Map.of("half", "top"), ShapeStates.turned(Map.of("half", "top"), 1));
    }
}
