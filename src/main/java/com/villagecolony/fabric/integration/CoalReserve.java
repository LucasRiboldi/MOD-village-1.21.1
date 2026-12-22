package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

import java.util.List;

/**
 * O carvão guardado da vila — Regra 584 (autor, 2026-12-22). A fornalha queima sozinha (Regra 532), então o carvão que
 * o mineiro traz serve à fabricação, inclusive a da obra; ela só gasta o que passa de {@link #KEPT} nos baús.
 */
final class CoalReserve {

    /** Quanto carvão, mineral e vegetal somados, fica guardado nos baús. */
    static final int KEPT = 16;

    private CoalReserve() {
    }

    /** Quanto deste item os baús têm para gastar: tudo, ou só o que passa da reserva quando é carvão. */
    static int spare(ServerWorld world, List<ColonyPos> chests, Item item) {
        int have = ColonyChests.countIn(world, chests, item);

        if (have == 0 || !isCoal(item)) {
            return have;
        }

        int other = ColonyChests.countIn(world, chests, item == Items.COAL ? Items.CHARCOAL : Items.COAL);

        return Math.max(0, Math.min(have, have + other - KEPT));
    }

    static boolean isCoal(Item item) {
        return item == Items.COAL || item == Items.CHARCOAL;
    }
}
