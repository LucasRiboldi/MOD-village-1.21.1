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

    /** Valores do SplitMix64 conferidos fora do jogo: se mudarem, a mina de um mundo salvo troca de rocha. */
    @Test
    void theDrawIsFixedByTheCellAndTheSeed() {
        assertEquals(0.3869742762400409, MineMix.unit(0, 0, 0, SEED));
        assertEquals(0.3930783663553432, MineMix.unit(1, 2, 3, SEED));
        assertEquals(0.6746680252973909, MineMix.unit(-5, 40, 17, SEED));
        assertEquals(0.6690357517961278, MineMix.unit(1000, -60, -2000, SEED));
    }

    @Test
    void aFlatBandGivesTheSameShareFromItsBottomToItsTop() {
        MineMix.Band coal = new MineMix.Band("coal_ore", true, 30, 17, false, 136, 320, MineMix.Region.COMMON);
        double share = 30 * 17 * 0.5 / 185 / 256;

        assertEquals(0, coal.fractionAt(135));
        assertEquals(share, coal.fractionAt(136), 1e-12);
        assertEquals(share, coal.fractionAt(320), 1e-12);
        assertEquals(0, coal.fractionAt(321));
    }

    @Test
    void aTriangleBandPeaksInTheMiddle() {
        MineMix.Band iron = new MineMix.Band("iron_ore", true, 90, 9, true, 80, 384, MineMix.Region.COMMON);
        double peak = 90 * 9 * 0.5 / 152 / 256;

        assertEquals(peak, iron.fractionAt(232), 1e-12);
        assertEquals(peak / 2, iron.fractionAt(156), 1e-12);
        assertEquals(peak / 2, iron.fractionAt(308), 1e-12);
        assertEquals(0, iron.fractionAt(80), 1e-12);
        assertEquals(0, iron.fractionAt(384), 1e-12);
    }

    /** Entre y=0 e y=8 a ardósia dá lugar à pedra aos oitavos, como no jogo. */
    @Test
    void theDeepslateFadesIntoStoneByEighths() {
        for (int y = 0; y <= 8; y++) {
            int deepslate = 0;

            for (int x = 0; x < 100; x++) {
                for (int z = 0; z < 100; z++) {
                    deepslate += MineMix.isDeepslate(x, y, z, SEED) ? 1 : 0;
                }
            }
            assertEquals(1 - y / 8.0, deepslate / 10_000.0, 0.02, "ardósia em y=" + y);
        }
    }

    /** O veio é um cubo de 2 blocos e a mancha de rocha um de 4: dentro deles, na mesma altura, o bloco não muda. */
    @Test
    void oresComeInCubesOfTwoAndRocksInCubesOfFour() {
        int ores = 0;
        int rocks = 0;

        for (int x = -64; x < 64; x++) {
            for (int z = -64; z < 64; z++) {
                String here = MineMix.blockAt(x, 40, z, SEED, MineMix.Region.COMMON).toString();
                String vein = MineMix.blockAt(Math.floorDiv(x, 2) * 2, 40, Math.floorDiv(z, 2) * 2, SEED,
                        MineMix.Region.COMMON).toString();

                if (here.endsWith("_ore")) {
                    ores++;
                    assertEquals(vein, here, "o veio se partiu em " + x + "," + z);
                    continue;
                }

                String corner = MineMix.blockAt(Math.floorDiv(x, 4) * 4, 40, Math.floorDiv(z, 4) * 4, SEED,
                        MineMix.Region.COMMON).toString();

                if (!corner.endsWith("_ore")) {
                    rocks += here.equals("minecraft:stone") ? 0 : 1;
                    assertEquals(corner, here, "a mancha se partiu em " + x + "," + z);
                }
            }
        }
        assertTrue(ores > 0 && rocks > 0, "o teste precisa de veio e de mancha: " + ores + ", " + rocks);
    }

    /** As manchas têm a mesma fração de y=0 a 60: de y=40 a 43 é o mesmo cubo, e em y=44 começa outro. */
    @Test
    void aRockPatchIsFourBlocksTall() {
        int same = 0;
        int other = 0;

        for (int x = 0; x < 400; x += 4) {
            for (int z = 0; z < 400; z += 4) {
                String low = MineMix.blockAt(x, 40, z, SEED, MineMix.Region.COMMON).toString();
                String high = MineMix.blockAt(x, 43, z, SEED, MineMix.Region.COMMON).toString();
                String next = MineMix.blockAt(x, 44, z, SEED, MineMix.Region.COMMON).toString();

                if (low.endsWith("_ore") || high.endsWith("_ore") || next.endsWith("_ore")) {
                    continue;
                }
                assertEquals(low, high, x + "," + z);
                same++;
                other += low.equals(next) ? 0 : 1;
            }
        }
        assertTrue(same > 0 && other > 0, same + ", " + other);
    }

    @Test
    void theRocksFollowTheShareOfTheGame() {
        Map<String, Integer> blocks = count(30, MineMix.Region.COMMON);
        double each = 2 * 64 * 0.5 / 61 / 256;

        for (String rock : new String[] {"granite", "diorite", "andesite"}) {
            assertEquals(each, blocks.getOrDefault("minecraft:" + rock, 0) / (double) CELLS, each * 0.5, rock);
        }
    }
}
