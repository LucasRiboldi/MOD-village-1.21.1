package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.CraftFamily;
import com.villagecolony.core.coordination.SupplyException;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.integration.Supplies;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * O pedido de carvão da oficina — Regra 839. Quando a tocha, ou outra peça pedida, só tem o carvão guardado (Regra 584), o
 * fundidor livre queima a tora de que a vila tem mais, sem tocar na que a obra pede. Depois de {@value #TRIES} ciclos de
 * expediente sem conseguir, o carvão vegetal que falta surge nos baús e fica registrado.
 */
final class CharcoalOrder {

    static {
        ServerMemory.register(CharcoalOrder.class, CharcoalOrder::clearAll);
    }

    /** Em qual ciclo sem sucesso o carvão surge. */
    static final int TRIES = 4;

    /** Os ciclos de expediente em que a vila pediu e ninguém queimou nada. */
    private static final Map<UUID, Integer> FAILED = new HashMap<>();

    private CharcoalOrder() {
    }

    /** Quanto carvão falta às peças pedidas desta vila; zero quando nenhuma espera por ele. */
    static int missing(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        for (Task task : VillageColonyMod.TASKS.ofColony(colony.id())) {
            if (!task.isOpen() || !CraftFamily.isCrafting(task.type())) {
                continue;
            }

            int missing = MinecraftTypeAdapter.toItem(task.targetResource())
                    .map(item -> ColonySupply.coalMissingFor(world, colony.id(), chests, item)).orElse(0);

            if (missing > 0) {
                return missing;
            }
        }

        return 0;
    }

    /**
     * Uma fornada de carvão vegetal deste fundidor.
     *
     * @return quantos carvões saíram
     */
    static int smelt(ServerWorld world, Colony colony, UUID smelter, List<ColonyPos> chests, int missing) {
        Item log = Items.AIR;
        int spare = 0;

        for (RegistryEntry<Item> entry : Registries.ITEM.iterateEntries(ItemTags.LOGS_THAT_BURN)) {
            Item item = entry.value();
            int free = ColonyChests.countIn(world, chests, item) - BuildReserve.buildNeedOf(colony, item)
                    - SmelterAdvance.KEEP;

            if (free > spare) {
                log = item;
                spare = free;
            }
        }

        int amount = Math.min(missing, Math.min(spare, SmelterAdvance.PER_SMELTER));

        if (amount <= 0) {
            return 0;
        }

        int taken = ColonyChests.withdraw(world, chests, log, amount);
        int left = ColonyChests.deposit(world, chests, Items.CHARCOAL, taken);

        if (left > 0) {
            // Sem lugar para o carvão: a tora volta.
            ColonyChests.deposit(world, chests, log, left);
        }

        int made = taken - left;

        if (made > 0) {
            SmeltDone.stocked(colony.id(), smelter, Items.CHARCOAL, made, "SMELTED_STOCK", "coal for the workshop");
            VillageColonyMod.LOGGER.info("Colony {} — the smelter burned {} {} into charcoal for the workshop rule=839",
                    colony.id().toString().substring(0, 8), made, Registries.ITEM.getId(log));
        }

        return made;
    }

    /** Fecha o ciclo do pedido: conta a tentativa que falhou, e na {@value #TRIES}ª o carvão surge. */
    static void close(ServerWorld world, Colony colony, List<ColonyPos> chests, int missing, int made) {
        if (missing <= 0 || made > 0) {
            FAILED.remove(colony.id());
            return;
        }

        if (!WorkClock.isWorkTime(world.getTimeOfDay()) || FAILED.merge(colony.id(), 1, Integer::sum) < TRIES) {
            return;
        }

        int put = missing - ColonyChests.deposit(world, smelterFirst(world, colony, chests), Items.CHARCOAL, missing);

        FAILED.remove(colony.id());
        Supplies.record(SupplyException.COAL_FOR_THE_WORKSHOP, colony.id(), "charcoal", put);
    }

    /** O baú do fundidor vem primeiro; sem fundidor, o mais perto do centro da vila. */
    private static List<ColonyPos> smelterFirst(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        return VillageColonyMod.WORKERS.ofColony(colony.id()).stream()
                .filter(worker -> worker.profession().filter(ProfessionType.SMELTER::equals).isPresent())
                .map(Worker::villagerId)
                .flatMap(smelter -> VillageColonyMod.STORAGES.of(smelter).map(WorkerStorage::chestPosition).stream())
                .findFirst().map(own -> ColonyChests.ownFirst(world, colony.id(), own)).orElse(chests);
    }

    static void clearAll() {
        FAILED.clear();
    }
}
