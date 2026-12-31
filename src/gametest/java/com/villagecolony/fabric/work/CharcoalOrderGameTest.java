package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.integration.Supplies;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/** Regra 839: a tocha sem carvão acima da reserva chama o Fundidor, e o carvão surge se ele não conseguir. */
public final class CharcoalOrderGameTest implements FabricGameTest {

    /** O carvão guardado que a fabricação não gasta (Regra 584). */
    private static final int KEPT = 16;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "charcoal_order", tickLimit = 20)
    public void theSmelterBurnsLogsForTheWaitingTorch(TestContext context) {
        try (Village village = new Village(context)) {
            village.stock(Items.OAK_LOG, 20);
            village.askForTorches();
            context.assertFalse(village.canMakeATorch(), "o cenário já tinha carvão livre para a tocha");

            village.cycle();

            context.assertTrue(village.count(Items.CHARCOAL) == 8 && village.count(Items.OAK_LOG) == 12,
                    "o Fundidor devia queimar 8 toras: " + village.count(Items.CHARCOAL) + " carvões, "
                            + village.count(Items.OAK_LOG) + " toras");
            context.assertTrue(village.canMakeATorch(), "a tocha continua sem carvão");

            village.cycle();
            context.assertTrue(village.count(Items.CHARCOAL) == 8, "com carvão livre ele não queima mais tora");
            context.assertTrue(village.appeared() == 0, "nada devia surgir quando o Fundidor consegue");
        }

        context.complete();
    }

    /** Sem pedido que gaste carvão, a tora fica. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "charcoal_order", tickLimit = 20)
    public void nobodyAskingLeavesTheLogs(TestContext context) {
        try (Village village = new Village(context)) {
            village.stock(Items.OAK_LOG, 20);

            for (int i = 0; i < 6; i++) {
                village.cycle();
            }

            context.assertTrue(village.count(Items.OAK_LOG) == 20 && village.count(Items.CHARCOAL) == 0,
                    "sem pedido de tocha a tora virou carvão");
        }

        context.complete();
    }

    /** Sem tora, o carvão surge na quarta tentativa, e fica registrado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "charcoal_order", tickLimit = 20)
    public void withoutLogsItAppearsAtTheFourthTry(TestContext context) {
        try (Village village = new Village(context)) {
            village.askForTorches();

            for (int i = 0; i < 3; i++) {
                village.cycle();
            }

            context.assertTrue(village.count(Items.CHARCOAL) == 0, "o carvão surgiu antes da quarta tentativa");

            village.cycle();

            context.assertTrue(village.count(Items.CHARCOAL) == 8,
                    "na quarta tentativa deviam surgir 8 carvões, há " + village.count(Items.CHARCOAL));
            context.assertTrue(village.appeared() == 8, "o que surgiu não foi registrado: " + village.appeared());
            context.assertTrue(village.canMakeATorch(), "a tocha continua sem carvão");
        }

        context.complete();
    }

    /** O carvão que chega de outro lado zera a conta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "charcoal_order", tickLimit = 20)
    public void coalArrivingRestartsTheCount(TestContext context) {
        try (Village village = new Village(context)) {
            village.askForTorches();

            for (int i = 0; i < 3; i++) {
                village.cycle();
            }

            village.stock(Items.COAL, 1);
            village.cycle();
            village.take(Items.COAL, 1);

            for (int i = 0; i < 3; i++) {
                village.cycle();
            }

            context.assertTrue(village.appeared() == 0, "a conta das tentativas não voltou a zero");
        }

        context.complete();
    }

    /** Uma vila com um fundidor livre, um baú, gravetos e só o carvão da reserva. */
    private static final class Village implements AutoCloseable {

        private final ServerWorld world;
        private final BlockPos chestAt;
        private final ColonyPos chest;
        private final Colony colony;
        private final ColonyFixture owned;

        Village(TestContext context) {
            world = context.getWorld();
            Arena.holdWorkTime(context, Schedule.WORK_TIME);
            chestAt = context.getAbsolutePos(new BlockPos(2, 2, 2));
            chest = MinecraftTypeAdapter.toColonyPos(chestAt);
            colony = Colony.create(UUID.randomUUID(), chest);
            UUID smelter = UUID.randomUUID();
            VillageColonyMod.COLONIES.register(colony);
            VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
            owned = ColonyFixture.create().owning(colony).owning(smelter);
            VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, chest));
            world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
            stock(Items.STICK, 16);
            stock(Items.COAL, KEPT);
        }

        void askForTorches() {
            VillageColonyMod.TASKS.create(colony.id(), TaskType.CRAFT_WOOD_MATERIAL,
                    TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.TORCH, 8);
        }

        void cycle() {
            SmelterAdvance.smeltForIdleSmelters(world, colony);
        }

        void stock(Item item, int amount) {
            ColonyChests.deposit(world, List.of(chest), item, amount);
        }

        void take(Item item, int amount) {
            ColonyChests.withdraw(world, List.of(chest), item, amount);
        }

        int count(Item item) {
            return ColonyChests.countIn(world, List.of(chest), item);
        }

        boolean canMakeATorch() {
            return ColonySupply.canCraft(world, List.of(chest), Items.TORCH);
        }

        int appeared() {
            return Supplies.takeItems(colony.id()).getOrDefault("charcoal", 0);
        }

        @Override
        public void close() {
            VillageColonyMod.TASKS.ofColony(colony.id()).stream().map(Task::id).toList()
                    .forEach(VillageColonyMod.TASKS::remove);
            ((Inventory) world.getBlockEntity(chestAt)).clear();
            world.setBlockState(chestAt, Blocks.AIR.getDefaultState());
            owned.cleanUp();
        }
    }
}
