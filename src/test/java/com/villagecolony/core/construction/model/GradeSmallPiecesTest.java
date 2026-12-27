package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 729 (ADR-102): o anel reto em volta das peças pequenas. */
class GradeSmallPiecesTest {

    private static final int SIDE = 24;

    private final int[][] target = new int[SIDE][SIDE];
    private final GradePlan.Kind[][] kinds = new GradePlan.Kind[SIDE][SIDE];
    private final boolean[][] held = new boolean[SIDE][SIDE];

    GradeSmallPiecesTest() {
        for (int x = 0; x < SIDE; x++) {
            Arrays.fill(target[x], 70);
            Arrays.fill(kinds[x], GradePlan.Kind.FREE);
        }
    }

    private int[] row(GradeSmallPieces.Piece... pieces) {
        int[][] settled = GradeSmallPieces.flatten(target, kinds, held, List.of(pieces));

        return java.util.stream.IntStream.rangeClosed(8, 16).map(x -> settled[x][12]).toArray();
    }

    private GradeSmallPieces.Piece post(int height) {
        kinds[12][12] = GradePlan.Kind.OUT;

        return new GradeSmallPieces.Piece(List.of(new int[] {12, 12, height}));
    }

    @Test
    void theBlockBesideTheLampStaysAtItsGroundAndTheRestComesInSteps() {
        assertArrayEquals(new int[] {70, 70, 71, 72, 70, 72, 71, 70, 70}, row(post(72)));
    }

    @Test
    void theColumnOfAnotherRuleStays() {
        for (boolean[] column : held) {
            column[12] = true;
        }

        assertArrayEquals(new int[] {70, 70, 70, 70, 70, 70, 70, 70, 70}, row(post(72)));
    }

    /** A peça bem acima do chão não vira torre com paredão mais longe. */
    @Test
    void aPieceTooFarFromTheGroundIsLeftAlone() {
        assertArrayEquals(new int[] {70, 70, 70, 70, 70, 70, 70, 70, 70}, row(post(80)));
    }

    /** O canteiro que desce a encosta tem o chão ao lado na altura de cada ponta dele. */
    @Test
    void thePieceOnASlopeFollowsItself() {
        for (int x = 0; x < SIDE; x++) {
            Arrays.fill(target[x], 60 + x);
        }

        List<int[]> cells = new java.util.ArrayList<>();

        for (int x = 9; x <= 15; x++) {
            kinds[x][12] = GradePlan.Kind.OUT;
            cells.add(new int[] {x, 12, 60 + x});
        }

        int[][] settled = GradeSmallPieces.flatten(target, kinds, held, List.of(new GradeSmallPieces.Piece(cells)));

        for (int x = 10; x <= 14; x++) {
            assertEquals(60 + x, settled[x][13], "ao lado da coluna " + x);
        }
    }

    @Test
    void columnsApartAreDifferentPieces() {
        List<int[]> cells = List.of(new int[] {1, 1, 70}, new int[] {2, 2, 70}, new int[] {6, 6, 75}, new int[] {3, 2, 70});

        assertEquals(List.of(1, 3), GradeSmallPieces.split(cells).stream().map(piece -> piece.cells().size()).sorted().toList());
    }

    /** Regra 733: a fonte sozinha com terra arada puxa o chão até três blocos; a fonte sem terra arada, ou o tanque, não. */
    @Test
    void theLoneSourceOfABedLevelsTheGroundAroundIt() {
        List<int[]> farmland = List.of(new int[] {11, 12, 71}, new int[] {13, 12, 72});
        List<int[]> around = GradeSmallPieces.watered(farmland, List.of(new int[] {12, 12, 71}));

        assertEquals(22, around.size(), "as 25 colunas a até dois blocos, sem o canteiro; a terceira é o anel da peça");
        assertEquals(71, around.stream().filter(cell -> cell[0] == 10 && cell[1] == 12).findFirst().orElseThrow()[2]);
        assertEquals(72, around.stream().filter(cell -> cell[0] == 14 && cell[1] == 12).findFirst().orElseThrow()[2]);
        assertEquals(List.of(), GradeSmallPieces.watered(List.of(), List.of(new int[] {12, 12, 71})));
        assertEquals(List.of(), GradeSmallPieces.watered(farmland, List.of(new int[] {12, 12, 71}, new int[] {12, 13, 71})));
    }
}
