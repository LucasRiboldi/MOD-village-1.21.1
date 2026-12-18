package com.villagecolony.fabric.work;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A ida do artesão até a bancada, acompanhada ao longo de uma tarefa — regra do autor de 2026-10-15,
 * com a salvaguarda que reconcilia com a de 2026-10-11 ("fabrica onde está").
 *
 * <p>O teste anterior cobria só a regra de um tique e passava com o defeito G1 da varredura de
 * 2026-10-20: o chamador zerava o contador ao desistir, e o artesão voltava a caminhar a cada 200
 * tiques. Aqui o mesmo {@link CraftStation.Approach} é levado por tiques seguidos, como na tarefa.
 */
class BenchApproachTest {

    private static final BlockPos BENCH = new BlockPos(10, 64, 10);

    @Test
    void withoutABenchItCraftsWhereItIsFromTheFirstTick() {
        CraftStation.Approach approach = new CraftStation.Approach(null);

        assertTrue(approach.craftHere(false, 10.0), "sem bancada: trabalho normal, no lugar");
    }

    @Test
    void itWalksWhileAwayAndCraftsOnceItArrives() {
        CraftStation.Approach approach = new CraftStation.Approach(BENCH);

        assertFalse(approach.craftHere(false, 10.0), "longe e dentro do prazo: caminha");
        assertFalse(approach.craftHere(false, 10.0), "ainda longe: segue caminhando");
        assertTrue(approach.craftHere(true, 1.0), "chegou: fabrica na bancada");
    }

    @Test
    void onceTheBudgetRunsOutItKeepsCraftingHereUntilTheTaskEnds() {
        CraftStation.Approach approach = new CraftStation.Approach(BENCH);

        assertFalse(approach.craftHere(false, 10.0), "o primeiro passo marca a distância");

        for (int tick = 1; tick < CraftStation.APPROACH_BUDGET; tick++) {
            assertFalse(approach.craftHere(false, 10.0), "dentro do prazo, tique " + tick + ": caminha");
        }

        assertTrue(approach.craftHere(false, 10.0), "prazo estourado: desiste da bancada e fabrica no lugar");

        // O defeito G1: depois de desistir, ele voltava a caminhar. Agora fica no lugar até o fim.
        for (int tick = 0; tick < 3 * CraftStation.APPROACH_BUDGET; tick++) {
            assertTrue(approach.craftHere(false, 10.0), "depois de desistir, tique " + tick + ": não volta a caminhar");
        }
    }

    /** Regra 530: enquanto chega mais perto, ele segue até a bancada, por mais longe que ela esteja. */
    @Test
    void aLongWalkThatKeepsGettingCloserNeverGivesUp() {
        CraftStation.Approach approach = new CraftStation.Approach(BENCH);
        double distance = 200.0;

        for (int tick = 0; tick < 5 * CraftStation.APPROACH_BUDGET; tick++) {
            distance -= 0.1;
            assertFalse(approach.craftHere(false, distance), "chegando mais perto, tique " + tick + ": caminha");
        }

        assertTrue(approach.craftHere(true, 1.0), "chegou: fabrica na bancada");
    }

    /** Regra 530: dez segundos sem chegar mais perto contam como sem caminho, e ele fabrica onde está. */
    @Test
    void tenSecondsWithoutGettingCloserGivesUp() {
        CraftStation.Approach approach = new CraftStation.Approach(BENCH);

        for (int tick = 0; tick < 50; tick++) {
            assertFalse(approach.craftHere(false, 40.0 - tick * 0.2), "chegando mais perto: caminha");
        }

        double stopped = 40.0 - 49 * 0.2;

        for (int tick = 1; tick < CraftStation.APPROACH_BUDGET; tick++) {
            assertFalse(approach.craftHere(false, stopped), "parado há " + tick + " tiques: ainda espera");
        }

        assertTrue(approach.craftHere(false, stopped), "dez segundos sem chegar mais perto: fabrica no lugar");
    }
}
