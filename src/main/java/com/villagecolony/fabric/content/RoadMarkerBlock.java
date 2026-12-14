package com.villagecolony.fabric.content;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;

/** O próprio bloco guarda a posição da entrada manual (ADR-065 §11). */
public final class RoadMarkerBlock extends Block {
    private static final MapCodec<RoadMarkerBlock> CODEC = createCodec(RoadMarkerBlock::new);
    private static final VoxelShape OUTLINE = Block.createCuboidShape(1, 0, 1, 15, 1, 15);

    RoadMarkerBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<RoadMarkerBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINE;
    }

    /** Piso inteiro ou caminho já aberto. */
    public static boolean supports(BlockView world, BlockPos floor) {
        BlockState state = world.getBlockState(floor);
        return state.getFluidState().isEmpty() && !state.isOf(Blocks.MAGMA_BLOCK)
                && (state.isSideSolidFullSquare(world, floor, Direction.UP) || state.isOf(Blocks.DIRT_PATH)
                        || state.getBlock() instanceof SandPathBlock);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return supports(world, pos.down());
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !supports(world, neighborPos) ? Blocks.AIR.getDefaultState()
                : super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }
}
