package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras 685 a 688 (ADR-095): o plano de alturas por lado de construção. */
class GradeSidesTest {

    private static final int WIDTH = 60;
    private static final int DEPTH = 24;

    private final int[][] natural = grid(80);
    private final int[][] target = grid(80);
    private final GradePlan.Kind[][] kinds = new GradePlan.Kind[WIDTH][DEPTH];
    private final boolean[][] street = new boolean[WIDTH][DEPTH];
    private final boolean[][] held = new boolean[WIDTH][DEPTH];
    private final int[][] caps = CutLimit.noAccess(WIDTH, DEPTH);

    GradeSidesTest() {
        for (GradePlan.Kind[] row : kinds) {
            Arrays.fill(row, GradePlan.Kind.FREE);
        }
    }

    private static int[][] grid(int y) {
        int[][] grid = new int[WIDTH][DEPTH];

        for (int[] row : grid) {
            Arrays.fill(row, y);
        }

        return grid;
    }

    /** Uma casa que vai de uma ponta à outra em z, para o lado ser uma linha só. */
    private GradeSides.Base wall(int minX, int maxX, int level) {
        for (int x = minX; x <= maxX; x++) {
            Arrays.fill(kinds[x], GradePlan.Kind.OUT);
        }

        return new GradeSides.Base(new GradeCorridors.Room(minX, 0, maxX, DEPTH - 1, level), 1, false, List.of());
    }

    private int[] row(int[][] heights, int from, int to) {
        return java.util.stream.IntStream.rangeClosed(from, to).map(x -> heights[x][10]).toArray();
    }

    private int[][] settle(GradeSides.Base... bases) {
        return GradeSides.settle(target, natural, kinds, street, held, caps, List.of(bases)).target();
    }

    @Test
    void theGroundBeyondSixteenBlocksStaysAsItIs() {
        for (int[] row : target) {
            Arrays.fill(row, 78);
        }

        int[][] settled = settle(wall(0, 4, 80));

        assertEquals(80, settled[5][10], "a faixa colada fica na base");
        assertEquals(78, settled[8][10], "perto da casa o plano vale");
        assertEquals(80, settled[21][10], "a 17 blocos da casa nada muda");
        assertEquals(80, settled[50][10]);
        assertEquals(79, settled[20][10], "o corte termina rente ao chão de fora, sem paredão");
    }

    @Test
    void aStairFitsBetweenTwoBasesAndBothStayWhole() {
        for (int x = 0; x < WIDTH; x++) {
            Arrays.fill(target[x], x < 12 ? 84 : 81);
        }

        int[] gap = row(settle(wall(0, 4, 84), wall(15, 19, 81)), 5, 14);

        assertEquals(84, gap[0]);
        assertEquals(81, gap[9]);

        for (int i = 1; i < gap.length; i++) {
            assertTrue(Math.abs(gap[i] - gap[i - 1]) <= 1, "degrau grande em " + Arrays.toString(gap));
        }
    }

    /** O curral de base 78 a quatro colunas da casa de base 84 cavava o chão colado nela (jogo da 0.4.312, nota 10). */
    @Test
    void whenTheStairDoesNotFitBothBasesStayWholeWithAWallInTheMiddle() {
        for (int x = 0; x < WIDTH; x++) {
            Arrays.fill(target[x], 80);
        }

        assertArrayEquals(new int[] {84, 83, 79, 78}, row(settle(wall(0, 4, 84), wall(9, 13, 78)), 5, 8));
    }

    /** A obra que nasce ao lado não muda a faixa colada na vizinha. */
    @Test
    void aNewLowerHouseNeverCutsTheRingOfTheHigherOne() {
        for (int gap = 2; gap <= 16; gap++) {
            GradeSidesTest fresh = new GradeSidesTest();
            int[][] settled = fresh.settle(fresh.wall(0, 4, 84), fresh.wall(5 + gap, 9 + gap, 70));

            assertEquals(84, settled[5][10], "vão de " + gap);
            assertEquals(70, settled[4 + gap][10], "vão de " + gap);
        }
    }

    /** O paredão natural que a escada não vence em 16 blocos fica como é: só a faixa colada vai à base. */
    @Test
    void aCliffTooHighForTheStairIsLeftAlone() {
        for (int x = 7; x < WIDTH; x++) {
            Arrays.fill(natural[x], 110);
            Arrays.fill(target[x], 90);
        }

        int[] side = row(settle(wall(0, 4, 80)), 5, 20);

        assertEquals(80, side[0]);
        assertEquals(110, side[2]);
        assertEquals(110, side[15]);
    }

    /** A rua que encosta na casa segue lisa, a no máximo um bloco da base. */
    @Test
    void theStreetBesideTheHouseStaysWithinOneBlockOfItsBase() {
        for (int z = 0; z < DEPTH; z++) {
            street[5][z] = true;
            target[5][z] = 77;
        }

        assertEquals(79, settle(wall(0, 4, 80))[5][10]);
    }

    /** Longe das casas só a rua ainda perde o degrau, um bloco por coluna. */
    @Test
    void farFromTheHousesOnlyTheStreetLosesItsStep() {
        target[40][10] = 81;
        target[41][10] = 81;
        target[42][10] = 85;
        street[40][10] = true;
        street[42][10] = true;

        int[][] settled = settle(wall(0, 4, 80));

        assertEquals(81, settled[40][10]);
        assertEquals(80, settled[41][10]);
        assertEquals(80, settled[42][10]);
    }

    /** O plano subia a segunda coluna de fora da porta e a limpeza da porta a tirava (jogo da 0.4.312). */
    @Test
    void theLandingOfTheDoorIsNeverAboveIts() {
        Arrays.fill(target[6], 81);
        caps[6][10] = 80;

        int[][] settled = settle(wall(0, 4, 80));

        assertEquals(80, settled[6][10]);
        assertEquals(81, settled[6][14]);
    }

    /** A porta alta de um lado tem a faixa em degraus até ela. */
    @Test
    void theRingClimbsToADoorAboveTheBase() {
        GradeCorridors.Room room = wall(0, 4, 80).room();
        kinds[5][10] = GradePlan.Kind.ANCHOR;
        target[5][10] = 83;

        int[][] settled = settle(new GradeSides.Base(room, 1, false, List.of(new int[] {5, 10, 83})));

        assertArrayEquals(new int[] {80, 80, 81, 82, 83, 82, 81, 80},
                java.util.stream.IntStream.rangeClosed(6, 13).map(z -> settled[5][z]).toArray());
    }

    @Test
    void theHeldGroundIsNotPlanned() {
        held[5][10] = true;
        target[5][10] = 77;

        assertEquals(77, settle(wall(0, 4, 80))[5][10]);
    }

    /** O plano feito de novo sobre o chão já pronto não muda nada. */
    @Test
    void theFinishedGroundIsNotPlannedAgain() {
        for (int x = 0; x < WIDTH; x++) {
            Arrays.fill(natural[x], 70 + x / 3);
            Arrays.fill(target[x], 71 + x / 3);
        }

        GradeSides.Base low = wall(0, 4, 74);
        GradeSides.Base high = wall(14, 19, 80);
        int[][] once = settle(low, high);
        int[][] twice = GradeSides.settle(once, once, kinds, street, held, caps, List.of(low, high)).target();

        for (int x = 0; x < WIDTH; x++) {
            assertArrayEquals(once[x], twice[x], "coluna " + x);
        }
    }

    @Test
    void everyColumnUpToSixteenBlocksBelongsToOneSideOfTheNearestBase() {
        for (int x = 20; x <= 24; x++) {
            for (int z = 8; z <= 12; z++) {
                kinds[x][z] = GradePlan.Kind.OUT;
            }
        }

        GradeSides.Base house = new GradeSides.Base(new GradeCorridors.Room(20, 8, 24, 12, 80), 1, false, List.of());
        GradeSides.Settled settled = GradeSides.settle(target, natural, kinds, street, held, caps, List.of(house));

        assertEquals(new GradeSides.Side(0, GradeSides.Face.NORTH), settled.sideAt(22, 3));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.SOUTH), settled.sideAt(22, 20));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.WEST), settled.sideAt(5, 10));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.EAST), settled.sideAt(40, 10));
        assertEquals(null, settled.sideAt(41, 10), "a 17 blocos não é lado de ninguém");
        assertEquals(null, settled.sideAt(22, 10), "dentro da casa não é lado");
    }
}
