package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.integration.VillageTrees;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

/**
 * O lenhador corta primeiro a árvore do centro da vila — pedido do autor, 2026-11-01:
 * árvores no miolo obstruem caminhos e portas.
 */
public class TreeNearestGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_grove", tickLimit = 20)
    public void theLumberjackTakesTheCentralTreeBeforeTheEdge(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        // Quarenta acima do piso, fora do alcance das outras arenas.
        BlockPos centre = context.getAbsolutePos(new BlockPos(1, 42, 1));
        BlockPos edge = context.getAbsolutePos(new BlockPos(7, 42, 7));
        VillagerEntity lumberjack = context.spawnEntity(EntityType.VILLAGER, new BlockPos(7, 2, 6));
        lumberjack.refreshPositionAndAngles(edge.getX() + 0.5, edge.getY(), edge.getZ() - 0.5, 0, 0);
        VillageBounds box = new VillageBounds(
                centre.getX() - 7, centre.getY() - 5, centre.getZ() - 7,
                centre.getX() + 7, centre.getY() + 5, centre.getZ() + 7);
        Task task = Task.create(colonyId, TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 8);

        try {
            world.setBlockState(centre, Blocks.OAK_LOG.getDefaultState());
            world.setBlockState(edge, Blocks.OAK_LOG.getDefaultState());
            VillageTrees.rememberTree(colonyId, centre);
            VillageTrees.rememberTree(colonyId, edge);

            Optional<BlockPos> chosen = WantedTree.byZone(world, new LumberjackWork.Job(task, centre), centre, box,
                    log -> true);

            context.assertTrue(chosen.map(centre::equals).orElse(false),
                    "a árvore do centro devia vir antes da borda: " + chosen);
        } finally {
            world.setBlockState(centre, Blocks.AIR.getDefaultState());
            world.setBlockState(edge, Blocks.AIR.getDefaultState());
            lumberjack.discard();
        }

        context.complete();
    }

    /** Regras 198 e 524: a árvore do centro vence a que está ao lado dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_grove", tickLimit = 20)
    public void theCentreWinsOverTheTreeBesideHim(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos centre = context.getAbsolutePos(new BlockPos(1, 48, 1));
        BlockPos inner = centre.east(20);
        BlockPos beside = centre.east(40);
        VillageBounds box = new VillageBounds(
                centre.getX() - 50, centre.getY() - 5, centre.getZ() - 50,
                centre.getX() + 50, centre.getY() + 5, centre.getZ() + 50);
        Task task = Task.create(colonyId, TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 8);

        try {
            world.setBlockState(inner, Blocks.OAK_LOG.getDefaultState());
            world.setBlockState(beside, Blocks.OAK_LOG.getDefaultState());
            VillageTrees.rememberTree(colonyId, inner);
            VillageTrees.rememberTree(colonyId, beside);

            Optional<BlockPos> chosen = WantedTree.byZone(world, new LumberjackWork.Job(task, centre), beside.east(), box,
                    log -> log.equals(inner) || log.equals(beside));

            context.assertTrue(chosen.map(inner::equals).orElse(false),
                    "a árvore do centro devia vir antes da que está ao lado dele: " + chosen);
        } finally {
            world.setBlockState(inner, Blocks.AIR.getDefaultState());
            world.setBlockState(beside, Blocks.AIR.getDefaultState());
        }

        context.complete();
    }

    /**
     * Regra 569 (jogo da 0.4.276: 35 blocos, na mediana, entre uma árvore e a seguinte): fora do centro, vale a árvore da
     * vila mais perto dele, e não a faixa de dentro.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_grove", tickLimit = 20)
    public void pastTheCentreTheTreeNearestToHimWins(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos centre = context.getAbsolutePos(new BlockPos(1, 60, 1));
        BlockPos inner = centre.east(26);
        BlockPos beside = centre.east(44);
        VillageBounds box = new VillageBounds(
                centre.getX() - 50, centre.getY() - 5, centre.getZ() - 50,
                centre.getX() + 50, centre.getY() + 5, centre.getZ() + 50);
        Task task = Task.create(colonyId, TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 8);

        try {
            world.setBlockState(inner, Blocks.OAK_LOG.getDefaultState());
            world.setBlockState(beside, Blocks.OAK_LOG.getDefaultState());
            VillageTrees.rememberTree(colonyId, inner);
            VillageTrees.rememberTree(colonyId, beside);

            Optional<BlockPos> chosen = WantedTree.byZone(world, new LumberjackWork.Job(task, centre), beside.east(), box,
                    log -> log.equals(inner) || log.equals(beside));

            context.assertTrue(chosen.map(beside::equals).orElse(false),
                    "Regra 569: fora do centro, a árvore ao lado dele devia vir antes da de dentro: " + chosen);
        } finally {
            world.setBlockState(inner, Blocks.AIR.getDefaultState());
            world.setBlockState(beside, Blocks.AIR.getDefaultState());
        }

        context.complete();
    }

    /**
     * Regra 404: com a obra aberta pedindo tora, o lenhador corta a árvore mais perto dele, e não a do centro.
     * No jogo da 0.4.160 ele andou de 100 a 200 blocos entre o bosque (x -103) e árvores soltas no miolo, enquanto a cerca
     * de toras da plantação esperava 58 vezes pela tora.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_for_the_build", tickLimit = 20)
    public void withTheBuildAskingForLogsTheNearestTreeWins(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos centre = context.getAbsolutePos(new BlockPos(1, 54, 1));
        BlockPos inner = centre.east(20);
        BlockPos beside = centre.east(40);
        com.villagecolony.core.colony.model.Colony colony = com.villagecolony.core.colony.model.Colony.create(
                UUID.randomUUID(), com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(centre));
        VillageBounds box = new VillageBounds(
                centre.getX() - 50, centre.getY() - 5, centre.getZ() - 50,
                centre.getX() + 50, centre.getY() + 5, centre.getZ() + 50);
        VillagerEntity lumberjack = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        Task task = Task.create(colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 8);
        com.villagecolony.core.construction.model.ConstructionProject project =
                com.villagecolony.core.construction.model.ConstructionProject.plan(colony.id(),
                        com.villagecolony.core.construction.model.Blueprint.of(
                                com.villagecolony.core.type.ResourceId.vanilla("village/plains/houses/log_fence_test"),
                                java.util.List.of(new com.villagecolony.core.construction.model.BlueprintBlock(
                                        new com.villagecolony.core.type.ColonyPos(0, 0, 0),
                                        com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toResourceId(Blocks.OAK_LOG)))),
                        com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(centre.south(3)));

        lumberjack.setAiDisabled(true);
        lumberjack.refreshPositionAndAngles(beside.getX() + 1.5, beside.getY(), beside.getZ() + 0.5, 0, 0);

        try {
            com.villagecolony.VillageColonyMod.COLONIES.register(colony);
            world.setBlockState(inner, Blocks.OAK_LOG.getDefaultState());
            world.setBlockState(beside, Blocks.OAK_LOG.getDefaultState());
            VillageTrees.rememberTree(colony.id(), inner);
            VillageTrees.rememberTree(colony.id(), beside);
            ResourceSearches.Plan search = new ResourceSearches.Plan(centre, 64, pos -> true);
            java.util.function.Predicate<BlockPos> ours = log -> log.equals(inner) || log.equals(beside);

            Optional<BlockPos> calm = WantedTree.find(world, new LumberjackWork.Job(task, centre), lumberjack, search,
                    Optional.of(box), ours, log -> true);

            context.assertTrue(calm.map(inner::equals).orElse(false),
                    "sem obra pedindo tora, a árvore do centro devia vencer (Regra 198): " + calm);

            project.moveTo(com.villagecolony.core.construction.model.ConstructionState.PREPARING);
            project.moveTo(com.villagecolony.core.construction.model.ConstructionState.BUILDING);
            com.villagecolony.VillageColonyMod.CONSTRUCTIONS.register(project);

            Optional<BlockPos> chosen = WantedTree.find(world, new LumberjackWork.Job(task, centre), lumberjack, search,
                    Optional.of(box), ours, log -> true);

            context.assertTrue(chosen.map(beside::equals).orElse(false),
                    "Regra 404: com a obra pedindo tora, o lenhador foi à árvore de dentro, longe dele: " + chosen);
        } finally {
            com.villagecolony.VillageColonyMod.CONSTRUCTIONS.forget(project.id(),
                    com.villagecolony.core.construction.service.RemovalAudit.playerCancellation());
            com.villagecolony.VillageColonyMod.COLONIES.remove(colony.id());
            world.setBlockState(inner, Blocks.AIR.getDefaultState());
            world.setBlockState(beside, Blocks.AIR.getDefaultState());
            lumberjack.discard();
        }

        context.complete();
    }

    /**
     * Regra 667 (jogo da 0.4.306: 74 blocos, em média, entre uma árvore e a seguinte): a árvore de dentro da vila a mais de
     * 40 blocos a mais que a árvore ao lado dele fica para depois, mesmo com a de perto fora da caixa.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_beside_him", tickLimit = 20)
    public void theTreeBesideHimWinsOverTheOneAcrossTheVillage(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos centre = context.getAbsolutePos(new BlockPos(1, 72, 1));
        BlockPos across = centre.west(30);
        BlockPos outside = centre.east(34);
        com.villagecolony.core.colony.model.Colony colony = com.villagecolony.core.colony.model.Colony.create(
                UUID.randomUUID(), com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(centre));
        VillageBounds box = new VillageBounds(
                centre.getX() - 32, centre.getY() - 5, centre.getZ() - 32,
                centre.getX() + 32, centre.getY() + 5, centre.getZ() + 32);
        VillagerEntity lumberjack = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        Task task = Task.create(colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 8);

        lumberjack.setAiDisabled(true);
        lumberjack.refreshPositionAndAngles(outside.getX() + 1.5, outside.getY(), outside.getZ() + 0.5, 0, 0);

        try {
            com.villagecolony.VillageColonyMod.COLONIES.register(colony);
            world.setBlockState(across, Blocks.OAK_LOG.getDefaultState());
            world.setBlockState(outside, Blocks.OAK_LOG.getDefaultState());
            VillageTrees.rememberTree(colony.id(), across);
            VillageTrees.rememberTree(colony.id(), outside);
            ResourceSearches.Plan search = new ResourceSearches.Plan(centre, 64, pos -> true);
            java.util.function.Predicate<BlockPos> ours = log -> log.equals(across) || log.equals(outside);

            Optional<BlockPos> chosen = WantedTree.find(world, new LumberjackWork.Job(task, centre), lumberjack, search,
                    Optional.of(box), ours, log -> true);

            context.assertTrue(chosen.map(outside::equals).orElse(false),
                    "Regra 667: o lenhador atravessou a vila com uma árvore ao lado dele: " + chosen);
        } finally {
            com.villagecolony.VillageColonyMod.COLONIES.remove(colony.id());
            world.setBlockState(across, Blocks.AIR.getDefaultState());
            world.setBlockState(outside, Blocks.AIR.getDefaultState());
            lumberjack.discard();
        }

        context.complete();
    }

    /**
     * Regra 457 (G4 C do jogo da 0.4.209, nota T3: "o lenhador deve tirar primeiro as árvores de dentro da vila"): a
     * árvore natural dentro da vila vem antes do bosque da casa do lenhador, mesmo com ele ao lado do bosque.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_inside_first", tickLimit = 20)
    public void aTreeInsideTheVillageComesBeforeHisGrove(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos centre = context.getAbsolutePos(new BlockPos(1, 54, 1));
        BlockPos inner = centre.east(10);
        BlockPos grove = centre.east(48);
        com.villagecolony.core.colony.model.Colony colony = com.villagecolony.core.colony.model.Colony.create(
                UUID.randomUUID(), com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(centre));
        VillageBounds box = new VillageBounds(
                centre.getX() - 60, centre.getY() - 5, centre.getZ() - 60,
                centre.getX() + 60, centre.getY() + 5, centre.getZ() + 60);
        com.villagecolony.core.construction.model.Building house = new com.villagecolony.core.construction.model.Building(
                UUID.randomUUID(), colony.id(),
                new com.villagecolony.core.type.ResourceId("villagecolony", "colony/plains/majest_lumberjack"),
                com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(centre.east(42).north(3)),
                com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(centre.east(46).north(1).up(4)));
        VillagerEntity lumberjack = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        Task task = Task.create(colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 8);

        lumberjack.setAiDisabled(true);
        lumberjack.refreshPositionAndAngles(grove.getX() + 1.5, grove.getY(), grove.getZ() + 0.5, 0, 0);

        try {
            com.villagecolony.VillageColonyMod.COLONIES.register(colony);
            com.villagecolony.VillageColonyMod.BUILDINGS.register(house);
            world.setBlockState(inner, Blocks.OAK_LOG.getDefaultState());
            world.setBlockState(grove, Blocks.OAK_LOG.getDefaultState());
            VillageTrees.rememberTree(colony.id(), inner);
            VillageTrees.rememberTree(colony.id(), grove);
            ResourceSearches.Plan search = new ResourceSearches.Plan(centre, 64, pos -> true);
            java.util.function.Predicate<BlockPos> ours = log -> log.equals(inner) || log.equals(grove);

            Optional<BlockPos> chosen = WantedTree.find(world, new LumberjackWork.Job(task, centre), lumberjack, search,
                    Optional.of(box), ours, log -> true);

            context.assertTrue(chosen.map(inner::equals).orElse(false),
                    "Regra 457: o lenhador foi ao bosque dele antes da árvore de dentro da vila: " + chosen);
        } finally {
            com.villagecolony.VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            com.villagecolony.VillageColonyMod.COLONIES.remove(colony.id());
            world.setBlockState(inner, Blocks.AIR.getDefaultState());
            world.setBlockState(grove, Blocks.AIR.getDefaultState());
            lumberjack.discard();
        }

        context.complete();
    }

    /**
     * Regra 741 (jogo da 0.4.329: 60 blocos, em média, entre uma árvore e a seguinte, com outra a 14): a árvore ao lado dele
     * vale mesmo que a vila ainda não a conheça.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_seen_beside_him", tickLimit = 20)
    public void theTreeBesideHimIsSeenBeforeTheVillageKnowsIt(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos centre = context.getAbsolutePos(new BlockPos(1, 78, 1));
        BlockPos known = centre.west(30);
        BlockPos seen = centre.east(28);
        com.villagecolony.core.colony.model.Colony colony = com.villagecolony.core.colony.model.Colony.create(
                UUID.randomUUID(), com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(centre));
        VillageBounds box = new VillageBounds(
                centre.getX() - 40, centre.getY() - 5, centre.getZ() - 40,
                centre.getX() + 40, centre.getY() + 5, centre.getZ() + 40);
        VillagerEntity lumberjack = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        Task task = Task.create(colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 8);

        lumberjack.setAiDisabled(true);
        lumberjack.refreshPositionAndAngles(seen.getX() + 8.5, seen.getY(), seen.getZ() + 0.5, 0, 0);

        try {
            com.villagecolony.VillageColonyMod.COLONIES.register(colony);
            world.setBlockState(known, Blocks.OAK_LOG.getDefaultState());
            world.setBlockState(seen, Blocks.OAK_LOG.getDefaultState());
            world.setBlockState(seen.up(), Blocks.OAK_LEAVES.getDefaultState());
            VillageTrees.rememberTree(colony.id(), known);
            java.util.function.Predicate<BlockPos> ours = log -> log.equals(known) || log.equals(seen);

            Optional<BlockPos> chosen = WantedTree.find(world, new LumberjackWork.Job(task, known.west(200)), lumberjack,
                    new ResourceSearches.Plan(centre, 64, pos -> true), Optional.of(box), ours, log -> true);

            context.assertTrue(chosen.map(seen::equals).orElse(false),
                    "Regra 741: o lenhador saiu para a árvore longe, com uma a 8 blocos dele: " + chosen);
        } finally {
            com.villagecolony.VillageColonyMod.COLONIES.remove(colony.id());
            world.setBlockState(known, Blocks.AIR.getDefaultState());
            world.setBlockState(seen.up(), Blocks.AIR.getDefaultState());
            world.setBlockState(seen, Blocks.AIR.getDefaultState());
            lumberjack.discard();
        }

        context.complete();
    }
}
