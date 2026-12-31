package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * O carvão guardado da vila — Regra 584 (autor, 2026-12-22). A fornalha queima sozinha (Regra 532), então o carvão que
 * o mineiro traz serve à fabricação; ela só gasta o que passa de {@link #KEPT} nos baús, menos na peça que a obra aberta
 * pede, que pode gastar a reserva (Regra 624).
 */
final class CoalReserve {

    /** Quanto carvão, mineral e vegetal somados, fica guardado nos baús. */
    static final int KEPT = 16;

    /** Quanto o pedido de carvão deixa livre acima da reserva: 32 tochas (Regra 839). */
    static final int AHEAD = 8;

    /** A peça que está sendo feita e a vila que a faz; nulo fora de {@link #making}. */
    private static @Nullable Making making;

    private record Making(UUID colonyId, Item item) {
    }

    private CoalReserve() {
    }

    /** Roda a fabricação sabendo a peça: se a obra aberta ainda a pede, ela pode gastar a reserva (Regra 624). */
    static <T> T making(UUID colonyId, Item item, Supplier<T> work) {
        Making before = making;
        making = new Making(colonyId, item);

        try {
            return work.get();
        } finally {
            making = before;
        }
    }

    private static boolean theWorkNeedsIt() {
        Making now = making;

        return now != null && VillageColonyMod.CONSTRUCTIONS.openOf(now.colonyId())
                .filter(project -> project.remainingMaterials().keySet().stream()
                        .map(MinecraftTypeAdapter::toBlock).flatMap(Optional::stream)
                        .anyMatch(block -> block.asItem() == now.item())).isPresent();
    }

    /** Quanto deste item os baús têm para gastar: tudo, ou só o que passa da reserva quando é carvão. */
    static int spare(ServerWorld world, List<ColonyPos> chests, Item item) {
        int have = ColonyChests.countIn(world, chests, item);

        if (have == 0 || !isCoal(item) || theWorkNeedsIt()) {
            return have;
        }

        int other = ColonyChests.countIn(world, chests, item == Items.COAL ? Items.CHARCOAL : Items.COAL);

        return Math.max(0, Math.min(have, have + other - KEPT));
    }

    /** Quanto carvão a vila pede quando os baús não têm {@code needed} livres; zero quando têm (Regra 839). */
    static int missing(ServerWorld world, List<ColonyPos> chests, int needed) {
        if (Math.max(spare(world, chests, Items.COAL), spare(world, chests, Items.CHARCOAL)) >= needed) {
            return 0;
        }

        int have = ColonyChests.countIn(world, chests, Items.COAL) + ColonyChests.countIn(world, chests, Items.CHARCOAL);

        return Math.max(0, KEPT + Math.max(needed, AHEAD) - have);
    }

    static boolean isCoal(Item item) {
        return item == Items.COAL || item == Items.CHARCOAL;
    }
}
