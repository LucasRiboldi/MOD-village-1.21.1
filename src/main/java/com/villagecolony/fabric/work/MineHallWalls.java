package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A parede do salão que dá numa caverna — Regra 659. Quem alarga o salão cava só as duas alturas em que se anda, com chão e
 * teto (Regra 193); o vão que leva, por dentro do alargamento, a um lugar sem chão, sem teto ou com líquido é caverna.
 *
 * <p>Vale por uma passagem: o que já foi olhado não é olhado de novo.
 */
final class MineHallWalls {

    /** Até onde o alargamento chega, contado do meio do salão ({@link MineSideWork#RINGS}). */
    private static final int REACH = MineShaft.HALL_SIDE / 2 + MineSideWork.RINGS;

    private final ServerWorld world;
    private final Mine mine;
    private final Set<BlockPos> cave = new HashSet<>();
    private final Set<BlockPos> widened = new HashSet<>();

    MineHallWalls(ServerWorld world, Mine mine) {
        this.world = world;
        this.mine = mine;
    }

    /** Os vãos dos lados desta célula do salão que dão numa caverna. */
    void collect(BlockPos cell, ColonyPos floor, List<BlockPos> gaps) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos at = cell.offset(side);

            if (world.isChunkLoaded(at) && isGap(at) && !MineRoute.protects(mine, at)
                    && MineShell.wallFor(world, at, world.getBlockState(at)).isPresent() && isCave(at, floor)) {
                gaps.add(at);
            }
        }
    }

    /** Se este vão ao lado do salão é caverna, ou leva a uma pelo que já foi alargado. */
    boolean isCave(BlockPos gap, ColonyPos floor) {
        if (cave.contains(gap)) {
            return true;
        }
        if (widened.contains(gap)) {
            return false;
        }

        Set<BlockPos> seen = new HashSet<>(Set.of(gap));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(seen);
        boolean found = false;

        while (!queue.isEmpty() && !found) {
            BlockPos at = queue.removeFirst();
            int height = at.getY() - floor.y();

            if (height < 1 || height > 2 || !world.getFluidState(at).isEmpty()) {
                found = true;
                continue;
            }

            for (Direction side : Direction.values()) {
                BlockPos next = at.offset(side);

                if (Math.abs(next.getX() - floor.x()) <= REACH && Math.abs(next.getZ() - floor.z()) <= REACH
                        && world.isChunkLoaded(next) && isGap(next) && !seen.contains(next) && !MineFlooding.isPassage(next)) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }

        (found ? cave : widened).addAll(found ? Set.of(gap) : seen);

        return found;
    }

    private boolean isGap(BlockPos at) {
        BlockState state = world.getBlockState(at);

        return state.isAir() || !state.getFluidState().isEmpty();
    }

    /** Para quem alarga: se tirar esta pedra abre o salão para uma caverna. */
    static boolean opensCave(ServerWorld world, Mine mine, BlockPos rock, ColonyPos floor) {
        MineHallWalls walls = new MineHallWalls(world, mine);

        for (Direction side : Direction.values()) {
            BlockPos next = rock.offset(side);

            if (walls.isGap(next) && !MineFlooding.isPassage(next) && walls.isCave(next, floor)) {
                return true;
            }
        }

        return false;
    }
}
