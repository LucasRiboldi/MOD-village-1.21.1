package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ResourceId;

import java.util.List;

/**
 * A mistura de rocha da mina — Regra 466, ADR-079: o bloco que nasce num buraco do volume planejado, sorteado fixo pela
 * posição com as proporções do jogo 1.21.1 pela altura.
 *
 * <p>Os pesos vêm de {@code data/minecraft/worldgen/placed_feature/ore_*.json} do jogo: a fração de minério numa altura
 * é a quantidade por chunk vezes o tamanho do veio vezes {@value #VEIN_FILL} (quanto do tamanho o veio enche, em média)
 * vezes a densidade da faixa naquela altura (uniforme ou triângulo, o trapézio sem platô do jogo), dividido pelas 256
 * colunas do chunk. O minério sai em blocos de 2 x 2 x 2 e as rochas variantes em blocos de 4 x 4 x 4, para parecerem
 * veio e mancha. O fundo é pedra a partir de y=8, ardósia até y=0 e os dois misturados no meio, como no jogo. Ficam de
 * fora cascalho, terra, argila, magma e pedra infestada: caem, ferem ou enganam.
 */
public final class MineMix {

    /** Quanto do tamanho nominal o veio enche, em média. */
    static final double VEIN_FILL = 0.5;

    /** Colunas de um chunk. */
    private static final int CHUNK_COLUMNS = 256;

    /** Abaixo disto o fundo é só ardósia; a partir de {@link #STONE_FROM}, só pedra. */
    static final int DEEPSLATE_TO = 0;

    static final int STONE_FROM = 8;

    /** Onde a mina está: a esmeralda só nasce na montanha e o ouro extra só nas terras áridas, como no jogo. */
    public enum Region {
        COMMON,
        MOUNTAIN,
        BADLANDS
    }

    /** Uma faixa de minério ou de rocha do jogo. */
    record Band(String block, boolean deepslateVariant, double count, int size, boolean triangle, int min, int max,
            Region only) {

        double fractionAt(int y) {
            if (y < min || y > max) {
                return 0;
            }
            double density;
            if (triangle) {
                double half = (max - min) / 2.0;
                double middle = min + half;
                density = Math.max(0, 1 - Math.abs(y - middle) / half) / half;
            } else {
                density = 1.0 / (max - min + 1);
            }
            return count * size * VEIN_FILL * density / CHUNK_COLUMNS;
        }

        boolean grows(Region region) {
            return only == Region.COMMON || only == region;
        }
    }

    /** Os minérios do jogo, faixa a faixa (`ore_*`), na ordem do sorteio. */
    static final List<Band> ORES = List.of(
            new Band("coal_ore", true, 30, 17, false, 136, 320, Region.COMMON),
            new Band("coal_ore", true, 20, 17, true, 0, 192, Region.COMMON),
            new Band("iron_ore", true, 90, 9, true, 80, 384, Region.COMMON),
            new Band("iron_ore", true, 10, 9, true, -24, 56, Region.COMMON),
            new Band("iron_ore", true, 10, 4, false, -64, 72, Region.COMMON),
            new Band("copper_ore", true, 16, 10, true, -16, 112, Region.COMMON),
            new Band("gold_ore", true, 4, 9, true, -64, 32, Region.COMMON),
            new Band("gold_ore", true, 0.5, 9, false, -64, -48, Region.COMMON),
            new Band("gold_ore", true, 50, 9, false, 32, 256, Region.BADLANDS),
            new Band("redstone_ore", true, 4, 8, false, -64, 15, Region.COMMON),
            new Band("redstone_ore", true, 8, 8, true, -96, -32, Region.COMMON),
            new Band("lapis_ore", true, 2, 7, true, -32, 32, Region.COMMON),
            new Band("lapis_ore", true, 4, 7, false, -64, 64, Region.COMMON),
            new Band("diamond_ore", true, 7, 4, true, -144, 16, Region.COMMON),
            new Band("diamond_ore", true, 4, 8, true, -144, 16, Region.COMMON),
            new Band("diamond_ore", true, 1.0 / 9, 12, true, -144, 16, Region.COMMON),
            new Band("diamond_ore", true, 2, 8, false, -64, -4, Region.COMMON),
            new Band("emerald_ore", true, 100, 3, true, -16, 480, Region.MOUNTAIN));

    /** As manchas de rocha do jogo (`ore_granite_*`, `ore_diorite_*`, `ore_andesite_*`, `ore_tuff`). */
    static final List<Band> ROCKS = List.of(
            new Band("granite", false, 2, 64, false, 0, 60, Region.COMMON),
            new Band("granite", false, 1.0 / 6, 64, false, 64, 128, Region.COMMON),
            new Band("diorite", false, 2, 64, false, 0, 60, Region.COMMON),
            new Band("diorite", false, 1.0 / 6, 64, false, 64, 128, Region.COMMON),
            new Band("andesite", false, 2, 64, false, 0, 60, Region.COMMON),
            new Band("andesite", false, 1.0 / 6, 64, false, 64, 128, Region.COMMON),
            new Band("tuff", false, 2, 64, false, -64, 0, Region.COMMON));

    private MineMix() {
    }

    /** O bloco da mistura em {@code (x, y, z)}, fixo pela posição e pela {@code seed} da mina. */
    public static ResourceId blockAt(int x, int y, int z, long seed, Region region) {
        boolean deepslate = isDeepslate(x, y, z, seed);

        double ore = unit(x >> 1, y >> 1, z >> 1, seed ^ 0x5DEECE66DL);
        for (Band band : ORES) {
            if (!band.grows(region)) {
                continue;
            }
            ore -= band.fractionAt(y);
            if (ore < 0) {
                return ResourceId.vanilla(deepslate && band.deepslateVariant() ? "deepslate_" + band.block()
                        : band.block());
            }
        }

        double rock = unit(x >> 2, y >> 2, z >> 2, seed ^ 0x2545F4914F6CDD1DL);
        for (Band band : ROCKS) {
            rock -= band.fractionAt(y);
            if (rock < 0) {
                return ResourceId.vanilla(band.block());
            }
        }

        return ResourceId.vanilla(deepslate ? "deepslate" : "stone");
    }

    /** A fração de minério do jogo naquela altura, somadas todas as faixas que crescem ali. */
    public static double oreFraction(int y, Region region) {
        return ORES.stream().filter(band -> band.grows(region)).mapToDouble(band -> band.fractionAt(y)).sum();
    }

    /** Ardósia abaixo de y=0, pedra a partir de y=8 e a mistura do jogo entre os dois. */
    static boolean isDeepslate(int x, int y, int z, long seed) {
        if (y < DEEPSLATE_TO) {
            return true;
        }
        if (y >= STONE_FROM) {
            return false;
        }
        double toStone = (double) (y - DEEPSLATE_TO) / (STONE_FROM - DEEPSLATE_TO);
        return unit(x, y, z, seed ^ 0x9E3779B97F4A7C15L) >= toStone;
    }

    /** Um número em [0, 1) fixo pela célula e pela semente (SplitMix64). */
    static double unit(int x, int y, int z, long seed) {
        long h = seed;
        h = mix(h ^ x);
        h = mix(h ^ y);
        h = mix(h ^ z);
        return (h >>> 11) * 0x1.0p-53;
    }

    private static long mix(long value) {
        long z = value + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
