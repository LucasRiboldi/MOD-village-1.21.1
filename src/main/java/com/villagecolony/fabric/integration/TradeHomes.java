package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A casa do ofício é de quem tem o ofício — Regra 506. O titular que dorme nela não muda de cama: nem para a casa
 * grande, nem para a cama mais perto do trabalho (Regra 74). O construtor fica de fora, porque mora perto da obra
 * (Regra 376).
 */
public final class TradeHomes {

    /** A casa do mineiro, colada no arco — Regra 175. */
    private static final String MINER_HOUSE = "/miner_house";

    private TradeHomes() {
    }

    /** O ofício dono desta construção: o da casa do ofício, e o do mineiro na casa colada no arco. */
    public static Optional<ProfessionType> ownerOf(ResourceId blueprint) {
        return ColonyModels.professionOf(blueprint)
                .or(() -> isMinerHouse(blueprint) || MineCamp.descentOf(blueprint).isPresent()
                        ? Optional.of(ProfessionType.MINER) : Optional.empty())
                .filter(trade -> trade != ProfessionType.BUILDER);
    }

    /** A casa pequena do mineiro, de qualquer estilo de vila. */
    public static boolean isMinerHouse(ResourceId blueprint) {
        return "villagecolony".equals(blueprint.namespace()) && blueprint.path().endsWith(MINER_HOUSE);
    }

    /** As casas de ofício prontas da colônia, sem o segundo acampamento da mina, que escolhe o próprio morador. */
    public static List<Building> of(UUID colonyId) {
        return VillageColonyMod.BUILDINGS.ofColony(colonyId).stream()
                .filter(Building::finished)
                .filter(building -> MineCamp.descentOf(building.blueprint()).isEmpty()
                        && ownerOf(building.blueprint()).isPresent())
                .toList();
    }

    /** Se esta cama fica numa casa do ofício {@code trade} desta colônia. */
    public static boolean isOwn(UUID colonyId, Optional<ProfessionType> trade, BlockPos bed) {
        return trade.isPresent() && VillageColonyMod.BUILDINGS.ofColony(colonyId).stream()
                .anyMatch(building -> building.finished() && building.contains(MinecraftTypeAdapter.toColonyPos(bed))
                        && ownerOf(building.blueprint()).equals(trade));
    }
}
