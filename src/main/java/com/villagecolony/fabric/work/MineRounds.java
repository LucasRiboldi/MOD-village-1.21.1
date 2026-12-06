package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** A ronda segura ganha prioridade sobre o próximo painel da descida principal (ADR-042 D2 e D7). */
final class MineRounds {

    private static final int WALL_SEARCH = 5;
    private static final int MAX_WALL_STARTS = 12;

    private MineRounds() {
    }

    static Optional<BlockPos> next(ServerWorld world, Mine mine, MineArm arm, int surfaceY) {
        MineShaft shaft = arm.shaft();
        if (shaft.isRamp() || arm != mine.arm(0)) {
            return Optional.empty();
        }

        int depth = surfaceY - shaft.entry().y();
        int first = Math.max(MineRound.INTERVAL, (Math.floorDiv(depth, MineRound.INTERVAL) + 1) * MineRound.INTERVAL);
        for (int y = surfaceY - first; y >= shaft.entry().y() - MineShaft.DESCENT - MineShaft.ARM_STAIRS;
                y -= MineRound.INTERVAL) {
            int after = MineRound.afterStairPanel(shaft, y);
            if (after < 0 || after > arm.cut()) {
                break;
            }

            MineRound round = mine.graph().roundAt(y).orElse(null);
            if (round == null) {
                if (!panelIsOpen(world, shaft, after)) {
                    continue;
                }
                round = planAtPanel(world, mine, shaft, after);
                mine.graph().recordRound(round);
                VillageColonyMod.LOGGER.info("VC_MINE_ROUND mine={} depth={} at={} galleries={} pieces={} status={}",
                        mine.id(), surfaceY - y, round.feet(), round.galleries().size(), round.galleries(),
                        round.galleries().isEmpty() ? "no_safe_wall" : "planned");
            }
            if (!round.closed()) {
                Optional<BlockPos> target = nextInRound(world, mine, round);
                if (target.isPresent()) {
                    return target;
                }
                VillageColonyMod.LOGGER.info("VC_MINE_ROUND_END mine={} depth={} status={}", mine.id(),
                        surfaceY - y, complete(world, round) ? "complete" : "blocked");
                mine.graph().recordRound(round.finish());
            }
        }
        return Optional.empty();
    }

    private static MineRound planAtPanel(ServerWorld world, Mine mine, MineShaft shaft, int after) {
        Set<ColonyPos> reservedCuts = new HashSet<>(mine.plannedCells());
        MineShaft next = mine.shaft().deepened();
        for (int index = 0; index < Mine.ARMS; index++) {
            reservedCuts.addAll(next.plannedCells());
            next = next.turned();
        }
        Set<ColonyPos> protectedFloors = protectedFloors(mine, reservedCuts);
        var ores = MineGalleryPlanner.orePriority(world, mine);
        int panel = after - MineShaft.STAIR_STEP_BLOCKS;
        ColonyPos middle = shaft.positionAt(panel + MineShaft.STAIR_HEADROOM);
        MineRound best = new MineRound(middle, List.of(), false);
        ArrayDeque<ColonyPos> open = new ArrayDeque<>();
        Set<ColonyPos> seen = new HashSet<>();
        for (int lane : new int[] {1, 2, 0}) {
            ColonyPos feet = shaft.positionAt(panel + MineShaft.STAIR_HEADROOM * lane);
            open.add(feet);
            seen.add(feet);
        }

        int checked = 0;
        while (!open.isEmpty() && checked++ < MAX_WALL_STARTS) {
            ColonyPos feet = open.removeFirst();
            BlockPos at = MinecraftTypeAdapter.toBlockPos(feet);
            if (!walkable(world, at)) {
                continue;
            }
            boolean wide = Direction.Type.HORIZONTAL.stream()
                    .allMatch(side -> walkable(world, at.offset(side)) && walkable(world, at.offset(side, 2)));
            List<MineRound.Gallery> galleries = MineGalleryPlanner.plan(world, feet, protectedFloors,
                    reservedCuts, ores, wide, mine.id().getLeastSignificantBits());
            if (galleries.stream().anyMatch(gallery -> gallery.shape().descends())) {
                return new MineRound(feet, galleries, false);
            }
            if (galleries.size() > best.galleries().size()) {
                best = new MineRound(feet, galleries, false);
            }

            for (Side side : Side.values()) {
                ColonyPos beside = new ColonyPos(feet.x() + side.offsetX(), feet.y(), feet.z() + side.offsetZ());
                if (Math.abs(beside.x() - middle.x()) + Math.abs(beside.z() - middle.z()) <= WALL_SEARCH
                        && seen.add(beside)) {
                    open.add(beside);
                }
            }
        }
        return best;
    }

    private static boolean walkable(ServerWorld world, BlockPos at) {
        return loaded(world, at) && loaded(world, at.down()) && loaded(world, at.up(2))
                && solid(world, at.down()) && open(world, at) && open(world, at.up()) && open(world, at.up(2));
    }

    private static boolean panelIsOpen(ServerWorld world, MineShaft shaft, int after) {
        for (int index = after - MineShaft.STAIR_STEP_BLOCKS; index < after; index++) {
            BlockPos cell = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index));
            if (!loaded(world, cell) || !open(world, cell)) {
                return false;
            }
        }
        return true;
    }

    private static Set<ColonyPos> protectedFloors(Mine mine, Set<ColonyPos> reservedCuts) {
        Set<ColonyPos> support = new HashSet<>(mine.graph().stairFloors());
        for (ColonyPos at : reservedCuts) {
            ColonyPos below = new ColonyPos(at.x(), at.y() - 1, at.z());
            if (!reservedCuts.contains(below)) {
                support.add(below);
            }
        }
        return support;
    }

    static List<MineRound.Gallery> plan(ServerWorld world, ColonyPos feet, Set<ColonyPos> protectedFloors) {
        return MineGalleryPlanner.plan(world, feet, protectedFloors, Set.of(), state -> 1, false, 0);
    }

    private static boolean complete(ServerWorld world, MineRound round) {
        for (MineRound.Gallery gallery : round.galleries()) {
            for (int row = 1; row <= gallery.length(); row++) {
                if (!safeRow(world, round.feet(), gallery, row, Set.of())
                        || !rowIsOpen(world, round.feet(), gallery, row)) {
                    return false;
                }
            }
        }
        return !round.galleries().isEmpty();
    }

    private static Optional<BlockPos> nextInRound(ServerWorld world, Mine mine, MineRound round) {
        for (MineRound.Gallery gallery : round.galleries()) {
            for (int row = 1; row <= gallery.length(); row++) {
                if (!safeRow(world, round.feet(), gallery, row, mine.graph().stairFloors())) {
                    break;
                }
                Optional<BlockPos> target = reachableRock(world, mine, round.feet(), gallery, row);
                if (target.isPresent()) {
                    return target;
                }
                if (!rowIsOpen(world, round.feet(), gallery, row)) {
                    break;
                }
            }
        }
        return Optional.empty();
    }

    private static Optional<BlockPos> reachableRock(
            ServerWorld world, Mine mine, ColonyPos feet, MineRound.Gallery gallery, int row) {
        for (int lane : new int[] {0, -1, 1}) {
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                BlockPos cell = MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, row, lane, height));
                if (MineRock.isDiggableRock(world, mine, cell) && !MineMarks.isOutOfReach(world, cell)
                        && !MineVein.nowhereToStand(world, cell)) {
                    return Optional.of(cell);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean rowIsOpen(ServerWorld world, ColonyPos feet, MineRound.Gallery gallery, int row) {
        for (int lane = -1; lane <= 1; lane++) {
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                if (!open(world, MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, row, lane, height)))) {
                    return false;
                }
            }
        }
        return true;
    }

    static boolean safeRow(ServerWorld world, ColonyPos feet, MineRound.Gallery gallery,
                           int row, Set<ColonyPos> protectedFloors) {
        for (int lane = -1; lane <= 1; lane++) {
            BlockPos base = MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, row, lane, 0));
            if (!loaded(world, base.down()) || !loaded(world, base.up(MineShaft.HEADROOM))
                    || !solid(world, base.down()) || !solid(world, base.up(MineShaft.HEADROOM))) {
                return false;
            }
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                ColonyPos planned = gallery.cell(feet, row, lane, height);
                BlockPos cell = base.up(height);
                if (protectedFloors.contains(planned) || !safeCell(world, cell)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean safeCell(ServerWorld world, BlockPos cell) {
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (!loaded(world, cell.offset(direction))) {
                return false;
            }
        }
        return (open(world, cell) || MineRock.isDiggableRock(world, cell))
                && !MineFlooding.holdsBackFluid(world, cell) && !MineSettling.looseAbove(world, cell);
    }

    static boolean open(ServerWorld world, BlockPos cell) {
        BlockState state = world.getBlockState(cell);
        return state.getFluidState().isEmpty() && state.getCollisionShape(world, cell).isEmpty();
    }

    static boolean solid(ServerWorld world, BlockPos cell) {
        BlockState state = world.getBlockState(cell);
        return state.getFluidState().isEmpty() && state.isFullCube(world, cell);
    }

    static boolean loaded(ServerWorld world, BlockPos cell) {
        return world.isInBuildLimit(cell) && world.isChunkLoaded(cell);
    }
}
