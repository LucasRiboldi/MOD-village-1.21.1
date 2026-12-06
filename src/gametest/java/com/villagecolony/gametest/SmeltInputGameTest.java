package com.villagecolony.gametest;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.coordination.WorkAssignment;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.work.SmeltInput;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * A trava SMELT_INPUT — playtest de 2026-10-08: sem minério em nenhum baú, o
 * fundidor pegou e soltou a tarefa de lingote 191 vezes em 12 minutos. A
 * reserva do pedido exige saldo livre de um insumo que possa atender ao alvo.
 */
public class SmeltInputGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(2, 2, 2);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelt_input")
    public void anIngotOrderWithoutOreIsNotEligible(TestContext context) {
        ServerWorld world = context.getWorld();

        context.setBlockState(new BlockPos(2, 1, 2), Blocks.DIRT.getDefaultState());
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());

        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        Colony colony = Colony.create(UUID.randomUUID(), chest);

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create().owning(colony);
        UUID smelter = UUID.randomUUID();

        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, chest));
        owned.owning(smelter);

        try {
            context.assertTrue(!SmeltInput.inChests(world, colony.id(), ResourceType.IRON_INGOT),
                    "o pedido de lingote ficou elegível com o baú vazio");

            // Controle: com pedra no baú, o pedido de pedra lisa é elegível. Outro
            // pedido, porque a resposta vale pelo tique.
            ChestDepositor.deposit(world, chest, Items.STONE, 4);

            context.assertTrue(SmeltInput.inChests(world, colony.id(), ResourceType.SMOOTH_STONE),
                    "o pedido de pedra lisa não ficou elegível com pedra no baú");
        } finally {
            owned.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelt_input")
    public void aBlockedOrderWaitsAndDoesNotHideAnEligibleOrder(TestContext context) {
        ServerWorld world = context.getWorld();
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        ColonyFixture fixture = ColonyFixture.colonyAt(context, CHEST);
        Colony colony = fixture.colony();
        UUID smelter = UUID.randomUUID();
        fixture.owning(smelter);
        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, colony.center()));

        Blueprint blueprint = Blueprint.of(ResourceId.vanilla("test_smelter_input"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("sandstone")),
                new BlueprintBlock(new ColonyPos(1, 0, 0), ResourceId.vanilla("smooth_stone"))));
        ConstructionProject project = ConstructionProject.plan(colony.id(), blueprint,
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(4, 2, 4))));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);
        VillageColonyMod.CONSTRUCTIONS.register(project);

        try {
            ChestDepositor.deposit(world, colony.center(), Items.SANDSTONE, 1);
            ChestDepositor.deposit(world, colony.center(), Items.STONE, 2);
            context.assertTrue(!SmeltInput.inChests(world, colony.id(), ResourceType.IRON_INGOT),
                    "pedra para outra obra liberou um pedido de ferro");
            context.assertTrue(!SmeltInput.inChests(world, colony.id(), ResourceType.SMOOTH_SANDSTONE),
                    "arenito reservado pela obra liberou a fundição");

            var waiting = VillageColonyMod.TASKS.create(colony.id(), TaskType.SMELT_MATERIAL,
                    TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.SMOOTH_SANDSTONE, 3);
            var ready = VillageColonyMod.TASKS.create(colony.id(), TaskType.SMELT_MATERIAL,
                    TaskPriority.PRODUCTION, ResourceType.SMOOTH_STONE, 2);
            int assigned = WorkAssignment.assignWithoutAClock(colony.id(),
                    VillageColonyMod.WORKERS, VillageColonyMod.TASKS, worker -> true,
                    (worker, task) -> SmeltInput.inChests(world, colony.id(), task.targetResource()));
            context.assertTrue(assigned == 1 && ready.state() == TaskState.RESERVED
                            && waiting.state() == TaskState.AVAILABLE,
                    "a fundição aguardando insumo escondeu outra fundição que podia começar");
        } catch (RuntimeException | AssertionError failure) {
            fixture.cleanUp();
            throw failure;
        }

        context.waitAndRun(1, () -> {
            try {
                ChestDepositor.deposit(world, colony.center(), Items.SANDSTONE, 1);
                context.assertTrue(SmeltInput.inChests(world, colony.id(), ResourceType.SMOOTH_SANDSTONE),
                        "a chegada de arenito livre não liberou a fundição");
            } finally {
                fixture.cleanUp();
            }
            context.complete();
        });
    }
}
