package com.villagecolony.gametest;

import com.villagecolony.fabric.event.VillageDetectionHandler;
import com.villagecolony.fabric.world.ColonyDay;
import com.villagecolony.core.coordination.TickBudget;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/**
 * Mantém o relógio dos trabalhadores nos cenários Fabric sem jogador.
 *
 * <p>Esta classe pertence somente ao mod de GameTest. Em jogo, a execução
 * continua condicionada à presença atual de um jogador na vila.
 */
public final class GameTestWorkerTickBridge implements ModInitializer {

    @Override
    public void onInitialize() {
        // Os cenários põem a hora para trás o tempo todo; a volta do relógio só vira o dia no teste dela (Regra 724).
        ColonyDay.followOnlyTheClock(true);
        // Dezenas de vilas de teste dividem o mesmo tique; o limite dos ofícios tem o teste dele (Regra 777).
        TickBudget.limitTo(Long.MAX_VALUE);
        ServerTickEvents.END_SERVER_TICK.register(VillageDetectionHandler::tickGameTestServer);
    }
}
