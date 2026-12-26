package com.villagecolony.core.construction.model;

import com.villagecolony.core.construction.model.VillageAprons.Piece;
import com.villagecolony.core.construction.model.VillageBlend.Area;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 730: o chão em volta da casa já nasce na altura dela. */
class VillageApronsTest {

    private static final int SIZE = 48;
    private static final int ROW = 21;

    private final VillageSurface.Kind[][] kinds = new VillageSurface.Kind[SIZE][SIZE];

    private static Piece house(int minX, int level) {
        return new Piece(new Area(minX, 18, minX + 5, 24), level, true);
    }

    private int[] row(IntUnaryOperator ground, Piece... pieces) {
        int[][] natural = new int[SIZE][SIZE];

        for (int x = 0; x < SIZE; x++) {
            Arrays.fill(natural[x], ground.applyAsInt(x));

            for (int z = 0; z < SIZE; z++) {
                kinds[x][z] = kinds[x][z] == null ? VillageSurface.Kind.FREE : kinds[x][z];
            }
        }

        int[][] levels = VillageAprons.of(natural, kinds, List.of(pieces));
        int[] row = new int[SIZE];

        for (int x = 0; x < SIZE; x++) {
            row[x] = levels[x][ROW];
        }

        return row;
    }

    @Test
    void aHouseOnASlopeHasEightFlatBlocksOnEachSide() {
        int[] row = row(x -> 80 + x / 4, house(20, 85));

        for (int x = 0; x < SIZE; x++) {
            boolean around = x >= 12 && x < 20 || x > 25 && x <= 33;

            assertEquals(around ? 85 : VillageAprons.NONE, row[x], "coluna " + x + " de " + Arrays.toString(row));
        }
    }

    /** O chão livre entre as duas dá para descer de uma até a outra em degraus de 1. */
    @Test
    void betweenTwoHousesTheStairFits() {
        for (int gap = 6; gap <= 20; gap++) {
            for (int drop = 0; drop <= gap - 3; drop++) {
                kinds[0][0] = null;
                int[] row = row(x -> 80, house(6, 80 + Math.min(drop, 6)), house(12 + gap, 80));
                int free = 0;

                for (int x = 12; x < 12 + gap; x++) {
                    free += row[x] == VillageAprons.NONE ? 1 : 0;
                }

                assertTrue(Math.min(drop, 6) <= free + 1, "vão " + gap + ", desnível " + drop + ": " + Arrays.toString(row));
                assertEquals(80 + Math.min(drop, 6), row[13]);
                assertEquals(80, row[10 + gap]);
            }
        }
    }

    /** Duas casas na mesma altura dividem um patamar só, sem degrau no vão. */
    @Test
    void twoHousesAtTheSameLevelShareTheGround() {
        int[] row = row(x -> 82, house(6, 80), house(26, 80));

        for (int x = 12; x < 26; x++) {
            assertEquals(80, row[x], "coluna " + x + " de " + Arrays.toString(row));
        }
    }

    /** Regra 556: o morro ao lado não vira cratera; só as duas colunas coladas são sempre da casa. */
    @Test
    void theHillBesideTheHouseStays() {
        int[] row = row(x -> x > 25 ? 80 + VillageAprons.MOST + 1 : 80, house(20, 80));

        assertEquals(80, row[27]);
        assertEquals(VillageAprons.NONE, row[28]);
        assertEquals(80, row[12]);
    }

    /** Regra 347: o lago fica no cenário. */
    @Test
    void theLakeBesideTheHouseStays() {
        for (int x = 26; x < SIZE; x++) {
            Arrays.fill(kinds[x], VillageSurface.Kind.WATER);
        }

        int[] row = row(x -> 80, house(20, 80));

        assertEquals(80, row[27]);
        assertEquals(VillageAprons.NONE, row[28]);
    }

    /** O poste em outra altura mantém chão para o degrau até ele, e por baixo das peças não há patamar. */
    @Test
    void theLampKeepsItsSteps() {
        Piece lamp = new Piece(new Area(31, ROW, 31, ROW), 83, false);
        int[] row = row(x -> 80, house(20, 80), lamp);

        assertEquals(80, row[28]);
        assertEquals(VillageAprons.NONE, row[29]);
        assertEquals(VillageAprons.NONE, row[30]);
        assertEquals(VillageAprons.NONE, row[31]);
        assertEquals(VillageAprons.NONE, row[22]);
    }
}
