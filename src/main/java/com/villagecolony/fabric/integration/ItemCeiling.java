package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.storage.model.VillageItemCap;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Os itens no teto da vila — Regra 432: com 10 espaços somando todos os baús, ninguém colhe nem guarda mais do item até
 * sobrar menos de uma pilha ({@link VillageItemCap}); o que sai da roça volta com metade do teto (Regra 784). O que sobra na mão
 * fica no chão. O baú nomeado pelo jogador fica fora da conta. A leitura é do ciclo e se refaz do mundo.
 */
public final class ItemCeiling {

    static {
        ServerMemory.register(ItemCeiling.class, ItemCeiling::clearAll);
    }

    /** O que sai da roça: volta a ser colhido com metade do teto (Regra 784). */
    private static final Set<Item> CROPS = Set.of(Items.WHEAT, Items.CARROT, Items.POTATO, Items.BEETROOT, Items.MELON_SLICE,
            Items.PUMPKIN);

    private static final Map<UUID, Set<Item>> STOPPED = new HashMap<>();

    private ItemCeiling() {
    }

    /** Se este item está no teto da vila e ninguém guarda mais dele. */
    public static boolean stops(UUID colonyId, Item item) {
        return STOPPED.getOrDefault(colonyId, Set.of()).contains(item);
    }

    /** Se alguma lavoura está no teto da vila. */
    public static boolean stopsAnyCrop(UUID colonyId) {
        return STOPPED.getOrDefault(colonyId, Set.of()).stream().anyMatch(CROPS::contains);
    }

    /** Se a planta madura rende um item que está no teto. */
    public static boolean stopsCrop(UUID colonyId, BlockState crop) {
        return STOPPED.containsKey(colonyId) && stops(colonyId, yieldOf(crop));
    }

    /** O que esta planta rende: o trigo, e não a semente dele. */
    private static Item yieldOf(BlockState crop) {
        if (crop.isOf(Blocks.MELON)) {
            return Items.MELON_SLICE;
        }

        Item item = crop.getBlock().asItem();
        Identifier id = Registries.ITEM.getId(item);

        return crop.getBlock() instanceof CropBlock && id.getPath().endsWith("_seeds")
                ? Registries.ITEM.getOrEmpty(id.withPath(path -> path.substring(0, path.length() - "_seeds".length())))
                        .orElse(item)
                : item;
    }

    /** Uma vez por ciclo: lê o total de cada item nos baús da vila. */
    static void survey(UUID colonyId, List<Inventory> inventories) {
        Map<Item, Integer> stored = new HashMap<>();
        inventories.forEach(inventory -> StockDepots.countOf(inventory)
                .forEach((item, amount) -> stored.merge(item, amount, Integer::sum)));

        Set<Item> before = STOPPED.getOrDefault(colonyId, Set.of());
        Set<Item> now = new HashSet<>();

        stored.forEach((item, amount) -> {
            boolean stopped = before.contains(item);

            if (CROPS.contains(item) ? VillageItemCap.stopsCrop(stopped, amount, item.getMaxCount())
                    : VillageItemCap.stops(stopped, amount, item.getMaxCount())) {
                now.add(item);
            }
        });

        for (Item item : now) {
            if (!before.contains(item)) {
                VillageColonyMod.LOGGER.info("VC_ITEM_CAP colony={} item={} stored={} state=stopped rule=432",
                        colonyId.toString().substring(0, 8), Registries.ITEM.getId(item), stored.get(item));
            }
        }

        for (Item item : before) {
            if (!now.contains(item)) {
                VillageColonyMod.LOGGER.info("VC_ITEM_CAP colony={} item={} stored={} state=resumed rule=432",
                        colonyId.toString().substring(0, 8), Registries.ITEM.getId(item), stored.getOrDefault(item, 0));
            }
        }

        if (now.isEmpty()) {
            STOPPED.remove(colonyId);
        } else {
            STOPPED.put(colonyId, now);
        }
    }

    static void clearAll() {
        STOPPED.clear();
    }
}
