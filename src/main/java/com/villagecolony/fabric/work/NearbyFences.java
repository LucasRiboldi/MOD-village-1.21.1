package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.BlockProtection;
import net.minecraft.block.BlockState;
import net.minecraft.entity.decoration.LeashKnotEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

import java.util.Optional;

/** Buscas locais de cercas para detectar cercados e amarrar animais. */
final class NearbyFences {

    private NearbyFences() {
    }

    /**
     * A que distância de uma cerca, portão ou muro vale a pena medir.
     *
     * <p>Seis, e não dois: com dois, quem fica parado no meio de um curral de
     * 7 × 7 — três blocos de cada cerca — nunca era medido. Seis cobre o
     * meio de um curral de 13 × 13; num maior, quem quer sair anda até a
     * cerca e é visto lá.
     */
    private static final int NEAR_FENCE = 6;

    /** Até onde da cama procurar a cerca. */
    private static final int FENCE_RADIUS = 16;

    static boolean isNearAFence(ServerWorld world, BlockPos feet) {
        for (BlockPos at : BlockPos.iterate(
                feet.add(-NEAR_FENCE, -1, -NEAR_FENCE), feet.add(NEAR_FENCE, 1, NEAR_FENCE))) {

            if (FencedIn.isBarrier(world.getBlockState(at))) {
                return true;
            }
        }

        return false;
    }

    /** O poste externo mais perto com vaga, até {@link #FENCE_RADIUS} (Regras 196 e 269). */
    static Optional<BlockPos> nearestTetherPost(ServerWorld world, BlockPos from) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;

        for (BlockPos at : BlockPos.iterate(from.add(-FENCE_RADIUS, -3, -FENCE_RADIUS),
                from.add(FENCE_RADIUS, 3, FENCE_RADIUS))) {
            double distance = at.getSquaredDistance(from);
            if (distance < bestDistance && isTetherPost(world, at)
                    && tiedAt(world, at) < ShepherdHerding.MAX_TIED) {
                bestDistance = distance;
                best = at.toImmutable();
            }
        }

        return Optional.ofNullable(best);
    }

    /** Só um poste aberto e separado das paredes serve para amarrar animais (Regras 196 e 269). */
    static boolean isTetherPost(ServerWorld world, BlockPos at) {
        return world.isChunkLoaded(at) && world.getBlockState(at).isIn(BlockTags.FENCES)
                && world.getBlockState(at.down()).isSolidBlock(world, at.down())
                && clearForPost(world, at);
    }

    static boolean clearForPost(ServerWorld world, BlockPos at) {
        if (!world.isSkyVisible(at.up()) || BlockProtection.isColonyBuilt(at) || BlockProtection.isVillageOriginal(world, at)) {
            return false;
        }
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos neighbor = at.offset(side);
            if (!world.isChunkLoaded(neighbor)) {
                return false;
            }
            BlockState next = world.getBlockState(neighbor);
            if (FencedIn.isBarrier(next) || next.isSideSolidFullSquare(world, neighbor, side.getOpposite())) {
                return false;
            }
        }
        return true;
    }

    /** Quantos animais estão amarrados nesta cerca. */
    static int tiedAt(ServerWorld world, BlockPos fence) {
        return world.getEntitiesByClass(AnimalEntity.class, new Box(fence).expand(10),
                animal -> animal.getLeashHolder() instanceof LeashKnotEntity knot
                        && knot.getAttachedBlockPos().equals(fence)).size();
    }
}
