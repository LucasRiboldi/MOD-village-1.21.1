package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.List;
import java.util.Optional;

/**
 * Regra 387 (autor 26-11, J4 🅱️ do jogo da 0.4.145 e K7 🅱️ do jogo da 0.4.148: "o lenhador pede uma casa na borda da
 * vila quando a árvore fica a mais de 30 blocos"): a árvore em curso do lenhador, a mais de 30 blocos da cama, marca o
 * ponto da borda onde a casa dele é procurada; a árvore perto apaga a marca.
 */
public class LumberjackHomeGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumberjack_home", tickLimit = 20)
    public void aFarTreeMarksTheEdgeForTheLumberjacksHouse(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 2, 1));
        Colony colony = fixture.colony();
        BlockPos bed = context.getAbsolutePos(new BlockPos(4, 2, 4));
        Task task = VillageColonyMod.TASKS.create(colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG, 1);
        Worker lumberjack = fixture.emptyHandedWorker(context, ProfessionType.LUMBERJACK, new BlockPos(4, 2, 4));

        try {
            colony.restoreBounds(new VillageBounds(bed.getX() - 10, bed.getY() - 5, bed.getZ() - 10, bed.getX() + 20,
                    bed.getY() + 10, bed.getZ() + 20));

            VillagerEntity villager = (VillagerEntity) world.getEntity(lumberjack.villagerId());

            if (villager == null) {
                throw new AssertionError("o lenhador do teste não existe");
            }

            villager.setAiDisabled(true);
            villager.getBrain().remember(MemoryModuleType.HOME, GlobalPos.create(world.getRegistryKey(), bed));

            BlockPos far = bed.add(50, 0, 5);
            LumberjackWork.Job job = new LumberjackWork.Job(task, bed);

            job.plan = new TreeHarvester.Plan(null, far, List.of(far), 1, 0);
            LumberjackWork.JOBS.put(lumberjack.villagerId(), job);
            LumberjackHomePlans.watch(world, colony);

            Optional<ColonyPos> edge = LumberjackHomePlans.edgeOf(colony);

            context.assertTrue(edge.filter(at -> at.x() == bed.getX() + 20 && at.z() == far.getZ()).isPresent(),
                    "Regra 387: a árvore a 50 blocos da cama não marcou a borda leste: " + edge);
            context.assertTrue(LumberjackHomePlans.isOwed(edge, VillageColonyMod.BUILDINGS.ofColony(colony.id())),
                    "Regra 387: a borda sem casa não pediu a casa do lenhador");

            BlockPos near = bed.add(10, 0, 0);

            job.plan = new TreeHarvester.Plan(null, near, List.of(near), 1, 0);
            LumberjackHomePlans.watch(world, colony);

            context.assertTrue(LumberjackHomePlans.edgeOf(colony).isEmpty(),
                    "Regra 387: a árvore a 10 blocos da cama ainda pede a casa na borda");
        } finally {
            LumberjackWork.JOBS.remove(lumberjack.villagerId());
            VillageColonyMod.TASKS.remove(task.id());
            fixture.cleanUp();
        }

        context.complete();
    }
}
