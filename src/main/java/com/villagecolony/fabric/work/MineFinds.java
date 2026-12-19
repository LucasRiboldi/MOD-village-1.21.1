package com.villagecolony.fabric.work;

import com.villagecolony.fabric.content.ModContent;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.SpawnerBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrialSpawnerBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Set;

/**
 * O que é achado e o que é terreno debaixo da terra — Regra 558, ADR-087. Achado é todo bloco que o subsolo natural não
 * gera e a mina não usa na própria parede: madeira, trilho, cerca, teia, grade, tijolo, baú, gerador de monstros.
 */
final class MineFinds {

    /** Terreno, caverna e a pedra com que a mina se fecha (Regra 427), fora o que as etiquetas já dizem. */
    private static final Set<Block> GROUND = Set.of(
            Blocks.COBBLESTONE, Blocks.COBBLED_DEEPSLATE, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.GRAVEL,
            Blocks.CLAY, Blocks.CALCITE, Blocks.SMOOTH_BASALT, Blocks.DRIPSTONE_BLOCK, Blocks.POINTED_DRIPSTONE,
            Blocks.AMETHYST_BLOCK, Blocks.BUDDING_AMETHYST, Blocks.AMETHYST_CLUSTER, Blocks.LARGE_AMETHYST_BUD,
            Blocks.MEDIUM_AMETHYST_BUD, Blocks.SMALL_AMETHYST_BUD, Blocks.MAGMA_BLOCK, Blocks.OBSIDIAN,
            Blocks.INFESTED_STONE, Blocks.INFESTED_DEEPSLATE, Blocks.DIRT_PATH, Blocks.POWDER_SNOW,
            Blocks.MOSS_CARPET, Blocks.AZALEA, Blocks.FLOWERING_AZALEA, Blocks.SPORE_BLOSSOM, Blocks.SMALL_DRIPLEAF,
            Blocks.BIG_DRIPLEAF, Blocks.BIG_DRIPLEAF_STEM, Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT,
            Blocks.HANGING_ROOTS, Blocks.GLOW_LICHEN, Blocks.BROWN_MUSHROOM, Blocks.RED_MUSHROOM, Blocks.SCULK,
            Blocks.SCULK_VEIN, Blocks.SCULK_CATALYST, Blocks.SCULK_SENSOR, Blocks.SCULK_SHRIEKER,
            Blocks.TORCH, Blocks.WALL_TORCH, Blocks.LIGHT, ModContent.COLONY_TORCH, ModContent.COLONY_WALL_TORCH);

    private MineFinds() {
    }

    /** Se o bloco é achado. O que não se quebra, o líquido e a luz da mina não são. */
    static boolean isFind(ServerWorld world, BlockPos at, BlockState state) {
        return !state.isAir() && !state.isReplaceable() && state.getFluidState().isEmpty()
                && state.getHardness(world, at) >= 0
                && !GROUND.contains(state.getBlock())
                && !state.isIn(BlockTags.BASE_STONE_OVERWORLD) && !state.isIn(BlockTags.DIRT)
                && !state.isIn(BlockTags.SAND) && !state.isIn(BlockTags.TERRACOTTA) && !state.isIn(BlockTags.ICE)
                && !state.isIn(BlockTags.SNOW) && !state.isIn(BlockTags.LEAVES)
                && !state.isIn(ConventionalBlockTags.ORES);
    }

    /** O gerador de monstros sai antes de tudo. */
    static boolean isSpawner(BlockState state) {
        return state.getBlock() instanceof SpawnerBlock || state.getBlock() instanceof TrialSpawnerBlock;
    }

    /** Se o bloco serve de chão: cubo cheio, degrau ou laje. Baú e cerca, em cima do chão, são só obstáculo. */
    static boolean isFooting(ServerWorld world, BlockPos at, BlockState state) {
        return state.isFullCube(world, at) || state.getBlock() instanceof StairsBlock
                || state.getBlock() instanceof SlabBlock;
    }
}
