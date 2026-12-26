package com.villagecolony.fabric.work;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 315: o alvo que a conferência recusou fica de lado por 30 segundos, só ele e só para quem o recusou. Regra 744: o que
 * ninguém alcança depois de três tentativas fica de lado para todos, por um dia e depois por mais tempo.
 */
class FarmerSetAsideTest {

    private final UUID farmer = UUID.randomUUID();

    private final BlockPos plot = new BlockPos(309, 63, -2607);

    @AfterEach
    void forget() {
        FarmerSetAside.clearAll();
    }

    @Test
    void aRefusedTargetStaysAsideUntilTheTimeRunsOut() {
        FarmerSetAside.refuse(farmer, plot, 1_000);

        assertTrue(FarmerSetAside.isSetAside(farmer, plot, 1_000 + FarmerSetAside.TICKS - 1));
        assertFalse(FarmerSetAside.isSetAside(farmer, plot, 1_000 + FarmerSetAside.TICKS));
    }

    @Test
    void onlyThatBlockAndOnlyForThatFarmer() {
        FarmerSetAside.refuse(farmer, plot, 1_000);

        assertFalse(FarmerSetAside.isSetAside(farmer, plot.east(), 1_001));
        assertFalse(FarmerSetAside.isSetAside(UUID.randomUUID(), plot, 1_001));
    }

    @Test
    void afterThreeFailedWalksNoFarmerGoesThereForADay() {
        long now = 1_000;

        for (int walk = 1; walk < FarmerSetAside.WALKS; walk++) {
            FarmerSetAside.outOfReach(UUID.randomUUID(), plot, now += 10_000);
        }

        assertFalse(FarmerSetAside.isSetAside(farmer, plot, now), "duas tentativas de outros ainda não o tiram da lista de todos");

        FarmerSetAside.outOfReach(UUID.randomUUID(), plot, now);

        assertTrue(FarmerSetAside.isSetAside(farmer, plot, now + FarmerSetAside.DAY - 1));
        assertFalse(FarmerSetAside.isSetAside(farmer, plot.east(), now + 1));
        assertFalse(FarmerSetAside.isSetAside(farmer, plot, now + FarmerSetAside.DAY));
    }

    @Test
    void eachFailureAfterTheThirdKeepsItAsideForOneMoreDay() {
        for (int walk = 0; walk <= FarmerSetAside.WALKS; walk++) {
            FarmerSetAside.outOfReach(farmer, plot, 1_000);
        }

        assertTrue(FarmerSetAside.isSetAside(farmer, plot, 1_000 + 2 * FarmerSetAside.DAY - 1));
        assertFalse(FarmerSetAside.isSetAside(farmer, plot, 1_000 + 2 * FarmerSetAside.DAY));
    }

    @Test
    void reachingItOnceForgetsTheFailures() {
        for (int walk = 1; walk < FarmerSetAside.WALKS; walk++) {
            FarmerSetAside.outOfReach(farmer, plot, 1_000);
        }

        FarmerSetAside.reached(plot);
        FarmerSetAside.outOfReach(UUID.randomUUID(), plot, 5_000);

        assertFalse(FarmerSetAside.isSetAside(farmer, plot, 5_001));
    }
}
