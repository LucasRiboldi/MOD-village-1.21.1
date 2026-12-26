package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.BiomeBlockSwap;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.VillagePalette;
import com.villagecolony.core.coordination.VillageItems;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.fabric.integration.BenchPresence;
import com.villagecolony.fabric.integration.BiomeBlueprints;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CraftingLookup;
import com.villagecolony.fabric.integration.DropIngredients;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import com.villagecolony.fabric.integration.VillageGoods;
import com.villagecolony.fabric.integration.VillageStructures;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.DyeItem;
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

/** Regra 714: a vila cria só o que está na lista dos itens dela ({@link VillageItems}). */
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
        ChestDepositor.deposit(world, chest, Items.STONE_BRICKS, 32);
        ChestDepositor.deposit(world, chest, Items.RAW_COPPER, 32);

        try {
            SmelterAdvance.smeltForIdleSmelters(world, colony);
            SmelterAdvance.smeltForIdleSmelters(world, colony);
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.CRACKED_STONE_BRICKS) == 0,
                    "Regra 714: o fundidor rachou o tijolo de pedra");
            context.assertTrue(ColonyChests.countIn(world, List.of(chest), Items.COPPER_INGOT) == 0,
                    "Regra 714: o fundidor fez lingote de cobre");
        } finally {
            context.setBlockState(CHEST, Blocks.AIR.getDefaultState());
            owned.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items", tickLimit = 20)
    public void theShepherdDyesAndWeavesOnlyTheColoursOfTheVillage(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyPos chest = chest(context);

        ChestDepositor.deposit(world, chest, Items.WHITE_WOOL, 32);
        ChestDepositor.deposit(world, chest, Items.BLACK_WOOL, 32);
        ChestDepositor.deposit(world, chest, Items.MAGENTA_DYE, 8);
        Random random = Random.create(7);
        Set<String> strange = new TreeSet<>();

        for (int lot = 0; lot < 64; lot++) {
            ShepherdWoolGoods.step(world, List.of(chest), random).map(ShepherdWoolGoods.Made::product)
                    .filter(item -> !VillageGoods.mayCreate(item)).map(ItemStock::pathOf).ifPresent(strange::add);
        }

        context.assertTrue(strange.isEmpty(), "Regra 714: o pastor fez " + strange);
        context.complete();
    }

    /** Com todo corante da vila no baú, nenhuma outra cor surge. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_items_dyes", tickLimit = 20)
    public void onlyTheDyesOfTheVillageAppear(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyPos chest = chest(context);
        Colony colony = colony(context);
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 2, 3));

        for (DyeColor color : DyeColor.values()) {
            if (VillageGoods.mayCreate(DyeItem.byColor(color))) {
                ChestDepositor.deposit(world, chest, DyeItem.byColor(color), 1);
            }
        }

        try {
            ShepherdDyes.forget(colony.id());
            ShepherdDyes.step(world, colony, shepherd, List.of(chest));

            for (DyeColor color : DyeColor.values()) {
                context.assertTrue(VillageGoods.mayCreate(DyeItem.byColor(color))
                                || ColonyChests.countIn(world, List.of(chest), DyeItem.byColor(color)) == 0,
                        "Regra 714: surgiu corante de cor que a vila não usa: " + color);
            }
        } finally {
            ShepherdDyes.forget(colony.id());
            shepherd.discard();
        }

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
        for (Item drop : List.of(Items.STRING, Items.LEATHER, Items.BONE_MEAL, Items.BLAZE_ROD, Items.WHITE_DYE)) {
            context.assertTrue(DropIngredients.isAutomatic(drop), "a receita da vila pede e não surge: " + drop);
        }

        for (Item drop : List.of(Items.SHULKER_SHELL, Items.PRISMARINE_SHARD, Items.PRISMARINE_CRYSTALS,
                Items.MAGMA_CREAM, Items.GUNPOWDER, Items.HONEYCOMB, Items.MAGENTA_DYE)) {
            context.assertFalse(DropIngredients.isAutomatic(drop), "Regra 714: surge e nenhuma receita da vila pede: " + drop);
        }

        context.complete();
    }
}
