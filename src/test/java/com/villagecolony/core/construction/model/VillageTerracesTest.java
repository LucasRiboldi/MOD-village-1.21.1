package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 747: a vila em morro nasce em patamares de 4 em 4 blocos, com degraus de 1 do próprio chão entre eles. */
class VillageTerracesTest {

    private static final int SIZE = 96;
    private static final int SEA = 63;

    /** Uma ladeira de 1 bloco a cada 4: vira patamares com altura de 4 em 4 e, entre eles, degraus de 1. */
    @Test
    void aSlopeBecomesTerracesWithStepsOfOneBetweenThem() {
        int[][] ground = slope(4);
        VillageSurface.Kind[][] kinds = free();

        VillageTerraces.cut(ground, kinds, core(), SEA);

        Set<Integer> levels = new TreeSet<>();

        for (int x = 0; x < SIZE; x++) {
            levels.add(ground[x][SIZE / 2]);
        }

        assertTrue(levels.size() <= 7, "a ladeira de 24 blocos tem 6 ou 7 patamares: " + levels);
        assertEquals(1, levels.stream().map(level -> Math.floorMod(level, VillageTerraces.STEP)).distinct().count(),
                "patamares fora do passo de 4: " + levels);

        int[][] surface = VillageSurface.smooth(ground, kinds);
        int flat = 0;

        for (int x = 0; x + 1 < SIZE; x++) {
            int step = Math.abs(surface[x + 1][SIZE / 2] - surface[x][SIZE / 2]);

            assertTrue(step <= 1, "degrau de " + step + " entre dois patamares, em x " + x);
            flat += step == 0 ? 1 : 0;
        }

        assertTrue(flat >= 66, "o chão entre os degraus é plano: " + flat + " de 95");
    }

    @Test
    void theVillageWithLittleReliefIsNotTouched() {
        int[][] ground = slope(40);
        int[][] before = copy(ground);

        assertEquals(VillageTerraces.NONE, VillageTerraces.cut(ground, free(), core(), SEA));
        assertArrayEquals(before, ground);
    }

    /** O calombo e o morro abrupto não são cortados inteiros, e fora do miolo nada muda. */
    @Test
    void noColumnMovesMoreThanFourBlocksAndTheOutsideStays() {
        int[][] ground = slope(2);
        VillageCore half = VillageCore.of(new VillageBlend.Area(0, 0, SIZE / 2, SIZE - 1), SIZE, SIZE);

        ground[20][20] += 9;

        int[][] before = copy(ground);

        VillageTerraces.cut(ground, free(), half, SEA);

        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                int moved = Math.abs(ground[x][z] - before[x][z]);

                assertTrue(moved <= (x <= SIZE / 2 ? VillageTerraces.MOST : 0), x + "," + z + " andou " + moved);
            }
        }
    }

    /** A margem do lago fica como é, e o chão seco baixo não desce ao nível do mar. */
    @Test
    void theShoreStaysAndDryGroundNeverSinksToTheSea() {
        int[][] ground = slope(4);
        VillageSurface.Kind[][] kinds = free();

        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                ground[x][z] -= 80 - SEA;
                kinds[x][z] = x >= 60 && x < 64 ? VillageSurface.Kind.WATER : VillageSurface.Kind.FREE;
            }
        }

        int[][] before = copy(ground);

        VillageTerraces.cut(ground, kinds, core(), SEA);

        for (int x = 0; x < SIZE; x++) {
            assertTrue(ground[x][40] >= SEA, "o chão seco em x " + x + " desceu a " + ground[x][40]);
            assertTrue(x < 52 || x > 71 || ground[x][40] == before[x][40], "a margem do lago mudou em x " + x);
        }
    }

    /** Casas em fila numa ladeira suave: as vizinhas dividem o patamar, e nenhuma fica no meio da rampa. */
    @Test
    void housesOfTheSameTerraceStandAtTheSameHeight() {
        int[][] ground = slope(4);
        VillageSurface.Kind[][] kinds = free();
        List<VillageBlend.Area> houses = new ArrayList<>();

        for (int x = 4; x + 7 < SIZE; x += 18) {
            houses.add(new VillageBlend.Area(x, 20, x + 6, 26));
            houses.add(new VillageBlend.Area(x, 40, x + 6, 46));
        }

        int[] floors = settle(ground, kinds, houses);

        assertTrue(floors[floors.length - 1] - floors[0] >= 12, "a vila virou um patamar só: " + java.util.Arrays.toString(floors));
        assertEquals(1, java.util.Arrays.stream(floors).map(floor -> Math.floorMod(floor, VillageTerraces.STEP)).distinct().count(),
                "casa fora do patamar: " + java.util.Arrays.toString(floors));

        for (int i = 0; i + 1 < floors.length; i += 2) {
            assertEquals(floors[i], floors[i + 1], "as duas casas da mesma faixa: " + java.util.Arrays.toString(floors));
        }
    }

    /** Casas coladas em fila morro acima sobem como subiriam sem os patamares: a fila não afunda inteira no da primeira. */
    @Test
    void aTightRowClimbsTheHillInsteadOfSinkingToOneTerrace() {
        List<VillageBlend.Area> houses = new ArrayList<>();

        for (int x = 4; x + 7 < SIZE; x += 11) {
            houses.add(new VillageBlend.Area(x, 20, x + 6, 26));
        }

        int[] floors = settle(slope(4), free(), houses);
        int[] plain = settle(slope(4), free(), houses, false);

        for (int i = 0; i < floors.length; i++) {
            assertTrue(Math.abs(floors[i] - plain[i]) <= VillageTerraces.STEP, "com patamares " + java.util.Arrays.toString(floors)
                    + ", sem eles " + java.util.Arrays.toString(plain));
        }
    }

    /** A peça vai para o patamar mais perto que as vizinhas deixam, a até uma faixa do pedido; sem ele, para a altura mais perto. */
    @Test
    void theFloorIsTheNearestTerraceTheNeighboursAllow() {
        int[][] ground = slope(4);
        VillageTerraces terraces = VillageTerraces.cut(ground, free(), core(), SEA);
        int level = ground[SIZE / 2][SIZE / 2];

        assertEquals(level, terraces.floorFor(level + 1, level - 9, level + 9));
        assertEquals(level, terraces.floorFor(level + 4, level - 1, level + 2));
        assertEquals(level + 2, terraces.floorFor(level + 5, level - 1, level + 2));
        assertEquals(level + 4, terraces.floorFor(level + 1, level + 1, level + 9));
        assertEquals(level + 1, terraces.floorFor(level, level + 1, level + 3));
        assertEquals(level + 1, VillageTerraces.NONE.floorFor(level + 1, level - 9, level + 9));
    }

    /** A casa em chão seco não vai para o patamar que fica abaixo do nível do mar: a água entraria nela. */
    @Test
    void theDryHouseNeverGoesToATerraceUnderTheSea() {
        int[][] ground = slope(4);
        int level = VillageTerraces.cut(slope(4), free(), core(), SEA).floorFor(ground[SIZE / 2][SIZE / 2], 0, 200);
        int sea = level + 1;
        VillageTerraces terraces = VillageTerraces.cut(ground, free(), core(), sea);

        assertEquals(level + 4, terraces.floorFor(sea, level - 9, level + 9));
        assertEquals(sea, terraces.floorFor(sea, level - 9, level + 3));
        assertEquals(level, terraces.floorFor(level, level - 9, level + 9), "o chão que já era baixo fica onde está");
    }

    private static int[] settle(int[][] ground, VillageSurface.Kind[][] kinds, List<VillageBlend.Area> houses) {
        return settle(ground, kinds, houses, true);
    }

    private static int[] settle(int[][] ground, VillageSurface.Kind[][] kinds, List<VillageBlend.Area> houses, boolean inTerraces) {
        int[] aprons = new int[houses.size()];

        java.util.Arrays.fill(aprons, VillageAprons.LEAST);

        VillageTerraces terraces = inTerraces ? VillageTerraces.cut(ground, kinds, core(), SEA) : VillageTerraces.NONE;

        return VillageBlend.settle(ground, kinds, core(), new VillageBlend.Area(0, 0, SIZE - 1, SIZE - 1), houses,
                new int[houses.size()], new boolean[houses.size()], aprons, terraces);
    }

    /** Sobe um bloco a cada {@code run} colunas no x. */
    private static int[][] slope(int run) {
        int[][] ground = new int[SIZE][SIZE];

        for (int x = 0; x < SIZE; x++) {
            java.util.Arrays.fill(ground[x], 80 + x / run);
        }

        return ground;
    }

    private static VillageSurface.Kind[][] free() {
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[SIZE][SIZE];

        for (VillageSurface.Kind[] column : kinds) {
            java.util.Arrays.fill(column, VillageSurface.Kind.FREE);
        }

        return kinds;
    }

    private static VillageCore core() {
        return VillageCore.of(new VillageBlend.Area(0, 0, SIZE - 1, SIZE - 1), SIZE, SIZE);
    }

    private static int[][] copy(int[][] grid) {
        return java.util.Arrays.stream(grid).map(int[]::clone).toArray(int[][]::new);
    }
}
