package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.fabric.integration.BedExit;
import com.villagecolony.fabric.integration.VillageFoundation;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** O dono de uma cama de que um adulto não sai a pé fica sem ela, e procura outra (Regra 779, {@link BedExit}). */
final class SealedBeds {

    private SealedBeds() {
    }

    /** Quem tem uma cama sem saída nesta colônia fica sem ela; quem está dormindo, na passada seguinte. */
    static int release(ServerWorld world, Colony colony) {
        int released = 0;

        for (var worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            if (!(world.getEntity(worker.villagerId()) instanceof VillagerEntity villager) || villager.isSleeping()) {
                continue;
            }

            BlockPos bed = BedTeleport.bedOf(world, villager).orElse(null);

            if (bed == null || BedExit.isOpen(world, bed)) {
                continue;
            }

            VillageFoundation.leaveHome(world, villager);
            released++;
            VillageColonyMod.LOGGER.info("VC_SEALED_BED bed={} event=OWNER_LEFT villager={} child={} rule=779", bed.toShortString(),
                    villager.getUuid().toString().substring(0, 8), villager.isBaby());

            com.google.gson.JsonObject left = new com.google.gson.JsonObject();
            left.addProperty("villager", villager.getUuid().toString().substring(0, 8));
            left.addProperty("bed", bed.toShortString());
            VillageDiary.event(colony.id(), "sealed_bed", left);
        }

        return released;
    }
}
