package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A fornada da reserva toma o tempo dela — Regra 817. O fundidor sem tarefa guarda a fornada ({@link SmelterAdvance}) e
 * trabalha nela na forja, no mesmo passo das peças pedidas; uma tarefa nova o tira dali.
 */
final class ReserveShift {

    /** Peças da última fornada em que cada fundidor ainda trabalha, e os tiques da peça em curso. */
    private static final Map<UUID, int[]> LEFT = new HashMap<>();

    static {
        ServerMemory.register(ReserveShift.class, LEFT::clear);
    }

    private ReserveShift() {
    }

    static void begin(UUID workerId, int pieces) {
        SmelterForge.start(workerId);
        LEFT.put(workerId, new int[] {pieces, 0});
    }

    static boolean isWorking(UUID workerId) {
        return LEFT.containsKey(workerId);
    }

    static void tick(ServerWorld world) {
        LEFT.entrySet().removeIf(entry -> !keepsWorking(world, entry.getKey(), entry.getValue()));
    }

    private static boolean keepsWorking(ServerWorld world, UUID workerId, int[] shift) {
        if (!VillageColonyMod.TASKS.assignedTo(workerId).isEmpty()
                || !(world.getEntity(workerId) instanceof VillagerEntity smelter) || !WorkHours.isWorkTime(world, smelter)) {
            return false;
        }

        boolean here = VillageColonyMod.STORAGES.of(workerId).map(WorkerStorage::chestPosition)
                .map(near -> SmelterForge.atForge(world, workerId, MinecraftTypeAdapter.toBlockPos(near)))
                .orElse(true);

        if (!here || ++shift[1] < SmelterWork.TICKS_PER_PIECE) {
            return true;
        }

        shift[1] = 0;
        smelter.swingHand(Hand.MAIN_HAND);
        WorkTime.produced(workerId, world.getTime());

        if (--shift[0] > 0) {
            return true;
        }

        WorkTargets.clear(workerId);

        return false;
    }
}
