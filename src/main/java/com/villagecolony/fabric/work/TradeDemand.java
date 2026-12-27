package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.ReservationGate;
import com.villagecolony.core.coordination.TaskLoopGuard;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.Capability;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.service.ProfessionRegistry;
import com.villagecolony.fabric.integration.ColonyChests;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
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

    /** Os pedidos que esperam, por capacidade, com o motivo do primeiro de cada uma (Regra 512). */
    private final Map<Capability, String> blocked = new EnumMap<>(Capability.class);

    private TradeDemand() {
    }

    static TradeDemand of(ServerWorld world, UUID colonyId) {
        TradeDemand demand = new TradeDemand();

        for (Task task : VillageColonyMod.TASKS.ofColony(colonyId)) {
            Capability capability = task.requiredCapability();

            if (task.state() != TaskState.AVAILABLE || demand.open.contains(capability)) {
                continue;
            }

            if (OrderGate.crusherCovers(world, colonyId, task)) {
                continue; // a areia que o pedreiro mói não espera ninguém: não é serviço do fundidor (Regra 512)
            }

            if (task.type() == TaskType.COLLECT_WOOL && VillageColonyMod.COLONIES.find(colonyId)
                    .filter(colony -> WoolGate.enough(world, colony, task.targetResource())).isPresent()) {
                continue; // com 256 lãs guardadas o pedido não espera ninguém (Regra 621)
            }

            boolean held = TaskLoopGuard.isHeld(task);

            if (!held && OrderGate.open(world, colonyId, task)) {
                demand.open.add(capability);
            } else if (held || !potAwaitsClay(world, colonyId, task)) {
                demand.blocked.putIfAbsent(capability, task.type() + ":" + task.targetResource() + ":"
                        + (held ? "HELD" : ReservationGate.of(task.type())));
            }
        }

        return demand;
    }

    /** Sem argila para a cadeia do tijolo, o vaso espera e o pedreiro fica livre para repor estoque (Regra 578). */
    private static boolean potAwaitsClay(ServerWorld world, UUID colonyId, Task task) {
        return task.type() == TaskType.CRAFT_STONE_MATERIAL && task.targetResource() == ResourceType.FLOWER_POT
                && VillageColonyMod.COLONIES.find(colonyId).map(colony -> {
                    var chests = ColonyChests.nearestFirst(world, colonyId, colony.center());
                    return ColonyChests.countIn(world, chests, Items.CLAY) == 0
                            && ColonyChests.countIn(world, chests, Items.CLAY_BALL) == 0;
                }).orElse(false);
    }

    Level levelFor(ProfessionType profession) {
        if (open.stream().anyMatch(ProfessionRegistry.of(profession)::canPerform)) {
            return Level.OPEN;
        }

        return blockedOrder(profession).isPresent() ? Level.BLOCKED : Level.NONE;
    }

    /** O pedido do ofício que espera, e a trava que o segura: {@code CRAFT_STONE_MATERIAL:STONE_BRICKS:CRAFT_INPUT} (Regra 512). */
    Optional<String> blockedOrder(ProfessionType profession) {
        return blocked.entrySet().stream().filter(entry -> ProfessionRegistry.of(profession).canPerform(entry.getKey()))
                .map(Map.Entry::getValue).findFirst();
    }
}
