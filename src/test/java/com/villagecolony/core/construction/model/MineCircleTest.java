package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 468, ADR-079: o nível da mina em escadaria circular, na ordem de cavar do {@link MineShaft}. */
class MineCircleTest {

    private static final ColonyPos MOUTH = new ColonyPos(100, 70, -40);

    @Test
    void theStairIsSharedAndEachArmOpensTheHallOnItsSide() {
        MineShaft level = MineShaft.opening(MOUTH, Side.SOUTH);
        assertEquals(level.carved(), level.shared());
        assertEquals(level.shared(), level.armStairEnd());
        assertEquals(level.shared() + MineCircle.HALL_CELLS, level.armEnd());

        MinePlan plan = MinePlan.of(MineCircle.center(level), (x, z) -> 300);
        MinePlan.Level first = plan.levels().get(0);
        MineShaft arm = level;
        Set<ColonyPos> stair = new HashSet<>();
        for (int index = MineCircle.runCells(level); index < level.carved(); index++) {
            stair.add(level.positionAt(index));
        }
        for (int count = 0; count < Mine.ARMS; count++, arm = arm.turned()) {
            Set<ColonyPos> hall = new HashSet<>();
            for (int index = arm.shared(); index < arm.armEnd(); index++) {
                hall.add(arm.positionAt(index));
            }
            assertEquals(plan.hallCells(first, arm.gallery()), hall, arm.gallery().toString());
            for (int index = 0; index < arm.carved(); index++) {
                assertEquals(level.positionAt(index), arm.positionAt(index), "a escada é a mesma em todo ramal");
            }
            assertEquals(new ColonyPos(plan.hallCenter(first, arm.gallery()).x(), first.feet() - 1,
                    plan.hallCenter(first, arm.gallery()).z()), arm.hallFloor());
        }
        assertEquals(MineCircle.STAIR_CELLS, stair.size(), "cada célula da escada aparece uma vez");
        assertTrue(plan.stairCells().containsAll(stair), "o nível cava a escada do plano");
    }

    @Test
    void aBareLevelHasOnlyTheStair() {
        MineShaft bare = MineShaft.opening(MOUTH, Side.EAST).bare();
        assertEquals(MineShaft.Form.CIRCLE_BARE, bare.form());
        assertEquals(bare.shared(), bare.armEnd());
        assertTrue(bare.beyondTheArm(bare.carved()));
        assertEquals(bare, bare.bare());
        assertEquals(MineShaft.Form.CIRCLE, bare.deepened().form(), "o nível de baixo tem a conta dele");
    }

    @Test
    void theNextLevelGoesOnFromTheLandingAroundTheSamePillar() {
        MineShaft level = MineShaft.opening(MOUTH, Side.WEST);
        MineShaft below = level.deepened();
        assertEquals(MineCircle.center(level).x(), MineCircle.center(below).x());
        assertEquals(MineCircle.center(level).z(), MineCircle.center(below).z());
        assertEquals(MineCircle.landingFeet(level), MineCircle.firstFeet(below));
        assertFalse(below.straight());

        Set<ColonyPos> above = new HashSet<>();
        for (int index = 0; index < level.carved(); index++) {
            above.add(level.positionAt(index));
        }
        int shared = 0;
        for (int index = 0; index < below.carved(); index++) {
            if (above.contains(below.positionAt(index))) {
                shared++;
            }
        }
        assertEquals(MineStair.columns(0).size() * MineStair.HEADROOM, shared,
                "só o setor 0 do patamar de cima é dos dois níveis");
        List<ColonyPos> path = level.waypoints();
        assertEquals(below.entry(), path.get(path.size() - 1));
    }

    @Test
    void noCellOfTheLevelTouchesThePillar() {
        MineShaft arm = MineShaft.opening(MOUTH, Side.NORTH);
        ColonyPos center = MineCircle.center(arm);
        for (int count = 0; count < Mine.ARMS; count++, arm = arm.turned()) {
            for (ColonyPos cell : arm.plannedCells()) {
                assertFalse(MineStair.isPillar(cell.x() - center.x(), cell.z() - center.z()), "pilar cortado em " + cell);
            }
        }
    }

    @Test
    void theStairTorchesHangOnTheOuterWall() {
        MineShaft level = MineShaft.opening(MOUTH, Side.SOUTH);
        Set<ColonyPos> planned = new HashSet<>();
        MineShaft arm = level;
        for (int count = 0; count < Mine.ARMS; count++, arm = arm.turned()) {
            planned.addAll(arm.plannedCells());
            planned.addAll(arm.deepened().plannedCells());
        }
        List<MineShaft.WallLight> lights = MineCircle.stairLights(level);
        assertEquals(9, lights.size(), "8 na escadaria e 1 na descida reta de 8 degraus");
        for (MineShaft.WallLight light : lights) {
            assertTrue(planned.contains(light.at()), "tocha fora da escada: " + light.at());
            ColonyPos rock = new ColonyPos(light.at().x() + light.wall().offsetX(), light.at().y(),
                    light.at().z() + light.wall().offsetZ());
            assertFalse(planned.contains(rock), "a tocha fica presa em rocha que a mina cava: " + rock);
        }
    }

    @Test
    void theMineStopsAboveTheBedrockAndTheStairIsAStairCut() {
        MineShaft deep = MineShaft.opening(new ColonyPos(0, -2, 0), Side.SOUTH);
        assertTrue(deep.mayDeepen(), "o patamar de baixo fica em -58");
        assertFalse(deep.deepened().mayDeepen());
        assertTrue(MineGraph.isStairCut(deep, 0));
        assertTrue(MineGraph.isStairCut(deep, deep.carved() - 1));
        assertFalse(MineGraph.isStairCut(deep, deep.shared()));
    }

    @Test
    void theRunOpensTheMiddleLaneFirstAndGoesDownOneBlockAStep() {
        MineShaft level = MineShaft.opening(new ColonyPos(0, 70, 0), Side.SOUTH);

        assertEquals(new ColonyPos(0, 69, 1), level.positionAt(0));
        assertEquals(new ColonyPos(0, 71, 1), level.positionAt(2));
        assertEquals(new ColonyPos(1, 69, 1), level.positionAt(3));
        assertEquals(new ColonyPos(-1, 69, 1), level.positionAt(6));
        assertEquals(new ColonyPos(0, 68, 2), level.positionAt(9));
        assertEquals(new ColonyPos(-1, 64, 8), level.positionAt(71));
    }

    /** Doze degraus, um descanso, mais doze e o patamar: os pisos por onde se anda, com a boca ao norte. */
    @Test
    void theWalkGoesDownTheRunAndAroundTheMiddleOfTheRing() {
        MineShaft level = MineShaft.opening(new ColonyPos(0, 70, 0), Side.SOUTH);
        List<ColonyPos> ring = List.of(new ColonyPos(5, 55, 15), new ColonyPos(0, 49, 20), new ColonyPos(-5, 47, 15),
                new ColonyPos(0, 41, 10), new ColonyPos(5, 37, 15), new ColonyPos(0, 37, 20), new ColonyPos(-5, 37, 15),
                new ColonyPos(0, 37, 10), new ColonyPos(0, 37, 9));
        List<ColonyPos> expected = new java.util.ArrayList<>(List.of(new ColonyPos(0, 65, 4), new ColonyPos(0, 61, 8)));

        expected.addAll(ring);
        assertEquals(expected, level.waypoints());
        assertEquals(ring.size(), level.deepened().waypoints().size(), "o nível de baixo não tem descida reta");
    }

    @Test
    void theWalkOfALongerRunEndsOnItsLastStep() {
        MineShaft level = MineShaft.opening(new ColonyPos(0, 70, 0), Side.SOUTH, 10);

        assertEquals(List.of(new ColonyPos(0, 65, 4), new ColonyPos(0, 61, 8), new ColonyPos(0, 59, 10)),
                level.waypoints().subList(0, 3));
        assertEquals(3 + 9, level.waypoints().size());
    }

    @Test
    void theNextLevelStartsAtTheOuterEdgeOnTheMouthSide() {
        assertEquals(new ColonyPos(0, 37, 9), MineShaft.opening(new ColonyPos(0, 70, 0), Side.SOUTH).deepened().entry());
        assertEquals(new ColonyPos(9, 37, 0), MineShaft.opening(new ColonyPos(0, 70, 0), Side.EAST).deepened().entry());
        assertEquals(new ColonyPos(-9, 37, 0), MineShaft.opening(new ColonyPos(0, 70, 0), Side.WEST).deepened().entry());
        assertEquals(new ColonyPos(0, 37, -9), MineShaft.opening(new ColonyPos(0, 70, 0), Side.NORTH).deepened().entry());
    }

    @Test
    void theStairTorchesAreWhereTheMinerExpectsThem() {
        assertEquals(List.of(light(-1, 68, 3, Side.WEST), light(5, 60, 11, Side.EAST), light(4, 54, 20, Side.SOUTH),
                        light(-5, 51, 19, Side.WEST), light(-4, 46, 10, Side.NORTH), light(5, 40, 11, Side.EAST),
                        light(4, 39, 20, Side.SOUTH), light(-5, 39, 19, Side.WEST), light(-4, 39, 10, Side.NORTH)),
                MineCircle.stairLights(MineShaft.opening(new ColonyPos(0, 70, 0), Side.SOUTH)));
        assertEquals(light(-1, 62, 9, Side.WEST),
                MineCircle.stairLights(MineShaft.opening(new ColonyPos(0, 70, 0), Side.SOUTH, 9)).get(1),
                "a descida de 9 degraus ganha a segunda tocha no último");
    }

    private static MineShaft.WallLight light(int x, int y, int z, Side wall) {
        return new MineShaft.WallLight(new ColonyPos(x, y, z), wall);
    }

    @Test
    void theHallHasFourTorchesThreeBlocksFromItsMiddle() {
        MineShaft level = MineShaft.opening(new ColonyPos(0, 70, 0), Side.SOUTH);

        assertEquals(new ColonyPos(0, 37, 1), level.hallFloor());
        assertEquals(Set.of(new ColonyPos(-3, 38, -2), new ColonyPos(-3, 38, 4), new ColonyPos(3, 38, -2),
                new ColonyPos(3, 38, 4)), new HashSet<>(level.lightSpots()));
        assertTrue(level.bare().lightSpots().isEmpty(), "o nível sem salão não tem tocha de chão");
    }

    @Test
    void aQuarterTurnIsClockwise() {
        assertEquals(List.of(-2, 1), turned(1));
        assertEquals(List.of(-1, -2), turned(2));
        assertEquals(List.of(2, -1), turned(3));
    }

    private static List<Integer> turned(int turns) {
        int[] at = MineCircle.rotate(1, 2, turns);

        return List.of(at[0], at[1]);
    }
}
