package com.villagecolony.fabric.integration;

import com.villagecolony.core.colony.model.Colony;
import net.minecraft.server.world.ServerWorld;

/** Lê o mapa de zonas livres inteiro num tique só, para o teste de outro pacote não esperar uma leitura por segundo. */
public final class FreeZoneTestHooks {

    private FreeZoneTestHooks() {
    }

    public static void readAll(ServerWorld world, Colony colony) {
        FreeZoneMap.scanNow(world, colony).orElseThrow();
    }

    /** Esquece os lotes que o mundo recusou há menos de um minuto (Regra 772). */
    public static void forgetRefusals() {
        RefusedLots.clearAll();
    }
}
