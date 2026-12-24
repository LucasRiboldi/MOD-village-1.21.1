package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.fabric.world.ColonyTrees;
import net.minecraft.block.AttachedStemBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * A planta em cima da coluna que o nivelamento mexe — Regra 601 (autor 2026-12-23): flor, baga, cogumelo, capim e muda solta
 * saem, o chão sobe ou desce, e a mesma planta volta na altura nova. A que não vive ali cai como item. A muda que a vila
 * plantou e a lavoura não são tocadas. O arbusto seco sai de vez (Regra 646).
 */
final class GroundPlants {

    /** Troca o bloco sem soltar item nem derrubar a outra metade da planta alta. */
    private static final int QUIET = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    private GroundPlants() {
    }

    /** Se {@code state} é planta solta, que anda com o chão. */
    static boolean isLoose(BlockPos pos, BlockState state) {
        return state.getBlock() instanceof PlantBlock && !(state.getBlock() instanceof CropBlock)
                && !(state.getBlock() instanceof StemBlock) && !(state.getBlock() instanceof AttachedStemBlock)
                && state.getFluidState().isEmpty()
                && !(state.isIn(BlockTags.SAPLINGS) && ColonyTrees.isPlanted(pos.down()));
    }

    /** Tira a planta em cima do chão em {@code top} e devolve o que volta no lugar dela, de baixo para cima. */
    static List<BlockState> lift(ServerWorld world, int x, int top, int z, String system) {
        List<BlockState> plant = new ArrayList<>();
        BlockPos.Mutable at = new BlockPos.Mutable(x, top + 1, z);
        BlockState foot = world.getBlockState(at);

        while (isLoose(at, world.getBlockState(at)) && world.getBlockState(at).isOf(foot.getBlock())) {
            plant.add(world.getBlockState(at));
            at.setY(at.getY() + 1);
        }

        for (int y = top + plant.size(); y > top; y--) {
            put(world, new BlockPos(x, y, z), Blocks.AIR.getDefaultState(), system);
        }

        return foot.isOf(Blocks.DEAD_BUSH) ? List.of() : plant; // Regra 646: o arbusto seco não volta
    }

    /** Põe a planta de volta em cima do chão em {@code top}; o que não vive ali cai como item. */
    static void plant(ServerWorld world, int x, int top, int z, List<BlockState> plant, String system) {
        if (plant.isEmpty()) {
            return;
        }

        BlockPos foot = new BlockPos(x, top + 1, z);
        boolean room = plant.getFirst().canPlaceAt(world, foot);

        for (int up = 0; up < plant.size(); up++) {
            room &= world.getBlockState(foot.up(up)).isAir();
        }

        if (!room) {
            Block.dropStacks(plant.getFirst(), world, foot);
            return;
        }

        for (int up = 0; up < plant.size(); up++) {
            put(world, foot.up(up), plant.get(up), system);
        }
    }

    private static void put(ServerWorld world, BlockPos at, BlockState state, String system) {
        world.setBlockState(at, state, QUIET);
        EditLedger.mod(world, at, state, system); // Regra 345
    }
}
