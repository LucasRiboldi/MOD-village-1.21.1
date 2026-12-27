package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * O chão em volta da vila — autor, 2026-10-29 (jogo da 0.3.108: "quebrou uma montanha no meio"): dentro da vila o
 * degrau de 1; fora, a mistura suave entre o nível da vila e o terreno natural, numa faixa de 4 vezes o desnível,
 * de 16 a 64 blocos.
 */
class VillageBlendTest {

    /** A faixa: x de 0 a {@code length - 1}, z de 0 a 8; a vila nas colunas x de 0 a 9. */
    private static final int CORE_END = 9;

    private static final VillageBlend.Area EVERYWHERE = new VillageBlend.Area(-1000, -1000, 1000, 1000);

    private static int[][] strip(int length, int village, int outside) {
        int[][] natural = new int[length][9];

        for (int x = 0; x < length; x++) {
            Arrays.fill(natural[x], x <= CORE_END ? village : outside);
        }

        return natural;
    }

    private static VillageSurface.Kind[][] free(int[][] natural) {
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[natural.length][natural[0].length];

        for (VillageSurface.Kind[] row : kinds) {
            Arrays.fill(row, VillageSurface.Kind.FREE);
        }

        return kinds;
    }

    private static int[][] blend(int[][] natural, VillageSurface.Kind[][] kinds, VillageBlend.Area reach) {
        return VillageBlend.offsets(natural, kinds, new VillageBlend.Area(0, 0, CORE_END, natural[0].length - 1), reach);
    }

    @Test
    void flatGroundIsNotTouched() {
        int[][] natural = strip(80, 70, 70);
        int[][] offsets = blend(natural, free(natural), EVERYWHERE);

        for (int[] row : offsets) {
            assertTrue(Arrays.stream(row).allMatch(offset -> offset == 0), Arrays.toString(row));
        }
    }

    /** Montanha 30 acima da vila: o corte começa inteiro na borda e some aos 64 blocos, sem degrau maior que 2. */
    @Test
    void aMountainBesideTheVillageBecomesAGentleSlope() {
        int[][] natural = strip(120, 70, 100);
        int[][] offsets = blend(natural, free(natural), EVERYWHERE);

        assertEquals(-30, offsets[CORE_END + 1][4], 1, "colada na vila, a coluna desce ao nível dela");
        assertEquals(-15, offsets[CORE_END + 32][4], 1, "na metade da faixa de 64, a metade do corte");
        assertEquals(0, offsets[CORE_END + 64][4], "a faixa de 4 × 30 vai até o teto de 64");
        assertEquals(0, offsets[CORE_END][4], "a vila plana fica como está");

        for (int x = CORE_END; x < 119; x++) {
            int step = Math.abs(natural[x + 1][4] + offsets[x + 1][4] - natural[x][4] - offsets[x][4]);
            assertTrue(step <= 2, "degrau de " + step + " entre x " + x + " e " + (x + 1));
        }
    }

    /** A largura é 4 vezes o desnível: 8 blocos de diferença, 32 de faixa. */
    @Test
    void theBandIsFourTimesTheStep() {
        int[][] natural = strip(80, 70, 78);
        int[][] offsets = blend(natural, free(natural), EVERYWHERE);

        assertEquals(-4, offsets[CORE_END + 16][4], 1, "na metade da faixa de 32, a metade do corte");
        assertEquals(0, offsets[CORE_END + 32][4], "a faixa de 32 acabou");
        assertTrue(offsets[CORE_END + 8][4] <= -6, "a três quartos do corte, perto da vila: " + offsets[CORE_END + 8][4]);
    }

    /** Desnível pequeno usa a faixa mínima de 16, não 4 vezes 2 = 8. */
    @Test
    void aSmallStepUsesTheNarrowestBand() {
        int[][] natural = strip(60, 70, 74);
        int[][] offsets = blend(natural, free(natural), EVERYWHERE);

        assertEquals(-2, offsets[CORE_END + 8][4], 1, "na metade da faixa de 16");
        assertEquals(0, offsets[CORE_END + 16][4], "a faixa de 16 acabou");
        assertTrue(offsets[CORE_END + 3][4] <= -3, "perto da vila, quase todo o corte: " + offsets[CORE_END + 3][4]);
    }

    /** Vale ao lado da vila: o chão sobe para ela, com a mesma conta. */
    @Test
    void aValleyIsFilledTowardsTheVillage() {
        int[][] natural = strip(80, 70, 62);
        int[][] offsets = blend(natural, free(natural), EVERYWHERE);

        assertEquals(8, offsets[CORE_END + 1][4], 1);
        assertEquals(4, offsets[CORE_END + 16][4], 1);
        assertEquals(0, offsets[CORE_END + 40][4]);
    }

    /** A água não se move, e a margem dela fica natural: a mistura some em 8 blocos até a água. */
    @Test
    void waterIsNeverMovedAndItsBankStaysNatural() {
        int[][] natural = strip(60, 70, 90);
        VillageSurface.Kind[][] kinds = free(natural);
        kinds[CORE_END + 5][4] = VillageSurface.Kind.WATER;

        int[][] offsets = blend(natural, kinds, EVERYWHERE);

        assertEquals(0, offsets[CORE_END + 5][4], "a água");
        assertTrue(offsets[CORE_END + 5][3] >= -2, "a margem colada na água quase não muda: " + offsets[CORE_END + 5][3]);
        assertTrue(offsets[CORE_END + 15][4] < -10, "a 10 da água a mistura volta: " + offsets[CORE_END + 15][4]);
    }

    /** A conta parte do topo de verdade: colada na vila dá o nível dela, longe dá o próprio topo. */
    @Test
    void theRealTopKeepsItsReliefAndMeetsTheVillage() {
        int[][] natural = strip(120, 70, 100);
        VillageBlend.Shape shape = VillageBlend.shape(natural, free(natural),
                new VillageBlend.Area(0, 0, CORE_END, 8), EVERYWHERE);

        assertEquals(70, shape.target(CORE_END + 1, 4, 104), 1, "colada na vila, o nível dela, seja qual for o topo");
        assertEquals(103, shape.target(CORE_END + 80, 4, 103), "fora da faixa, o próprio topo");
        assertEquals(1, shape.target(CORE_END + 32, 4, 101) - shape.target(CORE_END + 32, 4, 99), 1,
                "na metade da faixa, 2 blocos de relevo viram 1");
        assertTrue(shape.shapes(2, 2) && !shape.shapes(CORE_END + 80, 4));
    }

    /** A distância até a água conta as 8 vizinhas. */
    @Test
    void theDistanceToWaterCountsDiagonals() {
        int[][] natural = strip(12, 70, 70);
        VillageSurface.Kind[][] kinds = free(natural);
        kinds[0][0] = VillageSurface.Kind.WATER;
        kinds[11][8] = VillageSurface.Kind.WATER;

        int[][] distance = VillageBlend.waterDistance(kinds);

        assertEquals(0, distance[0][0]);
        assertEquals(3, distance[3][3]);
        assertEquals(4, distance[4][1]);
        assertEquals(2, distance[9][6]);
        assertEquals(6, distance[5][8]);
    }

    /** O que a vila não alcança fica natural, e a mistura amacia até lá em 8 blocos. */
    @Test
    void groundOutOfReachStaysNaturalAndTheBlendFadesBeforeIt() {
        int[][] natural = strip(80, 70, 100);
        int[][] offsets = blend(natural, free(natural), new VillageBlend.Area(-1000, -1000, CORE_END + 20, 1000));
        int[][] open = blend(natural, free(natural), EVERYWHERE);

        assertEquals(0, offsets[CORE_END + 21][4], "fora do alcance");
        assertEquals(0, offsets[CORE_END + 20][4], "na beira do alcance");
        assertTrue(Math.abs(offsets[CORE_END + 16][4]) < Math.abs(open[CORE_END + 16][4]) - 2,
                "a 4 da beira a mistura já amacia: " + offsets[CORE_END + 16][4] + " contra " + open[CORE_END + 16][4]);
        assertEquals(open[CORE_END + 2][4], offsets[CORE_END + 2][4], 1, "longe da beira, a mistura é a mesma");
    }

    /** Dentro da vila vale a superfície de degrau 1: a cratera do miolo é tampada. */
    @Test
    void insideTheVillageTheCraterIsFilled() {
        int[][] natural = strip(40, 70, 70);
        natural[5][4] = 60;

        int[][] offsets = blend(natural, free(natural), EVERYWHERE);

        assertEquals(10, offsets[5][4], "a cratera sobe ao chão em volta");
        assertEquals(0, offsets[2][2]);
    }

    /** A vila num canto: a distância é até o canto, em linha reta. */
    @Test
    void theDistanceToTheVillageIsStraightToItsCorner() {
        int[][] natural = new int[80][80];

        for (int x = 0; x < 80; x++) {
            Arrays.fill(natural[x], 100);
            Arrays.fill(natural[x], 0, 10, x <= 9 ? 70 : 100);
        }

        VillageSurface.Kind[][] kinds = free(natural);
        int[][] offsets = VillageBlend.offsets(natural, kinds, new VillageBlend.Area(0, 0, 9, 9), EVERYWHERE);

        // A 32 em linha reta do canto (9, 9): a metade do corte.
        assertEquals(-15, offsets[9 + 23][9 + 23], 1);
        assertEquals(0, offsets[9 + 46][9 + 46], "a 65 do canto, fora da faixa");
    }

    /** A vila longe do canto da grade: as contas são feitas a partir dela, não da coluna 0. */
    @Test
    void theVillageNeedNotStartAtTheCornerOfTheGrid() {
        int[][] natural = new int[90][20];

        for (int x = 0; x < 90; x++) {
            Arrays.fill(natural[x], x >= 10 && x <= 19 ? 70 : 100);
        }

        natural[14][9] = 60;
        VillageBlend.Area core = new VillageBlend.Area(10, 5, 19, 14);
        int[][] offsets = VillageBlend.offsets(natural, free(natural), core, EVERYWHERE);

        assertEquals(10, offsets[14][9], "a cratera do miolo deslocado sobe");
        assertEquals(0, offsets[12][7], "o miolo plano fica");
        assertEquals(-30, offsets[20][9], 1, "colada na vila, pelo lado de x");
        assertEquals(-15, offsets[19 + 32][9], 1, "a 32 da vila");
        assertEquals(-30, offsets[9][9], 1, "colada na vila, pelo lado de menor x");
        assertEquals(-27, offsets[20][16], 2, "na diagonal, perto do canto da vila");
    }

    /** O desfoque é simétrico: dois picos iguais, um de cada lado da vila, descem igual. */
    @Test
    void twoMirroredPeaksComeDownAlike() {
        int[][] natural = new int[61][21];

        for (int[] row : natural) {
            Arrays.fill(row, 70);
        }

        natural[30 - 5 - 10][10] = 110;
        natural[30 + 5 + 10][10] = 110;
        natural[30 - 5 - 10][11] = 96;
        natural[30 + 5 + 10][11] = 96;
        VillageBlend.Area core = new VillageBlend.Area(25, 5, 35, 15);

        int[][] offsets = VillageBlend.offsets(natural, free(natural), core, EVERYWHERE);

        assertTrue(offsets[15][10] < -10, "o pico desce: " + offsets[15][10]);
        assertEquals(offsets[15][10], offsets[45][10], "o pico da esquerda e o da direita");
        assertEquals(offsets[15][11], offsets[45][11]);
        assertEquals(offsets[13][10], offsets[47][10]);
    }

    /**
     * Regra 296: na encosta íngreme, as peças descem ou sobem ao solo suavizado — o piso novo de cada uma fica a no
     * máximo 1 bloco do terreno em volta, sem pilar. Antes, cada peça ficava no piso de origem, e o terreno entre duas
     * peças em alturas que não cabem no degrau de 1 era o meio entre elas.
     */
    @org.junit.jupiter.api.Test
    void piecesSettleOnTheSmoothedSlope() {
        int size = 24;
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                natural[x][z] = 60 + 3 * x;
                kinds[x][z] = VillageSurface.Kind.FREE;
            }
        }

        VillageBlend.Area core = new VillageBlend.Area(2, 2, size - 3, size - 3);
        VillageBlend.Area reach = new VillageBlend.Area(0, 0, size - 1, size - 1);
        java.util.List<VillageBlend.Area> pieces = java.util.List.of(new VillageBlend.Area(5, 10, 7, 12), new VillageBlend.Area(15, 10, 17, 12));
        int[] floors = VillageBlend.settle(natural, kinds, core, reach, pieces, new int[] {78, 108});

        for (int i = 0; i < pieces.size(); i++) {
            VillageBlend.Area piece = pieces.get(i);

            for (int x = piece.minX(); x <= piece.maxX(); x++) {
                for (int z = piece.minZ(); z <= piece.maxZ(); z++) {
                    natural[x][z] = floors[i];
                    kinds[x][z] = VillageSurface.Kind.FIXED;
                }
            }
        }

        VillageBlend.Shape shape = VillageBlend.shape(natural, kinds, core, reach);

        for (int i = 0; i < pieces.size(); i++) {
            VillageBlend.Area piece = pieces.get(i);

            for (int x = piece.minX() - 1; x <= piece.maxX() + 1; x++) {
                for (int z = piece.minZ() - 1; z <= piece.maxZ() + 1; z++) {
                    boolean side = (x >= piece.minX() && x <= piece.maxX()) || (z >= piece.minZ() && z <= piece.maxZ());

                    // O degrau de 1 é por lado (VillageSurface.spread): a quina diagonal pode ter 2.
                    if (side && !piece.contains(x, z)) {
                        int around = shape.target(x, z, natural[x][z]);
                        org.junit.jupiter.api.Assertions.assertTrue(Math.abs(around - floors[i]) <= 1,
                                "a peça " + i + " com piso " + floors[i] + " ficou em pilar: em volta, " + around);
                    }
                }
            }
        }
    }

    /** Regra 296: a peça dentro de uma maior (o aldeão do molde na casa) anda junto com ela e guarda a diferença. */
    @Test
    void aPieceInsideABiggerOneMovesWithIt() {
        int size = 24;
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                natural[x][z] = 70;
                kinds[x][z] = VillageSurface.Kind.FREE;
            }
        }

        VillageBlend.Area core = new VillageBlend.Area(2, 2, size - 3, size - 3);
        VillageBlend.Area reach = new VillageBlend.Area(0, 0, size - 1, size - 1);
        java.util.List<VillageBlend.Area> pieces = java.util.List.of(
                new VillageBlend.Area(6, 6, 12, 12), new VillageBlend.Area(8, 8, 8, 8));
        int[] floors = VillageBlend.settle(natural, kinds, core, reach, pieces, new int[] {80, 84});

        assertEquals(70, floors[0], "a casa não desceu ao chão plano");
        assertEquals(74, floors[1], "o aldeão do molde não andou junto com a casa");
    }

    /**
     * Regra 538: a casa que nasce da rua, com a pegada dentro da caixa da praça, pisa no chão da praça. No jogo da
     * 0.4.268 ela herdou o deslocamento da praça e ficou 2 blocos acima do chão.
     */
    @Test
    void aHouseFromTheStreetInsideTheSquareStandsOnTheSquareGround() {
        int size = 40;
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                natural[x][z] = 62;
                kinds[x][z] = VillageSurface.Kind.FREE;
            }
        }

        VillageBlend.Area core = new VillageBlend.Area(2, 2, size - 3, size - 3);
        VillageBlend.Area reach = new VillageBlend.Area(0, 0, size - 1, size - 1);
        java.util.List<VillageBlend.Area> pieces = java.util.List.of(new VillageBlend.Area(5, 5, 22, 26),
                new VillageBlend.Area(8, 10, 16, 16), new VillageBlend.Area(10, 12, 10, 12));
        int[] floors = VillageBlend.settle(natural, kinds, VillageCore.of(core, size, size), reach, pieces,
                new int[] {64, 66, 67}, new boolean[] {false, false, true}, new int[3], VillageTerraces.NONE);

        assertEquals(62, floors[0], "a praça no chão plano");
        assertEquals(62, floors[1], "a casa da rua ficou fora do chão da praça");
        assertEquals(63, floors[2], "o aldeão do molde não andou junto com a casa dele");
    }

    /**
     * Regra 591 (jogo da 0.4.294: faixa de uma casa em 144 e da vizinha em 149): entre duas casas numa encosta forte, com
     * o patamar de 2 colunas de cada uma, a rampa que sobra liga os dois pisos de 1 em 1.
     */
    @Test
    void twoHousesOnASteepSlopeLeaveRoomForTheRampBetweenTheirAprons() {
        for (int between = 1; between <= 10; between++) {
            int size = 40;
            int apron = 2;
            int[][] natural = new int[size][size];
            VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

            for (int x = 0; x < size; x++) {
                for (int z = 0; z < size; z++) {
                    natural[x][z] = 60 + 3 * x;
                    kinds[x][z] = VillageSurface.Kind.FREE;
                }
            }

            VillageBlend.Area core = new VillageBlend.Area(2, 2, size - 3, size - 3);
            VillageBlend.Area reach = new VillageBlend.Area(0, 0, size - 1, size - 1);
            VillageBlend.Area low = new VillageBlend.Area(8, 14, 14, 22);
            VillageBlend.Area high = new VillageBlend.Area(15 + between, 14, 21 + between, 22);
            int[] floors = VillageBlend.settle(natural, kinds, VillageCore.of(core, size, size), reach,
                    java.util.List.of(low, high), new int[] {90, 120}, new boolean[2], new int[] {apron, apron}, VillageTerraces.NONE);
            int free = Math.max(0, between - 2 * apron);

            assertTrue(Math.abs(floors[1] - floors[0]) <= free + 1, "com " + between + " colunas entre as casas sobram "
                    + free + " para a rampa, e os pisos diferem " + Math.abs(floors[1] - floors[0]));
        }
    }

    /** Sem patamar, a subida é um bloco por passo de lado; coladas ou de quina, no máximo 1 a mais por passo. */
    @Test
    void theClimbBetweenPiecesDiscountsTheFlatGround() {
        VillageBlend.Area one = new VillageBlend.Area(0, 0, 4, 4);

        assertEquals(1, VillageBlend.climb(one, new VillageBlend.Area(5, 0, 9, 4), 0));
        assertEquals(6, VillageBlend.climb(one, new VillageBlend.Area(10, 0, 14, 4), 0));
        assertEquals(2, VillageBlend.climb(one, new VillageBlend.Area(10, 0, 14, 4), 4));
        assertEquals(2, VillageBlend.climb(new VillageBlend.Area(10, 0, 14, 4), one, 4));
        assertEquals(1, VillageBlend.climb(one, new VillageBlend.Area(7, 0, 9, 4), 4));
        assertEquals(5, VillageBlend.climb(one, new VillageBlend.Area(10, 11, 14, 14), 4));
    }

    /** Regra 766: entre duas partes da vila em alturas diferentes, o chão de fora passa de uma à outra em degraus de 1. */
    @Test
    void betweenTwoPartsOfTheVillageTheGroundGoesUpOneByOne() {
        for (int gap : new int[] {10, 16, 30}) {
            int[][] natural = new int[20 + gap][30];

            for (int x = 0; x < natural.length; x++) {
                Arrays.fill(natural[x], x < 10 ? 62 : x < 10 + gap ? 65 : 66);
            }

            VillageCore core = VillageCore.of(java.util.List.of(new VillageBlend.Area(0, 0, 9, 29),
                    new VillageBlend.Area(10 + gap, 0, 19 + gap, 29)), natural.length, 30);
            int[][] offsets = VillageBlend.offsets(natural, free(natural), core, EVERYWHERE);

            for (int x = 0; x < natural.length - 1; x++) {
                int step = Math.abs(natural[x + 1][15] + offsets[x + 1][15] - natural[x][15] - offsets[x][15]);
                assertTrue(step <= 1, "vão " + gap + ": degrau de " + step + " entre x " + x + " e " + (x + 1));
            }
        }
    }
}
