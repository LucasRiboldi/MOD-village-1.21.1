package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Optional;

/**
 * O que a escada da mina pede antes de qualquer outro corte (Regra 423): o bloco que surgiu na passagem, visto pela
 * {@link MineGuard}, e o patamar de cada dobra, que abre logo depois do lance.
 */
final class MineStairKeeper {

    private MineStairKeeper() {
    }

    /** O próximo corte que a escada pede antes de qualquer outro: o conserto, depois o patamar devido. */
    static Optional<BlockPos> next(ServerWorld world, Mine mine, MineArm arm) {
        MineGuard.check(world, mine); // Regra 658: a escada é de todos, de qualquer ramal
        if (arm == mine.arm(0)) {
            Optional<BlockPos> repair = pendingRepair(world, mine);
            if (repair.isPresent()) {
                return repair;
            }
        }
        return dueLanding(world, mine, arm);
    }

    /** O patamar de cada dobra cuja descida já passou, antes do lance seguinte. */
    static Optional<BlockPos> dueLanding(ServerWorld world, Mine mine, MineArm arm) {
        MineShaft shaft = arm.shaft();
        int cut = arm.cut();
        if (shaft.landingBlocks() == 0 || cut >= shaft.armEnd()) {
            return Optional.empty();
        }
        int flight = MineShaft.HELIX_SIDE * MineShaft.STAIR_STEP_BLOCKS;
        int base = MineShaft.ARM_END;
        if (shaft.levelLandings()) {
            for (int turn = 0; turn < MineShaft.HELIX_FLIGHTS - 1 && cut >= (turn + 1) * flight; turn++) {
                Optional<BlockPos> rock = firstRock(world, mine, shaft, base + turn * MineShaft.LANDING_BLOCKS);
                if (rock.isPresent()) {
                    return rock;
                }
            }
            base += MineShaft.HELIX_LANDING_BLOCKS;
        }
        for (int turn = 0; turn < MineShaft.HELIX_FLIGHTS - 1
                && cut >= MineShaft.SHARED_BLOCKS + (turn + 1) * flight; turn++) {
            Optional<BlockPos> rock = firstRock(world, mine, shaft, base + turn * MineShaft.LANDING_BLOCKS);
            if (rock.isPresent()) {
                return rock;
            }
        }
        return Optional.empty();
    }

    private static Optional<BlockPos> firstRock(ServerWorld world, Mine mine, MineShaft shaft, int start) {
        for (int index = start; index < start + MineShaft.LANDING_BLOCKS; index++) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index));
            if (diggable(world, mine, at)) {
                return Optional.of(at);
            }
        }
        return Optional.empty();
    }

    private static boolean diggable(ServerWorld world, Mine mine, BlockPos at) {
        if (!MineRounds.loaded(world, at) || MineRock.isOpenSpace(world, at, world.getBlockState(at))) {
            return false;
        }
        return MineRock.isDiggableRock(world, mine, at) && !MineFlooding.holdsBackFluid(world, at)
                && !MineRoute.protects(mine, at) && !WaterMineAccess.protects(world, mine, at)
                && !MineMarks.isOutOfReach(world, at) && !MineVein.nowhereToStand(world, at);
    }

    private static Optional<BlockPos> pendingRepair(ServerWorld world, Mine mine) {
        ArrayDeque<BlockPos> blocked = MineGuard.blocked(mine);
        while (!blocked.isEmpty()) {
            BlockPos at = blocked.peekFirst();
            if (diggable(world, mine, at)) {
                return Optional.of(at);
            }
            blocked.removeFirst();
        }
        return Optional.empty();
    }
}
