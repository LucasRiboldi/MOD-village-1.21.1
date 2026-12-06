package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.StockRules;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CraftingLookup;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Saldo livre para a fundição na fila e na execução (Regras 191 e 340).
 * A resposta da fila vale por tique, por colônia e produto.
 */
public final class SmeltInput {

    static {
        ServerMemory.register(SmeltInput.class, SmeltInput::clearAll);
    }

    private record Answer(long tick, boolean present) {
    }

    private static final Map<String, Answer> ASKED = new HashMap<>();

    private SmeltInput() {
    }

    /** Se a fornalha pode começar o pedido com o saldo livre dos baús. */
    public static boolean inChests(ServerWorld world, UUID colonyId, ResourceType wanted) {
        String key = colonyId + "|" + wanted;
        Answer cached = ASKED.get(key);

        if (cached != null && cached.tick() == world.getTime()) {
            return cached.present();
        }

        boolean present = MinecraftTypeAdapter.toItem(wanted)
                .map(made -> hasRaw(world, colonyId, made))
                .orElse(false);

        if (ASKED.size() > 256) {
            ASKED.clear();
        }

        ASKED.put(key, new Answer(world.getTime(), present));

        return present;
    }

    private static boolean hasRaw(ServerWorld world, UUID colonyId, Item made) {
        Colony colony = VillageColonyMod.COLONIES.find(colonyId).orElse(null);

        if (colony == null) {
            return false;
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colonyId, colony.center());
        for (Item raw : CraftingLookup.smeltingInputsFor(world, made)) {
            int buildNeed = BuildReserve.buildNeedOf(colony, raw);
            if (available(world, chests, raw, made, buildNeed) > 0) {
                return true;
            }
            for (Item precursor : CraftingLookup.smeltingInputsFor(world, raw)) {
                if (available(world, chests, precursor, raw, BuildReserve.buildNeedOf(colony, precursor)) > 0) {
                    return true;
                }
            }
        }

        return false;
    }

    /** A reserva é da colônia inteira, mesmo quando o insumo está espalhado em vários baús. */
    static int available(ServerWorld world, List<ColonyPos> chests, Item raw, Item made, int buildNeed) {
        int rawCount = ColonyChests.countIn(world, chests, raw);
        if (rawCount <= buildNeed) {
            return 0;
        }
        int madeCount = ColonyChests.countIn(world, chests, made);
        return Math.min(rawCount - buildNeed, StockRules.rawThatMayBeSmelted(
                MinecraftTypeAdapter.toResourceType(raw).orElse(null), rawCount, madeCount));
    }

    public static void clearAll() {
        ASKED.clear();
    }
}
