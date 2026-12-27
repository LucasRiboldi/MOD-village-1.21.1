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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 692, ADR-096: a mina circular desce até o fundo antes de abrir as redes, e o último lance é mais curto. */
class MineDescentTest {

    private static final ColonyPos MOUTH = new ColonyPos(-321, 71, -249);

    /** A descida reta do jogo da savana de 25-12: níveis em y 32, 8, -16, -40 e o último lance, mais curto, até -58. */
    private static final int RUN = 15;

    private static MineShaft opening(Side side) {
        return MineShaft.opening(MOUTH, side, RUN);
    }

    @Test
    void theLastLegEndsAtTheLowestFeetInsteadOfStoppingFarAbove() {
        for (int mouth = 50; mouth < 130; mouth++) {
            MineShaft level = MineShaft.opening(new ColonyPos(0, mouth, 0), Side.SOUTH);
            while (level.mayDeepen()) {
                level = level.deepened();
            }
            int bottom = level.hallFloor().y() + 1;
            assertTrue(bottom >= MinePlan.LOWEST_FEET, "boca em " + mouth + " passou do fundo: " + bottom);
            assertTrue(bottom < MinePlan.LOWEST_FEET + MineStair.SHORTEST_DROP,
                    "boca em " + mouth + " parou longe do fundo: " + bottom);
        }
    }

    @Test
    void everyShortLegIsWalkableAndKeepsHeadroomUnderTheLegAbove() {
        for (int drop = MineStair.SHORTEST_DROP; drop <= MineStair.LEVEL_DROP; drop++) {
            List<MineStair.Step> steps = new ArrayList<>(MineStair.level(0, MineStair.LEVEL_DROP));
            steps.addAll(MineStair.level(-MineStair.LEVEL_DROP, drop).subList(1, 49));
            Map<Integer, Integer> above = new HashMap<>();
            for (int index = 0; index < steps.size(); index++) {
                MineStair.Step step = steps.get(index);
                if (index > 0) {
                    int down = steps.get(index - 1).feet() - step.feet();
                    assertTrue(down == 0 || down == 1, "lance de " + drop + ": degrau " + index + " desce " + down);
                }
                Integer before = above.put(step.sector(), step.feet());
                assertTrue(before == null || before - step.feet() >= MineStair.MIN_GAP,
                        "lance de " + drop + ": sem altura livre no degrau " + index);
            }
            List<MineStair.Step> landing = steps.subList(steps.size() - MineStair.LANDING_SECTORS, steps.size());
            for (MineStair.Step step : landing) {
                assertTrue(step.landing() && MineStair.inLanding(step.sector()));
                assertEquals(-MineStair.LEVEL_DROP - drop, step.feet());
            }
        }
    }

    @Test
    void theShortLevelDigsTheSameNumberOfCellsAndItsHallsStartAtTheLanding() {
        MineShaft level = opening(Side.EAST);
        while (level.deepened().mayDeepen()) {
            level = level.deepened();
        }
        MineShaft last = level.deepened();
        int drop = level.hallFloor().y() - last.hallFloor().y();
        assertTrue(drop < MineStair.LEVEL_DROP, "a boca do exemplo devia terminar num lance curto: " + drop);
        assertEquals(level.carved(), last.carved());

        Set<ColonyPos> cells = new HashSet<>();
        for (int index = 0; index < last.carved(); index++) {
            assertTrue(cells.add(last.positionAt(index)), "célula repetida no índice " + index);
        }
        int feet = last.hallFloor().y() + 1;
        assertEquals(feet, cells.stream().mapToInt(ColonyPos::y).min().orElseThrow());
        assertEquals(feet, last.positionAt(last.shared()).y());
    }

    @Test
    void thePlanAndTheMineAgreeOnEveryLevel() {
        MineShaft level = opening(Side.SOUTH);
        MinePlan plan = MinePlan.of(MineCircle.center(level), (x, z) -> 300);
        for (MinePlan.Level planned : plan.levels()) {
            assertEquals(planned.feet(), level.hallFloor().y() + 1, "nível " + planned.index());
            assertEquals(planned.index() < plan.levels().size(), level.mayDeepen());
            Set<ColonyPos> stair = plan.stairCells();
            for (int index = MineCircle.runCells(level); index < level.carved(); index++) {
                assertTrue(stair.contains(level.positionAt(index)), "fora do plano no nível " + planned.index());
            }
            level = level.deepened();
        }
    }

    /** Regra 702: o primeiro nível com salões abre os quatro, e só então a escada segue; os outros passam direto. */
    @Test
    void theFirstLevelWithHallsOpensTheFourBeforeTheStairGoesOn() {
        Mine mine = Mine.open(UUID.randomUUID(), opening(Side.SOUTH));
        mine.keepOneDescent(true);
        assertEquals(1, mine.branchesOpenNow(), "a escada até o patamar é de um mineiro só");
        mine.arm(0).rewindTo(mine.shaft().shared());
        assertTrue(mine.isFirstWithHalls());
        assertEquals(Mine.ARMS, mine.branchesOpenNow(), "Regra 702: os quatro salões abrem no primeiro nível com salões");

        mine.arm(0).rewindTo(mine.shaft().armEnd());
        mine.arm(0).finish();
        assertEquals(Mine.LevelAdvance.WAITING, mine.advanceIfEveryOpenArmIsDone(), "a escada não espera os salões");
        mine.arms().forEach(MineArm::finish);
        assertEquals(Mine.LevelAdvance.DEEPENED, mine.advanceIfEveryOpenArmIsDone());

        mine.arm(0).rewindTo(mine.shaft().armEnd());
        assertFalse(mine.isFirstWithHalls());
        assertEquals(1, mine.branchesOpenNow(), "Regra 692: do segundo em diante a escada segue até o fundo");
    }

    /** Regra 702: o patamar sem rocha por cima (Regra 465) não conta como o primeiro nível com salões. */
    @Test
    void theLandingWithoutHallsLeavesTheTurnToTheNextLevel() {
        Mine mine = Mine.open(UUID.randomUUID(), opening(Side.SOUTH));
        mine.bareLevel();
        assertFalse(mine.isFirstWithHalls());
        mine.arm(0).rewindTo(mine.shaft().shared());
        assertEquals(1, mine.branchesOpenNow());
        mine.arm(0).finish();
        assertEquals(Mine.LevelAdvance.DEEPENED, mine.advanceIfEveryOpenArmIsDone());

        assertTrue(mine.isFirstWithHalls());
        mine.arm(0).rewindTo(mine.shaft().shared());
        assertEquals(Mine.ARMS, mine.branchesOpenNow(), "Regra 702: o direito aos salões se perdeu no patamar sem rocha");
    }

    @Test
    void afterTheFirstLevelWithHallsOnlyTheStairIsOpen() {
        Mine mine = Mine.open(UUID.randomUUID(), opening(Side.SOUTH).deepened());
        mine.graph().recordStage(opening(Side.SOUTH));
        mine.arm(0).rewindTo(mine.shaft().armEnd());
        assertTrue(mine.isDescending());
        assertEquals(1, mine.branchesOpenNow(), "Regra 692: os outros ramais abriram antes de a mina chegar ao fundo");

        int levels = 0;
        while (mine.isDescending()) {
            mine.arm(0).rewindTo(mine.shaft().shared());
            mine.arm(0).finish();
            assertEquals(Mine.LevelAdvance.DEEPENED, mine.advanceIfEveryOpenArmIsDone());
            levels++;
        }
        assertEquals(MinePlan.of(MineCircle.center(opening(Side.SOUTH)), (x, z) -> 300).levels().size() - 2,
                levels);
        assertEquals(1, mine.branchesOpenNow());
        mine.arm(0).rewindTo(mine.shaft().armEnd());
        assertEquals(Mine.ARMS, mine.branchesOpenNow(), "no fundo os quatro ramais abrem");
    }

    @Test
    void theHelixOfOldSavesKeepsOpeningItsFourArms() {
        Mine mine = Mine.open(UUID.randomUUID(), MineShaft.from(MOUTH, Side.NORTH));
        mine.arm(0).rewindTo(MineShaft.SHARED_BLOCKS + 1);
        assertFalse(mine.isDescending());
        assertEquals(Mine.ARMS, mine.branchesOpenNow());
    }

    @Test
    void theFourHallsOfEveryReadyLevelBelongToTheMine() {
        MineShaft deep = opening(Side.SOUTH).deepened().deepened();
        assertTrue(deep.hallFloor().y() < 0);
        Mine mine = Mine.open(UUID.randomUUID(), deep.deepened());
        mine.graph().recordStage(deep);
        Set<ColonyPos> cells = mine.graph().previousCells();
        MineShaft arm = deep;
        for (int side = 0; side < Mine.ARMS; side++, arm = arm.turned()) {
            assertTrue(cells.contains(arm.positionAt(arm.armEnd() - 1)), "salão fora da mina: " + arm.gallery());
        }
    }
}
