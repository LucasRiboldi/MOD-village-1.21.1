package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.service.ProfessionDemand;
import net.minecraft.server.world.ServerWorld;

import java.util.EnumSet;
import java.util.Set;

/**
 * A fila de pedidos que abre vaga nova — Regra 626. A colônia abre um pedido de madeira por lenhador, então o único
 * lenhador ocupado nunca deixa pedido em aberto: com a obra à espera de madeira, ele ocupado já é fila (Regra 695).
 */
public final class HiringQueue {

    private HiringQueue() {
    }

    /** Mede a fila e a entrega à contratação ({@link ProfessionDemand#setQueue}). */
    public static void measure(ServerWorld world, Colony colony) {
        ProfessionDemand.setQueue(colony.id(), of(world, colony));
    }

    /** Os ofícios com todos ocupados e pedido em aberto que se pode fazer agora, ou a obra à espera de madeira. */
    static Set<ProfessionType> of(ServerWorld world, Colony colony) {
        Set<ProfessionType> queued = EnumSet.copyOf(ProfessionDemand.BY_QUEUE);

        VillageColonyMod.WORKERS.ofColony(colony.id()).stream()
                .filter(worker -> VillageColonyMod.TASKS.assignedTo(worker.villagerId()).isEmpty())
                .forEach(worker -> worker.profession().ifPresent(queued::remove));

        if (!queued.isEmpty()) {
            TradeDemand demand = TradeDemand.of(world, colony.id());
            boolean buildWaitsForWood = ProfessionDemand.of(colony.id()).contains(ProfessionType.LUMBERJACK);
            queued.removeIf(trade -> demand.levelFor(trade) != TradeDemand.Level.OPEN
                    && !(trade == ProfessionType.LUMBERJACK && buildWaitsForWood));
        }

        return queued;
    }
}
