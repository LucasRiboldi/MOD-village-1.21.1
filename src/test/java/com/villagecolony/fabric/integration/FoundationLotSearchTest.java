package com.villagecolony.fabric.integration;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FoundationLotSearchTest {

    private static final int SIDE = 9;

    private static int[] flat(int height) {
        int[] heights = new int[SIDE * SIDE];
        Arrays.fill(heights, height);

        return heights;
    }

    private static void set(int[] heights, int x, int z, int height) {
        heights[z * SIDE + x] = height;
    }

    @Test
    void inTheSameDistanceBandAnExactlyFlatLotIsPreferredOverALevelledOne() {
        // Duna: tudo sobe de 1 em 1, menos um canto plano.
        int[] heights = new int[SIDE * SIDE];

        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                heights[z * SIDE + x] = 70 + (x + z) / 3;
            }
        }

        for (int z = 0; z < 3; z++) {
            for (int x = 0; x < 3; x++) {
                set(heights, x, z, 50);
            }
        }

        List<FoundationLotSearch.Lot> lots = FoundationLotSearch.candidates(heights, new boolean[SIDE * SIDE], SIDE, SIDE, 3, 3);
        FoundationLotSearch.Lot first = lots.get(0);

        assertEquals(0, first.spread());
        assertEquals(0, first.offsetX());
        assertEquals(0, first.offsetZ());
        assertEquals(50, first.floor());
    }

    @Test
    void withoutAFlatLotTheMostLevelOneWinsAndItsFloorIsTheMedian() {
        int[] heights = new int[SIDE * SIDE];

        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                heights[z * SIDE + x] = 70 + x % 2; // ondulação de 1 bloco
            }
        }

        FoundationLotSearch.Lot first = FoundationLotSearch.candidates(heights, new boolean[SIDE * SIDE], SIDE, SIDE, 3, 3).get(0);

        assertEquals(1, first.spread());
        assertTrue(first.floor() == 70 || first.floor() == 71);
        assertEquals(0, first.ring(), "entre lotes de mesmo desnível, o do centro vem primeiro");
    }

    @Test
    void aSlopeSteeperThanTwoBlocksIsNeverACandidate() {
        int[] heights = new int[SIDE * SIDE];

        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                heights[z * SIDE + x] = 70 + 2 * x;
            }
        }

        assertTrue(FoundationLotSearch.candidates(heights, new boolean[SIDE * SIDE], SIDE, SIDE, 3, 3).isEmpty());
    }

    @Test
    void aLotTouchingAnUnloadedColumnIsNotACandidate() {
        int[] heights = flat(64);
        set(heights, 4, 4, FoundationLotSearch.UNKNOWN);

        List<FoundationLotSearch.Lot> lots = FoundationLotSearch.candidates(heights, new boolean[SIDE * SIDE], SIDE, SIDE, 3, 3);

        assertTrue(lots.stream().noneMatch(lot -> lot.offsetX() <= 4 && lot.offsetX() + 2 >= 4
                && lot.offsetZ() <= 4 && lot.offsetZ() + 2 >= 4));
        assertEquals(49 - 9, lots.size());
    }

    @Test
    void onFlatGroundTheLotInTheMiddleComesFirst() {
        FoundationLotSearch.Lot first = FoundationLotSearch.candidates(flat(64), new boolean[SIDE * SIDE], SIDE, SIDE, 3, 3).get(0);

        assertEquals(0, first.ring());
        assertEquals(3, first.offsetX());
        assertEquals(3, first.offsetZ());
    }

    @Test
    void inTheSameDistanceBandALotWithoutTreesComesBeforeACloserOneThatNeedsClearing() {
        boolean[] growth = new boolean[SIDE * SIDE];
        growth[4 * SIDE + 4] = true; // uma árvore no meio do mapa

        FoundationLotSearch.Lot first =
                FoundationLotSearch.candidates(flat(64), growth, SIDE, SIDE, 3, 3).get(0);

        assertTrue(!first.clearing(), "o lote com árvore veio antes de um limpo");
        assertEquals(2, first.ring(), "o limpo mais perto do centro: todo lote a 1 anel ainda toca a árvore");
    }

    @Test
    void whenEveryLotHasTreesTheClosestOneIsChosenToBeCleared() {
        boolean[] growth = new boolean[SIDE * SIDE];
        Arrays.fill(growth, true); // mata fechada

        FoundationLotSearch.Lot first =
                FoundationLotSearch.candidates(flat(64), growth, SIDE, SIDE, 3, 3).get(0);

        assertTrue(first.clearing());
        assertEquals(0, first.ring());
    }

    /** Regra 338: o platô plano no alto do morro perde para o lote quase plano na altura das casas. */
    @Test
    void aHighFlatPlateauLosesToALevelledLotAtTheHeightOfTheHouses() {
        int[] heights = new int[SIDE * SIDE];

        for (int z = 0; z < SIDE; z++) {
            for (int x = 0; x < SIDE; x++) {
                heights[z * SIDE + x] = 88 + x % 2; // o vale das casas, ondulado de 1
            }
        }

        for (int z = 3; z < 6; z++) {
            for (int x = 3; x < 6; x++) {
                set(heights, x, z, 149); // o platô, plano e no meio do mapa
            }
        }

        FoundationLotSearch.Lot first =
                FoundationLotSearch.candidates(heights, new boolean[SIDE * SIDE], SIDE, SIDE, 3, 3, 88).get(0);

        assertTrue(Math.abs(first.floor() - 88) <= FoundationLotSearch.HEIGHT_BAND,
                "Regra 338: a casa foi para o piso " + first.floor() + ", longe das casas em 88");
        assertEquals(1, first.spread());
    }

    /** Regra 338: sem lote na faixa da altura das casas, o mais plano de qualquer altura ainda serve. */
    @Test
    void withoutALotAtTheHeightOfTheHousesTheFlattestAnywhereStillServes() {
        FoundationLotSearch.Lot first =
                FoundationLotSearch.candidates(flat(149), new boolean[SIDE * SIDE], SIDE, SIDE, 3, 3, 88).get(0);

        assertEquals(149, first.floor());
        assertEquals(0, first.ring());
    }

    /** Mapa largo: o lote perto do meio e o plano longe ficam em faixas de distância diferentes. */
    private static final int WIDE = 61;

    /** Regra 414: o lote com 1 de desnível no meio vence o plano a 26 anéis dele. */
    @Test
    void aNearLevelledLotBeatsAFlatOneInAFartherBand() {
        int[] heights = new int[WIDE * WIDE];

        for (int z = 0; z < WIDE; z++) {
            for (int x = 0; x < WIDE; x++) {
                heights[z * WIDE + x] = 70 + x % 2; // ondulação de 1 bloco
            }
        }

        for (int z = 0; z < 3; z++) {
            for (int x = 0; x < 3; x++) {
                heights[z * WIDE + x] = 70; // um canto plano, longe do meio
            }
        }

        FoundationLotSearch.Lot first =
                FoundationLotSearch.candidates(heights, new boolean[WIDE * WIDE], WIDE, WIDE, 3, 3, 70).get(0);

        assertTrue(first.ring() < FoundationLotSearch.DISTANCE_BAND,
                "Regra 414: a casa foi para o anel " + first.ring() + ", com desnível " + first.spread());
        assertEquals(0, first.ring());
    }

    /** Regra 414: o lote com árvore perto vence o limpo de uma faixa mais longe. */
    @Test
    void aNearLotWithATreeBeatsACleanOneInAFartherBand() {
        int[] heights = new int[WIDE * WIDE];
        Arrays.fill(heights, 64);
        boolean[] growth = new boolean[WIDE * WIDE];

        for (int z = 10; z < 51; z++) {
            for (int x = 10; x < 51; x++) {
                growth[z * WIDE + x] = true; // mata em volta do meio, limpo só na beira
            }
        }

        FoundationLotSearch.Lot first =
                FoundationLotSearch.candidates(heights, growth, WIDE, WIDE, 3, 3, 64).get(0);

        assertTrue(first.clearing(), "Regra 414: a casa fugiu da mata para o anel " + first.ring());
        assertEquals(0, first.ring());
    }
}
