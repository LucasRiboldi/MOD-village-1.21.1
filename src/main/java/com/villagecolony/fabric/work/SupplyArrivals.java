package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.SupplyRoute;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** O material da rota que ainda chega aos baús: enquanto chega, a peça da obra não surge — Regra 624. */
final class SupplyArrivals {

    /** Ciclos que a peça espera no máximo, mesmo com material chegando: cinco minutos (Regra 128). */
    static final int LONGEST_WAIT = 10;

    /** A partir de quantos nos baús o material já sobra, e a chegada de mais um não diz nada da peça. */
    private static final int PLENTY = 16;

    private SupplyArrivals() {
    }

    /** Quanto a vila guarda de cada material da rota, sem contar a própria peça. */
    static Map<Item, Integer> count(ServerWorld world, ConstructionProject project, SupplyRoute route) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, project.colonyId(), project.origin());
        Map<Item, Integer> stock = new HashMap<>();
        route.inputs().forEach(input -> collect(world, chests, input, stock));

        return Map.copyOf(stock);
    }

    private static void collect(ServerWorld world, List<ColonyPos> chests, SupplyRoute route, Map<Item, Integer> stock) {
        if (stock.containsKey(route.item())) {
            return;
        }

        stock.put(route.item(), ColonyChests.countIn(world, chests, route.item()));
        route.inputs().forEach(input -> collect(world, chests, input, stock));
    }

    /** Se algum material que ainda não sobrava aumentou desde o ciclo anterior. */
    static boolean grew(Map<Item, Integer> before, Map<Item, Integer> now) {
        return now.entrySet().stream().anyMatch(entry -> before.containsKey(entry.getKey())
                && before.get(entry.getKey()) < PLENTY && entry.getValue() > before.get(entry.getKey()));
    }
}
