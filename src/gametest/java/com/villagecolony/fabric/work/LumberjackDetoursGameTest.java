package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.fabric.integration.VillageTrees;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * O lenhador preso tenta um desvio antes de largar a árvore — P7b, 2026-10-11.
 * Ele está fechado numa caixa de terra; a árvore fica do lado de fora.
 */
public class LumberjackDetoursGameTest implements FabricGameTest {

    /** Regra 576: pule a árvore sem acesso e mantenha o pedido para a próxima. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_tree_access", tickLimit = 40)
    public void aLumberjackSkipsAnUnreachableTree(TestContext context) {
        var world = context.getWorld();
        BlockPos reachable = new BlockPos(4, 6, 4);
        BlockPos reachableStand = reachable.east().south();
        BlockPos isolated = new BlockPos(8, 6, 2);
        BlockPos isolatedStand = isolated.north();
        BlockPos start = reachableStand.east(3);
        BlockPos chest = start.down(4);
        for (BlockPos feet : BlockPos.iterate(reachableStand, start)) {
            context.setBlockState(feet.down(), Blocks.STONE.getDefaultState());
        }
        context.setBlockState(isolatedStand.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(reachable.west().down(), Blocks.STONE.getDefaultState());
        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        for (BlockPos tree : List.of(isolated, reachable)) {
            context.setBlockState(tree.down(), Blocks.DIRT.getDefaultState());
            for (int y = 0; y < 4; y++) {
                context.setBlockState(tree.up(y), Blocks.OAK_LOG.getDefaultState());
            }
            context.setBlockState(tree.up(3).north(), Blocks.OAK_LEAVES.getDefaultState());
        }

        BlockPos isolatedBase = context.getAbsolutePos(isolated);
        BlockPos reachableBase = context.getAbsolutePos(reachable);
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, start);
        villager.setOnGround(true);
        UUID colonyId = UUID.randomUUID();
        Task task = VillageColonyMod.TASKS.create(
                colonyId, TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 4);
        task.reserveFor(villager.getUuid());
        var storage = WorkerStorage.of(villager.getUuid(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest)));
        var job = new LumberjackWork.Job(task, villager.getBlockPos());
        VillageTrees.rememberTree(colonyId, isolatedBase);
        VillageTrees.rememberTree(colonyId, reachableBase);

        try {
            var blockedPath = villager.getNavigation().findPathTo(context.getAbsolutePos(isolatedStand), 0);
            var openPath = villager.getNavigation().findPathTo(context.getAbsolutePos(reachableStand), 0);
            context.assertTrue(blockedPath == null || !blockedPath.reachesTarget(), "a árvore mais perto precisa estar isolada");
            context.assertTrue(openPath != null && openPath.reachesTarget(), "a segunda árvore precisa ter caminho");

            TreeChoice.startNextTree(world, villager, job, storage, true);
            context.assertFalse(job.plan != null && job.plan.base().equals(isolatedBase),
                    "o lenhador escolheu a árvore mais perto, mesmo sem caminho até ela");
            context.assertFalse(TreeClaims.isTaken(isolatedBase), "a árvore sem caminho ficou reservada");
            context.assertTrue(TreeMarks.isOutOfReach(world, isolatedBase)
                            && TreeMarks.isOutOfReach(world, isolatedBase.up()),
                    "a árvore sem caminho precisa ficar em espera pelo tronco inteiro");
            context.assertTrue(job.plan == null && task.state() == TaskState.RESERVED,
                    "o pedido de madeira deve aguardar a próxima busca");

            TreeChoice.startNextTree(world, villager, job, storage, true);
            context.assertTrue(job.plan != null && job.plan.base().equals(reachableBase),
                    "a árvore sem caminho não ficou em espera para dar lugar à alcançável");
            context.assertTrue(task.state() == TaskState.EXECUTING && WorkTargets.of(villager.getUuid())
                            .filter(context.getAbsolutePos(reachableStand)::equals).isPresent(),
                    "o mesmo pedido precisa começar com o lenhador a caminho da árvore alcançável");
        } finally {
            if (job.plan != null) {
                TreeClaims.unclaim(job.plan);
            }
            WorkTargets.clear(villager.getUuid());
            VillageColonyMod.TASKS.remove(task.id());
            villager.discard();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_approach", tickLimit = 40)
    public void aBoxedInLumberjackDigsItsWayToTheTree(TestContext context) {
        for (int x = 0; x <= 7; x++) {
            for (int z = 0; z <= 7; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT.getDefaultState());
            }
        }

        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                for (int y = 2; y <= 4; y++) {
                    boolean inside = x == 2 && z == 2 && y <= 3;
                    context.setBlockState(new BlockPos(x, y, z),
                            inside ? Blocks.AIR.getDefaultState() : Blocks.DIRT.getDefaultState());
                }
            }
        }

        BlockPos tree = new BlockPos(6, 2, 6);

        for (int y = 0; y < 4; y++) {
            context.setBlockState(tree.up(y), Blocks.OAK_LOG.getDefaultState());
        }

        context.setBlockState(tree.up(3).north(), Blocks.OAK_LEAVES.getDefaultState());

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        Task task = VillageColonyMod.TASKS.create(
                UUID.randomUUID(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 4);

        try {
            LumberjackWork.Job job = new LumberjackWork.Job(task, context.getAbsolutePos(new BlockPos(4, 2, 4)));
            job.plan = TreeHarvester.plan(context.getWorld(), context.getAbsolutePos(tree));

            context.assertTrue(LumberjackDetours.tryDetour(context.getWorld(), villager, job, "test"),
                    "preso na caixa, o lenhador não achou desvio até a árvore");
            context.assertTrue(job.detour != null && job.detour.steps() > 0, "o desvio começou sem passos");

            job.detour = null;
            job.detours = LumberjackDetours.PER_TREE;

            context.assertFalse(LumberjackDetours.tryDetour(context.getWorld(), villager, job, "test"),
                    "passou do limite de desvios por árvore");
        } finally {
            VillageColonyMod.TASKS.remove(task.id());
            villager.discard();

            // A bateria roda num mundo só: a caixa e a árvore não ficam para o vizinho.
            for (int x = 0; x <= 7; x++) {
                for (int z = 0; z <= 7; z++) {
                    for (int y = 1; y <= 6; y++) {
                        context.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState());
                    }
                }
            }
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_alternate_approach", tickLimit = 40)
    public void aLumberjackRetriesFromAReachableSide(TestContext context) {
        BlockPos tree = new BlockPos(4, 6, 4);
        BlockPos isolated = tree.west();
        BlockPos accessible = tree.east().south();
        for (BlockPos feet : BlockPos.iterate(accessible, accessible.east(3))) {
            context.setBlockState(feet.down(), Blocks.STONE.getDefaultState());
        }
        context.setBlockState(isolated.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(tree.down(), Blocks.DIRT.getDefaultState());
        for (int y = 0; y < 4; y++) {
            context.setBlockState(tree.up(y), Blocks.OAK_LOG.getDefaultState());
        }
        context.setBlockState(tree.up(3).north(), Blocks.OAK_LEAVES.getDefaultState());
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, accessible.east(3));
        villager.setOnGround(true);
        Task task = VillageColonyMod.TASKS.create(
                UUID.randomUUID(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 4);

        try {
            BlockPos trunk = context.getAbsolutePos(tree);
            BlockPos original = TreeChoice.approachTo(context.getWorld(), trunk);
            context.assertTrue(original.equals(context.getAbsolutePos(isolated)), "o primeiro lado precisa ser o isolado");
            var blocked = villager.getNavigation().findPathTo(original, 0);
            context.assertTrue(blocked == null || !blocked.reachesTarget(), "o primeiro lado precisa ficar inalcançável");
            var reachable = villager.getNavigation().findPathTo(context.getAbsolutePos(accessible), 0);
            context.assertTrue(reachable != null && reachable.reachesTarget(), "o lado alternativo precisa ter caminho");

            LumberjackWork.Job job = new LumberjackWork.Job(task, trunk);
            job.plan = TreeHarvester.plan(context.getWorld(), trunk);
            WorkTargets.set(villager.getUuid(), original, 0);
            context.assertTrue(LumberjackDetours.tryDetour(context.getWorld(), villager, job, "test")
                            && job.detour == null && WorkTargets.of(villager.getUuid())
                            .filter(context.getAbsolutePos(accessible)::equals).isPresent(),
                    "o lenhador deixou de usar o outro lado alcançável do tronco");
        } finally {
            WorkTargets.clear(villager.getUuid());
            villager.discard();
            VillageColonyMod.TASKS.remove(task.id());
        }
        context.complete();
    }

    /** Regra 449: o lenhador parado com pedido de madeira disponível tem o motivo dito, na ordem da reserva. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_demand_reason")
    public void anIdleLumberjackSaysWhyItLeavesTheWoodRequest(TestContext context) {
        var world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        UUID villager = UUID.randomUUID();
        com.villagecolony.core.type.ColonyPos chest = com.villagecolony.fabric.adapter.MinecraftTypeAdapter
                .toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2)));
        var worker = VillageColonyMod.WORKERS.register(villager, colonyId);
        worker.assign(com.villagecolony.core.worker.model.ProfessionType.LUMBERJACK);
        Task task = VillageColonyMod.TASKS.create(colonyId, TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG, 4);

        try {
            context.assertTrue(LumberjackReport.whyNotTaken(world, worker, task).equals("NO_CHEST"),
                    "sem baú: " + LumberjackReport.whyNotTaken(world, worker, task));
            VillageColonyMod.STORAGES.register(com.villagecolony.core.storage.model.WorkerStorage.of(villager, chest));
            context.assertTrue(LumberjackReport.whyNotTaken(world, worker, task).equals("NOT_LOADED"),
                    "fora do mundo: " + LumberjackReport.whyNotTaken(world, worker, task));
            worker.rest(com.villagecolony.core.type.Capability.COLLECT_WOOD);
            context.assertTrue(LumberjackReport.whyNotTaken(world, worker, task).equals("RESTING"),
                    "descansando: " + LumberjackReport.whyNotTaken(world, worker, task));
        } finally {
            task.cancel();
            VillageColonyMod.TASKS.remove(task.id());
            VillageColonyMod.STORAGES.remove(villager);
            VillageColonyMod.WORKERS.remove(villager);
        }

        context.complete();
    }
}
