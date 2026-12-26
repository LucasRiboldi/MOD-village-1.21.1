package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.fabric.world.MineFill;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A escada da mina fica inteira, contínua e com 3 de largura (Regra 423): o patamar de cada dobra abre logo depois
 * do seu lance, e a escada já cavada é conferida de tempos em tempos — o degrau sem piso recebe o enchimento da mina,
 * o bloco que surgiu no caminho vira o próximo corte do mineiro, e a parede ou o teto de rocha natural ganha a casca da
 * mina (Regra 700). O piso e a casca vão até onde a escada já foi aberta, mesmo que o cursor tenha recomeçado (Regra 748);
 * o bloco no caminho, até o cursor. A conferência cobre também as fileiras abertas da rede gravada (Regra 428, {@link MineNetworkKeeper}).
 */
final class MineStairKeeper {

    /** Quantas pedras naturais uma conferência troca pela casca: a escada inteira leva uns minutos (Regra 700). */
    static final int SHELL_PER_CHECK = 64;

    /** De quanto em quanto tempo a escada cavada é conferida. */
    static final int CHECK_TICKS = 200;

    private static final Map<UUID, Long> CHECKED = new HashMap<>();
    private static final Map<UUID, ArrayDeque<BlockPos>> BLOCKED = new HashMap<>();

    static {
        ServerMemory.register(MineStairKeeper.class, () -> {
            CHECKED.clear();
            BLOCKED.clear();
        });
    }

    private MineStairKeeper() {
    }

    /** O próximo corte que a escada pede antes de qualquer outro: o conserto, depois o patamar devido. */
    static Optional<BlockPos> next(ServerWorld world, Mine mine, MineArm arm) {
        check(world, mine, mine.arm(0)); // Regra 658: a escada é de todos, de qualquer ramal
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
        ArrayDeque<BlockPos> blocked = BLOCKED.get(mine.id());
        while (blocked != null && !blocked.isEmpty()) {
            BlockPos at = blocked.peekFirst();
            if (diggable(world, mine, at)) {
                return Optional.of(at);
            }
            blocked.removeFirst();
        }
        return Optional.empty();
    }

    /** Confere a escada cavada e a rede aberta desta mina, uma vez a cada {@link #CHECK_TICKS}. */
    static void check(ServerWorld world, Mine mine, MineArm arm) {
        long now = world.getTime();
        Long last = CHECKED.get(mine.id());
        if (last != null && now - last < CHECK_TICKS && now >= last) {
            return;
        }
        CHECKED.put(mine.id(), now);
        MineCeilings.close(world, mine); // Regra 566
        int sealed = MineNetworkKeeper.seal(world, mine); // Regra 659

        Set<ColonyPos> stairFloors = new HashSet<>();
        for (MineShaft stage : mine.graph().previousStages()) {
            stairFloors.addAll(MineGraph.stageFloors(stage));
        }
        MineShaft shaft = arm.shaft();
        Set<ColonyPos> ahead = new HashSet<>(); // Do cursor em diante a rocha é do corte, e não um bloco que surgiu.
        for (int index = 0; index < arm.opened() && !shaft.beyondTheArm(index); index += MineShaft.STAIR_HEADROOM) {
            if (MineStairZone.isStairIndex(shaft, index)) {
                ColonyPos feet = shaft.positionAt(index);
                ColonyPos floor = new ColonyPos(feet.x(), feet.y() - 1, feet.z());
                stairFloors.add(floor);
                if (index >= arm.cut()) {
                    ahead.add(floor);
                }
            }
        }
        Set<ColonyPos> network = MineNetworkKeeper.openedFloors(world, mine);
        Set<ColonyPos> floors = new HashSet<>(stairFloors);
        floors.addAll(network);
        floors.removeAll(mine.plannedCells());

        int filled = 0;
        int walls = 0;
        int cased = 0;
        Set<ColonyPos> passages = MineFlooding.passagesOf(mine);
        ArrayDeque<BlockPos> blocked = new ArrayDeque<>();
        for (ColonyPos floor : floors) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(floor);
            if (!MineRounds.loaded(world, at) || !MineRounds.loaded(world, at.up(MineShaft.STAIR_HEADROOM))) {
                continue;
            }
            BlockState state = world.getBlockState(at);
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                world.setBlockState(at, MineFill.fillAt(world, at));
                filled++;
            }
            for (int height = 1; height <= MineShaft.STAIR_HEADROOM; height++) {
                BlockPos cell = at.up(height);
                BlockState passage = world.getBlockState(cell);
                if (MineRock.isOpenSpace(world, cell, passage)) {
                    if (stairFloors.contains(floor)) {
                        MineShell.Repair repair = MineShell.finishStairWalls(world, cell, passages, SHELL_PER_CHECK - cased);
                        walls += repair.closed();
                        cased += repair.cased(); // Regra 700
                    }
                } else if (!ahead.contains(floor) && MineRock.isDiggableRock(world, mine, cell)) {
                    blocked.add(cell);
                }
            }
        }
        BLOCKED.put(mine.id(), blocked);
        if (filled > 0 || walls > 0 || cased > 0 || sealed > 0 || !blocked.isEmpty()) {
            VillageColonyMod.LOGGER.info("VC_MINE_STAIR_CHECK mine={} floors={} network={} filled={} walls={} cased={} sealed={} blocked={} rule=423,428,659,700",
                    mine.id(), floors.size(), network.size(), filled, walls, cased, sealed, blocked.size());
        }
    }
}
