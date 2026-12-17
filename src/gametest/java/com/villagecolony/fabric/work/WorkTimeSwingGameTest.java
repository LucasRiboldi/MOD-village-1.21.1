package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/** Um golpe vale como trabalho numa amostra só: o braço do aldeão desce depois de lido. */
public class WorkTimeSwingGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours", tickLimit = 40)
    public void aSwingCountsOnceNotForever(TestContext context) {
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(1, 1, 1));

        villager.swingHand(Hand.MAIN_HAND);

        // Vinte tiques depois, o braço do aldeão continua erguido no servidor.
        context.waitAndRun(20, () -> {
            context.assertTrue(WorkTime.swungSinceLastSample(villager), "o golpe não foi visto na amostra");
            context.assertTrue(!WorkTime.swungSinceLastSample(villager),
                    "sem golpe novo, a amostra seguinte ainda contou trabalho");

            villager.swingHand(Hand.MAIN_HAND);
            context.assertTrue(WorkTime.swungSinceLastSample(villager), "o segundo golpe não foi visto");
            context.complete();
        });
    }

    /** Regra 270: o aldeão sem ofício do mod fica fora da conta do expediente; o pastor entra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_time_unemployed", tickLimit = 20)
    public void aVillagerWithoutTradeStaysOutOfTheWorkTimeAccount(TestContext context) {
        net.minecraft.server.world.ServerWorld world = context.getWorld();
        com.villagecolony.gametest.ColonyFixture fixture =
                com.villagecolony.gametest.ColonyFixture.colonyAt(context, new BlockPos(1, 1, 1));
        long before = world.getTimeOfDay();

        try {
            world.setTimeOfDay(2_000);

            com.villagecolony.core.worker.model.Worker shepherd = fixture.equippedWorker(context,
                    com.villagecolony.core.worker.model.ProfessionType.SHEPHERD, new BlockPos(3, 1, 3));
            VillagerEntity idle = context.spawnEntity(EntityType.VILLAGER, new BlockPos(5, 1, 5));

            fixture.owning(idle.getUuid());
            com.villagecolony.VillageColonyMod.WORKERS.register(idle.getUuid(), fixture.colony().id());

            WorkTime.sample(world);

            java.util.Map<String, java.util.Map<WorkTime.State, Integer>> window = WorkTime.lastWindowOf(fixture.colony().id());

            context.assertTrue(window.containsKey("SHEPHERD"), "o pastor ficou fora da conta: " + window + " " + shepherd);
            context.assertFalse(window.containsKey("NONE"), "Regra 270: o sem ofício entrou na conta do expediente: " + window);

            String line = WorkTime.currentLine(fixture.colony().id(), world.getTime()).orElseThrow();
            context.assertTrue(line.startsWith("VC_TIME version=2 ") && line.contains("SHEPHERD[s=1 ")
                    && line.contains("no_demand=1") && !line.contains("NONE["), "amostra sem demanda: " + line);
        } finally {
            world.setTimeOfDay(before);
            fixture.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_time_measurement", tickLimit = 20)
    public void reportsWorkTravelAndInputBlockInOneWindow(TestContext context) {
        var world = context.getWorld();
        var fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 1, 1));
        long before = world.getTimeOfDay();
        var colonyId = fixture.colony().id();
        var worker = fixture.equippedWorker(context, ProfessionType.SMELTER, new BlockPos(3, 1, 3));
        var id = worker.villagerId();
        var villager = (VillagerEntity) world.getEntity(id);
        Task task = VillageColonyMod.TASKS.create(colonyId, TaskType.SMELT_MATERIAL,
                TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.GLASS, 1);
        try {
            world.setTimeOfDay(2_000);
            WorkTime.sample(world); // Livre, com o vidro na fila e sem areia: bloqueado (Regra 487).
            task.reserveFor(id);
            task.start();
            WorkTargets.set(id, villager.getBlockPos().east(10));
            WorkTime.sample(world); // Um destino com o aldeão parado não conta como caminhada.
            villager.setPosition(villager.getX() + 1, villager.getY(), villager.getZ());
            WorkTime.sample(world);
            WorkTargets.set(id, villager.getBlockPos().west(10), 1, WorkTargets.Purpose.RESTOCK);
            villager.setPosition(villager.getX() - 1, villager.getY(), villager.getZ());
            WorkTime.sample(world);
            WorkTargets.clear(id);
            villager.swingHand(Hand.MAIN_HAND);
            WorkTime.sample(world);
            SmelterFallback.missed(task.id());
            WorkTime.sample(world);

            String line = WorkTime.currentLine(colonyId, world.getTime()).orElseThrow();
            context.assertTrue(line.contains("SMELTER[s=6 work=1 professional_travel=1 logistics_travel=1 "
                    + "productive_blocked=2 idle=1 navigation_failure=0 behavior_failure=0 no_demand=0]"), line);
            context.assertTrue(WaitReasons.blockedNow(colonyId, "SMELTER").getOrDefault("SMELT_MATERIAL:GLASS:SMELT_INPUT", 0)
                    == 1, "Regra 512: o bloqueio saiu sem o pedido que esperava: "
                    + WaitReasons.blockedNow(colonyId, "SMELTER"));
        } finally {
            WorkTargets.clear(id);
            SmelterFallback.found(task.id());
            VillageColonyMod.TASKS.remove(task.id());
            world.setTimeOfDay(before);
            fixture.cleanUp();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_time_ground", tickLimit = 20)
    public void countsGroundWorkInOneSample(TestContext context) {
        var world = context.getWorld();
        var fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 1, 1));
        long before = world.getTimeOfDay();
        var colonyId = fixture.colony().id();
        var worker = fixture.equippedWorker(context, ProfessionType.GROUNDSKEEPER, new BlockPos(3, 1, 3));
        try {
            world.setTimeOfDay(2_000);
            WorkTime.groundWork(worker.villagerId(), world.getTime());
            WorkTime.sample(world);
            WorkTime.sample(world);

            var window = WorkTime.lastWindowOf(colonyId).get("GROUNDSKEEPER");
            context.assertTrue(window.get(WorkTime.State.WORK) == 2, "Regra 246: " + window);
            String line = WorkTime.currentLine(colonyId, world.getTime()).orElseThrow();
            context.assertTrue(line.contains("GROUNDSKEEPER[s=2 work=1 ") && line.contains("no_demand=1]"), line);
        } finally {
            world.setTimeOfDay(before);
            fixture.cleanUp();
        }
        context.complete();
    }
}
