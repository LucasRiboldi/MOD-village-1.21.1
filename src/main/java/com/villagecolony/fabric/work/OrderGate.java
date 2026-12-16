package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.ReservationGate;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.integration.IronRest;
import net.minecraft.server.world.ServerWorld;

import java.util.UUID;

/**
 * Se a trava do pedido está aberta agora, lendo o mundo (ADR-035 §4). Só consulta. A trava da obra prepara a fundação
 * e fica em {@code ColonyCycleRunner.canReserveTask}; aqui ela conta como aberta.
 */
public final class OrderGate {

    private OrderGate() {
    }

    public static boolean open(ServerWorld world, UUID colonyId, Task task) {
        return switch (ReservationGate.of(task.type())) {
            case NONE -> !IronRest.blocks(colonyId, task, world.getTime());
            case EMPTY_SWEEP -> !EmptySweeps.isWaiting(colonyId, task.targetResource(), world.getTime())
                    && !crusherCovers(world, colonyId, task);
            case BUILD_SITE -> true;
            case SMELT_INPUT -> SmeltInput.inChests(world, colonyId, task.targetResource());
            case CRAFT_INPUT -> CraftInput.ready(world, task);
            case WOOL_ON_A_SHEEP -> !EmptySweeps.isWaiting(colonyId, task.targetResource(), world.getTime())
                    && WoolGate.open(world, colonyId, task.targetResource());
        };
    }

    /** Areia da natureza fica parada enquanto o britador dá conta — regra do autor, 2026-10-11. */
    private static boolean crusherCovers(ServerWorld world, UUID colonyId, Task task) {
        return task.type() == TaskType.COLLECT_SURFACE_RESOURCE && task.targetResource() == ResourceType.SAND
                && VillageColonyMod.COLONIES.find(colonyId)
                        .map(colony -> Crusher.covers(world, colony))
                        .orElse(false);
    }
}
