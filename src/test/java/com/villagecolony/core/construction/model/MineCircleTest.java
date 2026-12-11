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
    void theStairStartsRightAfterTheMouthInTheDescentDirection() {
        for (Side descent : Side.values()) {
            MineShaft level = MineShaft.opening(MOUTH, descent);
            ColonyPos center = MineCircle.center(level);
            assertEquals(new ColonyPos(MOUTH.x() + descent.offsetX() * 6, MOUTH.y(), MOUTH.z() + descent.offsetZ() * 6),
                    center, descent.toString());
            ColonyPos first = new ColonyPos(MOUTH.x() + descent.offsetX(), MOUTH.y(), MOUTH.z() + descent.offsetZ());
            Set<ColonyPos> sectorZero = new HashSet<>();
            for (int index = 0; index < level.carved(); index++) {
                ColonyPos cell = level.positionAt(index);
                if (cell.y() == MOUTH.y()) {
                    sectorZero.add(cell);
                }
            }
            assertTrue(sectorZero.contains(first), descent + ": a célula logo depois da boca não é o primeiro degrau");
        }
    }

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
        for (int index = 0; index < level.carved(); index++) {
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
        assertEquals(8, lights.size());
        for (MineShaft.WallLight light : lights) {
            assertTrue(planned.contains(light.at()), "tocha fora da escada: " + light.at());
            ColonyPos rock = new ColonyPos(light.at().x() + light.wall().offsetX(), light.at().y(),
                    light.at().z() + light.wall().offsetZ());
            assertFalse(planned.contains(rock), "a tocha fica presa em rocha que a mina cava: " + rock);
        }
    }

    @Test
    void theMineStopsAboveTheBedrockAndTheStairIsAStairCut() {
        MineShaft deep = MineShaft.opening(new ColonyPos(0, -10, 0), Side.SOUTH);
        assertTrue(deep.mayDeepen(), "o patamar de baixo fica em -58");
        assertFalse(deep.deepened().mayDeepen());
        assertTrue(MineGraph.isStairCut(deep, 0));
        assertTrue(MineGraph.isStairCut(deep, deep.carved() - 1));
        assertFalse(MineGraph.isStairCut(deep, deep.shared()));
    }
}
