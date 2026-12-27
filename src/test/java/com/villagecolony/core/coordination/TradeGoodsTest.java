package com.villagecolony.core.coordination;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.villagecolony.core.worker.model.ProfessionType;
import org.junit.jupiter.api.Test;

import java.util.List;

/** O que cada ofício guarda no próprio baú — Regra 627. */
class TradeGoodsTest {

    private static boolean keeps(ProfessionType trade, String path) {
        boolean food = List.of("potato", "bread", "cooked_beef", "wheat_seeds").contains(path) && !path.endsWith("_seeds");
        boolean block = List.of("cobblestone", "oak_planks", "oak_stairs", "glass", "white_wool").contains(path);

        return TradeGoods.belongs(trade, path, food, block);
    }

    @Test
    void foodAndSeedsAreOnlyOfTheFarmerAndTheHerd() {
        for (ProfessionType trade : List.of(ProfessionType.CARPENTER, ProfessionType.MASON, ProfessionType.SMELTER,
                ProfessionType.MINER, ProfessionType.LUMBERJACK, ProfessionType.BUILDER)) {
            assertFalse(keeps(trade, "potato"), trade + " guardou batata");
            assertFalse(keeps(trade, "wheat_seeds"), trade + " guardou semente");
        }

        assertTrue(keeps(ProfessionType.FARMER, "potato"));
        assertTrue(keeps(ProfessionType.FARMER, "wheat_seeds"));
        assertTrue(keeps(ProfessionType.SHEPHERD, "wheat"));
        assertTrue(keeps(ProfessionType.SHEPHERD, "white_wool"));
    }

    @Test
    void eachCraftsmanKeepsWhatHeUsesAndMakes() {
        assertTrue(keeps(ProfessionType.LUMBERJACK, "oak_log"));
        assertTrue(keeps(ProfessionType.CARPENTER, "oak_stairs"));
        assertTrue(keeps(ProfessionType.CARPENTER, "coal"), "a tocha é do carpinteiro");
        assertTrue(keeps(ProfessionType.MASON, "stone_bricks"));
        assertTrue(keeps(ProfessionType.MASON, "clay_ball"));
        assertTrue(keeps(ProfessionType.SMELTER, "raw_iron"));
        assertTrue(keeps(ProfessionType.SMELTER, "glass"));
        assertTrue(keeps(ProfessionType.MINER, "cobblestone"));
        assertTrue(keeps(ProfessionType.MINER, "diamond"));
        assertTrue(keeps(ProfessionType.BUILDER, "oak_stairs"));
        assertFalse(keeps(ProfessionType.FARMER, "cobblestone"));
        assertFalse(keeps(ProfessionType.LUMBERJACK, "cobblestone"));
        assertFalse(keeps(ProfessionType.MINER, "white_wool"));
        assertFalse(keeps(ProfessionType.SHEPHERD, "oak_planks"));
        assertFalse(keeps(ProfessionType.MASON, "oak_planks"));
    }

    @Test
    void theGroundskeeperAndTheBuilderKeepOnlyBlocks() {
        for (ProfessionType trade : List.of(ProfessionType.GROUNDSKEEPER, ProfessionType.BUILDER)) {
            assertTrue(keeps(trade, "cobblestone"), trade.name());
            assertFalse(keeps(trade, "potato"), trade.name());
            assertFalse(keeps(trade, "raw_iron"), trade.name());
        }
    }

    @Test
    void theToolStaysWithWhoeverUsesIt() {
        for (ProfessionType trade : ProfessionType.values()) {
            assertTrue(keeps(trade, "iron_pickaxe"), trade.name());
            assertTrue(keeps(trade, "shears"), trade.name());
        }
    }
}
