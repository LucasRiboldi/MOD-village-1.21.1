package com.villagecolony.fabric.integration;

import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.List;
import java.util.UUID;

/** O teto da vila para os testes: dez pilhas guardadas de um item, ou nenhuma. */
public final class ItemCeilingTestHooks {

    private ItemCeilingTestHooks() {
    }

    public static void stop(UUID colonyId, Item item) {
        SimpleInventory chest = new SimpleInventory(10);
        for (int slot = 0; slot < chest.size(); slot++) {
            chest.setStack(slot, new ItemStack(item, item.getMaxCount()));
        }
        ItemCeiling.survey(colonyId, List.of(chest));
    }

    public static void clear(UUID colonyId) {
        ItemCeiling.survey(colonyId, List.of());
    }
}
