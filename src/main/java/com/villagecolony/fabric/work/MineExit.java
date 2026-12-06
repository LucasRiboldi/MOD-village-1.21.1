package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;

/** Escolhe a saída da rampa 3×3 fora do perímetro medido (ADR-042 D7). */
final class MineExit {
    private static final int MAX_STEPS = 384;

    private MineExit() {
    }

    static boolean openAtBottom(ServerWorld world, Mine mine, BlockPos center) {
        Optional<VillageBounds> bounds = MineEdge.boxOf(mine.colonyId());
        if (bounds.isEmpty() || mine.shaft().isRamp() || mine.shaft().mayDeepen()) {
            return false;
        }
        ColonyPos floor = mine.shaft().deepened().entry();
        Optional<MineShaft> exit = find(world, floor, center, bounds.get());
        if (exit.isEmpty()) {
            return false;
        }

        MineShaft ramp = exit.get();
        mine.climbOut(floor, ramp.descent(), ramp.ascent());
        VillageColonyMod.LOGGER.info("VC_MINE_EXIT mine={} from={} to={} steps={}",
                mine.id(), floor, landing(ramp), ramp.ascent());
        return true;
    }

    static Optional<MineShaft> find(ServerWorld world, ColonyPos floor, BlockPos center, VillageBounds bounds) {
        return Arrays.stream(Side.values())
                .filter(side -> outward(floor, center, side) >= 0)
                .sorted(Comparator.comparingInt((Side side) -> outward(floor, center, side)).reversed())
                .map(side -> follow(world, floor, side, bounds))
                .flatMap(Optional::stream)
                .findFirst();
    }

    private static int outward(ColonyPos floor, BlockPos center, Side side) {
        return (floor.x() - center.getX()) * side.offsetX() + (floor.z() - center.getZ()) * side.offsetZ();
    }

    private static Optional<MineShaft> follow(ServerWorld world, ColonyPos floor, Side side, VillageBounds bounds) {
        MineShaft line = MineShaft.ramp(floor, side, MAX_STEPS);
        int max = Math.min(MAX_STEPS, world.getTopY() - floor.y() - MineShaft.HEADROOM);
        for (int step = 1; step <= max; step++) {
            int panel = (step - 1) * MineShaft.STAIR_STEP_BLOCKS;
            if (!panelIsSafe(world, line, panel)) {
                break;
            }
            if (outsideOnDryLand(world, line, panel, bounds)) {
                return Optional.of(MineShaft.ramp(floor, side, step));
            }
        }
        return Optional.empty();
    }

    static boolean panelIsSafe(ServerWorld world, MineShaft line, int panel) {
        for (int offset = 0; offset < MineShaft.STAIR_STEP_BLOCKS; offset++) {
            BlockPos cell = MinecraftTypeAdapter.toBlockPos(line.positionAt(panel + offset));
            if (!world.isChunkLoaded(cell)
                    || (offset % MineShaft.HEADROOM == 0 && !MineRounds.solid(world, cell.down()))
                    || !(MineRounds.open(world, cell) || MineRock.isDiggableRock(world, cell))
                    || MineFlooding.holdsBackFluid(world, cell) || MineSettling.looseAbove(world, cell)) {
                return false;
            }
        }
        return true;
    }

    private static boolean outsideOnDryLand(ServerWorld world, MineShaft line, int panel, VillageBounds bounds) {
        for (int lane = 0; lane < MineShaft.STAIR_LANES; lane++) {
            BlockPos feet = MinecraftTypeAdapter.toBlockPos(line.positionAt(panel + lane * MineShaft.HEADROOM));
            int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
            if (bounds.containsColumn(feet.getX(), feet.getZ(), 0) || top != feet.getY()
                    || !world.isSkyVisible(feet)) {
                return false;
            }
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                if (!MineRounds.open(world, feet.up(height))) {
                    return false;
                }
            }
        }
        return true;
    }

    static ColonyPos landing(MineShaft ramp) {
        return ramp.positionAt((ramp.ascent() - 1) * MineShaft.STAIR_STEP_BLOCKS + MineShaft.HEADROOM);
    }
}
