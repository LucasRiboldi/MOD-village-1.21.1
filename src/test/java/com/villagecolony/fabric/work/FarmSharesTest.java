package com.villagecolony.fabric.work;

import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Regras 734 e 735: cada fazendeiro no seu chão")
class FarmSharesTest {

    private static final UUID ANA = new UUID(0, 1);
    private static final UUID BIA = new UUID(0, 2);
    private static final UUID CAIO = new UUID(0, 3);

    private static final BlockBox LARGE = new BlockBox(0, 64, 0, 15, 65, 15);

    @AfterEach
    void clear() {
        FarmOwners.clearAll();
        FarmShares.clearAll();
    }

    @Test
    void twoOwnersSplitTheFarmInTwoHalvesThatDoNotMeet() {
        FarmOwners.own(BIA, LARGE);
        FarmOwners.own(ANA, LARGE);

        BlockBox first = FarmShares.shareOf(ANA).orElseThrow();
        BlockBox second = FarmShares.shareOf(BIA).orElseThrow();

        assertEquals(new BlockBox(0, 64, 0, 7, 65, 15), first);
        assertEquals(new BlockBox(8, 64, 0, 15, 65, 15), second);
    }

    @Test
    void theFarmIsCutAcrossItsLongerSide() {
        BlockBox farm = new BlockBox(0, 64, 0, 6, 65, 12);

        assertEquals(new BlockBox(0, 64, 0, 6, 65, 5), FarmShares.part(farm, 0, 2));
        assertEquals(new BlockBox(0, 64, 6, 6, 65, 12), FarmShares.part(farm, 1, 2));
    }

    @Test
    void theOnlyOwnerHasTheWholeFarm() {
        FarmOwners.own(ANA, LARGE);

        assertEquals(LARGE, FarmShares.shareOf(ANA).orElseThrow());
        assertTrue(FarmShares.shareOf(BIA).isEmpty());
    }

    @Test
    void anOwnerWorksOnlyInTheirHalfAndTheThirdFarmerInNone() {
        FarmOwners.own(ANA, LARGE);
        FarmOwners.own(BIA, LARGE);
        BlockPos left = new BlockPos(3, 65, 3);
        BlockPos right = new BlockPos(12, 65, 3);

        assertTrue(FarmShares.openTo(ANA, 0).test(left));
        assertFalse(FarmShares.openTo(ANA, 0).test(right), "a outra metade é da outra pessoa");
        assertTrue(FarmShares.openTo(BIA, 0).test(right));
        assertFalse(FarmShares.openTo(CAIO, 0).test(left), "Regra 289: a plantação já tem os donos dela");
    }

    @Test
    void theLoosePatchIsOfOneFarmerAtATime() {
        BlockPos crop = new BlockPos(100, 65, 100);
        BlockPos beside = crop.add(FarmShares.ZONE, 0, -3);
        BlockPos far = crop.add(FarmShares.ZONE + 1, 0, 0);

        FarmShares.hold(ANA, crop, 1_000);

        assertTrue(FarmShares.openTo(ANA, 1_000).test(beside), "quem já está na roça continua nela");
        assertFalse(FarmShares.openTo(BIA, 1_000).test(beside), "a mesma roça solta foi dada a dois fazendeiros");
        assertTrue(FarmShares.openTo(BIA, 1_000).test(far));
        assertTrue(FarmShares.openTo(BIA, 1_000 + FarmShares.HOLD).test(beside), "a roça largada volta a ser de todos");
    }

    @Test
    void theNeighbourOutsideDoesNotBarTheOwnerFromTheirFarm() {
        FarmOwners.own(ANA, LARGE);
        FarmShares.hold(CAIO, new BlockPos(17, 65, 3), 0);

        assertTrue(FarmShares.openTo(ANA, 0).test(new BlockPos(15, 65, 3)));
    }
}
