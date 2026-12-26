package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Regra 348: nos níveis do topo a mina é uma descida só — os ramais 1 a 3 ficam fechados, o ramal zero leva ao nível
 * seguinte, e a escada fechada antes do salão recomeça igual, sem girar nem mudar de ponto.
 */
class MineOneDescentTest {

    private static final ColonyPos MOUTH = new ColonyPos(100, 64, 200);

    private static Mine topLevel() {
        Mine mine = Mine.open(UUID.randomUUID(), MineShaft.from(MOUTH, Side.NORTH));

        mine.keepOneDescent(true);

        return mine;
    }

    @Test
    void onTheTopLevelTheOtherArmsStayShutAfterTheStairIsOpen() {
        Mine mine = topLevel();

        for (int index = 0; index < MineShaft.SHARED_BLOCKS + 1; index++) {
            mine.arm(0).nextPosition();
        }

        assertEquals(1, mine.branchesOpenNow(), "Regra 348: um braço abriu no nível do topo");
    }

    @Test
    void onTheTopLevelTheMineGoesDownWhenArmZeroIsDone() {
        Mine mine = topLevel();
        ColonyPos next = mine.shaft().deepened().entry();

        while (!mine.arm(0).reachedTheEndOfTheArm()) {
            mine.arm(0).nextPosition();
        }
        mine.arm(0).finish();

        assertEquals(Mine.LevelAdvance.DEEPENED, mine.advanceIfEveryOpenArmIsDone(),
                "Regra 348: o nível do topo esperou os braços que não abrem");
        assertEquals(next, mine.entry(), "o nível seguinte desce do salão do ramal zero");
    }

    @Test
    void belowTheTopTheFourArmsOpen() {
        Mine mine = topLevel();

        mine.keepOneDescent(false);

        for (int index = 0; index < MineShaft.SHARED_BLOCKS + 1; index++) {
            mine.arm(0).nextPosition();
        }

        assertEquals(Mine.ARMS, mine.branchesOpenNow());
    }

    @Test
    void theStairIsRetriedTheSameWayWithoutTurning() {
        Mine mine = topLevel();
        MineShaft before = mine.shaft();

        mine.arm(0).nextPosition();
        mine.retryTheStair();

        assertEquals(before, mine.shaft(), "Regra 348: a escada do arco girou ou mudou de ponto");
        assertEquals(0, mine.helicesTried(), "Regra 348: tentar de novo não conta hélice");
        assertEquals(0, mine.arm(0).cut(), "o ramal recomeça no primeiro degrau");
    }

    @Test
    void theRetriedStairRemembersHowDeepItWasOpened() {
        Mine mine = topLevel();

        for (int index = 0; index < 40; index++) {
            mine.arm(0).nextPosition();
        }
        mine.arm(0).rewindTo(12);
        assertEquals(40, mine.arm(0).opened(), "Regra 748: o cursor recuou, a escada aberta não");

        mine.retryTheStair();
        assertEquals(0, mine.arm(0).cut());
        assertEquals(40, mine.arm(0).opened(), "Regra 748: a escada recomeçada continua aberta até o corte 40");

        mine.arm(0).reopenFrom(5);
        assertEquals(40, mine.arm(0).opened());

        mine.reroute();
        assertEquals(0, mine.arm(0).opened(), "outra forma: nada dela foi aberto");
    }

    /** Quem troca a escada leva as descidas aposentadas, e a de agora entra na lista quando deixa um caminho de saída. */
    @Test
    void theReplacementKeepsTheRetiredStairs() {
        Mine first = topLevel();
        Mine second = first.replaceShaft(MineShaft.from(MOUTH, Side.EAST), List.of(MOUTH));
        assertEquals(List.of(new Mine.Retired(first, List.of(MOUTH))), second.retired());

        Mine third = second.replaceShaft(MineShaft.from(MOUTH, Side.SOUTH));
        assertEquals(List.of(new Mine.Retired(first, List.of(MOUTH))), third.retired());
        assertEquals(List.of(), second.retired(), "a lista passa para a mina nova");
        assertEquals(first.id(), third.id(), "a mina é a mesma");
    }

    /** Abaixo do topo, os outros três ramais abrem quando o zero termina o caracol comum, ou se um deles já começou. */
    @Test
    void theOtherArmsOpenOnceTheSharedStairIsOpen() {
        Mine mine = Mine.open(UUID.randomUUID(), MineShaft.from(MOUTH, Side.NORTH));
        mine.keepOneDescent(false);
        int shared = mine.shaft().shared();

        mine.arm(0).rewindTo(mine.shaft().carved() - 1);
        assertEquals(1, mine.branchesOpenNow());

        mine.arm(2).rewindTo(shared);
        assertEquals(1, mine.branchesOpenNow(), "o ramal parado na sala comum não começou");
        mine.arm(2).nextPosition();
        assertEquals(Mine.ARMS, mine.branchesOpenNow(), "o ramal que já cava mantém os outros abertos");
        mine.arm(2).finish();
        assertEquals(1, mine.branchesOpenNow(), "o ramal fechado não conta como começado");

        mine.arm(0).rewindTo(shared);
        mine.arm(0).finish();
        assertEquals(1, mine.branchesOpenNow(), "o zero que fechou na sala comum não a abriu");
    }
}
