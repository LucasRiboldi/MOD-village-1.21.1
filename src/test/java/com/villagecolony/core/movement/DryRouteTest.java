package com.villagecolony.core.movement;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A volta a seco (Regra 698): um lago de x 20 a 39, aberto só na ponta de z 50 em diante. */
class DryRouteTest {

    private static final int WIDTH = 60;
    private static final int DEPTH = 64;

    private static int[] lake(int openFrom) {
        int[] tops = new int[WIDTH * DEPTH];
        Arrays.fill(tops, 64);
        for (int z = 0; z < openFrom; z++) {
            for (int x = 20; x < 40; x++) {
                tops[z * WIDTH + x] = DryRoute.WET;
            }
        }
        return tops;
    }

    @Test
    void theRouteGoesAroundTheOpenEndOfTheLake() {
        DryRoute route = DryRoute.to(lake(50), 0, 0, WIDTH, 50, 65, 10);
        int x = 10;
        int z = 10;
        int legs = 0;

        while ((x != 50 || z != 10) && legs++ < 20) {
            DryRoute.Column leg = route.leg(x, 65, z, 24, 8).orElseThrow();
            assertTrue(leg.x() < 20 || leg.x() >= 40 || leg.z() >= 50, "a perna caiu na água: " + leg);
            x = leg.x();
            z = leg.z();
        }

        assertTrue(x == 50 && z == 10, "parou em " + x + "," + z);
        assertTrue(legs >= 4 && legs <= 8, "a volta teve " + legs + " pernas");
    }

    @Test
    void aLakeWithNoOpenEndHasNoRoute() {
        assertTrue(DryRoute.to(lake(DEPTH), 0, 0, WIDTH, 50, 65, 10).leg(10, 65, 10, 24, 8).isEmpty());
    }

    @Test
    void theLegHoldsStillWhileHeWalksTowardsIt() {
        DryRoute route = DryRoute.to(lake(50), 0, 0, WIDTH, 50, 65, 10);
        Set<DryRoute.Column> legs = new HashSet<>();

        for (int z = 10; z < 18; z++) {
            legs.add(route.leg(10, 65, z, 24, 8).orElseThrow());
        }

        assertTrue(legs.size() <= 2, "a perna mudou a cada passo: " + legs);
    }

    @Test
    void theLastLegIsTheTargetItself() {
        DryRoute route = DryRoute.to(lake(50), 0, 0, WIDTH, 50, 65, 10);

        assertEquals(new DryRoute.Column(50, 10), route.leg(45, 65, 12, 24, 8).orElseThrow());
    }

    @Test
    void aCliffClosesTheWayButTheRoofOfTheTargetHouseDoesNot() {
        int[] cliff = lake(50);
        for (int z = 50; z < DEPTH; z++) {
            for (int x = 28; x < 32; x++) {
                cliff[z * WIDTH + x] = 70;
            }
        }
        assertTrue(DryRoute.to(cliff, 0, 0, WIDTH, 50, 65, 10).leg(10, 65, 10, 24, 8).isEmpty(), "subiu um paredão de 6 blocos");

        int[] house = lake(50);
        for (int z = 8; z <= 12; z++) {
            for (int x = 48; x <= 52; x++) {
                house[z * WIDTH + x] = 71;
            }
        }
        assertFalse(DryRoute.to(house, 0, 0, WIDTH, 50, 65, 10).leg(10, 65, 10, 24, 8).isEmpty(), "o telhado fechou a casa");
    }

    @Test
    void theDiagonalDoesNotCutTheCornerOfTheWater() {
        int[] tops = lake(0);
        for (int z = 0; z < DEPTH; z++) {
            tops[z * WIDTH + (z < 32 ? 30 : 31)] = DryRoute.WET;
        }
        assertTrue(DryRoute.to(tops, 0, 0, WIDTH, 50, 65, 10).leg(10, 65, 10, 24, 8).isEmpty(), "passou pela quina da água");
    }

    @Test
    void theMoatAroundTheHouseIsStillWater() {
        int[] tops = lake(0);
        for (int z = 5; z <= 15; z++) {
            for (int x = 45; x <= 55; x++) {
                if (Math.max(Math.abs(x - 50), Math.abs(z - 10)) >= 3) {
                    tops[z * WIDTH + x] = DryRoute.WET;
                }
            }
        }
        assertTrue(DryRoute.to(tops, 0, 0, WIDTH, 50, 65, 10).leg(10, 65, 10, 24, 8).isEmpty(), "atravessou o fosso da casa");
    }

    @Test
    void theFootOfACliffIsNotTheWayToTheHouseOnTop() {
        // Um morro de 40 blocos a partir de x 46: o desnível fecha também ao lado do destino e ao lado de quem anda.
        int[] tops = lake(0);
        for (int z = 0; z < DEPTH; z++) {
            for (int x = 0; x < 46; x++) {
                tops[z * WIDTH + x] = 24;
            }
        }
        assertTrue(DryRoute.to(tops, 0, 0, WIDTH, 50, 65, 10).leg(10, 25, 10, 24, 8).isEmpty(), "subiu o paredão ao lado da casa");
        assertTrue(DryRoute.to(tops, 0, 0, WIDTH, 10, 25, 10).leg(50, 65, 10, 24, 8).isEmpty(), "o pé do morro não é onde ele está");
    }
}
