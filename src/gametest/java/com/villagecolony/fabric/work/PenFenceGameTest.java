package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Regra 416 (jogo 0.4.155: o curral grande fechou com 283 de 297 peças, "skips ... dandelion is in the way", e ficou
 * aberto ao lado da porteira até o jogador pôr três cercas): a obra tira flor e chão natural do lugar da cerca e da
 * porteira do curral, e nunca risca uma cerca de curral que não foi posta.
 */
public final class PenFenceGameTest implements FabricGameTest {

    /** O que está no lugar de cada peça da cerca, de oeste para leste: a última é a porteira... e um baú. */
    private static final List<Block> IN_THE_WAY = List.of(Blocks.DANDELION, Blocks.SANDSTONE, Blocks.POPPY, Blocks.CHEST);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_fence", tickLimit = 20)
    public void aPenFenceIsNeverStruckOffWhileMissing(TestContext context) {
        var world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(1, 2, 1));
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(corner));
        VillageColonyMod.COLONIES.register(colony);
        ColonyFixture owned = ColonyFixture.create().owning(colony);

        try {
            ConstructionProject project = penRow(world, colony, corner);
            List<BlueprintBlock> walls = walls(project);
            var job = new BuilderWork.Job(
                    Task.create(colony.id(), TaskType.BUILD, TaskPriority.CONSTRUCTION, ResourceType.GRASS_BLOCK, 1),
                    project.id());

            for (BlueprintBlock wall : walls) {
                BlockPos at = MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(wall));
                BuilderPlacement.placeOne(world, project, job, UUID.randomUUID(), wall, at);
                boolean standing = world.getBlockState(at).isIn(BlockTags.FENCES)
                        || world.getBlockState(at).isIn(BlockTags.FENCE_GATES);
                context.assertTrue(standing || project.remaining().contains(wall),
                        "Regra 416: a cerca do curral em " + at.toShortString() + " foi riscada sem ser posta, sobre "
                                + world.getBlockState(at).getBlock());
            }
        } finally {
            clearRow(world, corner);
            owned.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_fence", tickLimit = 20)
    public void thePenClosesWithItsFenceOverFlowersAndNaturalGround(TestContext context) {
        var world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(1, 2, 6));
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(corner));
        VillageColonyMod.COLONIES.register(colony);
        ColonyFixture owned = ColonyFixture.create().owning(colony);

        try {
            ConstructionProject project = penRow(world, colony, corner);
            List<BlueprintBlock> walls = walls(project);

            BuildClosing.finishBySurging(world, colony, project);

            context.assertTrue(project.state() == ConstructionState.COMPLETED, "a obra devia fechar");
            for (int index = 0; index < walls.size(); index++) {
                BlockPos at = MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(walls.get(index)));
                BlockState now = world.getBlockState(at);
                if (IN_THE_WAY.get(walls.get(index).offset().x()) == Blocks.CHEST) {
                    context.assertTrue(now.isOf(Blocks.CHEST), "Regra 3: o baú no lugar da cerca devia ficar");
                } else {
                    context.assertTrue(now.isIn(BlockTags.FENCES) || now.isIn(BlockTags.FENCE_GATES),
                            "Regra 416: o curral fechou com " + now.getBlock() + " no lugar da cerca em "
                                    + at.toShortString());
                }
            }
        } finally {
            clearRow(world, corner);
            owned.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_fence_repair", tickLimit = 20)
    public void theShepherdsRoundPutsBackTheMissingFence(TestContext context) {
        var world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(1, 246, 1)); // altura própria: o curral tem 15x15
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(corner);
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        VillageColonyMod.COLONIES.register(colony);
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        List<BlockPos> walls = new ArrayList<>();

        try {
            Blueprint plan = com.villagecolony.fabric.integration.BlueprintPlacement.blueprintOf(world, colony.id(),
                    PenPlans.MODEL, origin).orElseThrow();
            for (BlueprintBlock piece : plan.blocks()) {
                Block material = MinecraftTypeAdapter.toBlock(piece.block()).orElseThrow();
                if (WayClearing.isPenWall(plan, material)) {
                    // Sem chão sob a cerca: um anel de blocos no alto tiraria o céu das arenas vizinhas, e o pastor de
                    // lá tomaria o animal por abrigado (HerdCandidates.sheltersAnimal). A cerca deixa passar a luz.
                    BlockPos at = corner.add(piece.offset().x(), piece.offset().y(), piece.offset().z());
                    world.setBlockState(at, BlockShaping.withPlanStates(piece, material.getDefaultState()),
                            Block.NOTIFY_LISTENERS);
                    walls.add(at);
                }
            }
            VillageColonyMod.BUILDINGS.register(Building.of(ConstructionProject.plan(colony.id(), plan, origin), true));

            BlockPos open = walls.get(1);
            BlockPos flower = walls.get(3);
            BlockPos chest = walls.get(5);
            world.setBlockState(open, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(flower, Blocks.DANDELION.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);

            var shepherd = context.spawnEntity(net.minecraft.entity.EntityType.VILLAGER, new BlockPos(0, 248, 0));
            ShepherdRound.start(world, colony, shepherd);

            for (BlockPos hole : List.of(open, flower)) {
                BlockState now = world.getBlockState(hole);
                context.assertTrue(now.isIn(BlockTags.FENCES) || now.isIn(BlockTags.FENCE_GATES),
                        "Regra 416: a ronda do pastor deixou " + now.getBlock() + " no buraco da cerca em "
                                + hole.toShortString());
            }
            context.assertTrue(world.getBlockState(chest).isOf(Blocks.CHEST), "Regra 3: o baú no lugar da cerca devia ficar");

            // Com metade da cerca fora, a planta relida não casa com o que está de pé: nada é posto.
            for (int index = 0; index < walls.size(); index += 2) {
                world.setBlockState(walls.get(index), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            context.assertTrue(PenRepair.repairAll(world, colony, shepherd.getUuid()) == 0,
                    "Regra 416: o conserto pôs cerca num curral que não casa com a planta");
            shepherd.discard();
        } finally {
            // Sem limpar a ronda de todos: a do pastor descartado acaba sozinha no próximo passo. A cerca sai do mundo:
            // a arena é reaproveitada, e uma porteira largada vira curral de outro teste.
            for (BlockPos wall : walls) {
                world.setBlockState(wall, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                world.setBlockState(wall.down(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            owned.cleanUp();
        }

        context.complete();
    }

    /** Uma fileira de curral: piso de grama e, por cima, três cercas e a porteira, cada uma sobre um estorvo. */
    private static ConstructionProject penRow(net.minecraft.server.world.ServerWorld world, Colony colony,
                                              BlockPos corner) {
        List<BlueprintBlock> pieces = new ArrayList<>();
        for (int x = 0; x < IN_THE_WAY.size(); x++) {
            pieces.add(new BlueprintBlock(new ColonyPos(x, 0, 0), ResourceId.vanilla("grass_block")));
            String wall = x == 2 ? "oak_fence_gate" : "oak_fence";
            pieces.add(new BlueprintBlock(new ColonyPos(x, 1, 0), ResourceId.vanilla(wall)));
        }

        ConstructionProject project = ConstructionProject.plan(colony.id(), Blueprint.of(PenPlans.MODEL, pieces),
                MinecraftTypeAdapter.toColonyPos(corner));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        for (int x = 0; x < IN_THE_WAY.size(); x++) {
            BlockPos floor = corner.east(x);
            world.setBlockState(floor.down(), Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(floor, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(floor.up(), IN_THE_WAY.get(x).getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(floor.up(2), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        return project;
    }

    /** Tira do mundo a fileira de {@link #penRow}: a arena é reaproveitada pelos outros testes. */
    private static void clearRow(net.minecraft.server.world.ServerWorld world, BlockPos corner) {
        for (int x = 0; x < IN_THE_WAY.size(); x++) {
            for (int dy = -1; dy <= 2; dy++) {
                world.setBlockState(corner.east(x).up(dy), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }

    private static List<BlueprintBlock> walls(ConstructionProject project) {
        return project.remaining().stream().filter(piece -> piece.offset().y() == 1).toList();
    }
}
