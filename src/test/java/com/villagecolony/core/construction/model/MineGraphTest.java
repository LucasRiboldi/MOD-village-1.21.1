package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O mapa guardado da mina: degraus deslocados, níveis abertos, rondas, rampa e bunkers (ADR-042, Regras 425 e 434). */
class MineGraphTest {

    private static final ColonyPos ENTRY = new ColonyPos(10, 70, -20);

    private static ColonyPos above(ColonyPos at) {
        return new ColonyPos(at.x(), at.y() + 1, at.z());
    }

    private static ColonyPos below(ColonyPos at) {
        return new ColonyPos(at.x(), at.y() - 1, at.z());
    }

    /** As células das duas escadas do nível, com os patamares delas, sem os salões. */
    private static Set<ColonyPos> stairCells(MineShaft stage) {
        Set<ColonyPos> cells = new HashSet<>();

        for (int index = 0; index < stage.carved(); index++) {
            cells.add(stage.positionAt(index));
        }
        for (int index = stage.shared(); index < stage.armStairEnd(); index++) {
            cells.add(stage.positionAt(index));
        }
        for (int index = stage.armEnd(); index < stage.armEnd() + stage.landingBlocks(); index++) {
            cells.add(stage.positionAt(index));
        }
        return cells;
    }

    /** O piso é o bloco debaixo de uma célula da escada que nenhum ramal do nível cava. */
    private static Set<ColonyPos> solidUnderTheStair(MineShaft stage) {
        Set<ColonyPos> dug = new HashSet<>();
        MineShaft arm = stage;

        for (int count = 0; count < Mine.ARMS; count++, arm = arm.turned()) {
            dug.addAll(arm.plannedCells());
        }

        Set<ColonyPos> floors = new HashSet<>();

        for (ColonyPos cell : stairCells(stage)) {
            if (!dug.contains(below(cell))) {
                floors.add(below(cell));
            }
        }
        return floors;
    }

    @Test
    void aShiftMovesThePanelSidewaysWithoutChangingItsHeight() {
        MineGraph graph = new MineGraph();
        ColonyPos first = new ColonyPos(5, 60, 7);
        MineGraph.StairShift shift = new MineGraph.StairShift(first, Side.EAST, 2);

        assertFalse(graph.hasShift(first));
        graph.recordShift(shift);

        assertTrue(graph.hasShift(first));
        assertFalse(graph.hasShift(new ColonyPos(7, 60, 7)), "a chave é o degrau de origem, e não o deslocado");
        assertEquals(List.of(shift), List.copyOf(graph.stairShifts()));
        assertEquals(Set.of(new ColonyPos(7, 59, 7), new ColonyPos(8, 59, 7), new ColonyPos(9, 59, 7)), graph.stairFloors());

        Set<ColonyPos> open = new HashSet<>();

        for (int x = 7; x <= 9; x++) {
            for (int y = 60; y <= 62; y++) {
                open.add(new ColonyPos(x, y, 7));
            }
        }
        assertEquals(open, graph.shiftedCells());
        assertEquals(1, graph.revision());
    }

    @Test
    void aShiftFollowsTheLaneSideAlsoOnTheOtherAxis() {
        MineGraph graph = new MineGraph();

        graph.recordShift(new MineGraph.StairShift(new ColonyPos(5, 60, 7), Side.NORTH, -2));

        // Duas para trás do norte é z = 9, e as três pistas vão para o norte.
        assertEquals(Set.of(new ColonyPos(5, 59, 9), new ColonyPos(5, 59, 8), new ColonyPos(5, 59, 7)), graph.stairFloors());
        assertEquals(9, graph.shiftedCells().size());
    }

    @Test
    void theFirstShiftOfAStepIsTheOneThatStays() {
        MineGraph graph = new MineGraph();
        ColonyPos first = new ColonyPos(5, 60, 7);
        MineGraph.StairShift kept = new MineGraph.StairShift(first, Side.EAST, 1);

        graph.recordShift(kept);
        graph.recordShift(new MineGraph.StairShift(first, Side.EAST, -1));

        assertEquals(List.of(kept), List.copyOf(graph.stairShifts()));
        assertEquals(1, graph.revision(), "o segundo registro do mesmo degrau não muda a geometria");
        assertEquals(3, graph.stairFloors().size());
    }

    @ParameterizedTest
    @ValueSource(ints = {-3, 0, 3})
    void aShiftOutsideTheTwoBlocksIsRefused(int offset) {
        assertThrows(IllegalArgumentException.class, () -> new MineGraph.StairShift(ENTRY, Side.EAST, offset));
    }

    @Test
    void onlyTheStairsOfTheLevelAreStairCuts() {
        MineShaft stage = MineShaft.from(ENTRY, Side.SOUTH);

        assertFalse(MineGraph.isStairCut(stage, -1));
        assertTrue(MineGraph.isStairCut(stage, 0));
        assertTrue(MineGraph.isStairCut(stage, stage.carved() - 1));
        assertFalse(MineGraph.isStairCut(stage, stage.carved()), "o salão do nível não é escada");
        assertFalse(MineGraph.isStairCut(stage, stage.shared() - 1));
        assertTrue(MineGraph.isStairCut(stage, stage.shared()), "o ramal começa por uma escada");
        assertTrue(MineGraph.isStairCut(stage, stage.armStairEnd() - 1));
        assertFalse(MineGraph.isStairCut(stage, stage.armStairEnd()));
        assertFalse(MineGraph.isStairCut(MineShaft.ramp(ENTRY, Side.SOUTH, 4), 0), "a rampa não é descida");
    }

    @Test
    void onlyTheNineCellsOfTheShiftedStepMove() {
        MineShaft stage = MineShaft.from(ENTRY, Side.SOUTH);
        MineGraph graph = new MineGraph();

        for (int index = 0; index < stage.carved(); index++) {
            assertEquals(stage.positionAt(index), graph.positionAt(stage, index), "sem deslocamento nada muda");
        }

        graph.recordShift(new MineGraph.StairShift(stage.positionAt(MineShaft.STAIR_STEP_BLOCKS), Side.WEST, 1));

        for (int index = 0; index < stage.armStairEnd(); index++) {
            ColonyPos planned = stage.positionAt(index);
            boolean moved = index >= MineShaft.STAIR_STEP_BLOCKS && index < 2 * MineShaft.STAIR_STEP_BLOCKS;

            assertEquals(moved ? new ColonyPos(planned.x() - 1, planned.y(), planned.z()) : planned,
                    graph.positionAt(stage, index), "célula " + index);
        }
    }

    @Test
    void theWalkingPointGoesWithTheShiftedStep() {
        MineShaft stage = MineShaft.opening(ENTRY, Side.SOUTH);
        List<ColonyPos> planned = stage.waypoints();
        MineGraph graph = new MineGraph();

        assertEquals(planned, graph.stairWaypoints(stage));

        graph.recordShift(new MineGraph.StairShift(above(planned.get(1)), Side.EAST, 2));

        List<ColonyPos> walked = graph.stairWaypoints(stage);
        ColonyPos moved = planned.get(1);

        assertEquals(planned.size(), walked.size());
        assertEquals(new ColonyPos(moved.x() + 2, moved.y(), moved.z()), walked.get(1));
        for (int index = 0; index < planned.size(); index++) {
            if (index != 1) {
                assertEquals(planned.get(index), walked.get(index), "o ponto " + index + " não foi deslocado");
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void theFloorOfALevelIsTheRockUnderItsStairs(Side descent) {
        for (MineShaft stage : List.of(MineShaft.from(ENTRY, descent), MineShaft.straightOpening(ENTRY, descent),
                MineShaft.opening(ENTRY, descent), new MineShaft(ENTRY, descent, descent.opposite()))) {
            Set<ColonyPos> floors = MineGraph.stageFloors(stage);

            assertFalse(floors.isEmpty());
            assertEquals(solidUnderTheStair(stage), floors, "piso do nível " + stage);
        }
    }

    @Test
    void aRecordedLevelKeepsItsFloorAndTheWayToTheNextOne() {
        MineShaft stage = MineShaft.from(ENTRY, Side.EAST);
        MineGraph graph = new MineGraph();

        assertEquals(Optional.empty(), graph.stairTo(stage.deepened().entry()));
        graph.recordStage(stage);

        Set<ColonyPos> expected = new HashSet<>(MineGraph.stageFloors(stage));
        expected.add(ENTRY);

        assertEquals(expected, graph.stairFloors());
        assertEquals(Optional.of(stage), graph.stairTo(stage.deepened().entry()));
        assertEquals(List.of(stage), List.copyOf(graph.previousStages()));
        assertEquals(1, graph.revision());

        graph.recordStage(stage);
        assertEquals(1, graph.revision(), "o mesmo nível não entra duas vezes");
    }

    @Test
    void aRampIsNoLevelAndNoSourceOfAnotherRamp() {
        MineShaft ramp = MineShaft.ramp(ENTRY, Side.EAST, 5);
        MineShaft stage = MineShaft.from(ENTRY, Side.EAST);
        MineGraph graph = new MineGraph();

        graph.recordStage(ramp);
        graph.recordRampSource(ramp);
        assertTrue(graph.previousStages().isEmpty());
        assertEquals(0, graph.revision());
        assertEquals(Optional.empty(), graph.rampSource());

        graph.recordRampSource(stage);
        graph.recordRampSource(ramp);
        assertEquals(Optional.of(stage), graph.rampSource());
    }

    @Test
    void aRoundIsFoundByItsFeetAndReplacedByTheFinishedOne() {
        MineGraph graph = new MineGraph();
        MineRound open = new MineRound(ENTRY, List.of(new MineRound.Gallery(Side.EAST, 5)), false);

        graph.recordRound(open);
        assertEquals(Optional.of(open), graph.roundAt(ENTRY));
        assertEquals(Optional.empty(), graph.roundAt(above(ENTRY)));

        graph.recordRound(open.finish());
        assertEquals(List.of(open.finish()), List.copyOf(graph.rounds()));
        assertEquals(2, graph.revision());
    }

    /** Regra 776: a rocha que segura a rede sai de uma lista pronta, igual à pergunta feita peça por peça. */
    @Test
    void theRockThatHoldsTheRoundsIsKnownWithoutAskingEachRound() {
        MineGraph graph = new MineGraph();
        List<MineRound> rounds = new java.util.ArrayList<>();
        int away = 0;

        for (MineRound.Shape shape : MineRound.Shape.values()) {
            ColonyPos feet = new ColonyPos(ENTRY.x() + away++ * 3, ENTRY.y(), ENTRY.z());

            rounds.add(new MineRound(feet, List.of(new MineRound.Gallery(Side.EAST, 18, shape),
                    new MineRound.Gallery(Side.NORTH, 18, shape)), false));
            graph.recordRound(rounds.getLast());
        }

        for (int x = -24; x <= 36; x++) {
            for (int y = -22; y <= 5; y++) {
                for (int z = -24; z <= 24; z++) {
                    ColonyPos cell = new ColonyPos(ENTRY.x() + x, ENTRY.y() + y, ENTRY.z() + z);

                    assertEquals(rounds.stream().anyMatch(round -> round.supports(cell)), graph.holdsARound(cell), cell.toString());
                }
            }
        }
    }

    /** Regra 776: a peça trocada por outra leva a rocha dela da lista, e a rocha dividida com a vizinha fica. */
    @Test
    void aReplacedRoundTakesItsRockOffTheList() {
        MineGraph graph = new MineGraph();
        MineRound first = new MineRound(ENTRY, List.of(new MineRound.Gallery(Side.EAST, 5)), false);
        ColonyPos next = new ColonyPos(ENTRY.x() + 3, ENTRY.y(), ENTRY.z());
        ColonyPos own = new ColonyPos(ENTRY.x() + 1, ENTRY.y() - 1, ENTRY.z());
        ColonyPos shared = new ColonyPos(ENTRY.x() + 5, ENTRY.y() - 1, ENTRY.z());

        graph.recordRound(first);
        graph.recordRound(new MineRound(next, List.of(new MineRound.Gallery(Side.EAST, 5)), false));
        graph.recordRound(first.finish());
        assertTrue(graph.holdsARound(own));

        graph.recordRound(new MineRound(ENTRY, List.of(), true));
        assertFalse(graph.holdsARound(own));
        assertTrue(graph.holdsARound(shared));
    }

    @Test
    void everyBunkerOfTheMineIsProtected() {
        MineGraph graph = new MineGraph();
        MineBunker first = new MineBunker(ENTRY, Side.EAST);
        MineBunker second = new MineBunker(new ColonyPos(10, 34, -20), Side.WEST);

        assertFalse(graph.protectsBunker(first.torch()));
        graph.recordBunker(first);
        graph.recordBunker(second);

        assertEquals(List.of(first, second), List.copyOf(graph.bunkers()));
        assertTrue(graph.protectsBunker(first.torch()));
        assertTrue(graph.protectsBunker(second.torch()));
        assertFalse(graph.protectsBunker(new ColonyPos(10, 50, -20)));
        assertEquals(2, graph.revision());
    }
}
