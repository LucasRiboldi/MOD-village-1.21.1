package com.villagecolony.fabric.integration;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Abre {@link MineGate#raise} aos testes de outros pacotes. */
public final class MineGateTestAccess {

    private MineGateTestAccess() {
    }

    public static boolean raise(ServerWorld world, BlockPos mouth, Direction descent) {
        return MineGate.raise(world, mouth, descent);
    }
}
