package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;

import java.util.List;
import java.util.Optional;

/**
 * Descascar a tora no caminho do pedido e do estoque — Regra 674. No jogo isso é o machado na tora, e não receita, e por
 * isso {@link CraftingLookup} não responde por ela: a peça que leva tora descascada parava em "sem receita" com o baú
 * cheio de tora.
 */
final class LogStripping {

    private LogStripping() {
    }

    /** Se este item sai descascado de uma tora que os baús têm. */
    static boolean canStrip(ServerWorld world, List<ColonyPos> chests, Item item) {
        return SupplyRoutes.unstripped(item).filter(log -> ColonyChests.countIn(world, chests, log) > 0).isPresent();
    }

    /**
     * Descasca até {@code amount} toras dos baús, uma por uma, enquanto o descascado tiver lugar.
     *
     * @return quantas foram descascadas
     */
    static int strip(ServerWorld world, List<ColonyPos> chests, Item naked, int amount) {
        Optional<Item> log = SupplyRoutes.unstripped(naked);
        int stripped = 0;

        while (log.isPresent() && stripped < amount && ColonyChests.countIn(world, chests, log.get()) > 0) {
            Optional<ColonyPos> room = ColonyChests.firstWithRoomFor(world, chests, naked, 1);

            if (room.isEmpty()) {
                break;
            }

            ColonyChests.withdraw(world, chests, log.get(), 1);
            ChestDepositor.deposit(world, room.get(), naked, 1);
            stripped++;
        }

        if (stripped > 0) {
            VillageColonyMod.LOGGER.info("The colony stripped {} {} into {} rule=674", stripped, log.orElseThrow(), naked);
        }

        return stripped;
    }
}
