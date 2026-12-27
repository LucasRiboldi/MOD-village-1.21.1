package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O contorno da água em volta das peças da vila (ADR-063, decisão 4). */
class VillageShoreTest {

    private static final int WIDTH = 60;
    private static final int DEPTH = 50;
    private static final VillageBlend.Area EVERYWHERE = new VillageBlend.Area(0, 0, WIDTH - 1, DEPTH - 1);
    private static final VillageBlend.Area HOUSE = new VillageBlend.Area(20, 18, 26, 22);

    /** A faixa seca em volta da peça, de 3 a 5,9 blocos, pelas coordenadas do mundo. */
    private static double dryRadius(int x, int z) {
        return 4.45 + 0.9 * Math.sin(x * 0.34 + z * 0.23) + 0.55 * Math.cos(z * 0.41 - x * 0.19);
    }

    /** Regra 694: a areia é mancha na beira, e não uma faixa em volta da vila inteira. */
    @Test
    void theSandLiesInPatchesAtTheEdgeOfTheWater() {
        int edge = 0;
        int inland = 0;
        int longest = 0;
        for (int z = 0; z < 200; z++) {
            int run = 0;
            for (int x = 0; x < 200; x++) {
                edge += VillageShore.isSandy(x, z, 0) ? 1 : 0;
                inland += VillageShore.isSandy(x, z, 1) ? 1 : 0;
                assertFalse(VillageShore.isSandy(x, z, 2), "areia a 2 blocos da beira em " + x + "," + z);
                assertEquals(VillageShore.isSandy(x, z, 0), VillageShore.isSandy(x, z, -3), "a mancha segue na água");
                run = VillageShore.isSandy(x, z, 0) ? run + 1 : 0;
                longest = Math.max(longest, run);
            }
        }
        assertTrue(edge > 40_000 / 5 && edge < 40_000 * 2 / 5, "de cada 5 colunas da beira, 1 ou 2 são de areia: " + edge);
        assertTrue(inland > 0 && inland < edge / 2, "a areia que entra na terra é a menor parte: " + inland);
        assertTrue(longest <= 24, "mancha comprida demais: " + longest);
    }

    /** Regra 694: ao longo de um lado reto a largura da faixa seca muda. */
    @Test
    void theEdgeDoesNotFollowTheStraightSideOfAHouse() {
        VillageBlend.Area house = new VillageBlend.Area(10, 20, 30, 24);
        VillageShore shore = shore(0, 0, EVERYWHERE, house);
        java.util.Set<Integer> widths = new java.util.HashSet<>();
        for (int x = 10; x <= 30; x++) {
            int width = 0;
            while (shore.offset(x, 25 + width) >= 0) {
                width++;
            }
            assertTrue(width >= 3, "faixa seca estreita demais em " + x + ": " + width);
            widths.add(width);
        }
        assertTrue(widths.size() >= 3, "a beira repete o lado reto da casa: " + widths);
    }

    private static VillageShore shore(int minX, int minZ, VillageBlend.Area reach, VillageBlend.Area... pieces) {
        return new VillageShore(List.of(pieces), WIDTH, DEPTH, minX, minZ, reach);
    }

    private static boolean untouched(VillageShore shore, int x, int z) {
        return !shore.shapes(x, z) && !shore.drainsWater(x, z) && !shore.supportsPiece(x, z) && shore.offset(x, z) == -8;
    }

    @Test
    void theShoreFallsWithTheDistanceToTheNearestPiece() {
        VillageBlend.Area barn = new VillageBlend.Area(36, 30, 40, 31);
        VillageShore shore = shore(-310, 140, EVERYWHERE, HOUSE, barn);

        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                boolean piece = HOUSE.contains(x, z) || barn.contains(x, z);
                double distance = Math.min(HOUSE.distance(x, z), barn.distance(x, z));
                int expected = Math.max(-8, (int) Math.floor(dryRadius(x - 310, z + 140) - distance));
                String where = x + "," + z;

                assertEquals(piece, shore.supportsPiece(x, z), where);
                assertEquals(piece || expected > -8, shore.shapes(x, z), where);
                assertEquals(piece || expected >= 0, shore.drainsWater(x, z), where);
                if (!piece) {
                    assertEquals(expected, shore.offset(x, z), where);
                }
            }
        }
    }

    @Test
    void theFootprintStaysWhenAnotherPieceComesLater() {
        VillageBlend.Area beside = new VillageBlend.Area(27, 18, 30, 22);
        VillageShore shore = shore(0, 0, EVERYWHERE, HOUSE, beside);

        assertTrue(shore.supportsPiece(26, 20), "a coluna da primeira casa virou beira da segunda");
        assertTrue(shore.supportsPiece(27, 20));
    }

    /** Na origem do mundo a faixa seca é 4,45 + 0,55 = 5. */
    @Test
    void theDryBandIsMeasuredInWorldCoordinates() {
        VillageBlend.Area post = new VillageBlend.Area(30, 25, 30, 25);

        assertEquals(2, shore(-33, -25, EVERYWHERE, post).offset(33, 25), "a 3 blocos do poste: 5 - 3");
        assertEquals(0, shore(-35, -25, EVERYWHERE, post).offset(35, 25), "a 5 blocos do poste: 5 - 5");
        assertEquals(-5, shore(-40, -25, EVERYWHERE, post).offset(40, 25), "a 10 blocos do poste: 5 - 10");
    }

    @Test
    void nothingChangesOutsideTheReach() {
        VillageBlend.Area reach = new VillageBlend.Area(19, 17, 27, 23);
        VillageShore shore = shore(0, 0, reach, HOUSE);

        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                assertEquals(!reach.contains(x, z), untouched(shore, x, z), x + "," + z);
            }
        }
    }

    @Test
    void aPieceAcrossTheEdgeOfTheMapShapesOnlyTheInside() {
        VillageBlend.Area beyond = new VillageBlend.Area(-40, -40, 100, 100);
        VillageShore corner = shore(0, 0, beyond, new VillageBlend.Area(-3, -2, 1, 1));
        VillageShore opposite = shore(0, 0, beyond, new VillageBlend.Area(WIDTH - 2, DEPTH - 2, WIDTH + 3, DEPTH + 3));

        assertTrue(corner.supportsPiece(0, 0) && corner.supportsPiece(1, 1));
        assertFalse(corner.supportsPiece(2, 0));
        assertTrue(opposite.supportsPiece(WIDTH - 1, DEPTH - 1));
        assertFalse(opposite.supportsPiece(WIDTH - 3, DEPTH - 1));
    }

    @Test
    void theBeachNeverRisesAboveThePlanAndNeverStaysUnderWater() {
        assertEquals(64, VillageShore.target(50, 62, 64, 5), "o plano está dentro da rampa");
        assertEquals(65, VillageShore.target(50, 62, 70, 3), "a rampa segura o plano alto");
        assertEquals(62, VillageShore.target(50, 62, 58, 3), "o plano baixo sobe até a água");
        assertEquals(62, VillageShore.target(50, 62, 70, 0), "na beira, a altura é a da água");
    }

    @Test
    void underWaterTheRampReachesTheBed() {
        assertEquals(60, VillageShore.target(46, 62, 70, -1));
        assertEquals(54, VillageShore.target(46, 62, 70, -4));
        assertEquals(46, VillageShore.target(46, 62, 70, -8));
        assertEquals(46, VillageShore.target(46, 62, 70, -9), "depois da rampa fica o leito original");
    }
}
