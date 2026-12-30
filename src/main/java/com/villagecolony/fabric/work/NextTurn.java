package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.List;

/**
 * As plantas da vez que vem depois da obra em curso — Regra 807, ADR-113: a mesma fila de {@link HousePlans#plansForNext},
 * com esta obra já contada como pronta e com as camas dela. Sem isso, a escolha durante o curral pedia outro curral, e a vila
 * limpava o lote de uma obra que não vinha.
 */
final class NextTurn {

    private NextTurn() {
    }

    static List<Blueprint> after(ServerWorld world, Colony colony, ConstructionProject project) {
        List<Building> buildings = new ArrayList<>(VillageColonyMod.BUILDINGS.ofColony(colony.id()));
        Building done = Building.of(project, true);

        // O reparo refaz uma construção que já está no registro.
        buildings.removeIf(known -> known.blueprint().equals(done.blueprint()) && known.min().equals(done.min()));
        buildings.add(done);

        return HousePlans.plansForNext(world, colony, buildings, colony.observedBeds() + bedsOf(project.blueprint()));
    }

    /** Quantas camas a planta tem; a leitura dela já deixa de fora a cabeceira. */
    static int bedsOf(Blueprint plan) {
        return (int) plan.blocks().stream().filter(block -> block.block().path().endsWith("_bed")).count();
    }
}
