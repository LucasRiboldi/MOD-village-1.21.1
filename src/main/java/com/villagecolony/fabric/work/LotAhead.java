package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.BuildSiteScanner;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O lote seguinte, escolhido com a obra em curso para o lenhador já cortar as árvores dele — Regra 761. Nada fica guardado
 * para a obra: quando ela termina, a busca de sempre ({@link LotSeeking}) escolhe o lote com o chão já limpo. Uma escolha por
 * obra, só pelo mapa de zonas livres (Regra 415): a rua não cresce e a varredura não anda por causa dela.
 */
final class LotAhead {

    static {
        ServerMemory.register(LotAhead.class, LotAhead::clearAll);
    }

    /** Quantas passagens a busca tem por obra; o mapa de uma vila grande pede perto de vinte para ficar pronto. */
    static final int PASSES = 40;

    /** O que se sabe do lote seguinte durante uma obra; {@code lot} vazio enquanto não há. */
    private record Search(UUID project, int passes, Optional<LotFelling.Hold> lot) {
        boolean isOver() {
            return lot.isPresent() || passes >= PASSES;
        }
    }

    private static final Map<UUID, Search> SEARCHES = new HashMap<>();

    private LotAhead() {
    }

    static void clearAll() {
        SEARCHES.clear();
    }

    /** O lote seguinte desta colônia, quando já foi escolhido. */
    static Optional<LotFelling.Hold> of(UUID colonyId) {
        return Optional.ofNullable(SEARCHES.get(colonyId)).flatMap(Search::lot);
    }

    /**
     * Uma passagem da escolha, enquanto a obra desta colônia anda.
     *
     * @return se houve passagem; falso com o lote já escolhido, com as passagens gastas ou sem lenhador
     */
    static boolean look(ServerWorld world, Colony colony, ConstructionProject project) {
        Search known = SEARCHES.get(colony.id());

        if (known == null || !known.project().equals(project.id())) {
            known = new Search(project.id(), 0, Optional.empty());
        }

        if (known.isOver() || TreeOrders.lumberjacks(world, colony).isEmpty()) {
            return false;
        }

        Optional<LotFelling.Hold> lot = search(world, colony);
        SEARCHES.put(colony.id(), new Search(project.id(), known.passes() + 1, lot));
        lot.ifPresent(found -> VillageColonyMod.LOGGER.info("VC_LOT_AHEAD colony={} origin={},{},{} logs={} rule=761",
                colony.id().toString().substring(0, 8), found.origin.x(), found.origin.y(), found.origin.z(), found.logs.size()));

        return true;
    }

    private static Optional<LotFelling.Hold> search(ServerWorld world, Colony colony) {
        List<Blueprint> plans = HousePlans.plansForNext(world, colony);

        if (plans.isEmpty() || PenPlans.isAdditional(colony, plans.getFirst())) {
            return Optional.empty();
        }

        Blueprint first = plans.getFirst();
        Optional<BuildSiteScanner.Site> site = BuildSiteScanner.freeLot(world, colony.id(), colony.center(),
                SiteOpening.footprintsFor(plans)).filter(lot -> !LotSeeking.isBeyondTheFarmer(colony, first, lot));

        return site.map(lot -> {
            LotFelling.Hold hold = new LotFelling.Hold(lot.origin(), lot.size(), null, world.getTime());
            hold.logs = LotFelling.logsOf(world, hold);
            return hold;
        });
    }

    /** Se esta árvore é do lote seguinte. */
    static boolean isOnTheLot(UUID colonyId, BlockPos base) {
        return of(colonyId).filter(lot -> LotFelling.covers(lot, base)).isPresent();
    }
}
