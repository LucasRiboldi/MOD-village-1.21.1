package com.villagecolony.fabric.integration;

import com.villagecolony.core.coordination.VillageItems;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;

/** A lista dos itens que a vila pode criar ({@link VillageItems}), perguntada pelo item do jogo — Regra 714. */
public final class VillageGoods {

    private VillageGoods() {
    }

    /** Se a vila pode fabricar, fundir, tingir ou fazer surgir este item por conta própria. */
    public static boolean mayCreate(Item item) {
        return VillageItems.contains(Registries.ITEM.getId(item).toString());
    }
}
