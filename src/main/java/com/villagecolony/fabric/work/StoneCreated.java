package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.fabric.integration.EditLedger;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O pedregulho que o trabalhador põe para andar ou como piso sai do baú dele; sem baú, ou com o baú sem pedregulho, a
 * pedra é criada (A-5, decisão do autor de 2026-10-02). Toda pedra criada vai para o log ({@code VC_STONE_CREATED}) e
 * para o diário dos blocos (Regra 345), com o sistema e o motivo — Regra 395.
 */
final class StoneCreated {

    /** Quantas pedras cada sistema criou desde que o servidor abriu. */
    private static final Map<String, Integer> COUNT = new HashMap<>();

    static {
        ServerMemory.register(StoneCreated.class, COUNT::clear);
    }

    private StoneCreated() {
    }

    /**
     * Tira do baú o pedregulho deste bloco; sem ele, registra a pedra criada.
     *
     * @return se a pedra foi criada, sem sair do baú
     */
    static boolean take(ServerWorld world, @Nullable ColonyPos chest, BlockPos at, UUID worker, String system) {
        if (chest != null && ChestWithdrawer.withdraw(world, chest, Items.COBBLESTONE, 1) == 1) {
            EditLedger.mod(world, at, Blocks.COBBLESTONE.getDefaultState(), system);

            return false;
        }

        int created = COUNT.merge(system, 1, Integer::sum);

        VillageColonyMod.LOGGER.info("VC_STONE_CREATED version=1 system={} at={} worker={} reason={} total={} rule=395",
                system, at.toShortString(), worker.toString().substring(0, 8), chest == null ? "no_chest" : "chest_empty",
                created);
        EditLedger.mod(world, at, Blocks.COBBLESTONE.getDefaultState(), system);

        return true;
    }

    /** Para a bateria: quantas pedras este sistema criou. */
    static int created(String system) {
        return COUNT.getOrDefault(system, 0);
    }
}
