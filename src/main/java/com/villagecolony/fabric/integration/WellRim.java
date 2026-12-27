package com.villagecolony.fabric.integration;

import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * A borda do poço e da fonte — Regra 663: o bloco de construção com água ao lado, na altura dele ou logo abaixo. A rua
 * não passa por cima dela e não nasce nela. O chão natural, o caminho, a tábua da ponte e a rua da colônia à beira da
 * água não são borda.
 */
public final class WellRim {

    private WellRim() {
    }

    /** Se este bloco é borda de poço ou de fonte. */
    public static boolean isRim(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        if (state.isAir() || !state.getFluidState().isEmpty() || state.isIn(BlockTags.PLANKS)
                || VillageRoad.isPathBlock(state) || SiteSurroundings.isNaturalGround(state)
                || StreetSurface.isColonyStreet(at, state)) {
            return false;
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = -1; dy <= 0; dy++) {
                    if ((dx != 0 || dz != 0) && world.getFluidState(at.add(dx, dy, dz)).isIn(FluidTags.WATER)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }
}
