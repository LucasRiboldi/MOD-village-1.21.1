package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.UUID;

/**
 * A ovelha solta que o pastor acabou de tosquiar volta com ele — Regra 800. Ele já está ao lado dela, e a ovelha que fica
 * solta custa a mesma caminhada na tosquia seguinte.
 */
final class ShepherdBringBack {

    private ShepherdBringBack() {
    }

    /** Começa a coleta desta ovelha, se ela é desgarrada, está na área da coleta e há curral ao alcance. */
    static void afterShearing(ServerWorld world, UUID colonyId, VillagerEntity shepherd, SheepEntity sheep) {
        if (ShepherdWork.isBusyWithTheFlock(shepherd.getUuid())) {
            return;
        }

        VillageColonyMod.COLONIES.find(colonyId)
                .filter(colony -> HerdCandidates.areaOf(colony).contains(sheep.getPos())
                        && HerdCandidates.isCandidate(world, colony, sheep))
                .flatMap(colony -> ShepherdPens.forLooseAnimal(world, colony, sheep, shepherd)
                        .filter(pen -> WayBack.orSetAside(world, colony, shepherd, sheep)))
                .ifPresent(pen -> ShepherdHerding.begin(world, shepherd.getUuid(),
                        new ShepherdHerding.Herd(sheep.getUuid(), pen, world.getTime()), "after_shearing"));
    }
}
