package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras 465 e 468, ADR-079: a escadaria circular e o plano da mina. */
class MinePlanTest {

    private static final ColonyPos MOUTH = new ColonyPos(100, 70, -40);

    @Test
    void pillarOfSevenAndRingOfThreeThirteenAcross() {
        int pillar = 0;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                pillar += MineStair.isPillar(dx, dz) ? 1 : 0;
                assertFalse(MineStair.isPillar(dx, dz) && MineStair.isRing(dx, dz));
            }
        }
        assertEquals(37, pillar);
        assertTrue(MineStair.isPillar(3, 0) && !MineStair.isPillar(4, 0));
        for (int along = 4; along <= 6; along++) {
            assertTrue(MineStair.isRing(along, 0) && MineStair.isRing(0, -along), "faixa de 3 no rumo: " + along);
        }
        assertFalse(MineStair.isRing(7, 0));
        assertEquals(0, MineStair.sectorOf(0, -5));
        assertEquals(6, MineStair.sectorOf(5, 0));
        assertEquals(12, MineStair.sectorOf(0, 5));
        assertEquals(18, MineStair.sectorOf(-5, 0));
    }

    @Test
    void everyStepIsWalkableFromTheLastOne() {
        List<MineStair.Step> steps = MineStair.descent(70, 4);
        for (int index = 1; index < steps.size(); index++) {
            MineStair.Step before = steps.get(index - 1);
            MineStair.Step step = steps.get(index);
            assertEquals((before.sector() + 1) % MineStair.SECTORS, step.sector(), "degrau " + index);
            int drop = before.feet() - step.feet();
            assertTrue(drop == 0 || drop == 1, "degrau " + index + " desce " + drop);
        }
    }

    @Test
    void twoPassesOfTheSameColumnLeaveHeadroomAndAFloor() {
        Map<Integer, List<Integer>> feetBySector = new HashMap<>();
        for (MineStair.Step step : MineStair.descent(70, 5)) {
            feetBySector.computeIfAbsent(step.sector(), sector -> new ArrayList<>()).add(step.feet());
        }
        for (Map.Entry<Integer, List<Integer>> entry : feetBySector.entrySet()) {
            List<Integer> feet = entry.getValue();
            for (int index = 1; index < feet.size(); index++) {
                assertTrue(feet.get(index - 1) - feet.get(index) >= MineStair.MIN_GAP,
                        "setor " + entry.getKey() + ": " + feet);
            }
        }
    }

    @Test
    void eachLevelDropsTwentyFourAndItsLandingIsFlatWhereTheHallsLeave() {
        MinePlan plan = MinePlan.of(MOUTH, (x, z) -> 200);
        List<MineStair.Step> steps = plan.descent();
        for (MinePlan.Level level : plan.levels()) {
            assertEquals(MOUTH.y() - level.index() * MineStair.LEVEL_DROP, level.feet());
            List<MineStair.Step> landing = steps.stream().filter(MineStair.Step::landing)
                    .filter(step -> step.feet() == level.feet()).toList();
            assertEquals(MineStair.LANDING_SECTORS, landing.size(), "nível " + level.index());
            Set<Integer> sectors = new HashSet<>();
            landing.forEach(step -> sectors.add(step.sector()));
            for (Side side : Side.values()) {
                int[] door = {side.offsetX() * MineStair.OUTER, side.offsetZ() * MineStair.OUTER};
                for (int lane = -1; lane <= 1; lane++) {
                    Side across = side.clockwise();
                    int sector = MineStair.sectorOf(door[0] + across.offsetX() * lane, door[1] + across.offsetZ() * lane);
                    assertTrue(sectors.contains(sector), "saída " + side + " fora do patamar: setor " + sector);
                }
            }
        }
    }

    @Test
    void theHallsTouchNeitherTheStairNorEachOther() {
        MinePlan plan = MinePlan.of(MOUTH, (x, z) -> 200);
        MinePlan.Level level = plan.levels().get(0);
        Set<ColonyPos> stair = plan.stairCells();
        Set<ColonyPos> seen = new HashSet<>();
        for (Side side : Side.values()) {
            Set<ColonyPos> hall = plan.hallCells(level, side);
            assertEquals((MinePlan.PASSAGE * 3 + MineShaft.HALL_SIDE * MineShaft.HALL_SIDE) * MineShaft.HEADROOM,
                    hall.size());
            for (ColonyPos cell : hall) {
                assertFalse(stair.contains(cell), side + " corta a escada em " + cell);
                assertTrue(seen.add(cell), side + " encosta em outro salão em " + cell);
                assertFalse(MineStair.isPillar(cell.x() - MOUTH.x(), cell.z() - MOUTH.z()));
            }
        }
        ColonyPos east = plan.hallCenter(level, Side.EAST);
        assertEquals(new ColonyPos(MOUTH.x() + 14, level.feet(), MOUTH.z()), east);
    }

    @Test
    void aLevelUnderTooLittleRockGetsNoHalls() {
        int low = MOUTH.y() - 30;
        MinePlan plan = MinePlan.of(MOUTH, (x, z) -> x > MOUTH.x() + 8 ? low : MOUTH.y() - 1);

        assertFalse(plan.levels().get(0).halls(), "o nível 1 fica a 24 e a encosta deixa 0 de rocha");
        assertTrue(plan.levels().get(1).halls(), "o nível 2 tem rocha de sobra");
        assertEquals(2, plan.firstWithHalls().orElseThrow().index());
        assertFalse(plan.plannedCells().contains(plan.hallCenter(plan.levels().get(0), Side.NORTH)));
        assertTrue(plan.plannedCells().contains(plan.hallCenter(plan.levels().get(1), Side.NORTH)));
    }

    @Test
    void fourBlocksOfRockAboveTheHeadroomAreEnough() {
        int feet = MOUTH.y() - MineStair.LEVEL_DROP;
        int enough = feet + MineShaft.HEADROOM + MinePlan.COVER - 1;

        assertTrue(MinePlan.of(MOUTH, (x, z) -> enough).levels().get(0).halls());
        assertFalse(MinePlan.of(MOUTH, (x, z) -> enough - 1).levels().get(0).halls());
    }

    @Test
    void theDeepestLevelStaysAboveTheBedrock() {
        MinePlan plan = MinePlan.of(MOUTH, (x, z) -> 200);
        MinePlan.Level last = plan.levels().get(plan.levels().size() - 1);
        assertTrue(last.feet() >= MinePlan.LOWEST_FEET);
        assertTrue(last.feet() - MineStair.LEVEL_DROP < MinePlan.LOWEST_FEET);
        assertEquals(5, plan.levels().size());
        assertTrue(plan.stairCells().stream().allMatch(cell -> cell.y() >= MinePlan.LOWEST_FEET));
    }

    /** Regra 468: basta uma coluna do anel sem cobertura para a descida reta seguir; fora do anel não conta. */
    @Test
    void oneBareColumnOfTheRingMakesTheRunLonger() {
        int away = MineStair.OUTER + 1 + MinePlan.MIN_RUN;
        int needed = MOUTH.y() - MinePlan.MIN_RUN + MineShaft.HEADROOM + MinePlan.COVER - 1;

        for (Side descent : Side.values()) {
            int cx = MOUTH.x() + descent.offsetX() * away;
            int cz = MOUTH.z() + descent.offsetZ() * away;
            assertEquals(MinePlan.MIN_RUN, MinePlan.run(MOUTH, descent, (x, z) -> needed), "a cobertura exata basta");

            for (int dx = -MineStair.OUTER; dx <= MineStair.OUTER; dx++) {
                for (int dz = -MineStair.OUTER; dz <= MineStair.OUTER; dz++) {
                    int bareX = cx + dx;
                    int bareZ = cz + dz;
                    int run = MinePlan.run(MOUTH, descent, (x, z) -> x == bareX && z == bareZ ? needed - 1 : needed);
                    assertEquals(MineStair.isRing(dx, dz), run > MinePlan.MIN_RUN, descent + ": coluna " + dx + ", " + dz);
                }
            }
        }
    }

    /** Regra 465: uma coluna de salão sem cobertura tira os salões do nível. */
    @Test
    void oneBareColumnOfAHallLeavesTheLevelWithoutHalls() {
        int feet = 40;
        int needed = feet + MineShaft.HEADROOM + MinePlan.COVER - 1;
        assertTrue(MinePlan.covered(MOUTH, feet, (x, z) -> needed));

        for (Side side : Side.values()) {
            for (int[] column : MinePlan.columnsOf(side)) {
                assertFalse(MinePlan.covered(MOUTH, feet,
                        (x, z) -> x == MOUTH.x() + column[0] && z == MOUTH.z() + column[1] ? needed - 1 : needed));
            }
        }
    }

    @Test
    void thePassageAndTheHallGoOutToTheirSide() {
        for (Side side : Side.values()) {
            List<int[]> columns = MinePlan.columnsOf(side);
            int half = MineShaft.HALL_SIDE / 2;
            assertEquals(3 * MinePlan.PASSAGE + MineShaft.HALL_SIDE * MineShaft.HALL_SIDE, columns.size());

            for (int[] column : columns) {
                int along = column[0] * side.offsetX() + column[1] * side.offsetZ();
                int lane = Math.abs(column[0] * side.offsetZ()) + Math.abs(column[1] * side.offsetX());
                assertTrue(along > MineStair.OUTER && along <= MinePlan.HALL_DISTANCE + half && lane <= half,
                        side + ": coluna " + column[0] + ", " + column[1]);
            }
        }
    }
}
