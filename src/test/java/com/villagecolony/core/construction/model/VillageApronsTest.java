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

    /** Regra 766: o vão inteiro entre duas casas nasce reto, e a escadaria fica no meio quando as alturas são outras. */
    @Test
    void theGroundIsBornFlatUpToTheNextHouse() {
        int[] same = row(x -> 82, house(0, 80), house(38, 80));
        int[] apart = row(x -> 82, house(0, 84), house(38, 80));

        for (int x = 6; x < 38; x++) {
            assertEquals(80, same[x], "coluna " + x + " de " + Arrays.toString(same));

            if (x < 19 || x > 24) {
                assertEquals(x < 22 ? 84 : 80, apart[x], "coluna " + x + " de " + Arrays.toString(apart));
            }
        }

        assertEquals(VillageAprons.NONE, apart[21], "sem chão livre para a escadaria: " + Arrays.toString(apart));
        assertEquals(VillageAprons.NONE, row(x -> 82, house(0, 80))[15], "sem outra casa vale só o patamar");
    }

    /** Regra 766: o chão do vão entra no miolo da vila, com o lugar do degrau; o morro alto e a água não. */
    @Test
    void theGapBelongsToTheVillageGround() {
        int[][] natural = new int[SIZE][SIZE];

        for (int x = 0; x < SIZE; x++) {
            Arrays.fill(kinds[x], VillageSurface.Kind.FREE);
        }

        natural[20][ROW] = VillageAprons.MOST + 1;
        kinds[24][ROW] = VillageSurface.Kind.WATER;

        List<Area> gaps = VillageAprons.gaps(natural, kinds, List.of(house(0, 0).footprint(), house(38, 0).footprint()));

        assertTrue(gaps.stream().anyMatch(area -> area.contains(17, ROW)));
        assertTrue(VillageAprons.gaps(natural, kinds, List.of(house(0, 0).footprint())).isEmpty());

        Arrays.fill(natural[20], VillageAprons.MOST + 1);
        Arrays.fill(natural[21], VillageAprons.MOST + 1);
        Arrays.fill(kinds[22], VillageSurface.Kind.WATER);

        for (int x = 23; x < 28; x++) {
            Arrays.fill(kinds[x], VillageSurface.Kind.WATER);
        }

        assertTrue(VillageAprons.gaps(natural, kinds, List.of(house(0, 0).footprint(), house(38, 0).footprint())).stream()
                .noneMatch(area -> area.contains(22, ROW)), "o morro alto e a água entraram no miolo");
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

    /** Regra 766: as tiras do vão vão de uma beira à outra, sem os 8 blocos do patamar, com 2 colunas a mais para o degrau. */
    @Test
    void theStripsOfTheGapEndWhereTheGapEnds() {
        List<Area> gaps = VillageAprons.gaps(wide(), open(), twoHouses());

        // A 10 e 15 blocos das casas: o vão vai até onde as duas distâncias somam 49.
        assertEquals(List.of(new Area(23, 24, 27, 82)), at(25, gaps));
        // A 2 blocos da casa, o meio é patamar dela.
        assertEquals(List.of(new Area(15, 24, 19, 43), new Area(15, 63, 19, 82)), at(17, gaps));
        // Fora das duas casas, a 25 blocos da mais perto, as distâncias passam de 49.
        assertTrue(at(70, gaps).isEmpty(), gaps.toString());
    }

    /** Regra 766: a altura medida é a do meio da casa mais perto, e a medida é de 6 blocos para cima e para baixo. */
    @Test
    void theGapLeavesOutWhatIsSevenBlocksFromTheHouse() {
        int[][] natural = wide();

        for (int[] column : natural) {
            Arrays.fill(column, 58);
        }

        natural[12][53] = 64;
        natural[42][53] = 64;
        natural[25][50] = 71;
        natural[25][60] = 70;
        natural[25][70] = 57;

        assertEquals(List.of(new Area(23, 24, 27, 51), new Area(23, 49, 27, 71), new Area(23, 69, 27, 82)),
                at(25, VillageAprons.gaps(natural, open(), twoHouses())));
    }

    /** Colada em duas casas, a coluna é da mais alta, com as casas em qualquer ordem. */
    @Test
    void betweenTwoHousesThatAlmostTouchTheHighestWins() {
        for (Piece[] order : new Piece[][] {{house(10, 80), house(18, 82)}, {house(18, 82), house(10, 80)}}) {
            int[] row = row(x -> 80, order);

            assertEquals(82, row[16], Arrays.toString(row));
            assertEquals(82, row[17], Arrays.toString(row));
            assertEquals(80, row[9], Arrays.toString(row));
            assertEquals(82, row[24], Arrays.toString(row));
        }
    }

    private static List<Area> twoHouses() {
        return List.of(new Area(10, 50, 15, 56), new Area(40, 50, 45, 56));
    }

    private static List<Area> at(int x, List<Area> gaps) {
        return gaps.stream().filter(area -> area.minX() == x - VillageAprons.LEAST).toList();
    }

    private static int[][] wide() {
        int[][] natural = new int[90][120];

        for (int[] column : natural) {
            Arrays.fill(column, 70);
        }

        return natural;
    }

    private static VillageSurface.Kind[][] open() {
        VillageSurface.Kind[][] open = new VillageSurface.Kind[90][120];

        for (VillageSurface.Kind[] column : open) {
            Arrays.fill(column, VillageSurface.Kind.FREE);
        }

        return open;
    }
}
