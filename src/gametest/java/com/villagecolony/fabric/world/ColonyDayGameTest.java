package com.villagecolony.fabric.world;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/** Regra 724: a hora levada de volta à manhã por comando vira o dia da colônia. */
public class ColonyDayGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "colony_day", tickLimit = 20)
    public void theClockSetBackToTheMorningTurnsTheDay(TestContext context) {
        ServerWorld world = context.getWorld();
        long before = world.getTimeOfDay();
        long morning = Math.floorDiv(before, 24_000L) * 24_000L;

        ColonyDay.followOnlyTheClock(false);

        try {
            world.setTimeOfDay(morning + 13_000);
            long today = ColonyDay.of(world);

            context.assertTrue(ColonyDay.of(world) == today, "o dia virou sem a hora mudar");
            world.setTimeOfDay(morning + 1_000);
            context.assertTrue(ColonyDay.of(world) == today + 1, "Regra 724: a manhã posta por comando ficou no mesmo dia");
            context.assertTrue(Math.floorMod(ColonyDay.time(world), 24_000L) == 1_000, "a hora do dia mudou");
        } finally {
            world.setTimeOfDay(before);
            ColonyDay.followOnlyTheClock(true);
        }

        context.complete();
    }
}
