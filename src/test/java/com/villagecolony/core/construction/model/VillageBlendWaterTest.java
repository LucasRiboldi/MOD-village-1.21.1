package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** As contas de apoio da mistura do chão, conferidas contra a definição delas. */
class VillageBlendWaterTest {

    @Test
    void theDistanceToWaterIsTheNearestInEightDirections() {
        Random random = new Random(7);

        for (int trial = 0; trial < 40; trial++) {
            int width = 1 + random.nextInt(9);
            int depth = 1 + random.nextInt(9);
            VillageSurface.Kind[][] kinds = new VillageSurface.Kind[width][depth];

            for (VillageSurface.Kind[] row : kinds) {
                for (int z = 0; z < depth; z++) {
                    row[z] = random.nextInt(12) == 0 ? VillageSurface.Kind.WATER : VillageSurface.Kind.FREE;
                }
            }

            int[][] distance = VillageBlend.waterDistance(kinds);

            for (int x = 0; x < width; x++) {
                for (int z = 0; z < depth; z++) {
                    assertEquals(nearest(kinds, x, z), distance[x][z], "grade " + trial + ", coluna " + x + ", " + z);
                }
            }
        }
    }

    private static int nearest(VillageSurface.Kind[][] kinds, int x, int z) {
        int best = kinds.length + kinds[0].length;

        for (int wx = 0; wx < kinds.length; wx++) {
            for (int wz = 0; wz < kinds[0].length; wz++) {
                if (kinds[wx][wz] == VillageSurface.Kind.WATER) {
                    best = Math.min(best, Math.max(Math.abs(wx - x), Math.abs(wz - z)));
                }
            }
        }

        return best;
    }

    @Test
    void twoPiecesCrossWhenTheyShareAColumn() {
        VillageBlend.Area piece = new VillageBlend.Area(10, 20, 14, 24);

        assertTrue(VillageBlend.crosses(piece, new VillageBlend.Area(14, 24, 18, 28)), "o canto em comum");
        assertTrue(VillageBlend.crosses(piece, new VillageBlend.Area(6, 16, 10, 20)), "o outro canto em comum");
        assertFalse(VillageBlend.crosses(piece, new VillageBlend.Area(15, 20, 18, 24)));
        assertFalse(VillageBlend.crosses(piece, new VillageBlend.Area(6, 20, 9, 24)));
        assertFalse(VillageBlend.crosses(piece, new VillageBlend.Area(10, 25, 14, 28)));
        assertFalse(VillageBlend.crosses(piece, new VillageBlend.Area(10, 16, 14, 19)));
    }

    /** A casa comprida e estreita tem mais colunas que a quadrada, e assenta primeiro: a outra é que cede. */
    @Test
    void theBiggerPieceSettlesFirst() {
        int[][] natural = new int[40][40];

        for (int x = 0; x < 40; x++) {
            Arrays.fill(natural[x], x < 12 ? 60 : 90);
        }

        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[40][40];

        for (VillageSurface.Kind[] row : kinds) {
            Arrays.fill(row, VillageSurface.Kind.FREE);
        }

        VillageBlend.Area whole = new VillageBlend.Area(0, 0, 39, 39);
        VillageBlend.Area square = new VillageBlend.Area(2, 2, 8, 8);
        VillageBlend.Area longHouse = new VillageBlend.Area(9, 2, 13, 13);
        int[] first = VillageBlend.settle(natural, kinds, whole, whole, java.util.List.of(square, longHouse), new int[] {60, 60});
        int[] swapped = VillageBlend.settle(natural, kinds, whole, whole, java.util.List.of(longHouse, square), new int[] {60, 60});

        assertEquals(first[0], swapped[1], "a ordem da lista mudou o piso da casa quadrada");
        assertEquals(first[1], swapped[0], "a ordem da lista mudou o piso da casa comprida");
        assertTrue(Math.abs(first[0] - first[1]) <= 1, "as duas são coladas");
    }
}
