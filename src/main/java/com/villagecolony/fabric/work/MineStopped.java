package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ServerMemory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A mina parada — Regra 752, ADR-105: a escada única recomeça sempre no mesmo lugar (Regra 668), e {@value #RETRIES} recomeços
 * seguidos sem descer um degrau a mais dizem que ela não passa dali. A vila então abre a segunda mina, a outra fonte de pedra
 * ({@link SecondMineCamp}). A primeira segue tentando, e deixa de contar como parada quando desce.
 *
 * <p>Vale pela sessão: a mina que renasce do disco conta de novo.
 */
final class MineStopped {

    /** Recomeços seguidos sem avanço: meio dia de jogo, com {@link MineBottomRetry#RETRY_TICKS} entre eles. */
    static final int RETRIES = 10;

    /** Até onde a escada já foi aberta e quantas vezes ela recomeçou sem passar dali. */
    private record Attempt(int opened, int retries) {
    }

    private static final Map<UUID, Attempt> ATTEMPTS = new HashMap<>();

    static {
        ServerMemory.register(MineStopped.class, ATTEMPTS::clear);
    }

    private MineStopped() {
    }

    /** A escada vai recomeçar. */
    static void retried(Mine mine) {
        int opened = mine.arm(0).opened();
        Attempt last = ATTEMPTS.get(mine.id());
        int retries = last == null || opened > last.opened() ? 1 : last.retries() + 1;
        ATTEMPTS.put(mine.id(), new Attempt(opened, retries));

        if (retries == RETRIES) {
            VillageColonyMod.LOGGER.info("VC_MINE_STOPPED mine={} opened={} retries={} rule=752",
                    mine.id().toString().substring(0, 8), opened, retries);
        }
    }

    static boolean isStopped(Mine mine) {
        Attempt last = ATTEMPTS.get(mine.id());
        return last != null && last.retries() >= RETRIES && mine.arm(0).opened() <= last.opened();
    }
}
