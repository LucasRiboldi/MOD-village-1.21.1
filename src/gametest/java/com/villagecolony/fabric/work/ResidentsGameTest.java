package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** Regra 788 (autor 2026-12-29, "são moradores"): o adulto sem ofício fica fora das buscas de trabalho e da conta de ócio. */
public class ResidentsGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "residents", tickLimit = 20)
    public void theAdultWithoutATradeIsAResidentAndNotAnIdleWorker(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 1, 1));
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 2, 3));
        long before = world.getTimeOfDay();

        try {
            world.setTimeOfDay(2_000);
            villager.setAiDisabled(true);
            var worker = VillageColonyMod.WORKERS.register(villager.getUuid(), fixture.colony().id());
            fixture.owning(villager.getUuid());

            context.assertFalse(IdleWorkers.isFree(world, villager, null), "Regra 788: o morador entrou na busca de trabalho");
            context.assertTrue(IdleWorkers.isIdle(world, villager, null), "Regra 219: o morador continua passeando");
            WorkTime.sample(world);
            context.assertTrue(WorkTime.badgeOf(villager.getUuid()) == WorkTime.Badge.OFF
                            && ShownState.reasonOf(villager.getUuid()).equals("resident"),
                    "Regra 788: o morador contou como ocioso: " + WorkTime.badgeOf(villager.getUuid()) + " "
                            + ShownState.reasonOf(villager.getUuid()));

            worker.assign(ProfessionType.BUILDER);
            context.assertTrue(IdleWorkers.isFree(world, villager, null), "controle: com ofício e sem tarefa, ele está livre");
            WorkTime.sample(world);
            context.assertTrue(WorkTime.badgeOf(villager.getUuid()) != WorkTime.Badge.OFF, "controle: com ofício, ele entra na conta");
        } finally {
            world.setTimeOfDay(before);
            fixture.cleanUp();
            villager.discard();
        }

        context.complete();
    }
}
