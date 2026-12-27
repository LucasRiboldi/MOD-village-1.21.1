package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * Regra 769: a lã branca só vem da ovelha. O serviço feito conta como progresso em todo ofício, e o pastor que leva um
 * animal ou faz a ronda não perde a tarefa de lã.
 */
public class WoolSupplyGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(2, 2, 2);

    /** Jogo da 0.4.336: 122 lãs surgiram no baú do pastor na segunda vez em que ele largou a tarefa no dia. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wool_supply", tickLimit = 20)
    public void theWoolIsNeverCreatedInTheChest(TestContext context) {
        int wool = createdAfterTwoFailures(context, TaskType.COLLECT_WOOL, ResourceType.WHITE_WOOL, Items.WHITE_WOOL);
        int stone = createdAfterTwoFailures(context, TaskType.SMELT_MATERIAL, ResourceType.SMOOTH_STONE, Items.SMOOTH_STONE);

        context.assertTrue(wool == 0, "Regra 769: " + wool + " lãs brancas surgiram no baú do pastor");
        context.assertTrue(stone == 4, "controle, Regra 128: os outros itens continuam surgindo, e vieram " + stone);
        context.complete();
    }

    /** Quem produz não larga a tarefa: a tosquia, a fornada, o plantio e a colheita do mato não reiniciavam o prazo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wool_supply_deadline", tickLimit = 20)
    public void whatIsDoneRestartsTheDeadline(TestContext context) {
        UUID worker = UUID.randomUUID();
        Task task = task(UUID.randomUUID(), TaskType.COLLECT_WOOL, ResourceType.WHITE_WOOL, worker);

        try {
            samples(context, worker, TaskProgressWatch.LIMIT_SECONDS - 1);
            WorkerStrikes.worked(worker, task);
            samples(context, worker, TaskProgressWatch.LIMIT_SECONDS - 1);

            context.assertTrue(VillageColonyMod.TASKS.assignedTo(worker).contains(task),
                    "Regra 769: o trabalhador que acabou de produzir perdeu a tarefa");
        } finally {
            TaskProgressWatch.clearAll();
            VillageColonyMod.TASKS.remove(task.id());
        }

        context.complete();
    }

    /** Levar o animal, a ronda e o abate são serviço dele: o prazo da tosquia espera. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wool_supply_round", tickLimit = 20)
    public void theRoundDoesNotSpendTheShearingDeadline(TestContext context) {
        UUID shepherd = UUID.randomUUID();
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 2, 1));
        Task task = task(fixture.colony().id(), TaskType.COLLECT_WOOL, ResourceType.WHITE_WOOL, shepherd);

        try {
            ShepherdRound.ROUNDS.put(shepherd, new ShepherdRound.Round(fixture.colony(), List.of(), context.getWorld().getTime()));
            samples(context, shepherd, 2 * TaskProgressWatch.LIMIT_SECONDS);
            context.assertTrue(VillageColonyMod.TASKS.assignedTo(shepherd).contains(task),
                    "Regra 769: o pastor em ronda perdeu a tarefa de lã");

            ShepherdRound.ROUNDS.remove(shepherd);
            samples(context, shepherd, TaskProgressWatch.LIMIT_SECONDS);
            context.assertTrue(VillageColonyMod.TASKS.assignedTo(shepherd).isEmpty(),
                    "controle, Regra 128: acabada a ronda, o prazo devia voltar a contar");
        } finally {
            ShepherdRound.ROUNDS.remove(shepherd);
            TaskProgressWatch.clearAll();
            VillageColonyMod.TASKS.remove(task.id());
            fixture.cleanUp();
        }

        context.complete();
    }

    /** Taiga simulada: a ovelha no alto do barranco foi buscada 20 vezes, e em cada uma o pastor ficou preso embaixo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wool_supply_far_sheep", tickLimit = 20)
    public void theSheepHeNeverReachesWaitsForAnotherDay(TestContext context) {
        VillagerEntity shepherd = context.spawnMob(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        SheepEntity sheep = context.spawnMob(EntityType.SHEEP, new BlockPos(3, 2, 3));
        long now = context.getWorld().getTime();

        shepherd.setAiDisabled(true);
        sheep.setAiDisabled(true);

        try {
            for (int time = ShepherdShearingTargets.TIMES; time > 1; time--) {
                new ShepherdShearingTargets().pause(now - time * 2L * ShepherdShearingTargets.WAIT, sheep);
            }

            context.assertTrue(chosen(context, shepherd, sheep) == sheep,
                    "controle, Regra 150: passada a espera curta, ele devia voltar a esta ovelha");

            new ShepherdShearingTargets().pause(now - 2L * ShepherdShearingTargets.WAIT, sheep);
            ShepherdShearingTargets targets = new ShepherdShearingTargets();

            context.assertTrue(targets.nearest(context.getWorld(), shepherd, List.of(sheep)) == null,
                    "Regra 769: largada " + ShepherdShearingTargets.TIMES + " vezes no mesmo lugar, ela foi escolhida de novo");
            context.assertTrue(targets.areAllLost(), "Regra 769: sem outra ovelha, a tarefa ficou presa à espera desta");

            sheep.setPosition(sheep.getPos().add(ShepherdShearingTargets.MOVED + 1, 0, 0));
            context.assertTrue(chosen(context, shepherd, sheep) == sheep, "Regra 769: ela saiu de lá e continuou de fora");
        } finally {
            ShepherdShearingTargets.clearAll();
            shepherd.discard();
            sheep.discard();
        }

        context.complete();
    }

    private static SheepEntity chosen(TestContext context, VillagerEntity shepherd, SheepEntity sheep) {
        return new ShepherdShearingTargets().nearest(context.getWorld(), shepherd, List.of(sheep));
    }

    private static int createdAfterTwoFailures(TestContext context, TaskType type, ResourceType resource, Item item) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());

        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 2, 1));
        UUID worker = UUID.randomUUID();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        VillageColonyMod.WORKERS.register(worker, fixture.colony().id()).assign(ProfessionType.SHEPHERD);
        VillageColonyMod.STORAGES.register(com.villagecolony.core.storage.model.WorkerStorage.of(worker, chest));
        fixture.owning(worker);

        Task task = task(fixture.colony().id(), type, resource, worker);

        try {
            samples(context, worker, TaskProgressWatch.LIMIT_SECONDS);

            if (!task.isHeld()) {
                task.reserveFor(worker);
            }

            samples(context, worker, TaskProgressWatch.LIMIT_SECONDS);

            return ChestWithdrawer.countIn(context.getWorld(), chest, item);
        } finally {
            TaskProgressWatch.clearAll();
            VillageColonyMod.TASKS.remove(task.id());
            VillageColonyMod.STORAGES.remove(worker);
            fixture.cleanUp();
            context.setBlockState(CHEST, Blocks.AIR.getDefaultState());
        }
    }

    private static Task task(UUID colony, TaskType type, ResourceType resource, UUID worker) {
        Task task = VillageColonyMod.TASKS.create(colony, type, TaskPriority.PRODUCTION, resource, 4);

        task.reserveFor(worker);
        return task;
    }

    private static void samples(TestContext context, UUID worker, long seconds) {
        for (long second = 0; second < seconds; second++) {
            TaskProgressWatch.sample(context.getWorld(), worker, WorkTime.State.WALK);
        }
    }
}
