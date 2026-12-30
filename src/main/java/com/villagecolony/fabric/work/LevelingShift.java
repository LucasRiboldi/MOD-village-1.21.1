package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Regras 481 e 625: quem ficou trinta segundos sem pedido assume o nivelamento por até doze minutos; o pedido do ofício dele
 * vem antes, e o turno continua quando ele termina (Regra 763). O adulto sem ofício é morador, e não entra (Regra 788). O caminho sem o grafo por cima
 * não entra no turno: só o Zelador o troca (Regra 514).
 */
public final class LevelingShift {
    static final int IDLE_BEFORE_SHIFT = 30 * 20;
    static final int MINIMUM_SHIFT = 12 * 60 * 20;
    /** O pedido que acaba neste tempo não zera a espera de {@value #IDLE_BEFORE_SHIFT} tiques (Regra 763). */
    static final int SHORT_ORDER = 200;
    /** Quantos ajudam no chão ao mesmo tempo, por vila, além do Zelador (Regra 778). */
    static final int MOST_HELPERS = 4;
    /** Por quanto tempo descansa quem perguntou e não tinha coluna para ele, em tiques (Regra 778). */
    static final int REST = 600;
    private static final Map<UUID, Long> RESTING = new HashMap<>();
    private static final String SHIFT_TAG = "vc_leveling_until_";
    private static final Map<UUID, Idle> IDLE = new HashMap<>();

    static {
        ServerMemory.register(LevelingShift.class, () -> {
            IDLE.clear();
            RESTING.clear();
        });
    }

    /** Quanto tempo ele já ficou parado, e quando foi visto parado pela última vez. */
    private record Idle(long waited, long last) {
    }

    private LevelingShift() {
    }

    public static boolean isActive(ServerWorld world, VillagerEntity worker) {
        return isActive(worker, world.getTime());
    }

    static boolean isActive(VillagerEntity worker, long now) {
        String tag = shiftTag(worker);
        return tag != null && now < deadline(tag) && VillageColonyMod.TASKS.assignedTo(worker.getUuid()).isEmpty();
    }

    static void observe(ServerWorld world, Worker worker, VillagerEntity villager, WorkTime.State state) {
        UUID id = villager.getUuid();
        if ((state != WorkTime.State.IDLE && state != WorkTime.State.WAIT) || villager.isBaby()
                || GroundKeeper.isKeeper(worker) || worker.profession().isEmpty() || !IdleWorkers.isFree(world, villager, null)
                || WorkTargets.of(id).isPresent()) {
            return; // o que dura mais que o pedido rápido recomeça a espera em idleAt
        }
        idleAt(id, world.getTime());
    }

    /** Mais uma amostra dele parado: a ocupação de até {@value #SHORT_ORDER} tiques no meio não conta, nem zera (Regra 763). */
    static void idleAt(UUID id, long now) {
        IDLE.compute(id, (ignored, old) -> {
            long gap = old == null ? Long.MAX_VALUE : now - old.last();

            return new Idle(gap > SHORT_ORDER + 20L ? 0 : old.waited() + (gap <= 20 ? gap : 0), now);
        });
    }

    static long idleFor(UUID id) {
        Idle idle = IDLE.get(id);
        return idle == null ? 0 : idle.waited();
    }

    static void pass(ServerWorld world, Colony colony, VillagerEntity villager, boolean full) {
        UUID id = villager.getUuid();
        long now = world.getTime();
        String tag = shiftTag(villager);
        boolean ordered = !VillageColonyMod.TASKS.assignedTo(id).isEmpty();
        if (tag != null && now >= deadline(tag)) {
            villager.removeCommandTag(tag);
            GradeWork.release(colony.id(), id);
            VillageColonyMod.LOGGER.info("VC_LEVEL_SHIFT colony={} worker={} event=END reason=time rule=481", colony.id(), id);
            return;
        }
        if (tag != null && ordered) {
            GradeWork.release(colony.id(), id); // o pedido vem antes; o turno continua depois dele (Regra 763)
            return;
        }
        if (!IdleWorkers.isFree(world, villager, IdleWorkers.Help.LEVELING)) {
            if (tag != null) {
                GradeWork.release(colony.id(), id);
            }
            return;
        }
        if (tag == null) {
            if (isDownTheMine(world, colony.id(), villager.getBlockPos())) {
                return;
            }
            Idle idle = IDLE.get(id);
            if (!full || idle == null || now - idle.last() > 20 || idle.waited() < IDLE_BEFORE_SHIFT
                    || WorkTargets.of(id).isPresent() || rests(id, now) || !GradeWork.hasPending(world, colony.id())
                    || helpers(world, colony.id(), now) >= MOST_HELPERS) return;
        } else if (!full && !GradeWork.arrived(world, colony.id(), villager) && !GradeWork.endedTheLeg(colony.id(), villager)) {
            return;
        }

        boolean had = GradeWork.targetOf(colony.id(), id).isPresent();
        if (!had && rests(id, now)) return;
        int result = GradeWork.walk(world, colony, villager, full ? GroundKeeper.EVERY : GroundKeeper.ARRIVAL);
        if (result == 0) {
            if (!had) RESTING.put(id, now + REST);
            return;
        }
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

    /** Se ele perguntou há pouco e não havia coluna para ele; o relógio que voltou não segura ninguém. */
    static boolean rests(UUID id, long now) {
        long until = RESTING.getOrDefault(id, Long.MIN_VALUE);
        return now < until && until <= now + REST;
    }

    /** Quantos desta vila estão no turno agora, mesmo os que largaram o chão por um pedido e voltam a ele. */
    private static long helpers(ServerWorld world, UUID colonyId, long now) {
        return VillageColonyMod.WORKERS.ofColony(colonyId).stream()
                .filter(worker -> world.getEntity(worker.villagerId()) instanceof VillagerEntity villager
                        && Optional.ofNullable(shiftTag(villager)).filter(tag -> now < deadline(tag)).isPresent())
                .count();
    }

    /** Se este lugar fica dentro de uma mina da colônia, ou na caverna embaixo dela (Regra 683). */
    static boolean isDownTheMine(ServerWorld world, UUID colonyId, BlockPos at) {
        return VillageColonyMod.MINES.inColony(colonyId).stream()
                .anyMatch(mine -> MineWalk.inside(mine, at) || MineWalk.isLost(world, mine, at));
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
