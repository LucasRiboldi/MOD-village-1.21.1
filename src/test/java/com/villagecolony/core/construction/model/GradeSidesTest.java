package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras 685 a 688, 708 e 709 (ADR-095): o plano de alturas por lado de construção. */
class GradeSidesTest {

    private static final int WIDTH = 60;
    private static final int DEPTH = 24;

    private final int[][] natural = grid(80);
    private final int[][] target = grid(80);
    private final GradePlan.Kind[][] kinds = new GradePlan.Kind[WIDTH][DEPTH];
    private final boolean[][] street = new boolean[WIDTH][DEPTH];
    private final boolean[][] held = new boolean[WIDTH][DEPTH];
    private final boolean[][] walked = new boolean[WIDTH][DEPTH];
    private final int[][] caps = CutLimit.noAccess(WIDTH, DEPTH);
    private final int[][] trunks = CutLimit.noAccess(WIDTH, DEPTH);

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
        return GradeSides.settle(target, natural, kinds, street, held, walked, caps, trunks, List.of(bases)).target();
    }

    @Test
    void theGroundBeyondSixteenBlocksStaysAsItIs() {
        for (int[] row : target) {
            Arrays.fill(row, 78);
        }

        int[][] settled = settle(wall(0, 4, 80));

        assertEquals(80, settled[5][10], "a faixa colada fica na base");
        assertEquals(80, settled[8][10], "perto da casa o chão fica na base");
        assertEquals(78, settled[15][10], "depois da faixa plana o plano vale");
        assertEquals(80, settled[21][10], "a 17 blocos da casa nada muda");
        assertEquals(80, settled[50][10]);
        assertEquals(79, settled[20][10], "o corte termina rente ao chão de fora, sem paredão");
    }

    /** Regra 765: o morro entre as duas casas sai inteiro, também a parte que nenhuma escada venceria. */
    @Test
    void everythingAboveTheBaseIsTakenAwayUpToTheNextHouse() {
        for (int x = 5; x < 45; x++) {
            Arrays.fill(natural[x], 80 + (x < 12 || x > 37 ? 0 : 14));
            Arrays.fill(target[x], natural[x][0]);
        }

        int[] gap = row(settle(wall(0, 4, 80), wall(45, 49, 80)), 5, 44);

        assertTrue(Arrays.stream(gap).allMatch(y -> y == 80), "sobrou morro no vão: " + Arrays.toString(gap));
    }

    /** Regra 765: a baixada entre as duas casas também fica reta. */
    @Test
    void theHollowBetweenTwoHousesIsFilledUpToTheirBase() {
        for (int x = 5; x < 45; x++) {
            Arrays.fill(natural[x], 80 - Math.min(3, Math.min(x - 5, 44 - x)));
            Arrays.fill(target[x], natural[x][0]);
        }

        int[] gap = row(settle(wall(0, 4, 80), wall(45, 49, 80)), 5, 44);

        assertTrue(Arrays.stream(gap).allMatch(y -> y == 80), "sobrou baixada no vão: " + Arrays.toString(gap));
    }

    /** Regra 765: duas alturas se encontram numa escadaria no meio do vão, com o resto reto. */
    @Test
    void twoHeightsMeetOnAStairwayInTheMiddleOfTheGap() {
        for (int x = 5; x < 45; x++) {
            Arrays.fill(natural[x], 87);
            Arrays.fill(target[x], 87);
        }

        int[] gap = row(settle(wall(0, 4, 84), wall(45, 49, 80)), 5, 44);

        for (int i = 0; i < gap.length; i++) {
            if (i < 15) {
                assertEquals(84, gap[i], "coluna " + i + " de " + Arrays.toString(gap));
            } else if (i >= 25) {
                assertEquals(80, gap[i], "coluna " + i + " de " + Arrays.toString(gap));
            } else {
                assertTrue(gap[i - 1] - gap[i] == 0 || gap[i - 1] - gap[i] == 1, "degrau em " + Arrays.toString(gap));
            }
        }
    }

    /** Regra 765: o vão de 48 blocos é da vila, e o de 49 não. */
    @Test
    void theFlatGapHasAtMostFortyEightBlocks() {
        for (int x = 5; x < 54; x++) {
            Arrays.fill(natural[x], x < 24 || x > 34 ? 80 : 82);
            Arrays.fill(target[x], natural[x][0]);
        }

        GradeSides.Base first = wall(0, 4, 80);

        assertEquals(80, settle(first, wall(53, 57, 80))[29][10], "no vão de 48 o calombo sai");
        Arrays.fill(kinds[53], GradePlan.Kind.FREE);
        assertEquals(82, settle(first, wall(54, 58, 80))[29][10], "no vão de 49 o meio fica como está");
    }

    /** Regra 765: o vão pronto não é mexido de novo. */
    @Test
    void theFinishedGapIsNotPlannedAgain() {
        for (int x = 5; x < 45; x++) {
            Arrays.fill(natural[x], 80 + x % 7);
            Arrays.fill(target[x], natural[x][0]);
        }

        GradeSides.Base high = wall(0, 4, 85);
        GradeSides.Base low = wall(45, 49, 80);
        int[][] once = settle(high, low);

        assertArrayEquals(once, GradeSides.settle(once, once, kinds, street, held, walked, caps, trunks, List.of(high, low)).target());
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

    /** Regra 708: o chão baixo ou alto até 3 blocos fica todo na altura da entrada por oito blocos, e só depois faz degrau. */
    @Test
    void eightBlocksAroundTheHouseStayAtTheHeightOfItsEntrance() {
        for (int height : new int[] {77, 82}) {
            GradeSidesTest fresh = new GradeSidesTest();

            for (int x = 0; x < WIDTH; x++) {
                Arrays.fill(fresh.natural[x], height);
                Arrays.fill(fresh.target[x], height);
            }

            int step = height > 80 ? 1 : -1;
            int[] side = row(fresh.settle(fresh.wall(0, 4, 80)), 5, 16);

            assertArrayEquals(new int[] {80, 80, 80, 80, 80, 80, 80, 80}, Arrays.copyOf(side, 8), "chão em " + height);
            assertEquals(80 + step, side[8]);
            assertEquals(height, side[11]);
        }
    }

    /** Regra 727: na encosta a faixa também tem oito blocos, enquanto a escada cabe no resto dos dezesseis. */
    @Test
    void onASlopeTheFlatGroundIsStillEightBlocks() {
        for (int slope : new int[] {-1, 1}) {
            GradeSidesTest fresh = new GradeSidesTest();

            for (int x = 0; x < WIDTH; x++) {
                int height = 80 + slope * (Math.max(0, x - 4) / 2);

                Arrays.fill(fresh.natural[x], height);
                Arrays.fill(fresh.target[x], height);
            }

            int[] side = row(fresh.settle(fresh.wall(0, 4, 80)), 5, 21);

            assertArrayEquals(new int[] {80, 80, 80, 80, 80, 80, 80, 80}, Arrays.copyOf(side, 8), Arrays.toString(side));

            for (int i = 1; i < side.length; i++) {
                assertTrue(Math.abs(side[i] - side[i - 1]) <= 1, "degrau grande em " + Arrays.toString(side));
            }
        }
    }

    /** Regra 727: na encosta íngreme a faixa encolhe só o que a escada precisa, até três blocos. */
    @Test
    void onASteepSlopeTheFlatGroundShrinksDownToThreeBlocks() {
        for (int x = 0; x < WIDTH; x++) {
            int height = 80 + Math.min(14, Math.max(0, x - 4));

            Arrays.fill(natural[x], height);
            Arrays.fill(target[x], height);
        }

        assertArrayEquals(new int[] {80, 80, 80, 81, 82}, row(settle(wall(0, 4, 80)), 5, 9));
    }

    /** Regra 709: o chão mantido entre a casa e a encosta não deixa o vale puxar o que fica atrás dele. */
    @Test
    void theGroundBehindTheOneThePlayerKeepsIsNotDugDownToTheValley() {
        for (int x = 0; x < WIDTH; x++) {
            int height = x <= 14 ? 97 : 72;

            Arrays.fill(natural[x], height);
            Arrays.fill(target[x], height);
        }

        keep(6, 7);

        int[] behind = row(settle(wall(0, 4, 97)), 8, 14);

        assertArrayEquals(new int[] {97, 97, 97, 97, 97, 97, 97}, behind);
    }

    /** Regra 709: ao lado do chão mantido o plano faz degraus de 1, e não uma parede que a Regra 600 nunca deixaria nascer. */
    @Test
    void theFlatGroundReachesTheOneThePlayerKeepsInSteps() {
        for (int x = 5; x < WIDTH; x++) {
            Arrays.fill(natural[x], 83);
            Arrays.fill(target[x], 83);
        }

        keep(7, 7);

        assertArrayEquals(new int[] {82, 81, 80, 80}, row(settle(wall(0, 4, 80)), 8, 11));
    }

    /** Regra 745: no morro de muitos paredões, o plano não faz barranco novo longe da faixa colada. */
    @Test
    void onAHillThePlanMakesNoNewBankAwayFromTheHouse() {
        java.util.Random random = new java.util.Random(745);
        int banks = 0;

        for (int round = 0; round < 60; round++) {
            GradeSidesTest fresh = new GradeSidesTest();
            int steep = 1 + random.nextInt(3);
            int cliff = 14 + random.nextInt(12);

            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    fresh.natural[x][z] = 80 + x * steep / 3 + (x + z / 2 > cliff ? 9 : 0) - (z > 16 ? 6 : 0);
                    fresh.target[x][z] = fresh.natural[x][z];
                }
            }

            GradeSides.Base house = new GradeSides.Base(new GradeCorridors.Room(8, 8, 13, 13, 80 + 8 * steep / 3), 1, false, List.of());

            for (int x = 8; x <= 13; x++) {
                Arrays.fill(fresh.kinds[x], 8, 14, GradePlan.Kind.OUT);
            }

            int[][] settled = fresh.settle(house);

            for (int x = 0; x + 1 < WIDTH; x++) {
                for (int z = 0; z < DEPTH; z++) {
                    boolean beside = x >= 6 && x <= 14 && z >= 7 && z <= 14;

                    banks += !beside && Math.abs(fresh.natural[x][z] - fresh.natural[x + 1][z]) <= 1
                            && Math.abs(settled[x][z] - settled[x + 1][z]) > 1 ? 1 : 0;
                }
            }
        }

        assertTrue(banks <= 30, "barrancos novos em 60 morros: " + banks);
    }

    /** O chão em que se anda e que o plano não mexe, de {@code minX} a {@code maxX}. */
    private void keep(int minX, int maxX) {
        for (int x = minX; x <= maxX; x++) {
            Arrays.fill(kinds[x], GradePlan.Kind.OUT);
            Arrays.fill(walked[x], true);
        }
    }

    /** Regra 589: a árvore em chão mais alto não fica em cima de uma coluna de terra. */
    @Test
    void theFlatGroundGoesAroundATreeOnHigherGround() {
        for (int x = 0; x < WIDTH; x++) {
            Arrays.fill(natural[x], 83);
            Arrays.fill(target[x], 83);
        }

        kinds[10][10] = GradePlan.Kind.OUT;
        trunks[10][10] = 83;

        int[][] settled = settle(wall(0, 4, 80));

        assertTrue(settled[9][10] >= 82, "o chão ao lado do tronco foi a " + settled[9][10]);
        assertEquals(80, settled[9][20], "longe da árvore a faixa é plana");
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

    /** A rua que passa ao lado da casa fica no chão plano dela. */
    @Test
    void theStreetBesideTheHouseRunsOnItsFlatGround() {
        for (int z = 0; z < DEPTH; z++) {
            street[5][z] = true;
            target[5][z] = 77;
        }

        assertEquals(80, settle(wall(0, 4, 80))[5][10]);
    }

    /** Regra 743: a frente da porta é rente ao piso dela também depois de calçada; a rua ao lado ainda pode ficar um abaixo. */
    @Test
    void thePavedFrontOfTheDoorStaysAtTheHeightOfTheDoor() {
        GradeCorridors.Room room = wall(0, 4, 80).room();

        for (int z = 0; z < DEPTH; z++) {
            street[5][z] = true;
            target[5][z] = 79;
            natural[5][z] = 79;
        }
        // O chão mantido mais baixo ao lado puxa a rua para um abaixo da base.
        for (int z : new int[] {10, 14}) {
            kinds[6][z] = GradePlan.Kind.OUT;
            walked[6][z] = true;
            natural[6][z] = 78;
        }

        int[][] settled = settle(new GradeSides.Base(room, 1, false, List.of(new int[] {5, 10, 80})));

        assertEquals(80, settled[5][10]);
        assertEquals(79, settled[5][14]);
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

    /** Regra 708: a faixa plana de cada leitura é a mesma, na encosta também. */
    @Test
    void theFlatGroundDoesNotCreepOnTheNextReading() {
        for (int x = 0; x < WIDTH; x++) {
            Arrays.fill(natural[x], 80 + Math.max(0, x - 4) / 3);
            Arrays.fill(target[x], 80 + Math.max(0, x - 4) / 3);
        }

        GradeSides.Base house = wall(0, 4, 80);
        int[][] once = settle(house);

        assertArrayEquals(once, GradeSides.settle(once, once, kinds, street, held, walked, caps, trunks, List.of(house)).target());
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
        int[][] twice = GradeSides.settle(once, once, kinds, street, held, walked, caps, trunks, List.of(low, high)).target();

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
        GradeSides.Settled settled = GradeSides.settle(target, natural, kinds, street, held, walked, caps, trunks, List.of(house));

        assertEquals(new GradeSides.Side(0, GradeSides.Face.NORTH), settled.sideAt(22, 3));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.SOUTH), settled.sideAt(22, 20));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.WEST), settled.sideAt(5, 10));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.EAST), settled.sideAt(40, 10));
        assertEquals(null, settled.sideAt(41, 10), "a 17 blocos não é lado de ninguém");
        assertEquals(null, settled.sideAt(22, 10), "dentro da casa não é lado");
    }

    /** Regra 690: os quatro lados de cada construção, no mundo, e o lado de cada coluna em volta. */
    @Test
    void eachColumnBelongsToTheSideItIsBeyond() {
        GradeCorridors.Room room = new GradeCorridors.Room(20, 8, 26, 12, 83);
        GradeSides.Settled settled = GradeSides.settle(target, natural, kinds, street, held, walked, caps, trunks,
                List.of(new GradeSides.Base(room, 1, false, List.of())));

        assertEquals(java.util.stream.Stream.of(GradeSides.Face.values())
                        .map(face -> new LevelledSides.Side(1020, 508, 1026, 512, 83, face)).toList(), settled.sides(1000, 500));

        assertEquals(new GradeSides.Side(0, GradeSides.Face.NORTH), settled.sideAt(23, 0));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.SOUTH), settled.sideAt(23, DEPTH - 1));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.WEST), settled.sideAt(19, 10));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.EAST), settled.sideAt(27, 10));
        assertEquals(null, settled.sideAt(23, 10), "dentro da construção não há lado");
        assertEquals(null, settled.sideAt(26, 12), "o canto da pegada é dentro");
        assertEquals(null, settled.sideAt(WIDTH - 1, 10), "longe de toda construção");
        assertEquals(null, settled.sideAt(-1, 10));
        assertEquals(null, settled.sideAt(23, -1));
        assertEquals(null, settled.sideAt(WIDTH, 10));
        assertEquals(null, settled.sideAt(23, DEPTH));
    }

    @Test
    void theSideStartsAtTheCornerOfTheGrid() {
        GradeSides.Settled settled = GradeSides.settle(target, natural, kinds, street, held, walked, caps, trunks,
                List.of(new GradeSides.Base(new GradeCorridors.Room(3, 3, 6, 6, 80), 1, false, List.of())));

        assertEquals(new GradeSides.Side(0, GradeSides.Face.NORTH), settled.sideAt(4, 0));
        assertEquals(new GradeSides.Side(0, GradeSides.Face.WEST), settled.sideAt(0, 4));
    }
}
