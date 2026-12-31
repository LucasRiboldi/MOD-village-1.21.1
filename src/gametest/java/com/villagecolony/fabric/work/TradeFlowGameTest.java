package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.VillageTrees;
import com.villagecolony.fabric.integration.WorkerEquipment;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Pastor, lenhador, mineiro e material da obra sem espera falsa — Regras 621 a 624. */
public final class TradeFlowGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(2, 2, 2);

    /** Regra 621: a horta do curral é chão de dentro; a terra arada é mais baixa que um bloco. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "trade_flow_farmland", tickLimit = 20)
    public void theAnimalOnTheFarmlandIsInsideThePen(TestContext context) {
        BlockPos soil = new BlockPos(3, 1, 3);
        context.setBlockState(soil, Blocks.FARMLAND);
        BlockPos feet = context.getAbsolutePos(soil.up());
        BlockPos gate = feet.west(3);
        ShepherdPens.Pen pen = new ShepherdPens.Pen(gate, gate.east(), gate.west(), Set.of(gate.east(), feet), false);
        SheepEntity sheep = context.spawnEntity(EntityType.SHEEP, soil.up());
        sheep.setAiDisabled(true);
        sheep.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY() - 0.0625, feet.getZ() + 0.5, 0, 0);

        context.assertTrue(ShepherdPens.isInside(pen, sheep), "a ovelha sobre a horta do curral contou como fora dele");
        context.assertTrue(ShepherdPens.speciesIn(context.getWorld(), pen).getOrDefault(EntityType.SHEEP, 0) == 1,
                "a ovelha sobre a horta não entrou na conta do curral");
        sheep.discard();
        context.complete();
    }

    /** Regra 621: tosquia até 256 de cada lã, e o pedido com o baú nesse teto não conta como espera. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "trade_flow_wool", tickLimit = 20)
    public void enoughWoolIsNotAWait(TestContext context) {
        Village village = new Village(context, ProfessionType.SHEPHERD);
        Task order = VillageColonyMod.TASKS.create(village.colony.id(), TaskType.COLLECT_WOOL, TaskPriority.PRODUCTION,
                ResourceType.WHITE_WOOL, 4);

        try {
            SheepEntity sheep = context.spawnEntity(EntityType.SHEEP, new BlockPos(5, 2, 5));
            sheep.setAiDisabled(true);
            village.stock(Items.WHITE_WOOL, 64);
            context.assertTrue(WoolGate.open(village.world, village.colony.id(), ResourceType.WHITE_WOOL),
                    "com 64 lãs guardadas o pastor devia seguir tosquiando");

            ChestDepositor.deposit(village.world, village.chest, Items.WHITE_WOOL, 192, true);
            context.assertFalse(WoolGate.open(village.world, village.colony.id(), ResourceType.WHITE_WOOL),
                    "com 256 lãs guardadas a tosquia devia parar");
            context.assertTrue(TradeDemand.of(village.world, village.colony.id()).levelFor(ProfessionType.SHEPHERD)
                    == TradeDemand.Level.NONE, "lã de sobra contou como pastor bloqueado");
            sheep.discard();
        } finally {
            VillageColonyMod.TASKS.remove(order.id());
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 622: a árvore que falhou três vezes cai de longe. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "trade_flow_far_tree", tickLimit = 500)
    public void theTreeThatFailedThreeTimesIsFelledFromAfar(TestContext context) {
        BlockPos tree = new BlockPos(13, 2, 4);
        BlockPos corner = new BlockPos(15, 8, 8);
        Arena.clear(context, BlockPos.ORIGIN, corner);

        for (BlockPos at : BlockPos.iterate(new BlockPos(0, 1, 0), corner)) {
            boolean wall = at.getX() == 0 || at.getX() == 15 || at.getZ() == 0 || at.getZ() == 8 || at.getX() == 9;
            if (at.getY() == 1 || at.getY() == corner.getY() || wall) {
                context.setBlockState(at, Blocks.BEDROCK.getDefaultState());
            }
        }

        context.setBlockState(tree.down(), Blocks.DIRT.getDefaultState());
        for (int y = 0; y < 4; y++) {
            context.setBlockState(tree.up(y), Blocks.OAK_LOG.getDefaultState());
        }
        context.setBlockState(tree.up(3).north(), Blocks.OAK_LEAVES.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(4, 2, 4));
        villager.setBreedingAge(0);
        villager.setOnGround(true);
        UUID worker = villager.getUuid();
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(villager.getBlockPos()));
        ColonyFixture fixture = ColonyFixture.create().owning(colony).owning(worker);
        VillageColonyMod.WORKERS.register(worker, colony.id()).assign(ProfessionType.LUMBERJACK);
        WorkerEquipment.equip(world, VillageColonyMod.WORKERS.ofColony(colony.id()));
        context.setBlockState(CHEST, Blocks.CHEST);
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
        VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, chest));
        Task task = VillageColonyMod.TASKS.create(colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG, 4);
        task.reserveFor(worker);
        BlockPos base = context.getAbsolutePos(tree);
        VillageTrees.rememberTree(colony.id(), base);

        // Duas falhas de caminho antes desta; a busca abaixo é a terceira.
        context.assertFalse(TreeApproach.failedEnough(world, base) || TreeApproach.failedEnough(world, base),
                "duas falhas ainda não derrubam a árvore de longe");

        context.runAtEveryTick(() -> Arena.alive(context, villager));
        LumberjackWork.run(world, colony);
        context.runAtTick(480, () -> {
            try {
                context.assertFalse(world.getBlockState(base).isOf(Blocks.OAK_LOG), "a árvore que falhou três vezes continua de pé");
                context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.OAK_LOG) == 4,
                        "as toras da árvore cortada de longe não chegaram ao baú");
            } finally {
                fixture.cleanUp();
                Arena.clear(context, BlockPos.ORIGIN, corner);
            }
            context.complete();
        });
    }

    /** Regra 624: enquanto o ingrediente chega, a peça da obra não surge; parou de chegar, ela surge. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "trade_flow_arrivals", tickLimit = 60)
    public void thePieceWaitsWhileItsMaterialArrives(TestContext context) {
        Village village = new Village(context, ProfessionType.BUILDER);
        ConstructionProject project = village.waitingFor(Items.BLAST_FURNACE);

        for (int cycle = 1; cycle <= 5; cycle++) {
            context.runAtTick(cycle * 2L, () -> {
                village.stock(Items.RAW_IRON, 1);
                ConstructionSupplyDispatches.renewForCycle(village.world, village.colony);
            });
        }

        context.runAtTick(11, () -> check(context, village, village.count(Items.BLAST_FURNACE) == 0,
                "o alto-forno surgiu com o ferro ainda chegando"));
        context.runAtTick(12, () -> ConstructionSupplyDispatches.renewForCycle(village.world, village.colony));
        context.runAtTick(14, () -> ConstructionSupplyDispatches.renewForCycle(village.world, village.colony));
        context.runAtTick(16, () -> {
            check(context, village, village.count(Items.BLAST_FURNACE) == 1,
                    "o ferro parou de chegar e a peça não surgiu");
            ConstructionSupplyDispatches.delivered(project.id(), Items.BLAST_FURNACE);
            village.cleanUp();
            context.complete();
        });
    }

    /** Regra 624: a tocha que a obra pede pode sair da reserva de carvão. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "trade_flow_torch", tickLimit = 20)
    public void theBuildTorchMayUseTheCoalReserve(TestContext context) {
        Village village = new Village(context, ProfessionType.BUILDER);

        try {
            village.waitingFor(Items.TORCH);
            village.stock(Items.STICK, 4);
            village.stock(Items.COAL, 4);

            context.assertTrue(com.villagecolony.fabric.integration.ColonySupply.take(
                            village.world, village.colony.id(), village.chest, Items.TORCH),
                    "a tocha da obra esperou com 4 carvões guardados");
            context.assertTrue(village.count(Items.COAL) == 3, "uma receita de tocha gasta um carvão");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regras 484 e 624: o pedido de tocha da obra também sai da espera com o carvão guardado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "trade_flow_torch_order", tickLimit = 20)
    public void theBuildTorchOrderSeesTheCoalReserve(TestContext context) {
        Village village = new Village(context, ProfessionType.BUILDER);
        Task torches = VillageColonyMod.TASKS.create(village.colony.id(), TaskType.CRAFT_WOOD_MATERIAL,
                TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.TORCH, 4);

        try {
            village.stock(Items.STICK, 4);
            village.stock(Items.COAL, 4);
            context.assertFalse(CraftInput.ready(village.world, torches), "sem obra, o carvão guardado não faz tocha");
            CraftInput.clearAll();
            village.waitingFor(Items.TORCH);
            context.assertTrue(CraftInput.ready(village.world, torches),
                    "o carpinteiro espera com 4 carvões que a obra pode gastar");
        } finally {
            CraftInput.clearAll();
            VillageColonyMod.TASKS.remove(torches.id());
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 626: há fila quando todos do ofício têm tarefa e ainda sobra pedido que se pode fazer. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "trade_flow_queue", tickLimit = 20)
    public void theQueueNeedsEveryHandBusyAndAnOpenOrder(TestContext context) {
        Village village = new Village(context, ProfessionType.LUMBERJACK);
        UUID worker = VillageColonyMod.WORKERS.ofColony(village.colony.id()).iterator().next().villagerId();
        Task first = VillageColonyMod.TASKS.create(village.colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG, 4);
        Task second = null;

        try {
            context.assertFalse(HiringQueue.of(village.world, village.colony).contains(ProfessionType.LUMBERJACK),
                    "com o lenhador livre não há fila");
            first.reserveFor(worker);
            context.assertFalse(HiringQueue.of(village.world, village.colony).contains(ProfessionType.LUMBERJACK),
                    "sem outro pedido não há fila");
            second = VillageColonyMod.TASKS.create(village.colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION,
                    ResourceType.OAK_LOG, 4);
            context.assertTrue(HiringQueue.of(village.world, village.colony).contains(ProfessionType.LUMBERJACK),
                    "com o lenhador ocupado e outro pedido em aberto há fila");
        } finally {
            VillageColonyMod.TASKS.remove(first.id());
            if (second != null) {
                VillageColonyMod.TASKS.remove(second.id());
            }
            village.cleanUp();
        }

        context.complete();
    }

    /**
     * Regra 695: com o único lenhador ocupado na madeira que a obra espera, o adulto sem ofício pega o machado, mesmo sem
     * outro pedido em aberto; na madeira de reserva, não.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "trade_flow_wood_for_the_build", tickLimit = 20)
    public void theBuildThatWaitsForWoodCallsTheSecondLumberjack(TestContext context) {
        Village village = new Village(context, ProfessionType.LUMBERJACK);
        UUID colony = village.colony.id();
        UUID worker = VillageColonyMod.WORKERS.ofColony(colony).iterator().next().villagerId();
        Task wood = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION, ResourceType.OAK_LOG, 4);

        try {
            wood.reserveFor(worker);
            context.assertFalse(HiringQueue.of(village.world, village.colony).contains(ProfessionType.LUMBERJACK),
                    "a madeira de reserva não chama outro lenhador");
            com.villagecolony.core.worker.service.ProfessionDemand.set(colony, List.of(ProfessionType.LUMBERJACK));
            context.assertTrue(HiringQueue.of(village.world, village.colony).contains(ProfessionType.LUMBERJACK),
                    "Regra 695: a obra espera madeira e o único lenhador está ocupado");
        } finally {
            com.villagecolony.core.worker.service.ProfessionDemand.set(colony, List.of());
            VillageColonyMod.TASKS.remove(wood.id());
            village.cleanUp();
        }

        context.complete();
    }

    private static void check(TestContext context, Village village, boolean holds, String message) {
        if (!holds) {
            village.cleanUp();
        }
        context.assertTrue(holds, message);
    }

    /** Uma colônia com um trabalhador e um baú. */
    private static final class Village {

        final ServerWorld world;
        final ColonyPos chest;
        final Colony colony;
        final ColonyFixture owned;

        Village(TestContext context, ProfessionType trade) {
            world = context.getWorld();
            context.setBlockState(CHEST, Blocks.CHEST);
            chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
            colony = Colony.create(UUID.randomUUID(), chest);
            VillageColonyMod.COLONIES.register(colony);
            UUID worker = UUID.randomUUID();
            VillageColonyMod.WORKERS.register(worker, colony.id()).assign(trade);
            VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, chest));
            owned = ColonyFixture.create().owning(colony).owning(worker);
        }

        ConstructionProject waitingFor(Item piece) {
            ConstructionProject project = ConstructionProject.plan(colony.id(), Blueprint.of(
                    ResourceId.vanilla("village/plains/houses/trade_flow"), List.of(new BlueprintBlock(
                            new ColonyPos(0, 0, 0), MinecraftTypeAdapter.toResourceId(piece)))), chest);
            project.moveTo(ConstructionState.PREPARING);
            project.moveTo(ConstructionState.BUILDING);
            project.moveTo(ConstructionState.WAITING_RESOURCES);
            VillageColonyMod.CONSTRUCTIONS.register(project);

            return project;
        }

        void stock(Item item, int amount) {
            ChestDepositor.deposit(world, chest, item, amount);
        }

        int count(Item item) {
            return ColonyChests.countIn(world, List.of(chest), item);
        }

        void cleanUp() {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            owned.cleanUp();
        }
    }
}
