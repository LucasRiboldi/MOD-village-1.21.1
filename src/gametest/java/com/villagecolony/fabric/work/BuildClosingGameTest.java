package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * A obra nunca fica largada meio pronta — Regra 148: sem peça a pôr ela fecha pelo ciclo da colônia, e
 * parada no fim o que falta surge no lugar.
 */
public class BuildClosingGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_closing", tickLimit = 20)
    public void aStalledHalfBuiltHouseSurgesWhatIsMissingAndCloses(TestContext context) {
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(BlockPos.ORIGIN)));
        ConstructionProject project = building(context, "test_end_of_build", List.of("stone", "glass", "spruce_planks"));
        BlueprintBlock first = project.nextBlock().orElseThrow();

        // A primeira peça foi posta pelo construtor; as outras esperam material.
        context.getWorld().setBlockState(at(project, first), Blocks.STONE.getDefaultState());
        project.markPlaced(first);
        project.remaining().forEach(project::deferForMaterial);

        BuildClosing.finishBySurging(context.getWorld(), colony, project);

        context.assertTrue(project.state() == ConstructionState.COMPLETED, "a obra devia fechar: " + project.state());
        context.assertTrue(context.getBlockState(new BlockPos(3, 2, 2)).isOf(Blocks.GLASS),
                "o vidro que faltava devia surgir no lugar");
        context.assertTrue(context.getBlockState(new BlockPos(4, 2, 2)).isOf(Blocks.SPRUCE_PLANKS),
                "a tábua que faltava devia surgir no lugar");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_closing", tickLimit = 20)
    public void aBuildWithNothingLeftClosesWithoutABuilder(TestContext context) {
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(BlockPos.ORIGIN)));
        ConstructionProject project = building(context, "test_nothing_left", List.of("stone"));
        BlueprintBlock only = project.nextBlock().orElseThrow();

        context.getWorld().setBlockState(at(project, only), Blocks.STONE.getDefaultState());
        project.markPlaced(only);

        context.assertTrue(BuildClosing.closeIfDone(context.getWorld(), colony, project),
                "a obra sem peça a pôr devia fechar");
        context.assertTrue(project.state() == ConstructionState.COMPLETED, "a obra devia estar pronta");
        context.assertTrue(!BuildClosing.closeIfDone(context.getWorld(), colony, project), "fecha uma vez só");
        context.complete();
    }

    /** Fechada a casa, sai a neve que ficou sob o telhado; a do molde e a de cima do telhado ficam. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_closing_snow", tickLimit = 20)
    public void theSnowLeftUnderTheRoofGoesWhenTheHouseCloses(TestContext context) {
        snowGoes(context, (world, colony, project) -> context.assertTrue(BuildClosing.closeIfDone(world, colony, project),
                "a casa pronta devia fechar"));
    }

    /** O mesmo quando é o construtor que põe a última peça. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_closing_snow", tickLimit = 20)
    public void theSnowLeftUnderTheRoofGoesWhenTheBuilderFinishes(TestContext context) {
        snowGoes(context, (world, colony, project) -> {
            Task task = Task.create(colony.id(), TaskType.BUILD, TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 1);

            BuilderWork.complete(world, project, new BuilderWork.Job(task, project.id()), UUID.randomUUID());
        });
    }

    private interface Closing {
        void close(ServerWorld world, Colony colony, ConstructionProject project);
    }

    private static void snowGoes(TestContext context, Closing closing) {
        ServerWorld world = context.getWorld();
        com.villagecolony.gametest.Arena.clear(context, new BlockPos(0, 1, 0), new BlockPos(7, 12, 7));
        ColonyPos origin = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2)));
        Colony colony = Colony.create(UUID.randomUUID(), origin);
        List<BlueprintBlock> pieces = new java.util.ArrayList<>();

        for (int x = 0; x < 3; x++) {
            pieces.add(new BlueprintBlock(new ColonyPos(x, 0, 0), ResourceId.vanilla("spruce_planks")));
            pieces.add(new BlueprintBlock(new ColonyPos(x, 3, 0), ResourceId.vanilla("spruce_planks")));
        }

        pieces.add(new BlueprintBlock(new ColonyPos(2, 1, 0), ResourceId.vanilla("snow")));

        ConstructionProject project = ConstructionProject.plan(colony.id(),
                Blueprint.of(ResourceId.vanilla("test_snowed_house"), pieces), origin);
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        for (BlueprintBlock piece : List.copyOf(project.remaining())) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(piece)),
                    MinecraftTypeAdapter.toBlock(piece.block()).orElseThrow().getDefaultState(), Block.NOTIFY_LISTENERS);
            project.markPlaced(piece);
        }

        context.setBlockState(new BlockPos(3, 3, 2), Blocks.SNOW);
        context.setBlockState(new BlockPos(3, 6, 2), Blocks.SNOW);

        try {
            closing.close(world, colony, project);
            context.assertTrue(context.getBlockState(new BlockPos(3, 3, 2)).isAir(), "Regra 672: ficou neve dentro da casa");
            context.assertTrue(context.getBlockState(new BlockPos(4, 3, 2)).isOf(Blocks.SNOW), "Regra 672: tirou a neve do molde");
            context.assertTrue(context.getBlockState(new BlockPos(3, 6, 2)).isOf(Blocks.SNOW), "Regra 672: tirou a neve do telhado");
        } finally {
            com.villagecolony.VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            com.villagecolony.gametest.Arena.clear(context, new BlockPos(0, 1, 0), new BlockPos(7, 12, 7));
        }

        context.complete();
    }

    private static ConstructionProject building(TestContext context, String id, List<String> blocks) {
        List<BlueprintBlock> pieces = new java.util.ArrayList<>();

        for (int index = 0; index < blocks.size(); index++) {
            pieces.add(new BlueprintBlock(new ColonyPos(index, 0, 0), ResourceId.vanilla(blocks.get(index))));
        }

        ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(),
                Blueprint.of(ResourceId.vanilla(id), pieces),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2))));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        return project;
    }

    private static BlockPos at(ConstructionProject project, BlueprintBlock block) {
        return MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(block));
    }
}
