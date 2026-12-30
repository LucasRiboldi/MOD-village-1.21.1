package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.KitchenMenu;
import com.villagecolony.core.coordination.SupplyException;
import com.villagecolony.core.telemetry.model.FoodBook.Kind;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.Supplies;
import com.villagecolony.fabric.integration.VillageGoods;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A procura dos ingredientes da cozinha — Regra 786, ADR-110. O que falta a um prato entra na fila da vila: o Fazendeiro o
 * colhe do mato ({@link WildHarvest}), o Pastor ordenha a vaca ({@link ShepherdMilk}), e o que os outros ofícios guardam conta.
 * Sem chegar em {@value #PATIENCE} tiques, o ingrediente aparece no baú do Fazendeiro. O que sai da roça e a tábua não aparecem.
 */
final class PantrySearch {

    static {
        ServerMemory.register(PantrySearch.class, PantrySearch::clearAll);
    }

    /** Quanto a vila procura antes de o ingrediente aparecer: um dia de jogo. */
    static final long PATIENCE = 24_000;

    /** Quem deveria trazer cada ingrediente, para o registro dizer onde está o gargalo. */
    private static final Map<String, String> SOURCE = Map.of(
            "egg", "no egg from the flock", "milk_bucket", "no cow milked", "rabbit", "no rabbit hunted",
            "cocoa_beans", "no cocoa in this biome", "sugar_cane", "no sugar cane in reach",
            "brown_mushroom", "no mushroom in reach", "red_mushroom", "no mushroom in reach",
            "apple", "no apple from the trees", "gold_ingot", "no gold from the mine",
            KitchenMenu.ANY_FLOWER, "no flower in reach");

    private record Want(int amount, String dish, long since) {
    }

    private static final Map<UUID, Map<String, Want>> WANTED = new HashMap<>();

    private PantrySearch() {
    }

    /** Se a cozinha desta vila procura este item. */
    static boolean wants(UUID colonyId, Item item) {
        return amountOf(colonyId, item) > 0;
    }

    /** Quanto deste item a cozinha desta vila procura. */
    static int amountOf(UUID colonyId, Item item) {
        Map<String, Want> wanted = WANTED.getOrDefault(colonyId, Map.of());

        if (wanted.isEmpty()) {
            return 0;
        }

        Want want = wanted.get(Registries.ITEM.getId(item).getPath());

        if (want == null && isPotFlower(item)) {
            want = wanted.get(KitchenMenu.ANY_FLOWER);
        }

        return want == null ? 0 : want.amount();
    }

    /** A flor que vai à panela: qualquer pequena, menos a do wither. */
    static boolean isPotFlower(Item item) {
        return item != Items.WITHER_ROSE && item.getDefaultStack().isIn(ItemTags.SMALL_FLOWERS);
    }

    /**
     * Troca a fila pelo que falta agora. O que saiu dela chegou; o que entrou fica registrado com o prato e o motivo.
     *
     * @param missing por ingrediente, a quantidade e o prato que o pede
     */
    static void update(ServerWorld world, UUID colonyId, Map<String, Map.Entry<Integer, String>> missing) {
        Map<String, Want> before = WANTED.getOrDefault(colonyId, Map.of());
        Map<String, Want> now = new HashMap<>();

        missing.forEach((item, need) -> {
            Want known = before.get(item);
            now.put(item, new Want(need.getKey(), need.getValue(), known == null ? world.getTime() : known.since()));

            if (known == null) {
                FoodLog.add(colonyId, Kind.MISSING, item, need.getValue() + ": " + reasonOf(item), need.getKey(), 0);
                WildHarvest.lookAgain(colonyId);
            }
        });
        before.forEach((item, want) -> {
            if (!now.containsKey(item)) {
                FoodLog.add(colonyId, Kind.ARRIVED, item, "for " + want.dish(), want.amount(), world.getTime() - want.since());
            }
        });

        if (now.isEmpty()) {
            WANTED.remove(colonyId);
        } else {
            WANTED.put(colonyId, now);
        }
    }

    /**
     * Faz aparecer no baú do Fazendeiro o que a vila procura há {@value #PATIENCE} tiques.
     *
     * @return quantos itens apareceram
     */
    static int supply(ServerWorld world, UUID colonyId, ColonyPos chest, long now) {
        int appeared = 0;

        for (Map.Entry<String, Want> entry : Map.copyOf(WANTED.getOrDefault(colonyId, Map.of())).entrySet()) {
            String name = entry.getKey();
            Want want = entry.getValue();

            if (now - want.since() < PATIENCE || KitchenMenu.isGrown(name) || name.equals(KitchenMenu.ANY_PLANKS)) {
                continue;
            }

            Item item = name.equals(KitchenMenu.ANY_FLOWER) ? Items.DANDELION : Registries.ITEM.get(Identifier.ofVanilla(name));

            if (!VillageGoods.mayCreate(item) || ChestDepositor.freeSpaceFor(world, chest, item) < want.amount()) {
                continue;
            }

            int stored = want.amount() - ChestDepositor.deposit(world, chest, item, want.amount());

            if (item == Items.MILK_BUCKET) {
                // O leite que aparece usa os baldes guardados, e a vila não junta ferro por ele.
                ColonyChests.withdraw(world, ColonyChests.ownFirst(world, colonyId, chest), Items.BUCKET, stored);
            }

            appeared += stored;
            WANTED.get(colonyId).remove(name);
            Supplies.record(SupplyException.KITCHEN_INGREDIENT, colonyId, Registries.ITEM.getId(item).getPath(), stored);
            FoodLog.add(colonyId, Kind.APPEARED, item, want.dish() + ": " + reasonOf(name), stored, now - want.since());
            VillageColonyMod.LOGGER.info("Colony {} looked for {} {} for a day — {}; it appeared in the farmer's chest rule=786",
                    colonyId.toString().substring(0, 8), want.amount(), name, reasonOf(name));
        }

        return appeared;
    }

    private static String reasonOf(String item) {
        return KitchenMenu.isGrown(item) ? "the farm has none to spare" : SOURCE.getOrDefault(item, "none stored");
    }

    static void forget(UUID colonyId) {
        WANTED.remove(colonyId);
    }

    static void clearAll() {
        WANTED.clear();
    }
}
