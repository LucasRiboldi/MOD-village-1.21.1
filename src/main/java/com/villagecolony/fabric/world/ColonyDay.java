package com.villagecolony.fabric.world;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.data.save.ColonyDaySavedData;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.world.ServerWorld;

/**
 * O dia da colônia no mundo — Regra 724, ADR-102: o que a vila faz uma vez por dia pergunta o dia aqui, e não à hora do jogo,
 * que o comando de hora leva de volta ao mesmo dia. A conta é a do {@link com.villagecolony.core.coordination.DayCount}.
 */
public final class ColonyDay {

    private static volatile boolean clockOnly;

    private ColonyDay() {
    }

    /**
     * Com {@code only}, o dia é só o do relógio do mundo. Existe para os testes de jogo, que põem a hora para trás centenas de
     * vezes no mesmo mundo; no jogo fica desligado.
     */
    public static void followOnlyTheClock(boolean only) {
        clockOnly = only;
    }

    /** A hora é lida todo tique: a volta que acontece entre duas perguntas também conta. */
    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> time(server.getOverworld()));
    }

    /** O dia da colônia agora. */
    public static long of(ServerWorld world) {
        return Math.floorDiv(time(world), (long) WorkClock.DAY);
    }

    /** A hora acumulada da colônia: a mesma hora do dia do mundo, no dia da colônia. */
    public static long time(ServerWorld world) {
        if (clockOnly) {
            return world.getTimeOfDay();
        }

        ColonyDaySavedData data = ColonyDaySavedData.get(world.getServer());
        long timeOfDay = world.getTimeOfDay();

        if (data.count().observe(timeOfDay)) {
            data.markDirty();
            VillageColonyMod.LOGGER.info("VC_DAY_TURNED day={} time={} reason=clock_set_back rule=724",
                    data.count().dayOf(timeOfDay), timeOfDay);
        }

        return data.count().timeOf(timeOfDay);
    }
}
