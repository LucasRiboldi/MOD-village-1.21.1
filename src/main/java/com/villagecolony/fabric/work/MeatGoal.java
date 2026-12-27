package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CraftingLookup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

import java.util.List;
import java.util.Optional;

/**
 * A meta de carne da vila — Regra 629: uma carne por morador nos baús. Abaixo dela, cada curral cria além da reserva de
 * quatro adultos, um animal a mais a cada {@link #RESIDENTS_PER_ANIMAL} moradores, e o que passa da reserva é abatido
 * como sempre (Regra 380). A carne crua é assada enquanto falta carne assada.
 */
final class MeatGoal {

    static final int RESIDENTS_PER_ANIMAL = 10;

    /** O curral não enche além disto por causa da carne. */
    static final int MOST_EXTRA = 4;

    static final List<Item> RAW = List.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT);

    static final List<Item> COOKED = List.of(Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_MUTTON,
            Items.COOKED_CHICKEN, Items.COOKED_RABBIT);

    private MeatGoal() {
    }

    private static int residents(Colony colony) {
        return VillageColonyMod.WORKERS.ofColony(colony.id()).size();
    }

    private static int stored(ServerWorld world, List<ColonyPos> chests, List<Item> meats) {
        return meats.stream().mapToInt(meat -> ColonyChests.countIn(world, chests, meat)).sum();
    }

    /** Quantos animais cada curral cria além da reserva agora: zero com a meta de carne cheia. */
    static int extraPerPen(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        int residents = residents(colony);

        return stored(world, chests, RAW) + stored(world, chests, COOKED) >= residents ? 0
                : Math.min(MOST_EXTRA, residents / RESIDENTS_PER_ANIMAL);
    }

    /** Assa a carne crua, sem combustível: toda enquanto falta carne assada; depois, só o que passa da reserva de item. */
    static void roast(ServerWorld world, Colony colony, List<ColonyPos> chests) {
        for (Item raw : RAW) {
            int keep = stored(world, chests, COOKED) < residents(colony) ? 0 : FlockHarvest.ITEM_KEEP;
            int toCook = ColonyChests.countIn(world, chests, raw) - keep;
            Optional<ItemStack> cooked = toCook > 0
                    ? CraftingLookup.smelted(world, new ItemStack(raw, 1)) : Optional.empty();

            if (cooked.isEmpty() || ColonyChests.withdraw(world, chests, raw, toCook) != toCook) {
                continue;
            }

            int left = cooked.get().getCount() * toCook;

            for (ColonyPos chest : chests) {
                left = left > 0 ? ChestDepositor.deposit(world, chest, cooked.get().getItem(), left) : 0;
            }
        }
    }
}
