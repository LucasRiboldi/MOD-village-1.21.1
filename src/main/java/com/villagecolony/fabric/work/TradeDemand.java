package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.TaskLoopGuard;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.type.Capability;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.service.ProfessionRegistry;
import net.minecraft.server.world.ServerWorld;

import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * O serviço que existe para quem está livre (Regra 487, DEC-103a). O pedido na mão de um colega não conta. O pedido na
 * fila que espera material conta à parte: o ofício está bloqueado, e não sem demanda, e continua na Regra 51.
 */
final class TradeDemand {

    enum Level {
        /** Nada na fila deste ofício. */
        NONE,
        /** Só há pedido esperando material ou descanso. */
        BLOCKED,
        /** Há pedido que ele podia estar fazendo. */
        OPEN
    }

    private final Set<Capability> open = EnumSet.noneOf(Capability.class);

    private final Set<Capability> blocked = EnumSet.noneOf(Capability.class);

    private TradeDemand() {
    }

    static TradeDemand of(ServerWorld world, UUID colonyId) {
        TradeDemand demand = new TradeDemand();

        for (Task task : VillageColonyMod.TASKS.ofColony(colonyId)) {
            Capability capability = task.requiredCapability();

            if (task.state() != TaskState.AVAILABLE || demand.open.contains(capability)) {
                continue;
            }

            boolean ready = !TaskLoopGuard.isHeld(task) && OrderGate.open(world, colonyId, task);

            (ready ? demand.open : demand.blocked).add(capability);
        }

        return demand;
    }

    Level levelFor(ProfessionType profession) {
        if (open.stream().anyMatch(ProfessionRegistry.of(profession)::canPerform)) {
            return Level.OPEN;
        }

        return blocked.stream().anyMatch(ProfessionRegistry.of(profession)::canPerform) ? Level.BLOCKED : Level.NONE;
    }
}
