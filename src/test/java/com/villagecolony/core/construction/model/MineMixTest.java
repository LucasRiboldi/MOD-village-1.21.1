package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ResourceId;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 466, ADR-079: a rocha da mina com as proporções do jogo pela altura. */
class MineMixTest {

    private static final long SEED = 42L;

    @Test
    void theSameCellAlwaysGetsTheSameBlock() {
        for (int i = 0; i < 200; i++) {
            assertEquals(MineMix.blockAt(i, 30 - i, -i * 3, SEED, MineMix.Region.COMMON),
                    MineMix.blockAt(i, 30 - i, -i * 3, SEED, MineMix.Region.COMMON));
        }
    }

    @Test
    void deepslateBelowZeroAndStoneFromEight() {
        Map<String, Integer> low = count(-20, MineMix.Region.COMMON);
        Map<String, Integer> high = count(40, MineMix.Region.COMMON);

        assertTrue(low.getOrDefault("minecraft:deepslate", 0) > 0, "sem ardósia em y=-20: " + low);
        assertFalse(low.containsKey("minecraft:stone"), "pedra em y=-20: " + low);
        assertTrue(high.getOrDefault("minecraft:stone", 0) > 0, "sem pedra em y=40: " + high);
        assertFalse(high.containsKey("minecraft:deepslate"), "ardósia em y=40: " + high);
        assertTrue(low.keySet().stream().filter(id -> id.endsWith("_ore")).allMatch(id -> id.contains("deepslate_")),
                "minério sem a variante de ardósia em y=-20: " + low);
    }

    @Test
    void theOreShareFollowsTheGameAtEachHeight() {
        for (int y : new int[] {-50, 16, 90}) {
            Map<String, Integer> blocks = count(y, MineMix.Region.COMMON);
            int ores = blocks.entrySet().stream().filter(e -> e.getKey().endsWith("_ore"))
                    .mapToInt(Map.Entry::getValue).sum();
            double expected = MineMix.oreFraction(y, MineMix.Region.COMMON);
            double seen = ores / (double) CELLS;
            assertTrue(expected > 0.003 && expected < 0.05, "fração do jogo fora do esperado em y=" + y + ": " + expected);
            assertTrue(Math.abs(seen - expected) < expected * 0.35 + 0.001,
                    "y=" + y + ": esperado " + expected + ", visto " + seen);
        }
    }

    @Test
    void eachOreLivesWhereTheGameGrowsIt() {
        Map<String, Integer> deep = count(-55, MineMix.Region.COMMON);
        Map<String, Integer> high = count(100, MineMix.Region.COMMON);

        assertTrue(deep.getOrDefault("minecraft:deepslate_diamond_ore", 0) > 0, "sem diamante no fundo: " + deep);
        assertTrue(deep.getOrDefault("minecraft:deepslate_redstone_ore", 0) > 0, "sem redstone no fundo: " + deep);
        assertFalse(high.keySet().stream().anyMatch(id -> id.contains("diamond") || id.contains("redstone")),
                "diamante ou redstone em y=100: " + high);
        assertTrue(high.getOrDefault("minecraft:iron_ore", 0) > high.getOrDefault("minecraft:gold_ore", 0),
                "em y=100 o ferro devia vencer o ouro: " + high);
    }

    @Test
    void emeraldOnlyInTheMountainsAndExtraGoldOnlyInTheBadlands() {
        assertFalse(count(100, MineMix.Region.COMMON).containsKey("minecraft:emerald_ore"));
        assertTrue(count(100, MineMix.Region.MOUNTAIN).getOrDefault("minecraft:emerald_ore", 0) > 0);
        assertTrue(MineMix.oreFraction(100, MineMix.Region.BADLANDS) > MineMix.oreFraction(100, MineMix.Region.COMMON));
    }

    @Test
    void nothingThatFallsOrHurts() {
        for (int y = -60; y <= 200; y += 7) {
            for (String id : count(y, MineMix.Region.MOUNTAIN).keySet()) {
                assertFalse(id.contains("gravel") || id.contains("dirt") || id.contains("clay") || id.contains("magma")
                        || id.contains("infested") || id.contains("lava"), "y=" + y + ": " + id);
            }
        }
    }

    private static final int CELLS = 64 * 64 * 4;

    private static Map<String, Integer> count(int y, MineMix.Region region) {
        Map<String, Integer> blocks = new HashMap<>();
        for (int x = 0; x < 64; x++) {
            for (int z = 0; z < 64; z++) {
                for (int dy = 0; dy < 4; dy++) {
                    ResourceId id = MineMix.blockAt(x * 3 + dy * 197, y, z * 3 - dy * 311, SEED + dy, region);
                    blocks.merge(id.toString(), 1, Integer::sum);
                }
            }
        }
        return blocks;
    }
}
