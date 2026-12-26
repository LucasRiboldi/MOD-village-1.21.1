package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.BiomeBlockSwap;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.VillagePalette;
import com.villagecolony.core.coordination.VillageItems;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.fabric.integration.BenchPresence;
import com.villagecolony.fabric.integration.BiomeBlueprints;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.integration.CraftingLookup;
import com.villagecolony.fabric.integration.DropIngredients;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import com.villagecolony.fabric.integration.VillageGoods;
import com.villagecolony.fabric.integration.VillageStructures;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** Regras 714 e 715: a vila cria o que está na lista dos itens dela ({@link VillageItems}), e só isso. */
public class VillageItemsGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(1, 2, 1);

    /** O estilo de cada vila e a madeira dela. */
    private static final Map<String, String> WOODS = Map.of(
            "plains", "oak", "desert", "oak", "savanna", "acacia", "snowy", "spruce", "taiga", "spruce");

    /** O que o construtor molda da terra, sem item (Regra 69). */
    private static final Set<Item> SHAPED = Set.of(Items.AIR, Items.DIRT_PATH, Items.FARMLAND);

    private static ColonyPos chest(TestContext context) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());

        return MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
    }

    private static Colony colony(TestContext context) {
        return Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2))));
    }

    /** A obra nunca trava na lista: toda peça das plantas de todo estilo, e a receita dela, está lá. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items", tickLimit = 40)
    public void everyPieceOfEveryPlanAndItsRecipeIsOnTheList(TestContext context) {
        ServerWorld world = context.getWorld();
        Set<String> missing = new TreeSet<>();
        int plans = 0;

        for (Map.Entry<String, String> village : WOODS.entrySet()) {
            String style = village.getKey();
            VillagePalette palette = "desert".equals(style) ? VillagePalette.ofSandstone() : VillagePalette.ofWood(style);
            BiomeBlockSwap swap = BiomeBlockSwap.of(palette, ResourceId.vanilla(village.getValue() + "_planks"));
            List<ResourceId> ids = new ArrayList<>(VillageStructures.buildableFor(style));
            ids.add(StructureBlueprintReader.BIG_HOUSE_MOD);

            for (ResourceId id : ids) {
                Blueprint read = StructureBlueprintReader.read(world, id).orElse(null);

                if (read == null) {
                    continue;
                }

                plans++;
                Blueprint plan = BiomeBlueprints.applies(id)
                        ? swap.apply(read, block -> MinecraftTypeAdapter.toBlock(block).isPresent()) : read;

                plan.blocks().forEach(piece -> MinecraftTypeAdapter.toBlock(piece.block()).map(Block::asItem)
                        .filter(item -> !SHAPED.contains(item)).ifPresent(item -> {
                            if (!VillageGoods.mayCreate(item)) {
                                missing.add(ItemStock.pathOf(item));
                            }

                            CraftingLookup.billFor(world, item, VillageGoods::mayCreate).ifPresent(bill ->
                                    bill.ingredients().keySet().stream().filter(part -> !VillageGoods.mayCreate(part))
                                            .forEach(part -> missing.add(ItemStock.pathOf(part))));
                        }));
            }
        }

        context.assertTrue(plans > 100, "poucas plantas lidas: " + plans);
        context.assertTrue(missing.isEmpty(), "Regra 714: peça de planta fora da lista: " + missing);
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items", tickLimit = 20)
    public void theWorkshopsStockOnlyWhatIsOnTheList(TestContext context) {
        List<Item> strange = ItemStock.read(context.getWorld(), colony(context)).values().stream().flatMap(List::stream)
                .filter(item -> !VillageGoods.mayCreate(item)).toList();

        context.assertTrue(strange.isEmpty(), "Regra 714: a oficina estoca o que a vila não usa: "
                + strange.stream().map(ItemStock::pathOf).toList());
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items", tickLimit = 20)
    public void theIdleArtisansMakeOnlyWhatIsOnTheList(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyPos chest = chest(context);
        List<ColonyPos> chests = List.of(chest);

        for (Item raw : List.of(Items.GRANITE, Items.RED_SANDSTONE, Items.RAW_COPPER, Items.CHERRY_LOG, Items.CHERRY_PLANKS)) {
            ChestDepositor.deposit(world, chest, raw, 64);
        }

        // Com a tábua cheia, o carpinteiro iria à escada de cerejeira.
        ChestDepositor.deposit(world, chest, Items.CHERRY_PLANKS, 256);

        for (ProfessionType trade : List.of(ProfessionType.MASON, ProfessionType.SMELTER, ProfessionType.CARPENTER)) {
            ValueGoods.recipeFor(world, chests, trade).ifPresent(recipe -> context.assertTrue(
                    VillageGoods.mayCreate(recipe.product()), "Regra 714: " + trade + " faria "
                            + ItemStock.pathOf(recipe.product())));
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items_smelter", tickLimit = 20)
    public void theIdleSmelterSmeltsOnlyWhatIsOnTheList(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyPos chest = chest(context);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        UUID smelter = UUID.randomUUID();
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        ColonyFixture owned = ColonyFixture.create().owning(colony).owning(smelter);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, chest));
        ChestDepositor.deposit(world, chest, Items.BASALT, 32);
        ChestDepositor.deposit(world, chest, Items.RAW_COPPER, 32);

        try {
            SmelterAdvance.smeltForIdleSmelters(world, colony);
            SmelterAdvance.smeltForIdleSmelters(world, colony);
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.SMOOTH_BASALT) == 0,
                    "Regra 714: o fundidor alisou o basalto");
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.COPPER_INGOT) == 0,
                    "Regra 714: o fundidor fez lingote de cobre");
        } finally {
            context.setBlockState(CHEST, Blocks.AIR.getDefaultState());
            owned.cleanUp();
        }

        context.complete();
    }

    /** Regra 715: a peça de toda madeira, pedra e cor entra no estoque das oficinas, além das do estilo da vila. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items", tickLimit = 40)
    public void theWorkshopsStockEveryVariation(TestContext context) {
        var catalog = ItemStock.read(context.getWorld(), colony(context));
        Set<String> missing = new TreeSet<>();

        for (Item item : List.of(Items.CHERRY_STAIRS, Items.MANGROVE_DOOR, Items.BAMBOO_MOSAIC, Items.OAK_SIGN,
                Items.JUNGLE_HANGING_SIGN, Items.CHERRY_BOAT, Items.OAK_CHEST_BOAT, Items.STRIPPED_BIRCH_LOG,
                Items.DARK_OAK_WOOD, Items.BLACK_CANDLE)) {
            if (!catalog.getOrDefault(TaskType.CRAFT_WOOD_MATERIAL, List.of()).contains(item)) {
                missing.add(ItemStock.pathOf(item));
            }
        }

        for (Item item : List.of(Items.RED_SANDSTONE_STAIRS, Items.MOSSY_STONE_BRICKS, Items.TUFF_WALL,
                Items.POLISHED_GRANITE_SLAB, Items.CHISELED_DEEPSLATE, Items.MUD_BRICK_WALL, Items.PINK_CONCRETE_POWDER)) {
            if (!catalog.getOrDefault(TaskType.CRAFT_STONE_MATERIAL, List.of()).contains(item)) {
                missing.add(ItemStock.pathOf(item));
            }
        }

        for (Item item : List.of(Items.MAGENTA_STAINED_GLASS, Items.GRAY_STAINED_GLASS_PANE)) {
            if (!catalog.getOrDefault(TaskType.CRAFT_METAL_MATERIAL, List.of()).contains(item)) {
                missing.add(ItemStock.pathOf(item));
            }
        }

        List<Item> fromNothing = catalog.values().stream().flatMap(List::stream)
                .filter(item -> ColonySupply.canCraft(context.getWorld(), List.of(chest(context)), item)).toList();

        context.assertTrue(fromNothing.isEmpty(), "Regra 715: sai do baú vazio: " + fromNothing);
        context.assertTrue(missing.isEmpty(), "Regra 715: variação fora do estoque das oficinas: " + missing);
        context.complete();
    }

    /** Descascar para o estoque não gasta a tora que um pedido espera nem a reserva da vila. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items", tickLimit = 20)
    public void strippingForTheStockSparesTheLogsOthersNeed(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyPos chest = chest(context);
        List<ColonyPos> chests = List.of(chest);
        Colony colony = colony(context);

        ChestDepositor.deposit(world, chest, Items.CHERRY_LOG, ValueGoods.KEEP_RAW);
        context.assertTrue(ItemStock.takesWhatOthersNeed(world, colony, chests, Items.STRIPPED_CHERRY_LOG, Set.of()),
                "Regra 715: descascou a reserva de toras da vila");

        ChestDepositor.deposit(world, chest, Items.CHERRY_LOG, 8);
        context.assertFalse(ItemStock.takesWhatOthersNeed(world, colony, chests, Items.STRIPPED_CHERRY_LOG, Set.of()),
                "com tora de sobra, a descascada devia entrar no estoque");
        context.assertTrue(ItemStock.takesWhatOthersNeed(world, colony, chests, Items.STRIPPED_CHERRY_LOG,
                Set.of(Items.CHERRY_LOG)), "Regra 715: descascou a tora que um pedido espera");
        context.complete();
    }

    /** Regra 715: o pastor faz uma cama e um estandarte de cada cor, e a lã nunca desce da reserva. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items", tickLimit = 40)
    public void theShepherdMakesOneBedAndOneBannerOfEachColour(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyPos chest = chest(context);
        List<ColonyPos> chests = List.of(chest);
        Random random = Random.create(7);

        for (DyeColor color : List.of(DyeColor.WHITE, DyeColor.MAGENTA, DyeColor.BLACK)) {
            ChestDepositor.deposit(world, chest, ShepherdWoolGoods.item(color, "wool"), 40);
        }

        ChestDepositor.deposit(world, chest, Items.OAK_PLANKS, 64);
        ChestDepositor.deposit(world, chest, Items.STICK, 16);

        for (int lot = 0; lot < 120; lot++) {
            ShepherdWoolGoods.step(world, chests, random);
        }

        for (DyeColor color : List.of(DyeColor.WHITE, DyeColor.MAGENTA, DyeColor.BLACK)) {
            for (String kind : List.of("bed", "banner")) {
                int made = ColonyChests.countIn(world, chests, ShepherdWoolGoods.item(color, kind));

                context.assertTrue(made == 1, "Regra 715: " + made + " de " + color + "_" + kind);
            }
        }

        int wool = 0;

        for (DyeColor color : DyeColor.values()) {
            wool += ColonyChests.countIn(world, chests, ShepherdWoolGoods.item(color, "wool"));
        }

        context.assertTrue(wool >= ShepherdWoolGoods.KEEP, "Regra 240: a lã desceu a " + wool);
        context.assertTrue(ColonyChests.countIn(world, chests, Items.OAK_PLANKS) >= ShepherdWoolGoods.KEEP,
                "Regra 715: a cama de estoque gastou a tábua da vila");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items_ore", tickLimit = 20)
    public void theOreYieldsNoTool(TestContext context) {
        Colony colony = colony(context);

        try {
            context.setBlockState(new BlockPos(2, 2, 2), ModContent.MINER_BENCH);
            BenchPresence.forget(colony.id());

            for (int ore = 0; ore < 2_000; ore++) {
                List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Items.DIAMOND)));
                BenchYield.mined(context.getWorld(), colony, Blocks.DIAMOND_ORE.getDefaultState(), drops);
                context.assertTrue(drops.size() == 1 && drops.getFirst().getCount() == 2,
                        "Regra 714: o minério de diamante soltou " + drops);
            }
        } finally {
            BenchPresence.forget(colony.id());
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items", tickLimit = 20)
    public void onlyTheDropsOfTheVillageRecipesAppear(TestContext context) {
        for (Item drop : List.of(Items.STRING, Items.LEATHER, Items.BONE_MEAL, Items.BLAZE_ROD, Items.WHITE_DYE,
                Items.MAGENTA_DYE)) {
            context.assertTrue(DropIngredients.isAutomatic(drop), "a receita da vila pede e não surge: " + drop);
        }

        for (Item drop : List.of(Items.SHULKER_SHELL, Items.PRISMARINE_SHARD, Items.PRISMARINE_CRYSTALS,
                Items.MAGMA_CREAM, Items.GUNPOWDER, Items.HONEYCOMB)) {
            context.assertFalse(DropIngredients.isAutomatic(drop), "Regra 714: surge e nenhuma receita da vila pede: " + drop);
        }

        context.complete();
    }
}
