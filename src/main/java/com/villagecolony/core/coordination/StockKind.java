package com.villagecolony.core.coordination;

import com.villagecolony.core.task.model.TaskType;

import java.util.List;

/**
 * O tipo de cada item no armazém: um baú, um tipo — Regra 834, ADR-115. A pergunta é pelo nome do item, como em
 * {@link CraftFamily}, e a ordem conta: a muda de carvalho é planta antes de ser madeira.
 */
public enum StockKind {
    TOOL, FOOD, PLANT, COLOR, METAL, WOOD, STONE, EARTH, OTHER;

    private static final List<String> PLANTS = List.of("_sapling", "propagule", "_leaves", "seeds", "_tulip", "dandelion",
            "poppy", "cornflower", "allium", "orchid", "bluet", "daisy", "lily", "rose", "peony", "lilac", "sunflower",
            "azalea", "fern", "short_grass", "tall_grass", "vine", "cactus", "bamboo_shoot", "mushroom", "wheat", "hay_block",
            "sugar", "pumpkin", "melon", "bone", "egg", "feather", "leather", "string", "honeycomb", "cocoa_beans", "nether_wart");

    private static final List<String> COLORS = List.of("_wool", "_carpet", "_bed", "_dye", "_banner", "glass", "concrete",
            "terracotta", "candle", "ink_sac", "painting");

    private static final List<String> METALS = List.of("raw_", "_ore", "ingot", "nugget", "coal", "diamond", "emerald",
            "lapis", "redstone", "amethyst", "quartz", "iron_", "gold_", "golden_", "copper", "lantern", "rail", "anvil",
            "cauldron", "hopper", "chain", "bell");

    private static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia", "mangrove", "cherry",
            "bamboo", "crimson", "warped", "stick", "ladder", "chest", "barrel", "_table", "bookshelf", "lectern", "loom",
            "composter", "torch", "campfire", "item_frame", "book", "paper", "scaffolding", "bowl");

    private static final List<String> EARTHS = List.of("dirt", "gravel", "clay", "mud", "podzol", "grass_block", "flint",
            "farmland", "mycelium", "moss", "snow", "ice");

    /**
     * O tipo deste item.
     *
     * @param path o caminho do nome ({@code oak_stairs})
     * @param food se o item se come
     */
    public static StockKind of(String path, boolean food) {
        if (TradeGoods.isTool(path)) {
            return TOOL;
        }
        if (food) {
            return FOOD;
        }
        if (any(PLANTS, path)) {
            return PLANT;
        }
        if (any(COLORS, path)) {
            return COLOR;
        }
        if (any(WOODS, path)) {
            return WOOD;
        }
        if (any(METALS, path) || CraftFamily.of(path) == TaskType.CRAFT_METAL_MATERIAL) {
            return METAL;
        }
        // Areia solta é terra; o arenito, cortado ou não, é pedra.
        if (any(EARTHS, path) || path.equals("sand") || path.equals("red_sand")) {
            return EARTH;
        }

        return CraftFamily.of(path) == TaskType.CRAFT_STONE_MATERIAL || path.contains("stone") || path.contains("slate")
                || path.contains("brick") ? STONE : OTHER;
    }

    private static boolean any(List<String> words, String path) {
        return words.stream().anyMatch(path::contains);
    }
}
