package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.fabric.integration.OreVein;
import net.minecraft.block.BlockState;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Optional;
import java.util.UUID;

/** ADR-080. A segunda frente só enxerga a parede junto a um piso alcançável. */
final class MineProspecting {
    private static final int SEARCH_LIMIT = 96;
    private static final int LOOK_AGAIN = 60;

    private MineProspecting() {
    }

    record Pick(BlockPos ore, BlockPos feet, int rank) {
    }

    static boolean available(ServerWorld world, MinerWork.Job job) {
        return world.isChunkLoaded(job.target) && MineWalk.open(world, job.approach)
                && OreVein.isOre(world.getBlockState(job.target));
    }

    static void advance(ServerWorld world, VillagerEntity miner, MinerWork.Job job) {
        if (job.stall.stuck(world, miner) || job.lease.outOfTime(world, miner, job.target)
                || ++job.stalled >= MinerWork.STALL_LIMIT || !MineWalk.follow(world, miner, job)) {
            MinerHands.release(miner.getUuid(), job);
        }
    }

    static boolean taken(MinerWork.Job job, BlockPos at) {
        return MinerWork.JOBS.values().stream().anyMatch(other -> other != job && MinerWork.isOngoing(other.task)
                && (at.equals(other.target) || at.equals(other.approach)));
    }

    static boolean safe(ServerWorld world, Mine mine, BlockPos ore) {
        if (!world.isChunkLoaded(ore) || !OreVein.isOre(world.getBlockState(ore))
                || world.getBlockEntity(ore) != null || MineWalk.inRoom(mine, ore)
                || !MineRock.isDiggableRock(world, mine, ore) || MineMarks.isUnreachableAround(world, ore)) {
            return false;
        }
        for (Direction face : Direction.values()) {
            BlockPos near = ore.offset(face);
            if (!world.isChunkLoaded(near) || MineWalk.inRoom(mine, near)) {
                return false;
            }
        }
        return !MineFlooding.holdsBackFluid(world, ore) && !MineSettling.looseAbove(world, ore);
    }

    static Optional<Pick> choose(ServerWorld world, Mine mine, VillagerEntity miner, MinerWork.Job job) {
        UUID worker = miner.getUuid();
        if (world.getTime() < job.nextProspect || MineClaims.armAlreadyHeld(mine.id(), worker).isPresent()
                || !MineWalk.inside(mine, miner.getBlockPos())) {
            return Optional.empty();
        }
        var other = MineClaims.otherDiggerIn(mine.id(), worker);
        if (other.isEmpty() || !(world.getEntity(other.get()) instanceof VillagerEntity lead)
                || !lead.isAlive() || lead.isBaby() || !MineWalk.inside(mine, lead.getBlockPos())
                || VillageColonyMod.WORKERS.find(lead.getUuid()).flatMap(found -> found.profession())
                .filter(ProfessionType.MINER::equals).isEmpty()) {
            return Optional.empty();
        }
        job.nextProspect = world.getTime() + LOOK_AGAIN;
        Pick best = null;
        var reachable = MineWalk.reachable(world, mine, miner.getBlockPos(), miner.getBlockPos(), SEARCH_LIMIT);
        for (BlockPos feet : reachable.keySet()) {
            if (MineWalk.inRoom(mine, feet) || taken(job, feet) || lead.getBlockPos().equals(feet)) {
                continue;
            }
            best = beside(world, mine, job, feet, best);
            if (best != null && best.rank() == 0) {
                break;
            }
        }
        return Optional.ofNullable(best);
    }

    private static Pick beside(ServerWorld world, Mine mine, MinerWork.Job job, BlockPos feet, Pick best) {
        for (Direction face : Direction.Type.HORIZONTAL) {
            for (int y = 0; y <= 1; y++) {
                BlockPos ore = feet.offset(face).up(y);
                if (!world.isChunkLoaded(ore) || !OreVein.isOre(world.getBlockState(ore))) {
                    continue;
                }
                int rank = rank(job.wanted, world.getBlockState(ore));
                if (best != null && rank >= best.rank()) {
                    continue;
                }
                if (!taken(job, ore) && safe(world, mine, ore)) {
                    best = new Pick(ore, feet, rank);
                }
            }
        }
        return best;
    }

    private static int rank(ResourceType wanted, BlockState state) {
        if ((wanted == ResourceType.RAW_IRON && state.isIn(BlockTags.IRON_ORES))
                || (wanted == ResourceType.COAL && state.isIn(BlockTags.COAL_ORES))) {
            return 0;
        }
        if (state.isIn(BlockTags.DIAMOND_ORES) || state.isIn(BlockTags.EMERALD_ORES)) {
            return 1;
        }
        return OreVein.isTreasure(state) ? 2 + OreVein.priorityOf(state) : 20;
    }
}
