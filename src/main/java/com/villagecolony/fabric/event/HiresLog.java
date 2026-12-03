package com.villagecolony.fabric.event;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.service.HiringGaps;
import com.villagecolony.core.worker.service.ProfessionAssigner;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Uma linha {@code VC_HIRED} por aldeão que ganhou ofício do mod — Regra 401: quem, qual ofício, o ofício Vanilla que ele
 * tinha, e se a vaga era da primeira leva (os ofícios da {@link ProfessionAssigner#GROWTH_ORDER} que faltavam) ou do
 * crescimento da vila.
 */
final class HiresLog {

    private HiresLog() {
    }

    /** Escreve as linhas e devolve quem ganhou qual ofício. */
    static Map<UUID, ProfessionType> log(ServerWorld world, Colony colony, Map<UUID, Optional<ProfessionType>> before,
                                         int adults, int employable) {
        Map<UUID, ProfessionType> hired = HiringGaps.hired(before, VillageColonyMod.WORKERS.ofColony(colony.id()));
        long held = before.values().stream().filter(Optional::isPresent).count();

        hired.forEach((id, trade) -> {
            String was = world.getEntity(id) instanceof VillagerEntity villager
                    ? Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().getProfession()).getPath() : "?";
            String reason = held < ProfessionAssigner.GROWTH_ORDER.size() ? "first_batch" : "vacancy";

            VillageColonyMod.LOGGER.info(
                    "VC_HIRED version=1 colony={} worker={} trade={} was={} reason={} adults={} employable={} rule=401",
                    colony.id().toString().substring(0, 8), id.toString().substring(0, 8), trade, was, reason, adults,
                    employable);
        });

        return hired;
    }
}
