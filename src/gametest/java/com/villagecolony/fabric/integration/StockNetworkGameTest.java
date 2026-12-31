package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;

/** A rede de estoque — ADR-091 (decisão 2), Regras 432, 433, 627 e 628. */
public final class StockNetworkGameTest implements FabricGameTest {

    private static final BlockPos OWN = new BlockPos(1, 2, 1);
    private static final BlockPos FIRST = new BlockPos(3, 2, 1);
    private static final BlockPos SECOND = new BlockPos(5, 2, 1);
    private static final BlockPos BARREL = new BlockPos(1, 2, 4);

    /** Regra 627: o que o ofício não usa sai do baú dele e vai para onde o mesmo item já está. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_trade", tickLimit = 20)
    public void theTradeChestSendsAwayWhatTheTradeDoesNotUse(TestContext context) {
        Village village = new Village(context, ProfessionType.CARPENTER);

        try {
            village.put(OWN, 0, Items.POTATO, 20);
            village.put(OWN, 1, Items.OAK_PLANKS, 30);
            village.put(OWN, 2, Items.IRON_AXE, 1);
            village.put(SECOND, 0, Items.POTATO, 5);
            village.cycle();

            context.assertTrue(village.count(OWN, Items.POTATO) == 0, "Regra 627: a batata ficou no baú do carpinteiro");
            context.assertTrue(village.count(SECOND, Items.POTATO) == 25,
                    "Regra 627: a batata devia juntar-se à que já havia, e lá há " + village.count(SECOND, Items.POTATO));
            context.assertTrue(village.count(OWN, Items.OAK_PLANKS) == 30 && village.count(OWN, Items.IRON_AXE) == 1,
                    "Regra 627: o material e a ferramenta do carpinteiro saíram do baú dele");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 627: a semente se planta, mas não é bloco de obra: sai do baú do construtor e do Zelador. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_seeds", tickLimit = 20)
    public void theSeedLeavesTheChestOfWhoOnlyKeepsBlocks(TestContext context) {
        for (ProfessionType trade : List.of(ProfessionType.BUILDER, ProfessionType.GROUNDSKEEPER)) {
            Village village = new Village(context, trade);

            try {
                village.put(OWN, 0, Items.WHEAT_SEEDS, 20);
                village.put(OWN, 1, Items.COBBLESTONE, 30);
                village.cycle();

                context.assertTrue(village.count(OWN, Items.WHEAT_SEEDS) == 0, "Regra 627: a semente ficou no baú de " + trade);
                context.assertTrue(village.count(OWN, Items.COBBLESTONE) == 30, "Regra 627: a pedra saiu do baú de " + trade);
            } finally {
                village.cleanUp();
            }
        }

        context.complete();
    }

    /** Regra 627: o mesmo item em dois baús públicos se junta no que tem mais, e nada some. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_join", tickLimit = 20)
    public void theSameItemIsJoinedInOnePublicChest(TestContext context) {
        Village village = new Village(context, ProfessionType.CARPENTER);

        try {
            village.put(FIRST, 0, Items.GRAVEL, 10);
            village.put(FIRST, 1, Items.BRICK, 40);
            village.put(SECOND, 0, Items.GRAVEL, 50);
            village.put(SECOND, 1, Items.BRICK, 3);
            village.cycle();

            context.assertTrue(village.count(SECOND, Items.GRAVEL) == 60 && village.count(FIRST, Items.GRAVEL) == 0,
                    "Regra 627: o cascalho continua em dois baús");
            context.assertTrue(village.count(FIRST, Items.BRICK) == 43 && village.count(SECOND, Items.BRICK) == 0,
                    "Regra 627: o tijolo continua em dois baús");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 834: no armazém cada baú guarda um tipo de item, e o que está arrumado não se mexe mais. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_kinds", tickLimit = 20)
    public void eachStorageChestKeepsOneKind(TestContext context) {
        Village village = new Village(context, ProfessionType.CARPENTER);

        try {
            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), village.colony.id(),
                    new ResourceId("villagecolony", "colony/plains/storage_small"),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 1, 0))),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(6, 3, 3)))));
            village.put(FIRST, 0, Items.OAK_BUTTON, 9);
            village.put(FIRST, 1, Items.OAK_SLAB, 9);
            village.put(FIRST, 2, Items.YELLOW_STAINED_GLASS, 40);
            village.put(SECOND, 0, Items.WHITE_WOOL, 5);
            village.put(SECOND, 1, Items.RED_DYE, 5);
            village.put(SECOND, 2, Items.OAK_FENCE, 7);
            village.cycle();

            for (int cycle = 0; cycle < 2; cycle++) {
                context.assertTrue(village.count(FIRST, Items.OAK_BUTTON) == 9 && village.count(FIRST, Items.OAK_SLAB) == 9
                                && village.count(FIRST, Items.OAK_FENCE) == 7,
                        "Regra 834: o baú da madeira não ficou com toda a madeira");
                context.assertTrue(village.count(SECOND, Items.YELLOW_STAINED_GLASS) == 40
                                && village.count(SECOND, Items.WHITE_WOOL) == 5 && village.count(SECOND, Items.RED_DYE) == 5,
                        "Regra 834: o vidro colorido não foi para o baú das cores");
                village.cycle();
            }
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(village.colony.id());
            village.world.getEntitiesByClass(ItemFrameEntity.class, new Box(context.getAbsolutePos(FIRST)).expand(8.0),
                    frame -> true).forEach(ItemFrameEntity::discard);
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 628: o barril guarda comida, e só comida; a vila conta e gasta o que há nele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_barrel", tickLimit = 20)
    public void theBarrelKeepsFoodAndNothingElse(TestContext context) {
        Village village = new Village(context, ProfessionType.FARMER);

        try {
            context.setBlockState(BARREL, Blocks.BARREL.getDefaultState());
            village.put(FIRST, 0, Items.POTATO, 20);
            village.put(FIRST, 1, Items.GRAVEL, 20);
            village.cycle();

            context.assertTrue(village.count(BARREL, Items.POTATO) == 20, "Regra 628: a comida do baú público não foi ao barril");
            context.assertTrue(village.count(FIRST, Items.GRAVEL) == 20 && village.count(BARREL, Items.GRAVEL) == 0,
                    "Regra 628: o barril recebeu cascalho");

            boolean stored = ChestDepositor.depositHarvest(village.world, village.own, village.colony.id(),
                    context.getAbsolutePos(BARREL), List.of(new ItemStack(Items.CARROT, 8)));

            context.assertTrue(stored && village.count(BARREL, Items.CARROT) == 8,
                    "Regra 628: a colheita do fazendeiro não foi primeiro ao barril");

            List<ColonyPos> chests = ColonyChests.nearestFirst(village.world, village.colony.id(), village.own);

            context.assertTrue(ColonyChests.countIn(village.world, chests, Items.POTATO) == 20,
                    "Regra 628: a vila não contou a comida do barril");
            context.assertTrue(ColonyChests.withdraw(village.world, chests, Items.POTATO, 5) == 5,
                    "Regra 628: a vila não tirou a comida do barril");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 628: o baú de ofício cheio não descarrega pedra no barril, e a areia que já está nele sai. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_barrel_tight", tickLimit = 20)
    public void theTightTradeChestNeverSpillsIntoTheBarrel(TestContext context) {
        Village village = new Village(context, ProfessionType.MINER);

        try {
            context.setBlockState(BARREL, Blocks.BARREL.getDefaultState());
            for (int slot = 0; slot < village.chest(OWN).size() - 1; slot++) {
                village.put(OWN, slot, Items.COBBLESTONE, 64);
            }
            for (BlockPos full : List.of(FIRST, SECOND)) {
                for (int slot = 0; slot < village.chest(full).size() - 2; slot++) {
                    village.put(full, slot, Items.STICK, 64);
                }
            }
            village.put(BARREL, 0, Items.SAND, 12);
            village.put(BARREL, 1, Items.POTATO, 7);
            village.cycle();

            context.assertTrue(village.count(BARREL, Items.COBBLESTONE) == 0,
                    "Regra 628: o barril recebeu " + village.count(BARREL, Items.COBBLESTONE) + " pedregulhos do baú cheio");
            context.assertTrue(village.count(BARREL, Items.SAND) == 0
                            && village.count(FIRST, Items.SAND) + village.count(SECOND, Items.SAND) == 12,
                    "Regra 628: a areia continua no barril, ou se perdeu");
            context.assertTrue(village.count(BARREL, Items.POTATO) == 7, "Regra 628: a comida saiu do barril");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** O barril com nome é do jogador. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_named", tickLimit = 20)
    public void theNamedBarrelIsThePlayers(TestContext context) {
        Village village = new Village(context, ProfessionType.FARMER);

        try {
            context.setBlockState(BARREL, Blocks.BARREL.getDefaultState().with(BarrelBlock.FACING, Direction.UP));
            ItemStack named = new ItemStack(Items.BARREL);
            named.set(net.minecraft.component.DataComponentTypes.CUSTOM_NAME, Text.literal("meu"));
            context.getBlockEntity(BARREL).readComponents(named);
            village.put(FIRST, 0, Items.POTATO, 20);
            village.cycle();

            context.assertTrue(village.count(BARREL, Items.POTATO) == 0, "o barril nomeado pelo jogador recebeu comida da vila");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regras 432 e 784: com 10 espaços da lavoura na vila, ninguém guarda mais dela até sobrar menos de metade do teto. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_cap", tickLimit = 20)
    public void theItemAtTheVillageCapStopsUntilItRunsOut(TestContext context) {
        Village village = new Village(context, ProfessionType.FARMER);
        BlockPos crop = new BlockPos(4, 2, 5);

        try {
            for (int slot = 0; slot < 10; slot++) {
                village.put(FIRST, slot, Items.POTATO, 64);
            }

            context.setBlockState(crop.down(), Blocks.FARMLAND.getDefaultState().with(FarmlandBlock.MOISTURE, 7));
            context.setBlockState(crop, Blocks.POTATOES.getDefaultState().with(CropBlock.AGE, 7));
            BlockPos at = context.getAbsolutePos(crop);
            context.assertTrue(StemFruit.canHarvest(village.world, village.colony.id(), at), "a batata madura devia servir antes do teto");
            village.cycle();

            context.assertTrue(PublicChests.store(village.world, village.colony.id(), at, Items.POTATO, 5) == 5,
                    "Regra 432: a vila no teto guardou mais batata");
            context.assertTrue(ChestDepositor.depositHarvest(village.world, village.own, village.colony.id(), at,
                            List.of(new ItemStack(Items.POTATO, 3), new ItemStack(Items.CARROT, 2)))
                            && village.count(OWN, Items.POTATO) == 0 && village.count(OWN, Items.CARROT) == 2,
                    "Regra 432: da colheita só o que está no teto devia ficar no chão");
            context.assertFalse(StemFruit.canHarvest(village.world, village.colony.id(), at),
                    "Regra 432: o fazendeiro ainda colhe a batata que está no teto");
            context.assertTrue(CropPatch.survey(village.world, village.colony.id(), at, 2).ripe().isEmpty(),
                    "Regra 432: a busca da roça ainda oferece a batata que está no teto");

            village.chest(FIRST).clear();
            for (int slot = 0; slot < 5; slot++) {
                village.put(FIRST, slot, Items.POTATO, 64);
            }
            village.cycle();
            context.assertFalse(StemFruit.canHarvest(village.world, village.colony.id(), at),
                    "Regra 784: com 320 guardadas, metade do teto, a batata ainda não devia voltar");

            village.chest(FIRST).setStack(0, new ItemStack(Items.POTATO, 63));
            village.cycle();
            context.assertTrue(StemFruit.canHarvest(village.world, village.colony.id(), at)
                            && PublicChests.store(village.world, village.colony.id(), at, Items.POTATO, 5) == 0,
                    "Regra 784: abaixo de 320 a batata devia voltar a ser colhida");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 433: no armazém pronto, o baú ganha outro em cima e o quadro com o item dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_storage", tickLimit = 20)
    public void theFinishedStorageStacksAndLabelsItsChests(TestContext context) {
        Village village = new Village(context, ProfessionType.CARPENTER);

        try {
            for (int x = 2; x <= 6; x++) {
                context.setBlockState(new BlockPos(x, 6, 1), Blocks.OAK_SLAB.getDefaultState());
            }

            village.put(FIRST, 0, Items.GRAVEL, 40);
            village.put(OWN, 0, Items.CHEST, 1);
            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), village.colony.id(),
                    new ResourceId("villagecolony", "colony/plains/storage_small"),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 1, 0))),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(6, 6, 3)))));
            village.cycle();

            long stacked = List.of(FIRST.up(), SECOND.up()).stream()
                    .filter(at -> context.getBlockState(at).isOf(Blocks.CHEST)).count();

            context.assertTrue(stacked == 1, "Regra 433: o baú guardado devia ser empilhado, e há " + stacked + " em cima");
            context.assertTrue(village.count(OWN, Items.CHEST) == 0, "Regra 433: o baú empilhado não saiu do estoque");

            List<ItemFrameEntity> frames = village.world.getEntitiesByClass(ItemFrameEntity.class,
                    new Box(context.getAbsolutePos(FIRST)).expand(1.0), frame -> frame.getHeldItemStack().isOf(Items.GRAVEL));

            context.assertTrue(frames.size() == 1, "Regra 433: o baú do cascalho devia ter um quadro com cascalho, e há " + frames.size());
            village.cycle();
            context.assertTrue(village.world.getEntitiesByClass(ItemFrameEntity.class,
                    new Box(context.getAbsolutePos(FIRST)).expand(1.0), frame -> frame.getHeldItemStack().isOf(Items.GRAVEL)).size() == 1,
                    "Regra 433: o quadro do baú se repetiu no ciclo seguinte");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(village.colony.id());
            village.world.getEntitiesByClass(ItemFrameEntity.class, new Box(context.getAbsolutePos(FIRST)).expand(8.0),
                    frame -> true).forEach(ItemFrameEntity::discard);
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 648: no armazém mais alto a pilha chega a cinco baús, e o molde pequeno tem altura para ela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "stock_network_tall_storage", tickLimit = 20)
    public void theTallStorageStacksFiveChests(TestContext context) {
        Village village = new Village(context, ProfessionType.CARPENTER);
        BlockPos floor = new BlockPos(3, 1, 1);
        List<BlockPos> pile = List.of(FIRST, FIRST.up(), FIRST.up(2), FIRST.up(3), FIRST.up(4), FIRST.up(5));

        try {
            village.put(OWN, 0, Items.CHEST, 8);
            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), village.colony.id(),
                    new ResourceId("villagecolony", "colony/plains/storage_small"),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(floor)),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(3, 9, 1)))));
            for (int cycle = 0; cycle < 8; cycle++) {
                village.cycle();
            }

            long high = pile.stream().filter(at -> context.getBlockState(at).isOf(Blocks.CHEST)).count();
            context.assertTrue(high == 5, "Regra 648: a pilha do armazém devia ter 5 baús, e tem " + high);

            for (String style : List.of("", "desert/", "plains/", "savanna/", "snowy/", "taiga/")) {
                int height = StructureBlueprintReader.read(village.world, new ResourceId("villagecolony", "colony/" + style + "storage_small"))
                        .orElseThrow().size().y();
                int roofed = style.equals("desert/") ? 8 : 9;
                context.assertTrue(height == roofed,
                        "Regra 835: o armazém pequeno " + style + " tem altura " + height + ", e com telhado são " + roofed);
            }
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(village.colony.id());
            pile.subList(1, pile.size()).forEach(at -> context.setBlockState(at, Blocks.AIR.getDefaultState()));
            village.cleanUp();
        }

        context.complete();
    }

    private static final class Village {

        final TestContext context;
        final ServerWorld world;
        final ColonyPos own;
        final Colony colony;
        final ColonyFixture owned;

        Village(TestContext context, ProfessionType trade) {
            this.context = context;
            world = context.getWorld();
            own = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(OWN));
            colony = Colony.create(UUID.randomUUID(), own);

            BlockPos a = context.getAbsolutePos(BlockPos.ORIGIN);
            BlockPos b = context.getAbsolutePos(new BlockPos(7, 7, 7));
            colony.measure(new VillageBounds(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()),
                    Math.max(a.getX(), b.getX()), b.getY(), Math.max(a.getZ(), b.getZ())));
            VillageColonyMod.COLONIES.register(colony);

            UUID worker = UUID.randomUUID();
            VillageColonyMod.WORKERS.register(worker, colony.id()).assign(trade);
            VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, own));
            owned = ColonyFixture.create().owning(colony).owning(worker);

            for (BlockPos at : List.of(OWN, FIRST, SECOND)) {
                context.setBlockState(at, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.SOUTH));
            }
        }

        void cycle() {
            ProfessionChestOverflow.spread(world, colony);
        }

        Inventory chest(BlockPos at) {
            return (Inventory) context.getBlockEntity(at);
        }

        void put(BlockPos at, int slot, Item item, int amount) {
            chest(at).setStack(slot, new ItemStack(item, amount));
        }

        int count(BlockPos at, Item item) {
            return chest(at).count(item);
        }

        void cleanUp() {
            for (BlockPos at : List.of(OWN, FIRST, SECOND, BARREL)) {
                if (world.getBlockEntity(context.getAbsolutePos(at)) instanceof Inventory inventory) {
                    inventory.clear();
                }
            }
            owned.cleanUp();
        }
    }
}
