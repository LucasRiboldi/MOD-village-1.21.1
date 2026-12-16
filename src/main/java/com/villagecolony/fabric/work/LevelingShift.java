package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Regra 481: quem ficou sem serviço pode assumir o nivelamento por pelo menos doze minutos; no turno, ele também devolve ao
 * solo o caminho fora da linha, antes de nivelar (Regra 495).
 */
public final class LevelingShift {
    static final int IDLE_BEFORE_SHIFT = 2 * 60 * 20;
    static final int MINIMUM_SHIFT = 12 * 60 * 20;
    private static final String SHIFT_TAG = "vc_leveling_until_";
    private static final Map<UUID, Idle> IDLE = new HashMap<>();

    static {
        ServerMemory.register(LevelingShift.class, IDLE::clear);
    }

    private record Idle(long since, long last) {
    }

    private LevelingShift() {
    }

    public static boolean isActive(ServerWorld world, VillagerEntity worker) {
        return isActive(worker, world.getTime());
    }

    static boolean isActive(VillagerEntity worker, long now) {
        String tag = shiftTag(worker);
        return tag != null && now < deadline(tag);
    }

    static void observe(ServerWorld world, Worker worker, VillagerEntity villager, WorkTime.State state) {
        UUID id = villager.getUuid();
        if ((state != WorkTime.State.IDLE && state != WorkTime.State.WAIT) || worker.profession().isEmpty()
                || GroundKeeper.isKeeper(worker) || !IdleWorkers.isFree(world, villager, null)
                || WorkTargets.of(id).isPresent()) {
            IDLE.remove(id);
            return;
        }
        long now = world.getTime();
        IDLE.compute(id, (ignored, old) -> new Idle(old != null && now - old.last() <= 20 ? old.since() : now, now));
    }

    static void pass(ServerWorld world, Colony colony, VillagerEntity villager, boolean full) {
        UUID id = villager.getUuid();
        long now = world.getTime();
        String tag = shiftTag(villager);
        if (tag != null && now >= deadline(tag)) {
            villager.removeCommandTag(tag);
            GradeWork.release(colony.id(), id);
            PathTrim.release(colony.id(), id);
            VillageColonyMod.LOGGER.info("VC_LEVEL_SHIFT colony={} worker={} event=END rule=481", colony.id(), id);
            return;
        }
        if (!IdleWorkers.isFree(world, villager, IdleWorkers.Help.LEVELING)) {
            if (tag != null) {
                GradeWork.release(colony.id(), id);
                PathTrim.release(colony.id(), id);
            }
            return;
        }
        if (tag == null) {
            Idle idle = IDLE.get(id);
            if (!full || idle == null || now - idle.last() > 20 || now - idle.since() < IDLE_BEFORE_SHIFT
                    || WorkTargets.of(id).isPresent() || (!GradeWork.hasPending(world, colony.id()) && !PathTrim.hasPending(world, colony))) return;
        } else if (!full && !GradeWork.arrived(world, colony.id(), villager) && !PathTrim.arrived(colony.id(), villager)) {
            return;
        }

        int result = GradeWork.targetOf(colony.id(), id).isPresent() ? 0 : PathTrim.work(world, colony, villager);
        if (result > 0) {
            ActionJournal.action(id, "LEVELLED", "minecraft:grass_block", result, villager.getBlockPos(), "the path beside the line");
        }
        if (result == 0) {
            result = GradeWork.walk(world, colony, villager);
        }
        if (result == 0) return;
        if (tag == null) {
            long until = begin(villager, now);
            IDLE.remove(id);
            VillageColonyMod.LOGGER.info("VC_LEVEL_SHIFT colony={} worker={} event=START until={} rule=481",
                    colony.id(), id, until);
        }
        if (result > 0) {
            villager.swingHand(Hand.MAIN_HAND);
            WorkTime.groundWork(id, now);
        }
    }

    static long begin(VillagerEntity villager, long now) {
        long until = now + MINIMUM_SHIFT;
        villager.addCommandTag(SHIFT_TAG + until);
        return until;
    }

    private static String shiftTag(VillagerEntity villager) {
        return villager.getCommandTags().stream().filter(tag -> tag.startsWith(SHIFT_TAG)).findFirst().orElse(null);
    }

    private static long deadline(String tag) {
        try {
            return Long.parseLong(tag, SHIFT_TAG.length(), tag.length(), 10);
        } catch (NumberFormatException invalid) {
            return Long.MIN_VALUE;
        }
    }
}
