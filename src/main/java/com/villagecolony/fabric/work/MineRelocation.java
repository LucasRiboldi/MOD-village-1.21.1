package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Regra 580, ADR-089. A mudança guarda a escada que ainda pode ter mineiros dentro. */
final class MineRelocation {
    private static final int RAMP_LEG = 6;

    private MineRelocation() {
    }

    static Mine move(ServerWorld world, Mine mine, MineShaft next) {
        Mine fresh = replaceLayout(world, mine, next);
        MineEntrance.opened(fresh.id(), fresh.entry());
        return fresh;
    }

    static Mine replaceLayout(ServerWorld world, Mine mine, MineShaft next) {
        List<BlockPos> route = oldExit(world, mine);
        return VillageColonyMod.MINES.replace(mine, next,
                route.stream().map(MinecraftTypeAdapter::toColonyPos).toList());
    }

    private static List<BlockPos> oldExit(ServerWorld world, Mine mine) {
        MineShaft shaft = mine.shaft();
        if (shaft.isRamp()) {
            BlockPos opening = rampStep(shaft, shaft.ascent());
            if (MineWalk.open(world, opening) && world.isSkyVisible(opening)) {
                List<BlockPos> route = new ArrayList<>();
                route.add(opening);
                for (int step = shaft.ascent() - RAMP_LEG; step > 0; step -= RAMP_LEG) {
                    route.add(rampStep(shaft, step).down());
                }
                return route;
            }
        }

        List<BlockPos> route = new ArrayList<>(MineEntrance.route(world, mine.id(), mine));
        ColonyPos mouth = MineEntrance.rememberedMouth(mine.id())
                .orElseGet(() -> MineEntrance.surfaceOf(world, mine.id(), mine));
        route.set(0, MinecraftTypeAdapter.toBlockPos(mouth));
        return route;
    }

    private static BlockPos rampStep(MineShaft shaft, int step) {
        return MinecraftTypeAdapter.toBlockPos(shaft.positionAt((step - 1) * MineShaft.STAIR_STEP_BLOCKS));
    }

    static boolean guide(ServerWorld world, VillagerEntity miner, UUID colonyId) {
        BlockPos here = miner.getBlockPos();
        List<Mine> active = VillageColonyMod.MINES.inColony(colonyId);
        if (active.stream().noneMatch(mine -> !mine.retired().isEmpty())
                || active.stream().anyMatch(mine -> MineWalk.inside(mine, here))) {
            return false;
        }
        for (Mine mine : active) {
            for (Mine.Retired site : mine.retired().reversed()) {
                boolean onOldStair = MineWalk.inside(site.layout(), here)
                        || MineWalk.inside(site.layout(), here.down());
                BlockPos mouth = MinecraftTypeAdapter.toBlockPos(site.exitRoute().getFirst());
                if (!onOldStair || (here.getY() >= mouth.getY() && here.isWithinDistance(mouth, 2))) {
                    continue;
                }
                // Regra 580. Entre degraus o ponto central pode ficar fora do piso que já sustenta o aldeão.
                if (!miner.isOnGround() || !MineWalk.open(world, here)) {
                    return true;
                }
                List<BlockPos> route = site.exitRoute().stream().map(MinecraftTypeAdapter::toBlockPos).toList();
                Optional<BlockPos> next = MineCircleLegs.up(world, site.layout(), route, here);
                if (next.isPresent()) {
                    WorkTargets.set(miner.getUuid(), next.get(), 0);
                    return true;
                }
            }
        }
        return false;
    }
}
