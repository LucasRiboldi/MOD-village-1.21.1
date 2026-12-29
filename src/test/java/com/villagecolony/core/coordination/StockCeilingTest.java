package com.villagecolony.core.coordination;

import com.villagecolony.core.type.ResourceType;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** O teto do estoque — ADR-062, Regra 340: o fabricado na reserva da classe (16, 48 ou 2), o cru em 256. */
class StockCeilingTest {

    @Test
    void aCraftedPieceStopsAtTheReserveOfItsClassAndARawBlockAt256() {
        Map<ResourceType, Integer> capped = StockCeiling.cap(Map.of(
                ResourceType.OAK_STAIRS, 363,
                ResourceType.SMOOTH_STONE_SLAB, 330,
                ResourceType.GLASS, 100,
                ResourceType.OAK_LOG, 751,
                ResourceType.WHEAT, 191), Map.of());

        assertEquals(48, capped.get(ResourceType.OAK_STAIRS), "Regra 625: a escada das vilas guarda 48");
        assertEquals(48, capped.get(ResourceType.SMOOTH_STONE_SLAB));
        assertEquals(16, capped.get(ResourceType.GLASS), "Regra 625: o vidro não está nas vilas e guarda 16");
        assertEquals(256, capped.get(ResourceType.OAK_LOG));
        assertEquals(191, capped.get(ResourceType.WHEAT), "meta abaixo do teto fica como está");
    }

    @Test
    void theOpenBuildMayAskAboveTheCeiling() {
        Map<ResourceType, Integer> capped = StockCeiling.cap(
                Map.of(ResourceType.OAK_PLANKS, 120, ResourceType.COBBLESTONE, 400),
                Map.of(ResourceType.OAK_PLANKS, 100, ResourceType.COBBLESTONE, 300));

        assertEquals(100, capped.get(ResourceType.OAK_PLANKS));
        assertEquals(300, capped.get(ResourceType.COBBLESTONE));
    }

    /** Regra 783: a vila de arenito guarda 128 do liso; a dos outros biomas, a reserva da classe. */
    @Test
    void theDesertKeepsMoreSmoothSandstone() {
        assertEquals(128, StockCeiling.cap(Map.of(ResourceType.SMOOTH_SANDSTONE, 128, ResourceType.SANDSTONE, 64), Map.of())
                .get(ResourceType.SMOOTH_SANDSTONE));
        assertEquals(48, StockCeiling.cap(Map.of(ResourceType.SMOOTH_SANDSTONE, 128, ResourceType.COBBLESTONE, 64), Map.of())
                .get(ResourceType.SMOOTH_SANDSTONE));
    }

    /** Regra 432: nem a obra pede mais que os 10 espaços do item na vila. */
    @Test
    void theOpenBuildStopsAtTheVillageCap() {
        Map<ResourceType, Integer> capped = StockCeiling.cap(
                Map.of(ResourceType.COBBLESTONE, 2_000), Map.of(ResourceType.COBBLESTONE, 1_500));

        assertEquals(640, capped.get(ResourceType.COBBLESTONE));
    }

    /** Regra 233: a pedra que sobra o mineiro cabe abaixo do teto da vila, senão a trava nunca agiria. */
    @Test
    void theStoneSurplusIsBelowTheVillageCap() {
        assertEquals(true, ColonyCycle.STONE_SURPLUS < com.villagecolony.core.storage.model.VillageItemCap.of(64));
    }

    @Test
    void theOrderOfTheGoalsIsKept() {
        Map<ResourceType, Integer> goals = new LinkedHashMap<>();
        goals.put(ResourceType.WHEAT, 10);
        goals.put(ResourceType.OAK_LOG, 999);
        goals.put(ResourceType.COBBLESTONE, 5);

        assertEquals(List.of(ResourceType.WHEAT, ResourceType.OAK_LOG, ResourceType.COBBLESTONE),
                List.copyOf(StockCeiling.cap(goals, Map.of()).keySet()));
    }

    @Test
    void everyResourceHasACeiling() {
        for (ResourceType type : ResourceType.values()) {
            int base = StockCeiling.base(type);

            assertEquals(true, base == BlockReserve.reserveOf(type) && base > 0, type.name());
        }
    }
}
