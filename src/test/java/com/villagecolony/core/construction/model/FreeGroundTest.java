package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O mapa de zonas livres da vila — Regra 415 (ADR-071). */
class FreeGroundTest {

    /** Um campo 40x40 de chão natural na altura 64, com uma rua do grafo em z = 20 de ponta a ponta. */
    private static FreeGround fieldWithAStreet() {
        FreeGround ground = new FreeGround(100, 200, 40, 40);

        for (int x = 100; x < 140; x++) {
            for (int z = 200; z < 240; z++) {
                ground.column(x, z, FreeGround.FREE, 64);
            }
            ground.column(x, 220, FreeGround.GRAPH, 64);
        }

        return ground;
    }

    @Test
    void aRectangleTouchingAGraphLineIsNotFree() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        assertFalse(ground.isFree(110, 218, 5, 5), "o lote cobre a rua em z = 220");
        assertTrue(ground.isFree(110, 214, 5, 5), "o lote de z 214 a 218 fica fora da rua");
    }

    @Test
    void aStructureWithItsGapBlocksTheRectangle() {
        FreeGround ground = fieldWithAStreet();
        ground.blockBox(120, 205, 124, 209, FreeGround.STRUCTURE);
        ground.seal();

        assertFalse(ground.isFree(118, 203, 3, 3));
        assertTrue(ground.isFree(126, 203, 3, 3));
        assertEquals(1600 - 40 - 25, ground.freeColumns());
    }

    @Test
    void outsideTheMapNothingIsFree() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        assertFalse(ground.isFree(98, 200, 5, 5));
        assertFalse(ground.isFree(137, 236, 5, 5));
    }

    @Test
    void aCandidateFacesTheStreetAndNeverSitsOnIt() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        List<FreeGround.Candidate> candidates = ground.candidates(5, 5, Side.SOUTH, 3, 3, 120, 230, 50);

        assertFalse(candidates.isEmpty());
        for (FreeGround.Candidate candidate : candidates) {
            assertTrue(candidate.originZ() + 5 - 1 < 220, "o lote passou da rua: " + candidate);
            assertEquals(220, candidate.roadZ(), "a porta ao sul dá para a rua em z = 220");
            assertTrue(candidate.setback() <= 3);
        }

        FreeGround.Candidate first = candidates.getFirst();
        assertEquals(0, first.setback(), "o melhor lote encosta na rua");
    }

    @Test
    void aLotFartherThanTheSetbackFromAnyStreetIsNotACandidate() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        assertTrue(ground.candidates(5, 5, Side.NORTH, 3, 3, 120, 230, 500).stream()
                .allMatch(candidate -> candidate.originZ() >= 221 && candidate.originZ() <= 224),
                "porta ao norte: só os lotes de z 221 a 224 alcançam a rua");
    }

    @Test
    void theClosestLotToTheCenterComesFirst() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        FreeGround.Candidate first = ground.candidates(5, 5, Side.SOUTH, 3, 3, 130, 210, 10).getFirst();

        assertTrue(Math.abs(first.originX() + 2 - 130) <= 1, "o lote mais perto do centro em x 130: " + first);
    }

    @Test
    void thePositionFilterRunsBeforeLimitingCandidates() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        List<FreeGround.Candidate> top = ground.candidates(5, 5, Side.SOUTH, 0, 3, 105, 210, 3);
        assertTrue(top.stream().allMatch(candidate -> candidate.originX() < 130));

        List<FreeGround.Candidate> filtered = ground.candidates(5, 5, Side.SOUTH, 0, 3, 105, 210, 3,
                candidate -> candidate.originX() >= 130);
        assertEquals(List.of(130, 131, 132), filtered.stream().map(FreeGround.Candidate::originX).toList());
    }

    @Test
    void aSteepLotIsNotACandidate() {
        FreeGround ground = fieldWithAStreet();

        for (int x = 100; x < 140; x++) {
            for (int z = 200; z < 220; z++) {
                ground.column(x, z, FreeGround.FREE, 64 + (x % 2) * 5);
            }
        }
        ground.seal();

        assertTrue(ground.candidates(5, 5, Side.SOUTH, 3, 3, 120, 210, 50).isEmpty());
    }

    @Test
    void thePathToTheStreetCrossesOnlyFreeGround() {
        FreeGround ground = fieldWithAStreet();

        for (int x = 100; x < 140; x++) {
            ground.column(x, 219, FreeGround.WATER, 63);
        }
        ground.seal();

        assertTrue(ground.candidates(5, 5, Side.SOUTH, 3, 3, 120, 210, 50).isEmpty(),
                "água entre o lote e a rua: nenhum caminho até a porta");
    }

    @Test
    void anEmptyMapIsRefusedAndAOneColumnMapIsNot() {
        assertThrows(IllegalArgumentException.class, () -> new FreeGround(0, 0, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> new FreeGround(0, 0, 5, 0));

        FreeGround single = new FreeGround(7, 9, 1, 1);
        assertEquals(7, single.minX());
        assertEquals(9, single.minZ());
        assertEquals(1, single.width());
        assertEquals(1, single.depth());
    }

    @Test
    void aColumnNeverReadIsUnknownAndNotFree() {
        FreeGround ground = new FreeGround(0, 0, 3, 3);

        assertEquals(FreeGround.UNKNOWN, ground.flagAt(1, 1));
        assertFalse(ground.sealed());
        assertThrows(IllegalStateException.class, () -> ground.isFree(0, 0, 1, 1));

        ground.seal();
        assertTrue(ground.sealed());
        assertEquals(0, ground.freeColumns());
        assertFalse(ground.isFree(0, 0, 1, 1));
    }

    @Test
    void theMapEdgesAreExact() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        assertEquals(FreeGround.FREE, ground.flagAt(139, 239));
        assertEquals(FreeGround.UNKNOWN, ground.flagAt(140, 239));
        assertEquals(FreeGround.UNKNOWN, ground.flagAt(139, 240));
        assertEquals(FreeGround.UNKNOWN, ground.flagAt(99, 200));
        assertEquals(FreeGround.UNKNOWN, ground.flagAt(100, 199));
        assertTrue(ground.isFree(135, 235, 5, 5), "o lote encostado no canto do mapa cabe");
        assertFalse(ground.isFree(136, 235, 5, 5), "um bloco além da borda leste");
        assertFalse(ground.isFree(135, 236, 5, 5), "um bloco além da borda sul");
        assertTrue(ground.isFree(100, 200, 5, 5), "o lote no canto de origem cabe");
        assertFalse(ground.isFree(99, 200, 5, 5));
        assertFalse(ground.isFree(100, 199, 5, 5));
    }

    @Test
    void theSummedTableAgreesWithCountingEveryRectangle() {
        FreeGround ground = new FreeGround(-3, 5, 9, 7);
        java.util.Random random = new java.util.Random(415);

        for (int x = -3; x < 6; x++) {
            for (int z = 5; z < 12; z++) {
                ground.column(x, z, random.nextInt(4) == 0 ? FreeGround.WATER : FreeGround.FREE, 64);
            }
        }
        ground.seal();

        for (int x = -3; x < 6; x++) {
            for (int z = 5; z < 12; z++) {
                for (int sx = 1; x + sx <= 6; sx++) {
                    for (int sz = 1; z + sz <= 12; sz++) {
                        boolean free = true;
                        for (int dx = 0; dx < sx; dx++) {
                            for (int dz = 0; dz < sz; dz++) {
                                free &= ground.flagAt(x + dx, z + dz) == FreeGround.FREE;
                            }
                        }
                        assertEquals(free, ground.isFree(x, z, sx, sz), x + "," + z + " " + sx + "x" + sz);
                    }
                }
            }
        }
    }

    @Test
    void aBoxPartlyOutsideTheMapBlocksOnlyWhatFalls() {
        FreeGround ground = fieldWithAStreet();
        ground.blockBox(95, 195, 101, 202, FreeGround.STRUCTURE);
        ground.blockBox(138, 237, 145, 245, FreeGround.STRUCTURE);
        ground.seal();

        assertEquals(1600 - 40 - 2 * 3 - 2 * 3, ground.freeColumns());
        assertEquals(FreeGround.STRUCTURE, ground.flagAt(101, 202));
        assertEquals(FreeGround.FREE, ground.flagAt(102, 202));
        assertEquals(FreeGround.FREE, ground.flagAt(101, 203));
        assertEquals(FreeGround.STRUCTURE, ground.flagAt(139, 239));
        assertEquals(FreeGround.FREE, ground.flagAt(137, 239));
    }

    @Test
    void blockAddsAReasonToOneColumnAndKeepsTheOther() {
        FreeGround ground = fieldWithAStreet();
        ground.block(110, 220, FreeGround.ROAD);
        ground.block(111, 210, FreeGround.STRUCTURE);
        ground.block(500, 500, FreeGround.STRUCTURE);
        ground.seal();

        assertEquals(FreeGround.GRAPH | FreeGround.ROAD, ground.flagAt(110, 220));
        assertEquals(FreeGround.STRUCTURE, ground.flagAt(111, 210));
        assertEquals(40, ground.count(FreeGround.GRAPH));
        assertEquals(1, ground.count(FreeGround.ROAD));
        assertEquals(1, ground.count(FreeGround.STRUCTURE));
        assertEquals(1600 - 41, ground.count(FreeGround.FREE));
        assertFalse(ground.isFree(111, 210, 1, 1));
    }

    @Test
    void aCopyHasTheSameColumnsAndIsIndependent() {
        FreeGround ground = fieldWithAStreet();
        FreeGround copy = ground.copy();
        copy.block(105, 205, FreeGround.STRUCTURE);
        ground.seal();
        copy.seal();

        assertNotNull(copy);
        assertEquals(1600 - 40, ground.freeColumns());
        assertEquals(1600 - 41, copy.freeColumns());
        assertEquals(FreeGround.GRAPH, copy.flagAt(120, 220));
        assertEquals(66, copy.candidates(5, 5, Side.SOUTH, 0, 0, 120, 210, 1).getFirst().floor() + 2);
    }

    @Test
    void eachDoorSideReachesTheStreetFromTheMiddleOfItsWall() {
        FreeGround ground = new FreeGround(0, 0, 30, 30);
        for (int x = 0; x < 30; x++) {
            for (int z = 0; z < 30; z++) {
                ground.column(x, z, FreeGround.FREE, 70);
            }
        }
        for (int d = 0; d < 30; d++) {
            ground.column(15, d, FreeGround.GRAPH, 70);
        }
        ground.seal();

        for (FreeGround.Candidate east : ground.candidates(5, 3, Side.EAST, 2, 0, 15, 15, 500)) {
            assertEquals(15, east.roadX());
            assertEquals(east.originZ() + 1, east.roadZ(), "a porta leste sai do meio da parede: " + east);
            assertEquals(15 - (east.originX() + 5), east.setback());
        }

        for (FreeGround.Candidate west : ground.candidates(5, 3, Side.WEST, 2, 0, 15, 15, 500)) {
            assertEquals(15, west.roadX());
            assertEquals(west.originZ() + 1, west.roadZ());
            assertEquals(west.originX() - 16, west.setback());
        }

        assertEquals(3 * 28, ground.candidates(5, 3, Side.EAST, 2, 0, 15, 15, 500).size(),
                "recuo 0, 1 e 2, em cada uma das 28 linhas");
        assertTrue(ground.candidates(5, 3, Side.NORTH, 3, 0, 15, 15, 500).isEmpty(), "nada ao norte da porta");
    }

    @Test
    void theNorthAndSouthDoorsSitInTheMiddleOfTheirWall() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        for (FreeGround.Candidate south : ground.candidates(5, 4, Side.SOUTH, 1, 0, 120, 210, 500)) {
            assertEquals(south.originX() + 2, south.roadX());
            assertEquals(220 - (south.originZ() + 4), south.setback());
        }

        for (FreeGround.Candidate north : ground.candidates(3, 4, Side.NORTH, 1, 0, 120, 230, 500)) {
            assertEquals(north.originX() + 1, north.roadX());
            assertEquals(north.originZ() - 221, north.setback());
        }
    }

    @Test
    void lotsReachTheMapEdgesAndTheLimitIsExact() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        List<FreeGround.Candidate> all = ground.candidates(5, 5, Side.SOUTH, 0, 0, 120, 210, 10_000);

        assertEquals(36, all.size(), "x de 100 a 135, encostados na rua");
        assertTrue(all.stream().anyMatch(candidate -> candidate.originX() == 135));
        assertTrue(all.stream().anyMatch(candidate -> candidate.originX() == 100));
        assertEquals(36, ground.candidates(5, 5, Side.SOUTH, 0, 0, 120, 210, 36).size());
        assertEquals(35, ground.candidates(5, 5, Side.SOUTH, 0, 0, 120, 210, 35).size());

        List<FreeGround.Candidate> north = ground.candidates(5, 5, Side.NORTH, 3, 0, 120, 230, 10_000);
        assertTrue(north.stream().anyMatch(candidate -> candidate.originZ() == 224),
                "o lote do recuo 3 chega a z 228, a 11 blocos da borda sul");
    }

    @Test
    void theSpreadLimitIsInclusiveAndTheFloorIsTheMedian() {
        FreeGround ground = fieldWithAStreet();

        for (int x = 100; x < 140; x++) {
            for (int z = 200; z < 220; z++) {
                ground.column(x, z, FreeGround.FREE, z == 219 ? 66 : z == 215 ? 63 : 64);
            }
        }
        ground.seal();

        assertTrue(ground.candidates(5, 5, Side.SOUTH, 0, 2, 120, 210, 10).isEmpty(), "desnível 3 com limite 2");
        List<FreeGround.Candidate> fit = ground.candidates(5, 5, Side.SOUTH, 0, 3, 120, 210, 10);
        assertFalse(fit.isEmpty(), "desnível 3 com limite 3");
        assertEquals(64, fit.getFirst().floor(), "a altura do meio, e não a de uma ponta");
    }

    @Test
    void aSetbackOfZeroNeedsTheStreetRightOutsideTheWall() {
        FreeGround ground = fieldWithAStreet();
        ground.seal();

        assertTrue(ground.candidates(5, 5, Side.SOUTH, 0, 3, 120, 210, 500).stream()
                .allMatch(candidate -> candidate.originZ() == 215 && candidate.setback() == 0));
        assertTrue(ground.candidates(5, 5, Side.SOUTH, 2, 3, 120, 210, 500).stream()
                .allMatch(candidate -> candidate.originZ() >= 213 && candidate.setback() == 215 - candidate.originZ()));
    }
}
