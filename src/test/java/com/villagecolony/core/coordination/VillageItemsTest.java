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
                "minecraft:honeycomb_block", "minecraft:sea_lantern", "minecraft:copper_door", "minecraft:crimson_door",
                "minecraft:diamond_pickaxe", "minecraft:magenta_shulker_box", "minecraft:magenta_concrete",
                "outromod:oak_stairs")) {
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
        assertTrue(VillageItems.contains("minecraft:poplar_stairs"));
    }

    /** Regra 715: a mesma peça em toda madeira, pedra e cor que a vila consegue fazer. */
    @Test
    void everyWoodStoneAndColourOfAPieceIsAVariation() {
        for (String tree : List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo")) {
            for (String piece : List.of("planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor",
                    "pressure_plate", "button", "sign", "hanging_sign")) {
                assertTrue(VillageItems.isVariation("minecraft:" + tree + "_" + piece), tree + " " + piece);
            }
        }

        for (String colour : List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")) {
            for (String piece : List.of("bed", "wool", "carpet", "banner", "candle", "stained_glass",
                    "stained_glass_pane", "terracotta", "glazed_terracotta", "concrete_powder")) {
                assertTrue(VillageItems.isVariation("minecraft:" + colour + "_" + piece), colour + " " + piece);
            }
        }

        for (String stone : List.of("granite_slab", "polished_granite_stairs", "mossy_stone_bricks", "red_sandstone_wall",
                "chiseled_tuff_bricks", "cracked_deepslate_tiles", "mud_brick_wall")) {
            assertTrue(VillageItems.isVariation("minecraft:" + stone), stone);
        }

        assertFalse(VillageItems.isVariation("minecraft:ladder"));
        assertFalse(VillageItems.isVariation("minecraft:sandstone"), "a pedra recolhida não é peça de estoque");
    }
}
