package com.villagecolony.fabric.work;

import com.villagecolony.gametest.Arena;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.CraftFamily;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Um pouco de tudo no estoque do carpinteiro — regra do autor, 2026-10-11 ({@link ItemStock}). */
public class ItemStockGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock_catalog", tickLimit = 20)
    public void theWorkshopsStockOnlyWhatTheVillageBuildsWith(TestContext context) {
        Colony colony = Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2))));
        var catalog = ItemStock.read(context.getWorld(), colony);

        List<Item> all = catalog.values().stream().flatMap(List::stream).toList();
        List<Item> strange = List.of(Items.PRISMARINE, Items.DARK_PRISMARINE, Items.SEA_LANTERN, Items.MAGMA_BLOCK, Items.TNT,
                Items.HONEYCOMB_BLOCK, Items.HONEY_BLOCK, Items.SHULKER_BOX, Items.PURPUR_BLOCK, Items.RED_NETHER_BRICKS,
                Items.CRIMSON_DOOR, Items.WARPED_STAIRS, Items.CUT_COPPER_STAIRS);

        context.assertTrue(strange.stream().noneMatch(all::contains), "Regra 707: a vila não usa e a oficina guarda "
                + strange.stream().filter(all::contains).map(ItemStock::pathOf).toList());

        for (TaskType family : ItemStock.FAMILIES) {
            context.assertTrue(!catalog.getOrDefault(family, List.of()).isEmpty(),
                    "Regra 707: a oficina ficou sem nada das plantas da vila: " + family);
        }

        context.assertTrue(all.containsAll(List.of(Items.SPRUCE_DOOR, Items.BIRCH_FENCE, Items.LADDER)),
                "a peça de madeira das outras madeiras saiu do estoque");
        context.assertTrue(StockReserve.of(Items.OAK_STAIRS) == 48 && StockReserve.of(Items.CRAFTING_TABLE) == 2
                        && StockReserve.of(Items.POLISHED_TUFF) == 16,
                "Regra 625: a reserva devia ser 48 na peça das vilas, 2 na especial e 16 no fabricado");
        context.complete();
    }

    /** Regra 352: o adiantamento de estoque acompanha a disponibilidade de argila. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock_catalog", tickLimit = 20)
    public void theMasonCatalogDropsTerracottaWithoutClay(TestContext context) {
        BlockPos center = context.getAbsolutePos(new BlockPos(2, 2, 2)).withY(200);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(center));
        List<Item> catalog = ItemStock.read(context.getWorld(), colony)
                .getOrDefault(TaskType.CRAFT_STONE_MATERIAL, List.of());

        context.assertTrue(catalog.contains(Items.STONE_BRICKS) && !catalog.contains(Items.WHITE_TERRACOTTA),
                "sem argila, o estoque deveria pedir tijolos de pedra e excluir terracota branca");
        context.complete();
    }

    /** Regra 762: o muro sai do cortador, um arenito por vez, e o que falta para a receita é feito todo na mesma vez. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock_catalog", tickLimit = 20)
    public void thePieceIsMadeWholeInsteadOfHalfItsMaterial(TestContext context) {
        BlockPos chestAt = new BlockPos(2, 2, 2);
        context.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chestAt));
        ServerWorld world = context.getWorld();
        List<ColonyPos> chests = List.of(chest);
        UUID colony = UUID.randomUUID();
        ChestDepositor.deposit(world, chest, Items.SANDSTONE, 1);
        ChestDepositor.deposit(world, chest, Items.SPRUCE_LOG, 2);

        var wall = com.villagecolony.fabric.integration.ColonySupply.stockResult(world, colony, chest, Items.SANDSTONE_WALL, 48,
                Optional.of(chest));
        context.assertTrue(wall.successful() && ColonyChests.countIn(world, chests, Items.SANDSTONE_WALL) == 1,
                "Regra 762: com um arenito o cortador faz um muro, e veio " + wall);

        var box = com.villagecolony.fabric.integration.ColonySupply.stockResult(world, colony, chest, Items.CHEST, 2,
                Optional.of(chest));
        context.assertTrue(box.successful(), "Regra 762: duas toras dão as oito tábuas do baú, e veio " + box);
        context.complete();
    }

    /** Regra 762: o estoque deixa 32 areias para o vidro; acima disso a peça de arenito sai. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock_catalog", tickLimit = 20)
    public void theStockLeavesTheSandOfTheGlass(TestContext context) {
        BlockPos chestAt = new BlockPos(2, 2, 2);
        context.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chestAt));
        ServerWorld world = context.getWorld();
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        List<ColonyPos> chests = List.of(chest);
        ChestDepositor.deposit(world, chest, Items.SAND, 27);

        context.assertTrue(ItemStock.takesWhatOthersNeed(world, colony, chests, Items.SANDSTONE_WALL, java.util.Set.of()),
                "Regra 762: com 27 areias, o muro de arenito gastou a areia do vidro");
        ChestDepositor.deposit(world, chest, Items.SAND, 37);
        context.assertFalse(ItemStock.takesWhatOthersNeed(world, colony, chests, Items.SANDSTONE_WALL, java.util.Set.of()),
                "com areia de sobra, a peça de arenito devia sair");
        context.complete();
    }

    /** O trabalho livre repõe só até a reserva da classe (Regra 340): o tijolo de pedra das vilas é especial, 2. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock_catalog", tickLimit = 20)
    public void valueGoodsRefillsOnlyUpToTheReserveOfTheClass(TestContext context) {
        BlockPos chestAt = new BlockPos(2, 2, 2);
        context.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chestAt));
        ServerWorld world = context.getWorld();
        ChestDepositor.deposit(world, chest, Items.STONE, 80);
        ChestDepositor.deposit(world, chest, Items.STONE_BRICKS, 2);
        List<ColonyPos> chests = List.of(chest);

        context.assertTrue(ValueGoods.recipeFor(world, chests, ProfessionType.MASON)
                        .map(recipe -> recipe.product() != Items.STONE_BRICKS).orElse(true),
                "Regra 340: com o tijolo de pedra na reserva (2), o pedreiro ainda faria mais");
        context.assertTrue(ColonyChests.countIn(world, chests, Items.STONE_BRICKS) == 2,
                "o estoque passou da reserva do tijolo de pedra");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock_the_carpenter_stocks_a_piece_of_the_village_plans", tickLimit = 400)
    public void theCarpenterStocksAPieceOfTheVillagePlans(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos chestAt = new BlockPos(2, 2, 2);
        BlockPos spareAt = new BlockPos(2, 2, 4);
        context.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        context.setBlockState(spareAt, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chestAt));
        ColonyPos spare = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(spareAt));

        for (Item wood : List.of(Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.ACACIA_PLANKS, Items.JUNGLE_PLANKS)) {
            ChestDepositor.deposit(world, spare, wood, 64);
        }

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 2, 2));
        villager.setBreedingAge(0);

        Colony colony = Colony.create(UUID.randomUUID(), chest);
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id()).assign(ProfessionType.CARPENTER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));
        UUID keeper = UUID.randomUUID();
        VillageColonyMod.WORKERS.register(keeper, colony.id()).assign(ProfessionType.FARMER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(keeper, spare));
        ColonyFixture fixture = ColonyFixture.create().owning(colony).owning(villager.getUuid()).owning(keeper);

        ItemStock.openOrders(world, colony);

        List<Item> wood = ItemStock.itemsOf(colony.id(), TaskType.CRAFT_WOOD_MATERIAL);
        Optional<Task> order = VillageColonyMod.TASKS.ofColony(colony.id()).stream()
                .filter(task -> task.type() == TaskType.CRAFT_WOOD_MATERIAL && task.targetResource() == ItemStock.NOMINAL)
                .findFirst();

        context.assertTrue(!wood.isEmpty(), "as plantas da vila não deram item de madeira para o estoque");
        context.assertTrue(wood.stream().allMatch(item ->
                        CraftFamily.of(ItemStock.pathOf(item)) == TaskType.CRAFT_WOOD_MATERIAL),
                "item de outra oficina na lista do carpinteiro: " + wood);
        // Um pouco de todas as peças de madeira, não só as do estilo (autor, 2026-10-12).
        context.assertTrue(wood.containsAll(List.of(net.minecraft.item.Items.SPRUCE_DOOR,
                        net.minecraft.item.Items.BIRCH_FENCE_GATE, net.minecraft.item.Items.DARK_OAK_FENCE_GATE)),
                "faltam peças de madeira de outras madeiras na lista do carpinteiro: " + wood);
        context.assertTrue(order.isPresent(), "a ordem de estoque não foi aberta para o carpinteiro");

        order.get().reserveFor(villager.getUuid());
        CraftingWork.run(world, colony);

        context.runAtTick(380, () -> {
            try {
                boolean stocked = wood.stream().anyMatch(item ->
                        ColonyChests.countIn(world, List.of(chest, spare), item) >= 1
                                && item != Items.OAK_PLANKS && item != Items.SPRUCE_PLANKS
                                && item != Items.ACACIA_PLANKS && item != Items.JUNGLE_PLANKS);

                context.assertTrue(stocked, "o carpinteiro não fez nenhum item das plantas para o estoque");
            } finally {
                VillageColonyMod.TASKS.ofColony(colony.id()).forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
                fixture.cleanUp();
                ItemStock.clearAll();
            }

            context.complete();
        });
    }

    /** Regra 772: a procura do que estocar pergunta por centenas de itens, e lê cada baú uma vez só. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock_reads", tickLimit = 20)
    public void theSearchForStockReadsEachChestOnce(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos chestAt = new BlockPos(2, 2, 2);
        BlockPos at = context.getAbsolutePos(chestAt);
        context.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        int[] reads = {0};
        world.addBlockEntity(new net.minecraft.block.entity.ChestBlockEntity(at, world.getBlockState(at)) {
            @Override
            public net.minecraft.item.ItemStack getStack(int slot) {
                reads[0]++;
                return super.getStack(slot);
            }
        });

        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(at);
        ChestDepositor.deposit(world, chest, Items.OAK_PLANKS, 64);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        UUID carpenter = UUID.randomUUID();
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(carpenter, colony.id()).assign(ProfessionType.CARPENTER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(carpenter, chest));
        ColonyFixture fixture = ColonyFixture.create().owning(colony).owning(carpenter);

        try {
            reads[0] = 0;
            ItemStock.openOrders(world, colony);

            Optional<Task> order = VillageColonyMod.TASKS.ofColony(colony.id()).stream()
                    .filter(ItemStock::isStockOrder).findFirst();

            context.assertTrue(order.isPresent(), "com tábua no baú, o carpinteiro devia ter ordem de estoque");
            context.assertTrue(reads[0] > 0, "o teste não viu nenhuma leitura do baú");
            context.assertTrue(reads[0] <= 2 * 27, "Regra 772: a procura leu " + reads[0] + " casas de um baú de 27");
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.OAK_PLANKS) == 64, "a contagem mudou");
            ChestDepositor.deposit(world, chest, Items.OAK_PLANKS, 6);
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.OAK_PLANKS) == 70,
                    "Regra 772: a contagem guardada passou do fim da procura");
        } finally {
            VillageColonyMod.TASKS.ofColony(colony.id()).forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
            fixture.cleanUp();
        }

        context.complete();
    }

    /** Regra 660: o baú armadilhado não entra no estoque de nenhuma oficina; o baú comum entra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock_catalog", tickLimit = 20)
    public void noWorkshopStocksTrappedChests(TestContext context) {
        Colony colony = Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2))));
        List<Item> all = ItemStock.read(context.getWorld(), colony).values().stream().flatMap(List::stream).toList();

        context.assertTrue(!all.contains(Items.TRAPPED_CHEST), "Regra 660: o baú armadilhado está no estoque");
        context.assertTrue(all.contains(Items.CHEST), "o baú comum saiu do estoque");
        context.complete();
    }
}
