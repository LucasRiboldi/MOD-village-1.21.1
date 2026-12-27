package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.VillageFoundation;
import net.minecraft.block.BedBlock;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.poi.PointOfInterest;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.Comparator;
import java.util.Optional;

/**
 * O dia de folga do mineiro — Regra 435, ADR-077: ele não trabalha ({@code WorkHours.isWorkTime}), troca a cama do
 * bunker por uma cama livre da superfície e sobe; vai à reunião (`EveningGathering`) e dorme lá em cima. No dia
 * seguinte desce para trabalhar e, dentro da mina, volta a se vincular ao bunker ({@link MineBunkers#bind}). Sem cama
 * livre lá em cima, fica com a do bunker. A folga manda nele até a hora de dormir (Regra 609): quem já está em cima
 * segue daí em diante a rotina normal da noite.
 */
final class MinerDayOff {

    private static final double SPEED = 0.6;

    private MinerDayOff() {
    }

    /** Uma passagem do mineiro de folga: cama de cima e, se ainda está na mina, a caminhada até ela. */
    static void goUp(ServerWorld world, Mine mine, VillagerEntity miner, int mouthY) {
        if (WorkClock.isRestTime(world.getTimeOfDay()) && miner.getBlockY() > mouthY - MineBunkers.INSIDE) {
            return;
        }
        Optional<BlockPos> home = BedChoice.homeOf(world, miner);
        if (home.isEmpty() || home.filter(MineBunkers::isBunkerBed).isPresent()) {
            Optional<BlockPos> bed = surfaceBed(world, miner);
            if (bed.isPresent() && VillageFoundation.giveHome(world, miner, bed.get())) {
                home = bed;
                VillageColonyMod.LOGGER.info("VC_MINER_DAY_OFF miner={} bed={} rule=435",
                        miner.getUuid().toString().substring(0, 8), bed.get().toShortString());
            }
        }
        BlockPos here = miner.getBlockPos();
        boolean circle = mine.shaft().isCircle() && here.getY() < mouthY && MineWalk.inside(mine, here);
        if (miner.getNavigation().isFollowingPath() || (!circle && here.getY() > mouthY - MineBunkers.INSIDE)) {
            return;
        }
        if (circle) {
            var route = MineEntrance.route(world, mine.colonyId(), mine);
            var leg = MineCircleLegs.up(world, mine, route, here);
            if (leg.isPresent() && miner.getNavigation().startMovingTo(leg.get().getX() + 0.5, leg.get().getY(),
                    leg.get().getZ() + 0.5, SPEED)) {
                return;
            }
        }
        BlockPos target = home.filter(pos -> !MineBunkers.isBunkerBed(pos))
                .orElse(MinecraftTypeAdapter.toBlockPos(MineEntrance.surfaceOf(world, mine.colonyId(), mine)));
        Path path = pathTo(miner, target);
        if (path != null) {
            miner.getNavigation().startMovingAlong(path, SPEED);
        }
    }

    /** A cama livre da superfície mais perto do mineiro: dentro da caixa da vila, na faixa das camas, fora de bunker. */
    static Optional<BlockPos> surfaceBed(ServerWorld world, VillagerEntity miner) {
        Optional<VillageBounds> box = VillageColonyMod.WORKERS.find(miner.getUuid()).map(Worker::colonyId)
                .flatMap(VillageColonyMod.COLONIES::find).flatMap(Colony::bounds);
        if (box.isEmpty()) {
            return Optional.empty();
        }
        VillageBounds bounds = box.get();
        BlockPos middle = new BlockPos((bounds.minX() + bounds.maxX()) / 2, (bounds.minY() + bounds.maxY()) / 2,
                (bounds.minZ() + bounds.maxZ()) / 2);
        int radius = (int) Math.ceil(Math.hypot(bounds.maxX() - bounds.minX(), bounds.maxZ() - bounds.minZ()) / 2) + 1;
        return world.getPointOfInterestStorage()
                .getInCircle(type -> type.matchesKey(PointOfInterestTypes.HOME), middle, radius,
                        PointOfInterestStorage.OccupationStatus.HAS_SPACE)
                .map(PointOfInterest::getPos)
                .filter(pos -> pos.getX() >= bounds.minX() && pos.getX() <= bounds.maxX()
                        && pos.getZ() >= bounds.minZ() && pos.getZ() <= bounds.maxZ() && bounds.holdsBedAt(pos.getY()))
                .filter(pos -> !MineBunkers.isBunkerBed(pos))
                .filter(world::isChunkLoaded)
                .filter(pos -> world.getBlockState(pos).getBlock() instanceof BedBlock)
                .min(Comparator.comparingDouble(pos -> pos.getSquaredDistance(miner.getBlockPos())));
    }

    /** O caminho longo da mina até lá em cima, com o alcance da volta para casa ({@link NightHome}). */
    private static Path pathTo(VillagerEntity miner, BlockPos target) {
        EntityAttributeInstance follow = miner.getAttributeInstance(EntityAttributes.GENERIC_FOLLOW_RANGE);
        double usual = follow == null ? 0 : follow.getBaseValue();
        try {
            if (follow != null) {
                follow.setBaseValue(Math.max(usual, NightHome.HOME_RANGE));
            }
            miner.getNavigation().setRangeMultiplier(NightHome.NODE_MULTIPLIER);
            return miner.getNavigation().findPathTo(target, 1);
        } finally {
            if (follow != null) {
                follow.setBaseValue(usual);
            }
            miner.getNavigation().resetRangeMultiplier();
        }
    }
}
