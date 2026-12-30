package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/** O fundidor ocioso adianta o cru que sobra no baú — regra do autor, 2026-10-12. */
public class SmelterAdvanceGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_advance_orders", tickLimit = 20)
    public void twoDepositsFulfillOneOrder(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos chestAt = context.getAbsolutePos(new BlockPos(1, 2, 1));
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(chestAt);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        UUID smelter = UUID.randomUUID();
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        ColonyFixture owned = ColonyFixture.create().owning(colony).owning(smelter);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, chest));
        var order = VillageColonyMod.TASKS.create(colony.id(), TaskType.SMELT_MATERIAL,
                TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.SMOOTH_SANDSTONE, 9);
        world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        var inventory = (Inventory) world.getBlockEntity(chestAt);
        inventory.setStack(0, new ItemStack(Items.SANDSTONE, 16));
        try {
            context.assertTrue(SmelterAdvance.smeltForIdleSmelters(world, colony) == 8,
                    "a primeira fornada deve guardar oito blocos");
            context.assertTrue(order.state() == TaskState.AVAILABLE, "a entrega parcial encerrou o pedido");
            SmelterAdvance.smeltForIdleSmelters(world, colony);
            context.assertTrue(order.state() == TaskState.COMPLETED,
                    "duas fornadas depositadas não atenderam o pedido de arenito liso");
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.SMOOTH_SANDSTONE) >= 9,
                    "o pedido foi encerrado sem o material no baú");
        } finally {
            VillageColonyMod.TASKS.remove(order.id());
            inventory.clear();
            world.setBlockState(chestAt, Blocks.AIR.getDefaultState());
            owned.cleanUp();
        }

        context.complete();
    }

    /** Regra 817: o fundidor trabalha na fornada da reserva, uma peça por vez, e para quando ela acaba. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_advance_shift", tickLimit = 40)
    public void theReserveBatchTakesItsTime(TestContext context) {
        ServerWorld world = context.getWorld();
        com.villagecolony.gametest.Arena.holdWorkTime(context, net.minecraft.entity.ai.brain.Schedule.WORK_TIME);
        BlockPos chestAt = context.getAbsolutePos(new BlockPos(1, 2, 1));
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(chestAt);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        var villager = ColonyFixture.spawnAtWorld(context, net.minecraft.entity.EntityType.VILLAGER, chestAt.east(2));
        villager.setBreedingAge(0);
        villager.setAiDisabled(true);
        UUID smelter = villager.getUuid();
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        ColonyFixture owned = ColonyFixture.create().owning(colony).owning(smelter);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, chest));
        world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        var inventory = (Inventory) world.getBlockEntity(chestAt);
        inventory.setStack(0, new ItemStack(Items.SANDSTONE, 16));
        try {
            int made = SmelterAdvance.smeltForIdleSmelters(world, colony);
            WorkTime.swungSinceLastSample(villager);
            int blows = 0;
            int busy = 0;

            for (int tick = 0; tick < 2 * made * SmelterWork.TICKS_PER_PIECE; tick++) {
                ReserveShift.tick(world);
                busy += ReserveShift.isWorking(smelter) ? 1 : 0;
                blows += WorkTime.swungSinceLastSample(villager) ? 1 : 0;
            }

            context.assertTrue(made == 8 && blows == made,
                    "Regra 817: a fornada de " + made + " peças pedia um golpe por peça, houve " + blows);
            context.assertTrue(busy == made * SmelterWork.TICKS_PER_PIECE - 1, "a fornada durou " + busy + " tiques");
        } finally {
            inventory.clear();
            world.setBlockState(chestAt, Blocks.AIR.getDefaultState());
            villager.discard();
            owned.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_advance_catalog", tickLimit = 20)
    public void anIdleSmelterStocksTerracottaAndReplenishesIt(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos chestAt = context.getAbsolutePos(new BlockPos(1, 2, 1));
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(chestAt);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        UUID smelter = UUID.randomUUID();
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        owned.owning(smelter);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, chest));
        world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ((Inventory) world.getBlockEntity(chestAt)).setStack(0, new ItemStack(Items.CLAY, 64));
        try {
            for (int i = 0; i < 2 + StockReserve.of(Items.TERRACOTTA) / SmelterAdvance.PER_SMELTER; i++) {
                SmelterAdvance.smeltForIdleSmelters(world, colony);
            }
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.TERRACOTTA) == StockReserve.of(Items.TERRACOTTA),
                    "o fundidor não estocou a reserva da terracota (Regra 340)");
            ColonyChests.withdraw(world, List.of(chest), Items.TERRACOTTA, 5);
            SmelterAdvance.smeltForIdleSmelters(world, colony);
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.TERRACOTTA) == StockReserve.of(Items.TERRACOTTA),
                    "o fundidor não repôs o consumo");
            ((Inventory) world.getBlockEntity(chestAt)).clear();
            ((Inventory) world.getBlockEntity(chestAt)).setStack(0, new ItemStack(Items.COBBLESTONE, 17));
            context.assertTrue(SmelterAdvance.smeltForIdleSmelters(world, colony) == 1
                            && ColonyChests.countIn(world, List.of(chest), Items.COBBLESTONE) == 16,
                    "Regra 349: o fundidor deve deixar 16 pedregulhos para a mina");
        } finally {
            ((Inventory) world.getBlockEntity(chestAt)).clear();
            world.setBlockState(chestAt, Blocks.AIR.getDefaultState());
            owned.cleanUp();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_advance_catalog", tickLimit = 20)
    public void anIdleSmelterStocksBlocksOutsideTheOldRawList(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos chestAt = context.getAbsolutePos(new BlockPos(1, 2, 1));
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(chestAt);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        UUID smelter = UUID.randomUUID();
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        owned.owning(smelter);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, chest));
        world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ((Inventory) world.getBlockEntity(chestAt)).setStack(0, new ItemStack(Items.WHITE_TERRACOTTA, 12));
        try {
            context.assertTrue(SmelterAdvance.smeltForIdleSmelters(world, colony) == 8,
                    "o fundidor ignorou a receita de cerâmica vidrada");
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.WHITE_GLAZED_TERRACOTTA) == 8,
                    "a cerâmica vidrada não entrou no baú");
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.WHITE_TERRACOTTA) == 4,
                    "Regra 349: o fundidor deve deixar 4 terracotas cruas");
        } finally {
            ((Inventory) world.getBlockEntity(chestAt)).clear();
            world.setBlockState(chestAt, Blocks.AIR.getDefaultState());
            owned.cleanUp();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_advance", tickLimit = 20)
    public void anIdleSmelterKeepsAvailableIngotsAt64(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos chestAt = context.getAbsolutePos(new BlockPos(1, 2, 1));
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(chestAt);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        UUID smelter = UUID.randomUUID();

        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        owned.owning(smelter);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, chest));
        world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        Inventory chestInventory = (Inventory) world.getBlockEntity(chestAt);
        chestInventory.setStack(0, new ItemStack(Items.RAW_IRON, 64));
        chestInventory.setStack(1, new ItemStack(Items.RAW_IRON, 32));

        try {
            List<ColonyPos> chests = List.of(chest);
            for (int attempt = 0; attempt < 10; attempt++) {
                SmelterAdvance.smeltForIdleSmelters(world, colony);
            }

            int ingots = ColonyChests.countIn(world, chests, Items.IRON_INGOT);
            context.assertTrue(ingots == SmelterAdvance.INGOT_RESERVE,
                    "reserva de lingotes deveria parar em 64, veio " + ingots);
            context.assertTrue(SmelterAdvance.smeltForIdleSmelters(world, colony) == 0,
                    "não deveria fundir além da reserva de lingotes");
            context.assertTrue(!KeepLedger.today().containsKey("ingot"),
                    "Regra 349: o teto de lingotes continua em vigor, mas saiu do VC_KEEP");
        } finally {
            ((Inventory) world.getBlockEntity(chestAt)).clear();
            world.setBlockState(chestAt, Blocks.AIR.getDefaultState());
            owned.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_advance", tickLimit = 20)
    public void anIdleSmelterDoesNotMakeLooseBricksAsReserve(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos chestAt = context.getAbsolutePos(new BlockPos(1, 2, 1));
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(chestAt);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        ColonyFixture owned = ColonyFixture.create().owning(colony);
        UUID smelter = UUID.randomUUID();

        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        owned.owning(smelter);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, chest));
        world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ((Inventory) world.getBlockEntity(chestAt)).setStack(0, new ItemStack(Items.CLAY_BALL, 64));

        try {
            context.assertTrue(SmelterAdvance.smeltForIdleSmelters(world, colony) == 0,
                    "reserva ociosa não deve fabricar tijolos soltos");
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.BRICK) == 0,
                    "tijolo solto não deve entrar na reserva");
        } finally {
            ((Inventory) world.getBlockEntity(chestAt)).clear();
            world.setBlockState(chestAt, Blocks.AIR.getDefaultState());
            owned.cleanUp();
        }

        context.complete();
    }
}
