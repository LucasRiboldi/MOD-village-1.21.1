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

    /** As posições das peças do arco e do portão antigo nesta boca, uma a uma. */
    public static java.util.Set<BlockPos> everyPiece(BlockPos mouth, Direction descent) {
        java.util.Set<BlockPos> all = new java.util.HashSet<>();

        for (MineGate.Template template : java.util.List.of(MineGate.ARCH, MineGate.OLD)) {
            template.pieces.forEach(piece -> all.add(MineGate.at(mouth, descent, piece.x(), piece.y(), piece.z())));
        }

        return all;
    }

    /** As posições das peças do arco nesta boca. */
    public static java.util.Set<BlockPos> archPieces(BlockPos mouth, Direction descent) {
        return java.util.Set.copyOf(MineGate.positions(mouth, descent));
    }

    public static boolean isArchPiece(BlockPos mouth, Direction descent, BlockPos at) {
        return MineGate.isArchPiece(mouth, descent, at);
    }
}
