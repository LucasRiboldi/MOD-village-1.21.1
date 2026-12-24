package com.villagecolony.fabric.work;

import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.block.BlockState;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** O bloco que impede o próximo passo do mineiro rumo ao destino, para o registro da desistência — Regra 623. */
final class MineObstacle {

    private MineObstacle() {
    }

    /** O complemento da frase do registro, ou vazio sem destino. */
    static String ahead(ServerWorld world, VillagerEntity miner) {
        BlockPos feet = miner.getBlockPos();

        return WorkTargets.of(miner.getUuid()).map(target -> ", toward " + target.toShortString() + " with "
                + describe(world, step(feet, target))).orElse("");
    }

    /** O bloco vizinho no eixo em que ele está mais longe do destino. */
    private static BlockPos step(BlockPos feet, BlockPos target) {
        int dx = target.getX() - feet.getX();
        int dz = target.getZ() - feet.getZ();

        if (dx == 0 && dz == 0) {
            return target.getY() >= feet.getY() ? feet.up() : feet.down();
        }

        return Math.abs(dx) >= Math.abs(dz) ? feet.add(Integer.signum(dx), 0, 0) : feet.add(0, 0, Integer.signum(dz));
    }

    private static String describe(ServerWorld world, BlockPos ahead) {
        for (BlockPos at : new BlockPos[] {ahead, ahead.up()}) {
            BlockState state = world.getBlockState(at);

            if (!state.getCollisionShape(world, at).isEmpty() || !state.getFluidState().isEmpty()) {
                return Registries.BLOCK.getId(state.getBlock()).getPath() + " in the way at " + at.toShortString();
            }
        }

        return world.getBlockState(ahead.down()).getCollisionShape(world, ahead.down()).isEmpty()
                ? "no floor at " + ahead.down().toShortString() : "a clear step at " + ahead.toShortString();
    }
}
