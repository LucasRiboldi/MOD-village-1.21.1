package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O lote livre longe da rua — Regra 420 (ADR-072). */
class FreeGroundFarTest {

    /**
     * Um campo 40x40 na altura 64 com uma rua do grafo em z = 220. A beira norte da rua (z 214 a 219) está tomada por
     * construções, menos um corredor de chão livre em x 120 a 122: o chão livre ao norte só chega à rua por ele.
     */
    private static FreeGround fieldWithATakenRoadside() {
        FreeGround ground = new FreeGround(100, 200, 40, 40);

        for (int x = 100; x < 140; x++) {
            for (int z = 200; z < 240; z++) {
                ground.column(x, z, FreeGround.FREE, 64);
            }
            ground.column(x, 220, FreeGround.GRAPH, 64);
        }

        ground.blockBox(100, 214, 119, 219, FreeGround.STRUCTURE);
        ground.blockBox(123, 214, 139, 219, FreeGround.STRUCTURE);
        // O sul da rua também está tomado: só sobra o chão livre ao norte.
        ground.blockBox(100, 221, 139, 239, FreeGround.STRUCTURE);
        return ground;
    }

    @Test
    void withTheRoadsideTakenTheFreeGroundBehindItIsAFarCandidate() {
        FreeGround ground = fieldWithATakenRoadside();
        ground.seal();

        assertTrue(ground.candidates(5, 5, Side.SOUTH, 3, 3, 120, 220, 50).isEmpty(),
                "a beira da rua está tomada: nenhum lote de frente para ela");

        List<FreeGround.Candidate> far = ground.farCandidates(5, 5, Side.SOUTH, 32, 3, 120, 220, 50, candidate -> true);

        assertFalse(far.isEmpty(), "Regra 420: o chão livre atrás da beira tomada devia ter lote");
        for (FreeGround.Candidate candidate : far) {
            assertTrue(candidate.setback() <= 32, "passos acima do limite: " + candidate);
            assertEquals(220, candidate.roadZ(), "o caminho chega à rua em z = 220: " + candidate);
            assertTrue(candidate.originZ() + 5 - 1 < 214, "o lote invadiu a beira tomada: " + candidate);
        }
    }

    @Test
    void aRoadFartherThanTheStepsIsNoCandidate() {
        FreeGround ground = fieldWithATakenRoadside();
        ground.seal();

        assertTrue(ground.farCandidates(5, 5, Side.SOUTH, 5, 3, 120, 220, 50, candidate -> true).isEmpty(),
                "com 5 passos nenhum lote ao norte chega ao corredor");
    }

    @Test
    void aStepOfTwoBlocksCutsThePath() {
        FreeGround ground = fieldWithATakenRoadside();

        for (int x = 120; x <= 122; x++) {
            ground.column(x, 216, FreeGround.FREE, 66);
        }
        ground.seal();

        assertTrue(ground.farCandidates(5, 5, Side.SOUTH, 32, 3, 120, 220, 50, candidate -> true).isEmpty(),
                "o degrau de 2 no corredor corta o único caminho até a rua");
    }
}
