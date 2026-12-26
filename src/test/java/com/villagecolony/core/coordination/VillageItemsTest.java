package com.villagecolony.core.coordination;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 714: a lista dos itens que a vila pode criar. */
class VillageItemsTest {

    @Test
    void theListHasTheBlocksOfTheVillagesTheStructuresAndTheirIngredients() {
        for (String id : List.of("minecraft:oak_stairs", "minecraft:deepslate_tiles", "minecraft:stick",
                "minecraft:white_dye", "villagecolony:colony_torch", "minecraft:bread")) {
            assertTrue(VillageItems.contains(id), id);
        }
    }

    @Test
    void whatNoVillageUsesIsOut() {
        for (String id : List.of("minecraft:prismarine", "minecraft:magma_block", "minecraft:shulker_box", "minecraft:tnt",
                "minecraft:honeycomb_block", "minecraft:sea_lantern", "minecraft:cherry_door", "minecraft:copper_door",
                "minecraft:diamond_pickaxe", "minecraft:magenta_wool", "minecraft:candle", "outromod:oak_stairs")) {
            assertFalse(VillageItems.contains(id), id);
        }
    }

    /** O nome mudou depois da versão em que o mod roda: os dois chegam ao mesmo item. */
    @Test
    void theChainIsFoundByItsOldAndItsNewName() {
        assertTrue(VillageItems.contains("minecraft:chain"));
        assertTrue(VillageItems.contains("minecraft:iron_chain"));
        assertFalse(VillageItems.ids().contains("minecraft:chain"), "a lista guarda o nome novo");
    }

    /** A tábua das árvores novas serve às receitas da vila e já espera a atualização. */
    @Test
    void theWoodOfTheNewestVersionIsReady() {
        assertTrue(VillageItems.contains("minecraft:pale_oak_planks"));
        assertTrue(VillageItems.contains("minecraft:poplar_planks"));
        assertFalse(VillageItems.contains("minecraft:poplar_stairs"));
    }
}
