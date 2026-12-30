package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.fabric.integration.VillageTrees;
import com.villagecolony.fabric.integration.WorkerEquipment;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Items;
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
            context.assertTrue(job.plan != null && job.plan.base().equals(reachableBase),
                    "uma árvore conhecida e alcançável deve assumir o pedido na mesma busca");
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

    /** Regra 576: perder a passagem com o pedido em andamento dá vez a uma árvore alcançável. */
    /** Regra 819: sem outra árvore ao lado, ele fica com o pedido e procura mais longe; só depois de três é que o devolve. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_keeps_request", tickLimit = 40)
    public void aLumberjackKeepsTheRequestWhenHeLeavesATree(TestContext context) {
        var world = context.getWorld();
        // Uma árvore por vez: na terceira falha da mesma árvore vale a Regra 622, que a corta de longe.
        List<BlockPos> trees = List.of(new BlockPos(2, 6, 2), new BlockPos(6, 6, 2), new BlockPos(2, 6, 6), new BlockPos(6, 6, 6));
        BlockPos chest = new BlockPos(1, 2, 1);

        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        for (BlockPos tree : trees) {
            context.setBlockState(tree.down(), Blocks.DIRT.getDefaultState());
            for (int y = 0; y < 4; y++) {
                context.setBlockState(tree.up(y), Blocks.OAK_LOG.getDefaultState());
            }
            context.setBlockState(tree.up(3).north(), Blocks.OAK_LEAVES.getDefaultState());
        }

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(4, 2, 4));
        villager.setAiDisabled(true);
        UUID workerId = villager.getUuid();
        Task task = VillageColonyMod.TASKS.create(
                UUID.randomUUID(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 4);
        task.reserveFor(workerId);
        task.start();
        var storage = WorkerStorage.of(workerId, MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest)));
        var job = new LumberjackWork.Job(task, villager.getBlockPos());

        try {
            for (int left = 1; left <= TreeSearchRest.TREES_LEFT; left++) {
                BlockPos tree = context.getAbsolutePos(trees.get(left - 1));
                job.plan = TreeHarvester.plan(world, tree);
                var outcome = LumberjackDetours.recoverOrGiveUp(world, villager, job, storage, "teste");
                context.assertTrue(outcome == LumberjackWork.Outcome.WORKED && task.isHeld() && job.plan == null,
                        "Regra 819: na árvore " + left + " ele devolveu o pedido");
                context.assertTrue(TreeMarks.isOutOfReach(world, tree),
                        "a árvore sem acesso não ficou de lado");
            }

            job.plan = TreeHarvester.plan(world, context.getAbsolutePos(trees.getLast()));
            context.assertTrue(LumberjackDetours.recoverOrGiveUp(world, villager, job, storage, "teste")
                    == LumberjackWork.Outcome.DONE && !task.isHeld(), "depois de três árvores ele devia devolver o pedido");
        } finally {
            if (job.plan != null) {
                TreeClaims.unclaim(job.plan);
            }
            WorkTargets.clear(workerId);
            VillageColonyMod.TASKS.remove(task.id());
            villager.discard();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_route_lost", tickLimit = 880)
    public void aLumberjackFellsAnotherTreeWhenItsRouteCloses(TestContext context) {
        BlockPos first = new BlockPos(13, 2, 4);
        BlockPos other = new BlockPos(2, 2, 4);
        BlockPos start = new BlockPos(8, 2, 4);
        BlockPos chest = new BlockPos(6, 2, 6);
        BlockPos door = new BlockPos(10, 2, 4);
        BlockPos corner = new BlockPos(15, 8, 8);
        Arena.clear(context, BlockPos.ORIGIN, corner);
        for (BlockPos at : BlockPos.iterate(new BlockPos(0, 1, 0), corner)) {
            boolean enclosure = at.getX() == 0 || at.getX() == 15 || at.getZ() == 0 || at.getZ() == 8;
            boolean partition = at.getX() == door.getX() && !at.equals(door) && !at.equals(door.up());
            if (at.getY() == 1 || at.getY() == corner.getY() || enclosure || partition) {
                context.setBlockState(at, Blocks.BEDROCK.getDefaultState());
            }
        }
        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        for (BlockPos tree : List.of(first, other)) {
            context.setBlockState(tree.down(), Blocks.DIRT.getDefaultState());
            for (int y = 0; y < 4; y++) {
                context.setBlockState(tree.up(y), Blocks.OAK_LOG.getDefaultState());
            }
            context.setBlockState(tree.up(3).north(), Blocks.OAK_LEAVES.getDefaultState());
        }
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        var world = context.getWorld();
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, start);
        villager.setBreedingAge(0);
        villager.setOnGround(true);
        UUID workerId = villager.getUuid();
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(villager.getBlockPos()));
        ColonyFixture fixture = ColonyFixture.create().owning(colony).owning(workerId);
        VillageColonyMod.WORKERS.register(workerId, colony.id()).assign(ProfessionType.LUMBERJACK);
        WorkerEquipment.equip(world, VillageColonyMod.WORKERS.ofColony(colony.id()));
        VillageColonyMod.STORAGES.register(WorkerStorage.of(
                workerId, MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));
        Task task = VillageColonyMod.TASKS.create(
                colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 4);
        task.reserveFor(workerId);
        BlockPos firstBase = context.getAbsolutePos(first);
        BlockPos otherBase = context.getAbsolutePos(other);
        VillageTrees.rememberTree(colony.id(), firstBase);
        VillageTrees.rememberTree(colony.id(), otherBase);

        context.runAtEveryTick(() -> {
            Arena.forceChunks(context, BlockPos.ORIGIN, corner, true);
            Arena.alive(context, villager);
            if (!TreeClaims.isTaken(otherBase)) {
                return;
            }
            // Usa a memória que o cérebro Vanilla segue para o destino publicado pelo lenhador (ADR-004).
            WorkTargets.of(workerId).ifPresent(target -> {
                var brain = villager.getBrain();
                if (brain.getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET)
                        .filter(walk -> walk.getLookTarget().getBlockPos().equals(target)).isEmpty()) {
                    brain.remember(MemoryModuleType.WALK_TARGET,
                            new WalkTarget(target, 0.5F, WorkTargets.arrivalOf(workerId)));
                }
            });
        });

        LumberjackWork.run(world, colony);
        context.runAtTick(2, () -> {
            try {
                context.assertTrue(TreeClaims.isTaken(firstBase), "o lenhador precisa reservar primeiro a árvore mais perto");
                context.setBlockState(door, Blocks.BEDROCK.getDefaultState());
                context.setBlockState(door.up(), Blocks.BEDROCK.getDefaultState());
                villager.getNavigation().stop();
                context.assertTrue(TreeApproach.find(world, villager, firstBase).isEmpty(), "a passagem precisa estar fechada");
                context.assertTrue(TreeApproach.find(world, villager, otherBase).isPresent(), "a outra árvore precisa ter caminho");
            } catch (RuntimeException | Error failure) {
                fixture.cleanUp();
                Arena.clear(context, BlockPos.ORIGIN, corner);
                throw failure;
            }
        });

        context.runAtTick(860, () -> {
            try {
                context.assertTrue(TreeMarks.isOutOfReach(world, firstBase) && TreeMarks.isOutOfReach(world, firstBase.up()),
                        "o tronco inteiro da árvore bloqueada precisa ficar em espera");
                context.assertFalse(TreeClaims.isTaken(firstBase), "a árvore em espera não deve ficar reservada");
                context.assertTrue(task.releaseReason().isEmpty(),
                        "o lenhador insistiu no tronco bloqueado e devolveu o pedido à fila");
                context.assertTrue(world.getBlockState(firstBase).isOf(Blocks.OAK_LOG), "a árvore sem acesso deve ficar de pé");
                for (int y = 0; y < 4; y++) {
                    context.assertFalse(world.getBlockState(otherBase.up(y)).isOf(Blocks.OAK_LOG),
                            "o lenhador precisa cortar todas as toras da outra árvore. Posição: "
                                    + villager.getBlockPos().toShortString() + ", destino: " + WorkTargets.of(workerId));
                }
                var inventory = (ChestBlockEntity) world.getBlockEntity(context.getAbsolutePos(chest));
                context.assertTrue(inventory != null && inventory.count(Items.OAK_LOG) == 4,
                        "as quatro toras da segunda árvore precisam chegar ao baú");
            } finally {
                fixture.cleanUp();
                Arena.clear(context, BlockPos.ORIGIN, corner);
            }
            context.complete();
        });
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
