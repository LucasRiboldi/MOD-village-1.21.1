package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 752: a escada que recomeça sem descer abre a segunda mina, a outra fonte de pedra da vila. */
class MineStoppedTest {

    private static final long RETRY = MineBottomRetry.RETRY_TICKS;

    private long now = 1;

    private Mine mine() {
        Mine mine = Mine.open(UUID.randomUUID(), MineShaft.opening(new ColonyPos(100, 64, 200), Side.NORTH));
        mine.keepOneDescent(true);
        dig(mine, 48);
        return mine;
    }

    private static void dig(Mine mine, int blocks) {
        for (int block = 0; block < blocks; block++) {
            mine.arm(0).nextPosition();
        }
    }

    private void retry(Mine mine, int times) {
        for (int time = 0; time < times; time++) {
            MineTrouble.retryTheStair(mine.colonyId(), mine, now);
            now += RETRY;
            dig(mine, 48);
        }
    }

    @Test
    void tenBarrenRetriesOpenTheSecondMine() {
        Mine mine = mine();

        retry(mine, MineStopped.RETRIES - 1);
        assertFalse(SecondMineCamp.isDue(List.of(), mine), "nove recomeços ainda não bastam");

        retry(mine, 1);
        assertTrue(SecondMineCamp.isDue(List.of(), mine), "Regra 752: a mina parada não abriu a segunda");
    }

    @Test
    void aStairThatGoesDeeperIsNotStopped() {
        Mine mine = mine();

        retry(mine, MineStopped.RETRIES);
        dig(mine, 1);
        assertFalse(SecondMineCamp.isDue(List.of(), mine), "a mina que voltou a descer ainda conta como parada");

        retry(mine, MineStopped.RETRIES - 1);
        assertFalse(SecondMineCamp.isDue(List.of(), mine), "a conta não recomeçou do degrau novo");
    }
}
