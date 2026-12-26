package com.villagecolony.fabric.world;

import com.villagecolony.core.coordination.WorkCost;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/** O trabalho que o mod faz a cada tique, cada um cobrado ao nome da classe dele (Regra 740, {@link WorkCost}). */
public final class TickCost {

    private TickCost() {
    }

    /** Escuta o fim do tique do servidor, com o custo cobrado a {@code owner}. */
    public static void onServerTick(Class<?> owner, ServerTickEvents.EndTick work) {
        String name = owner.getSimpleName();

        ServerTickEvents.END_SERVER_TICK.register(server -> WorkCost.run(name, () -> work.onEndTick(server)));
    }

    /** Escuta o fim do tique de cada mundo, com o custo cobrado a {@code owner}. */
    public static void onWorldTick(Class<?> owner, ServerTickEvents.EndWorldTick work) {
        String name = owner.getSimpleName();

        ServerTickEvents.END_WORLD_TICK.register(world -> WorkCost.run(name, () -> work.onEndTick(world)));
    }
}
