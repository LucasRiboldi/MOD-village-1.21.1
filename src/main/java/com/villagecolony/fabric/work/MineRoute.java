package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFloor;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Conservação da passagem planejada da mina — Regra 119 e ADR-025. */
final class MineRoute {
    private record Progress(int arm, int index) { }
    private record Layout(Set<ColonyPos> cells, Map<ColonyPos, List<Progress>> floors) { }
    private static final Map<MineShaft, Layout> LAYOUTS = new WeakHashMap<>();
    static {
        ServerMemory.register(MineRoute.class, LAYOUTS::clear);
    }
    private MineRoute() { }

    private static Layout layout(Mine mine) {
        return layoutOf(mine.shaft());
    }

    private static Layout layoutOf(MineShaft shaft) {
        return LAYOUTS.computeIfAbsent(shaft, ignored -> {
            Set<ColonyPos> cells = new java.util.HashSet<>();
            for (int arm = 0; arm < Mine.ARMS; arm++) {
                cells.addAll(armShaft(shaft, arm).plannedCells());
            }
            Map<ColonyPos, List<Progress>> floors = new HashMap<>();
            for (int arm = 0; arm < Mine.ARMS; arm++) {
                MineShaft branch = armShaft(shaft, arm);
                for (int index = 0; !branch.beyondTheArm(index); index++) {
                    ColonyPos feet = branch.positionAt(index);
                    ColonyPos floor = new ColonyPos(feet.x(), feet.y() - 1, feet.z());
                    if (!cells.contains(floor)) {
                        floors.computeIfAbsent(floor, at -> new ArrayList<>()).add(new Progress(arm, index));
                    }
                }
            }
            return new Layout(cells, floors);
        });
    }

    private static MineShaft armShaft(MineShaft shaft, int arm) {
        for (int index = 0; index < arm; index++) {
            shaft = shaft.turned();
        }
        return shaft;
    }

    /** O piso de apoio e o volume do bunker são protegidos mesmo quando contêm minério (Regras 119 e 434). */
    static boolean protects(Mine mine, BlockPos at) {
        ColonyPos cell = MinecraftTypeAdapter.toColonyPos(at);
        return mine.graph().protectsBunker(cell) || mine.graph().stairFloors().contains(cell)
                || layout(mine).floors().containsKey(cell)
                || mine.graph().rounds().stream().anyMatch(round -> round.supports(cell))
                || mine.graph().rampSource().map(source -> layoutOf(source).floors().containsKey(cell)).orElse(false);
    }

    static boolean protects(BlockPos at) {
        return MineReturn.protectsFloor(at)
                || VillageColonyMod.MINES.all().stream().anyMatch(mine -> protects(mine, at));
    }

    /** Um apoio por passagem, próximo do trabalhador, somente em trecho já visitado pelo cursor. */
    static int repairNear(ServerWorld world, Mine mine, BlockPos miner) {
        Layout route = layout(mine);
        for (BlockPos floor : BlockPos.iterate(miner.add(-4, -3, -4), miner.add(4, 1, 4))) {
            ColonyPos cell = MinecraftTypeAdapter.toColonyPos(floor);
            if (mine.graph().stairFloors().contains(cell) && !route.cells().contains(cell)
                    && repairOpenFloor(world, floor, Set.of(MinecraftTypeAdapter.toColonyPos(floor.up())))) {
                return 1;
            }
        }
        for (var entry : route.floors().entrySet()) {
            BlockPos floor = MinecraftTypeAdapter.toBlockPos(entry.getKey());
            if (Math.abs(floor.getX() - miner.getX()) > 4
                    || Math.abs(floor.getZ() - miner.getZ()) > 4
                    || Math.abs(floor.getY() + 1 - miner.getY()) > 2
                    || entry.getValue().stream().noneMatch(p -> mine.arm(p.arm()).cut() > p.index())) {
                continue;
            }
            if (repairOpenFloor(world, floor, route.cells())) {
                return 1;
            }
        }
        return 0;
    }

    private static boolean repairOpenFloor(ServerWorld world, BlockPos floor, Set<ColonyPos> cells) {
        return world.isChunkLoaded(floor) && world.getBlockState(floor).isAir()
                && world.getBlockState(floor.up()).isAir() && world.getBlockState(floor.up(2)).isAir()
                && MineFloor.patch(world, floor.up(), cells);
    }
}
