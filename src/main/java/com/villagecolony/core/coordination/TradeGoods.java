package com.villagecolony.core.coordination;

import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.worker.model.ProfessionType;

import java.util.List;

/**
 * O que cada ofício guarda no próprio baú — Regra 627, ADR-091 (decisão 2): o que ele consome, produz ou usa como
 * ferramenta. O resto é dos baús públicos. A pergunta é pelo nome do item, como em {@link CraftFamily}.
 */
public final class TradeGoods {

    /** Ferramenta e armadura são de quem as usa: nenhum baú de ofício as manda embora. */
    private static final List<String> TOOLS = List.of("_axe", "_pickaxe", "_shovel", "_hoe", "_sword", "_helmet",
            "_chestplate", "_leggings", "_boots", "shears", "bucket", "lead", "flint_and_steel", "fishing_rod");

    private static final List<String> TREE = List.of("_log", "_wood", "_stem", "_hyphae", "_sapling", "_propagule",
            "_leaves", "stick", "apple");

    private static final List<String> TIMBER = List.of("oak", "spruce", "birch", "jungle", "acacia", "mangrove",
            "cherry", "bamboo", "crimson", "warped", "planks", "stick", "ladder", "chest", "barrel", "_table",
            "bookshelf", "lectern", "loom", "composter", "torch", "campfire", "smoker", "item_frame", "coal", "book",
            "paper", "flint", "string", "iron_ingot", "cobblestone");

    private static final List<String> EARTH = List.of("dirt", "sand", "gravel", "clay", "mud", "podzol", "grass_block",
            "flint");

    private static final List<String> ORE = List.of("_ore", "raw_", "coal", "diamond", "emerald", "lapis", "redstone",
            "amethyst", "quartz", "obsidian", "torch", "rail", "ladder", "cobweb");

    private static final List<String> HERD = List.of("string", "leather", "feather", "hide", "egg", "wheat", "carrot",
            "hay_block", "beef", "porkchop", "mutton", "chicken", "rabbit", "_tulip", "dandelion", "poppy", "cornflower",
            "allium", "orchid", "bluet", "daisy", "lily_of_the_valley", "rose", "peony", "lilac", "sunflower", "cactus",
            "ink_sac", "lapis", "cocoa_beans", "bone_meal", "beetroot", "seeds");

    private static final List<String> FIELD = List.of("wheat", "seeds", "carrot", "potato", "beetroot", "melon", "pumpkin",
            "sugar_cane", "cocoa_beans", "bone", "composter", "leather", "sugar", "egg");

    private TradeGoods() {
    }

    /**
     * Se o item é do baú deste ofício.
     *
     * @param path o caminho do nome ({@code oak_stairs})
     * @param food se o item se come
     * @param block se o item é um bloco que se põe no mundo
     */
    public static boolean belongs(ProfessionType trade, String path, boolean food, boolean block) {
        if (isTool(path)) {
            return true;
        }

        return switch (trade) {
            case FARMER -> food || any(FIELD, path) || CraftFamily.of(path) == TaskType.CRAFT_FARM_MATERIAL;
            case SHEPHERD -> any(HERD, path) || CraftFamily.of(path) == TaskType.CRAFT_TEXTILE_MATERIAL;
            case LUMBERJACK -> TREE.stream().anyMatch(path::contains) && !path.contains("_wool");
            case CARPENTER -> !food && any(TIMBER, path) && !path.contains("seeds");
            case MASON -> !food && (family(path, TaskType.CRAFT_STONE_MATERIAL) || any(EARTH, path) || path.endsWith("_dye"));
            case SMELTER -> !food && (family(path, TaskType.CRAFT_METAL_MATERIAL)
                    || family(path, TaskType.CRAFT_STONE_MATERIAL) || any(EARTH, path) || any(ORE, path));
            case MINER -> !food && (family(path, TaskType.CRAFT_STONE_MATERIAL) || any(EARTH, path) || any(ORE, path));
            case BUILDER, GROUNDSKEEPER -> !food && block;
        };
    }

    static boolean isTool(String path) {
        return TOOLS.stream().anyMatch(path::endsWith);
    }

    private static boolean family(String path, TaskType type) {
        return CraftFamily.of(path) == type;
    }

    private static boolean any(List<String> words, String path) {
        return words.stream().anyMatch(path::contains);
    }
}
