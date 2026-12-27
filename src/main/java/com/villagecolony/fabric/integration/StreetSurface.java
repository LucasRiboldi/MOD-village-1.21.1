package com.villagecolony.fabric.integration;

import com.villagecolony.fabric.content.ModContent;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Set;

/**
 * O chão das ruas e caminhos da colônia: só bloco de caminho, igual no meio e na borda (Regras 138 e 614,
 * {@link VillageRoad#pavingOn}).
 *
 * <p>Todo bloco desta lista, numa coluna que a colônia assentou, é da vila: nenhuma profissão o minera nem
 * recolhe ({@link BlockProtection#mayBreak}).
 */
public final class StreetSurface {

    /** Os blocos que uma rua ou caminho da colônia pode ter na superfície. */
    static final Set<Block> MATERIALS = Set.of(Blocks.DIRT_PATH, ModContent.SAND_PATH, Blocks.GRAVEL,
            Blocks.COARSE_DIRT, Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE,
            Blocks.PACKED_MUD);

    private StreetSurface() {
    }

    /** Se este bloco é material de rua. */
    public static boolean isStreetMaterial(BlockState state) {
        return MATERIALS.contains(state.getBlock());
    }

    /** Se este bloco é chão de rua ou caminho que uma colônia assentou: é da vila, ninguém o tira. */
    public static boolean isColonyStreet(BlockPos pos, BlockState state) {
        return isStreetMaterial(state) && RoadIndex.isLaidByAColony(pos);
    }
}
