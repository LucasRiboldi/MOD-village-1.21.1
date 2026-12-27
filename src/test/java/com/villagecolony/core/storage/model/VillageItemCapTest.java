package com.villagecolony.core.storage.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** O teto de 10 espaços por item na vila — Regra 432. */
class VillageItemCapTest {

    @Test
    void theCapFollowsTheStackSize() {
        assertEquals(640, VillageItemCap.of(64));
        assertEquals(160, VillageItemCap.of(16), "a bola de neve empilha 16");
    }

    @Test
    void theItemStopsAtTheCapAndComesBackOnlyWhenItRunsOut() {
        assertFalse(VillageItemCap.stops(false, 639, 64));
        assertTrue(VillageItemCap.stops(false, 640, 64));
        assertTrue(VillageItemCap.stops(true, 64, 64));
        assertFalse(VillageItemCap.stops(true, 63, 64), "a reserva dos ofícios segura menos de uma pilha");
        assertTrue(VillageItemCap.stops(true, 16, 16));
        assertFalse(VillageItemCap.stops(true, 0, 1));
    }
}
