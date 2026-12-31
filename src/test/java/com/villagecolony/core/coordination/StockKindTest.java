package com.villagecolony.core.coordination;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Regra 834: cada baú do armazém guarda um tipo de item. */
class StockKindTest {

    @ParameterizedTest(name = "{0} é {2}")
    @DisplayName("Regra 834: o nome do item diz o tipo dele")
    @CsvSource({"oak_button, false, WOOD", "yellow_stained_glass, false, COLOR", "acacia_sapling, false, PLANT",
            "oak_leaves, false, PLANT", "white_wool, false, COLOR", "red_bed, false, COLOR", "stone_axe, false, TOOL",
            "bread, true, FOOD", "wheat, false, PLANT", "raw_iron, false, METAL", "iron_ingot, false, METAL",
            "coal, false, METAL", "sand, false, EARTH", "red_sand, false, EARTH", "clay_ball, false, EARTH",
            "sandstone, false, STONE", "cut_sandstone, false, STONE", "cobblestone, false, STONE", "granite, false, STONE",
            "cobbled_deepslate, false, STONE", "stone_bricks, false, STONE", "stripped_spruce_log, false, WOOD",
            "torch, false, WOOD", "ender_pearl, false, OTHER"})
    void theNameTellsTheKind(String path, boolean food, StockKind kind) {
        assertEquals(kind, StockKind.of(path, food));
    }
}
