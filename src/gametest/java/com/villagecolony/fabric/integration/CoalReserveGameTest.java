package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/** Regra 584: a fabricação só gasta o carvão que passa da reserva guardada nos baús da vila. */
public final class CoalReserveGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(2, 2, 2);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "coal_reserve", tickLimit = 20)
    public void theReserveIsNotSpentOnTorches(TestContext context) {
        try (Village village = new Village(context)) {
            village.stock(Items.STICK, 16);
            village.stock(Items.COAL, CoalReserve.KEPT);

            context.assertFalse(village.canMakeATorch(), "a reserva de carvão foi oferecida para a tocha");
            context.assertFalse(village.takeATorch(), "a tocha saiu da reserva de carvão");
            context.assertTrue(village.count(Items.COAL) == CoalReserve.KEPT, "a reserva de carvão diminuiu");
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "coal_reserve", tickLimit = 20)
    public void theCoalAboveTheReserveMakesTorches(TestContext context) {
        try (Village village = new Village(context)) {
            village.stock(Items.STICK, 16);
            village.stock(Items.COAL, CoalReserve.KEPT + 1);

            context.assertTrue(village.canMakeATorch(), "havia um carvão acima da reserva");
            context.assertTrue(village.takeATorch(), "o carvão acima da reserva devia virar tocha");
            context.assertTrue(village.count(Items.COAL) == CoalReserve.KEPT, "sobrou "
                    + village.count(Items.COAL) + " carvão, a reserva é " + CoalReserve.KEPT);
        }

        context.complete();
    }

    /** Carvão vegetal e mineral são a mesma reserva: com ela cheia de um, o outro está livre. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "coal_reserve", tickLimit = 20)
    public void charcoalCountsForTheSameReserve(TestContext context) {
        try (Village village = new Village(context)) {
            village.stock(Items.STICK, 16);
            village.stock(Items.CHARCOAL, CoalReserve.KEPT);

            context.assertFalse(village.canMakeATorch(), "o carvão vegetal da reserva foi oferecido");

            village.stock(Items.COAL, 1);

            context.assertTrue(village.takeATorch(), "com a reserva cheia de carvão vegetal, sobra um carvão");
            context.assertTrue(village.count(Items.COAL) + village.count(Items.CHARCOAL) == CoalReserve.KEPT,
                    "a reserva das duas formas de carvão não foi mantida");
        }

        context.complete();
    }

    /** Uma colônia com um baú só, dona dele por um carpinteiro. */
    private static final class Village implements AutoCloseable {

        private final TestContext context;
        private final ColonyPos chest;
        private final Colony colony;
        private final ColonyFixture owned;

        Village(TestContext context) {
            this.context = context;
            context.setBlockState(CHEST, Blocks.CHEST);
            chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
            colony = Colony.create(UUID.randomUUID(), chest);
            VillageColonyMod.COLONIES.register(colony);
            UUID carpenter = UUID.randomUUID();
            VillageColonyMod.WORKERS.register(carpenter, colony.id()).assign(ProfessionType.CARPENTER);
            VillageColonyMod.STORAGES.register(WorkerStorage.of(carpenter, chest));
            owned = ColonyFixture.create().owning(colony).owning(carpenter);
        }

        void stock(Item item, int amount) {
            ChestDepositor.deposit(context.getWorld(), chest, item, amount);
        }

        int count(Item item) {
            return ColonyChests.countIn(context.getWorld(), List.of(chest), item);
        }

        boolean canMakeATorch() {
            return ColonySupply.canProvide(context.getWorld(), colony.id(), chest, Items.TORCH);
        }

        boolean takeATorch() {
            return ColonySupply.take(context.getWorld(), colony.id(), chest, Items.TORCH);
        }

        @Override
        public void close() {
            owned.cleanUp();
        }
    }
}
