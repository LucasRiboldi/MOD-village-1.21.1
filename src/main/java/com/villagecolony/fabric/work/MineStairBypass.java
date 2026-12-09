package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineGraph.StairShift;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.fabric.integration.MineMouth;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Desvia um degrau 3 × 3 somente quando os lados continuam ligados e secos (ADR-042 D1/D5/D9). */
final class MineStairBypass {
    private static final int PANEL = MineShaft.STAIR_STEP_BLOCKS;
    private static final int HEIGHT = MineShaft.STAIR_HEADROOM;
    private static final long RECHECK = 100;
    private static final Map<UUID, Obstruction> WAITING = new HashMap<>();

    static {
        ServerMemory.register(MineStairBypass.class, WAITING::clear);
    }

    private record Obstruction(MineShaft shaft, int index, BlockPos at, long nextCheck) { }

    private MineStairBypass() { }

    static boolean needsSeal(ServerWorld world, BlockPos at) {
        return !world.getFluidState(at).isEmpty() || MineFlooding.holdsBackFluid(world, at);
    }

    static boolean plan(ServerWorld world, Mine mine, MineShaft shaft, int index) {
        Optional<StairShift> planned = choose(world, mine, shaft, index);
        planned.ifPresent(shift -> {
            mine.graph().recordShift(shift);
            WAITING.remove(mine.id());
            VillageColonyMod.LOGGER.info("VC_MINE_STAIR_BYPASS mine={} at={} lanes={} offset={}",
                    mine.id(), shift.first(), shift.lanes(), shift.offset());
        });
        return planned.isPresent();
    }

    static void waitAt(ServerWorld world, Mine mine, MineShaft shaft, int index, BlockPos at) {
        Obstruction before = WAITING.put(mine.id(),
                new Obstruction(shaft, index, at.toImmutable(), world.getTime() + RECHECK));
        if (before == null || !before.at().equals(at)) {
            VillageColonyMod.LOGGER.info("VC_MINE_STAIR_WAIT mine={} at={} index={} rule=421",
                    mine.id().toString().substring(0, 8), at.toShortString(), index);
        }
    }

    /** O índice da escada que espera, se esta mina espera (Regra 421: a ronda de espera sai do painel de antes). */
    static Optional<Integer> waitingIndex(Mine mine) {
        Obstruction obstruction = WAITING.get(mine.id());
        return obstruction == null || !obstruction.shaft().equals(mine.shaft())
                ? Optional.empty() : Optional.of(obstruction.index());
    }

    /** A fila volta a oferecer coleta quando o obstáculo some ou o entorno permite um desvio. */
    static boolean waits(ServerWorld world, Mine mine) {
        Obstruction obstruction = WAITING.get(mine.id());
        if (obstruction == null) {
            return false;
        }
        if (!mine.shaft().equals(obstruction.shaft())
                || (MineRounds.loaded(world, obstruction.at()) && !needsSeal(world, obstruction.at()))) {
            WAITING.remove(mine.id());
            return false;
        }
        if (world.getTime() < obstruction.nextCheck()) {
            return true;
        }
        if (choose(world, mine, obstruction.shaft(), obstruction.index()).isPresent()) {
            WAITING.remove(mine.id());
            return false;
        }
        waitAt(world, mine, obstruction.shaft(), obstruction.index(), obstruction.at());
        return true;
    }

    private static Optional<StairShift> choose(ServerWorld world, Mine mine, MineShaft shaft, int index) {
        int panel = index - index % PANEL;
        // A boca e as transições para os salões têm infraestrutura própria.
        if (!MineGraph.isStairCut(shaft, panel - PANEL) || !MineGraph.isStairCut(shaft, panel + PANEL)) {
            return Optional.empty();
        }
        ColonyPos first = shaft.positionAt(panel);
        if (mine.graph().hasShift(first)) {
            return Optional.empty();
        }
        Side lanes = Side.awayFrom(first, shaft.positionAt(panel + HEIGHT), shaft.descent());
        Direction across = MinecraftTypeAdapter.toDirection(lanes);
        Set<ColonyPos> planned = mine.plannedCells();
        BlockPos original = MinecraftTypeAdapter.toBlockPos(first);
        for (int offset : new int[] {-1, 1, -2, 2}) {
            BlockPos start = original.offset(across, offset);
            if (safePanel(world, mine, planned, start, across)
                    && joins(world, mine, shaft, panel - PANEL, start, across, true)
                    && joins(world, mine, shaft, panel + PANEL, start, across, false)) {
                return Optional.of(new StairShift(first, lanes, offset));
            }
        }
        return Optional.empty();
    }

    private static boolean safePanel(ServerWorld world, Mine mine, Set<ColonyPos> planned,
                                     BlockPos start, Direction across) {
        BlockPos mouth = MinecraftTypeAdapter.toBlockPos(mine.entry());
        Direction descent = MinecraftTypeAdapter.toDirection(mine.shaft().descent());
        for (int lane = 0; lane < MineShaft.STAIR_LANES; lane++) {
            BlockPos feet = start.offset(across, lane);
            ColonyPos floor = MinecraftTypeAdapter.toColonyPos(feet.down());
            if (planned.contains(floor) || !solid(world, feet.down()) || !solid(world, feet.up(HEIGHT))) {
                return false;
            }
            for (int height = 0; height < HEIGHT; height++) {
                BlockPos cell = feet.up(height);
                if (!MineRounds.loaded(world, cell) || !MineRounds.safeCell(world, cell)
                        || MineMouth.isPortalBlock(mouth, descent, cell) || MineMarks.isOutOfReach(world, cell)
                        || MineRoute.protects(mine, cell) || WaterMineAccess.protects(world, mine, cell)
                        || mine.graph().rounds().stream().anyMatch(
                                round -> round.contains(MinecraftTypeAdapter.toColonyPos(cell)))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean joins(ServerWorld world, Mine mine, MineShaft shaft, int panel,
                                 BlockPos start, Direction across, boolean opened) {
        for (int priorLane = 0; priorLane < MineShaft.STAIR_LANES; priorLane++) {
            BlockPos other = MinecraftTypeAdapter.toBlockPos(mine.graph().positionAt(shaft, panel + priorLane * HEIGHT));
            for (int lane = 0; lane < MineShaft.STAIR_LANES; lane++) {
                if (other.getManhattanDistance(start.offset(across, lane)) == 2
                        && Math.abs(other.getY() - start.getY()) == 1 && usable(world, other, opened)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean usable(ServerWorld world, BlockPos feet, boolean opened) {
        if (!solid(world, feet.down())) {
            return false;
        }
        for (int height = 0; height < HEIGHT; height++) {
            BlockPos at = feet.up(height);
            if (!MineRounds.loaded(world, at)
                    || !(opened ? MineRounds.open(world, at) : MineRounds.safeCell(world, at))) {
                return false;
            }
        }
        return true;
    }

    private static boolean solid(ServerWorld world, BlockPos at) {
        return MineRounds.loaded(world, at) && MineRounds.solid(world, at);
    }
}
