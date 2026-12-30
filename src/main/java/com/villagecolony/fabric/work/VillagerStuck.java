package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkRest;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.ActiveArea;
import com.villagecolony.fabric.integration.VillageFocus;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Uma amostra por segundo, no expediente e fora dele (Regra 577, ADR-088). */
final class VillagerStuck {
    private static final long SAMPLE_EVERY = 20;
    private static final long OBSERVE_AFTER = 200;
    private static final long REROUTE_AFTER = 240;
    private static final long RETRY_FOR = 120;
    private static final int RADIUS = 2;

    /** Quantas amostras seguidas no telhado antes de o morador descer (Regra 793). */
    static final int ROOF_SAMPLES = 10;

    private static final Map<UUID, Integer> ROOFED = new HashMap<>();
    private static final Map<UUID, Watch> WATCHES = new HashMap<>();
    private static final Set<UUID> PROGRESS = new HashSet<>();

    static {
        ServerMemory.register(VillagerStuck.class, () -> {
            WATCHES.clear();
            ROOFED.clear();
            PROGRESS.clear();
        });
    }

    private VillagerStuck() {
    }

    private static final class Watch {
        BlockPos anchor;
        BlockPos last;
        long since;
        long sampledAt = Long.MIN_VALUE;
        long movedOrWorkedAt = Long.MIN_VALUE;
        long lastStepAt = Long.MIN_VALUE;
        long retriedAt = Long.MIN_VALUE;
        BlockPos retriedTarget;
        boolean tookStep;
        boolean returned;
        boolean reported;

        void restart(BlockPos here, long now) {
            anchor = here;
            last = here;
            since = now;
            lastStepAt = Long.MIN_VALUE;
            retriedAt = Long.MIN_VALUE;
            retriedTarget = null;
            tookStep = false;
            returned = false;
            reported = false;
        }
    }

    static void progressed(UUID worker) {
        PROGRESS.add(worker);
    }

    /** O dono precisa estar se deslocando de verdade ou produzindo, além de ter a reserva do ramal. */
    static boolean advancing(UUID worker, long now) {
        Watch watch = WATCHES.get(worker);
        return PROGRESS.contains(worker) || (watch != null && watch.movedOrWorkedAt >= now - OBSERVE_AFTER);
    }

    static void sample(ServerWorld world, Worker worker, VillagerEntity villager) {
        UUID id = worker.villagerId();
        BlockPos here = villager.getBlockPos();
        long now = world.getTime();
        boolean worked = PROGRESS.contains(id);
        if (leavesTheRoof(world, worker, villager)) {
            WATCHES.remove(id);
            return;
        }
        if (villager.isSleeping() || !ActiveArea.covers(world, here) || !VillageFocus.isWorking(world, worker.colonyId())
                || EveningGathering.isAtMeeting(world, villager, worker) || MineClaims.waitingForAdvancingBranch(id, now)) {
            WATCHES.remove(id);
            return;
        }

        Watch watch = WATCHES.computeIfAbsent(id, ignored -> new Watch());
        boolean contiguous = watch.sampledAt == now - SAMPLE_EVERY;
        watch.sampledAt = now;
        if (!contiguous || worked || here.getSquaredDistance(watch.anchor) > RADIUS * RADIUS) {
            if (worked || contiguous) {
                watch.movedOrWorkedAt = now;
            }
            watch.restart(here, now);
            return;
        }

        if (!here.equals(watch.last)) {
            watch.returned |= watch.tookStep && here.equals(watch.anchor);
            watch.tookStep = true;
            watch.last = here;
            watch.lastStepAt = now;
        }
        if (watch.lastStepAt < now - 2 * SAMPLE_EVERY && !tryingToMove(world, villager, id)) {
            watch.restart(here, now);
            return;
        }
        if (!watch.reported && now - watch.since >= OBSERVE_AFTER
                && (watch.returned || tryingToMove(world, villager, id))) {
            watch.reported = true;
            report(worker, here, now - watch.since, "observed", null);
        }
        if (watch.reported && now - watch.since >= REROUTE_AFTER
                && worker.profession().orElse(null) == ProfessionType.MINER) {
            recoverMiner(world, worker, villager, here, watch, now);
        }
    }

    /** O morador sem ofício que fica no alto de uma construção, a céu aberto, desce ao chão (Regra 793). */
    private static boolean leavesTheRoof(ServerWorld world, Worker worker, VillagerEntity villager) {
        UUID id = worker.villagerId();
        BlockPos here = villager.getBlockPos();

        if (worker.profession().isPresent() || villager.isSleeping()
                || world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, here.getX(), here.getZ()) > here.getY()
                || !RoofDescent.onARoof(world, here)) {
            ROOFED.remove(id);
            return false;
        }

        return ROOFED.merge(id, 1, Integer::sum) >= ROOF_SAMPLES && RoofDescent.check(world, villager);
    }

    private static void recoverMiner(ServerWorld world, Worker worker, VillagerEntity miner,
                                     BlockPos here, Watch watch, long now) {
        UUID id = worker.villagerId();
        MinerWork.Job job = MinerWork.JOBS.get(id);
        if (job == null || !MinerWork.isOngoing(job.task) || job.target == null
                || job.settling != 0 || job.detour != null || job.stepDown != null
                || WorkTargets.of(id).isEmpty() || !WorkHours.isWorkTime(world, miner) || MineRefuge.threatened(miner)
                || watch.retriedAt > now - RETRY_FOR) {
            return;
        }

        BlockPos target = job.target;
        watch.retriedAt = now;
        WorkRest.release(miner);
        miner.getBrain().forget(MemoryModuleType.PATH);
        MinerDirectPath.forget(id);
        MineApproachPath.forget(id);
        if (!target.equals(watch.retriedTarget)) {
            watch.retriedTarget = target;
            report(worker, here, now - watch.since, "reroute", target);
            return;
        }

        if (job.progress > 0) {
            world.setBlockBreakingInfo(miner.getId(), target, -1);
        }
        MineMarks.refuse(world, target);
        MinerHands.release(id, job);
        watch.retriedTarget = null;
        report(worker, here, now - watch.since, "target_wait", target);
    }

    private static boolean tryingToMove(ServerWorld world, VillagerEntity villager, UUID id) {
        return StrandedWorkers.isStranded(id) || villager.getNavigation().isFollowingPath()
                || villager.getBrain().hasMemoryModule(MemoryModuleType.WALK_TARGET)
                || (WorkTargets.of(id).isPresent() && WorkHours.isWorkTime(world, villager));
    }

    private static void report(Worker worker, BlockPos here, long elapsed, String step, BlockPos target) {
        VillageColonyMod.LOGGER.info("VC_STUCK colony={} villager={} profession={} pos={} ticks={} step={} target={}",
                worker.colonyId(), worker.villagerId(), worker.profession().map(Enum::name).orElse("NONE"),
                here.toShortString().replace(" ", ""), elapsed, step,
                target == null ? "-" : target.toShortString().replace(" ", ""));
    }

    static void endSample(long now) {
        PROGRESS.clear();
        WATCHES.values().removeIf(watch -> watch.sampledAt != now);
    }
}
