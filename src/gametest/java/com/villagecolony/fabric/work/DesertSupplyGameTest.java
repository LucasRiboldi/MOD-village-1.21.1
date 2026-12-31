package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.ProfessionChestOverflow;
import com.villagecolony.gametest.Arena;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.biome.BiomeKeys;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** O arenito que faltou no deserto — Regras 641 a 644 (opção B do autor, 24-12, jogo da 0.4.304). */
public class DesertSupplyGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(1, 2, 1);

    /** Regra 641: na ardósia a mina só dá pedregulho de ardósia, e ele também vira areia. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_supply_deepslate", tickLimit = 20)
    public void cobbledDeepslateIsCrushedToo(TestContext context) {
        Village village = new Village(context, ProfessionType.MASON);

        try {
            village.put(Items.COBBLED_DEEPSLATE, 4);
            context.assertTrue(Crusher.covers(village.world, village.colony), "Regra 641: com ardósia o britador devia dar conta");

            List<Optional<Item>> steps = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                steps.add(Crusher.crushOne(village.world, village.colony, village.own));
            }

            context.assertTrue(steps.equals(List.of(Optional.of(Items.GRAVEL), Optional.of(Items.GRAVEL),
                            Optional.of(Items.SAND), Optional.empty())),
                    "Regra 641: quatro pedregulhos de ardósia deviam render uma areia: " + steps);
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 641: a obra de arenito chama o britador; quatro areias por arenito que ainda falta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_supply_ahead", tickLimit = 20)
    public void theSandstoneOfTheBuildCountsAsSand(TestContext context) {
        Village village = new Village(context, ProfessionType.MASON);

        try {
            village.build("smooth_sandstone", 5);
            village.put(Items.SANDSTONE, 2);
            int ahead = Crusher.sandShortAhead(village.world, village.colony);

            context.assertTrue(ahead == 12, "Regra 641: faltam 3 arenitos, ou 12 areias, e a conta deu " + ahead);
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 713: a pedra guardada que não rende a areia que falta não impede o fundidor de buscar areia. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_supply_cover", tickLimit = 20)
    public void aLittleStoneDoesNotCoverTheSandOfTheBuild(TestContext context) {
        Village village = new Village(context, ProfessionType.MASON);

        try {
            village.build("smooth_sandstone", 10);
            village.put(Items.COBBLESTONE, 8);
            var gather = VillageColonyMod.TASKS.create(village.colony.id(), TaskType.COLLECT_SURFACE_RESOURCE,
                    TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.SAND, 16);

            context.assertTrue(OrderGate.open(village.world, village.colony.id(), gather),
                    "Regra 713: faltam 40 areias, a pedra rende 2, e a coleta ficou parada");
            Crusher.askTheMason(village.world, village.colony);
            context.assertTrue(village.open(TaskType.CRAFT_STONE_MATERIAL, ResourceType.SANDSTONE).size() == 1,
                    "Regras 713 e 823: o pedreiro devia fazer arenito da pedra que há");

            village.put(Items.COBBLESTONE, 152);
            context.assertFalse(OrderGate.open(village.world, village.colony.id(), gather),
                    "Regra 713: a pedra rende as 40 areias, e a coleta devia esperar o britador");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 713: sem arenito e sem areia para fazê-lo, a fundição parada abre a coleta de areia. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_supply_smelt", tickLimit = 20)
    public void theSandstoneTheFurnaceWaitsForOpensSandCollection(TestContext context) {
        Village village = new Village(context, ProfessionType.SMELTER);

        try {
            village.build("smooth_sandstone", 10);
            village.put(Items.SAND, 3);
            VillageColonyMod.TASKS.create(village.colony.id(), TaskType.SMELT_MATERIAL,
                    TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.SMOOTH_SANDSTONE, 10);
            FurnaceFeed.orderForWaitingSmelts(village.world, village.colony);
            FurnaceFeed.orderForWaitingSmelts(village.world, village.colony);

            context.assertTrue(village.open(TaskType.COLLECT_SURFACE_RESOURCE, ResourceType.SAND).equals(List.of(37)),
                    "Regra 713: faltam 37 areias para o arenito liso, e as coletas abertas são "
                            + village.open(TaskType.COLLECT_SURFACE_RESOURCE, ResourceType.SAND));
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 642: a pedra que está no teto da vila sai da galeria sem ir para o baú, e o mineiro não para. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_supply_cap", tickLimit = 20)
    public void theMineStopsStoringStoneAtTheCap(TestContext context) {
        Village village = new Village(context, ProfessionType.MINER);

        try {
            for (int slot = 0; slot < 10; slot++) {
                village.chest().setStack(slot, new ItemStack(Items.COBBLED_DEEPSLATE, 64));
            }
            ProfessionChestOverflow.spread(village.world, village.colony);
            BlockPos drop = context.getAbsolutePos(new BlockPos(4, 2, 4));
            // Espaço de sobra para o tipo no baú do mineiro: quem barra é o teto da vila.
            for (int slot = 0; slot < 9; slot++) {
                village.chest().setStack(slot, ItemStack.EMPTY);
            }
            MinerHaul.Haul haul = MinerHaul.deposit(village.world, village.colony.id(), village.storage,
                    List.of(new ItemStack(Items.COBBLED_DEEPSLATE, 5), new ItemStack(Items.RAW_IRON, 1)), drop, Items.RAW_IRON);

            context.assertTrue(village.count(Items.COBBLED_DEEPSLATE) == 64,
                    "Regra 642: a mina guardou ardósia acima do teto da vila: " + village.count(Items.COBBLED_DEEPSLATE));
            context.assertTrue(haul.wanted() == 1 && !MinerHaul.chestIsFull(haul), "Regra 642: o minério pedido não entrou, ou o mineiro parou");
            context.assertTrue(village.world.getEntitiesByClass(ItemEntity.class, new Box(drop).expand(3),
                    item -> item.getStack().isOf(Items.COBBLED_DEEPSLATE)).isEmpty(), "Regra 642: a sobra ficou no chão da mina");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 643: no deserto, o pedido de arenito é atendido na superfície, longe da borda da vila. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_supply_quarry", tickLimit = 40)
    public void theSandstoneOrderIsDugAtTheSurface(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(1_400_000, 0, 2_700_000);
        int side = DesertQuarry.FIRST_RING + 3;
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(center));
        colony.measure(new VillageBounds(center.getX() - 1, center.getY() - 4, center.getZ() - 1,
                center.getX() + 1, center.getY() + 5, center.getZ() + 1));

        for (BlockPos at : BlockPos.iterate(center.add(-side, 0, -side), center.add(side, 0, side))) {
            world.getChunk(at);
            world.setBlockState(at, Blocks.SAND.getDefaultState(), 18);
        }
        Arena.biomeAround(world, center, BiomeKeys.DESERT);
        BlockPos bed = center.up(); // o estilo da vila é o bioma das camas dela
        world.setBlockState(bed, Blocks.WHITE_BED.getDefaultState().with(net.minecraft.block.BedBlock.PART, net.minecraft.block.enums.BedPart.HEAD), 18);

        try {
            BlockPos at = DesertQuarry.forOrder(world, colony, ResourceType.SANDSTONE).orElse(null);

            context.assertTrue(at != null, "Regra 643: o pedido de arenito não foi para a superfície do deserto");
            int away = Math.max(Math.abs(at.getX() - center.getX()), Math.abs(at.getZ() - center.getZ())) - 1;
            context.assertTrue(away >= DesertQuarry.FIRST_RING, "Regra 643: a pedreira cavou a " + away + " blocos da borda da vila");
            context.assertTrue(DesertQuarry.forOrder(world, colony, ResourceType.RAW_IRON).isEmpty(),
                    "Regra 643: o pedido de minério saiu da mina");
        } finally {
            world.setBlockState(bed, Blocks.AIR.getDefaultState(), 18);
            for (BlockPos at : BlockPos.iterate(center.add(-side, 0, -side), center.add(side, 0, side))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }
        }

        context.complete();
    }

    /** Regra 643: a areia da pedreira conta para o pedido de arenito, porque é dela que o pedreiro o faz. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_supply_sand_counts", tickLimit = 20)
    public void theSandCountsForTheSandstoneOrder(TestContext context) {
        Village village = new Village(context, ProfessionType.MINER);

        try {
            MinerHaul.Haul haul = MinerHaul.deposit(village.world, village.colony.id(), village.storage,
                    List.of(new ItemStack(Items.SAND, 1)), context.getAbsolutePos(new BlockPos(4, 2, 4)), Items.SANDSTONE);

            context.assertTrue(haul.wanted() == 1, "Regra 643: a areia não contou para o pedido de arenito");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 644: enquanto falta arenito para a obra, a fornalha de estoque não gasta o pedregulho. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_supply_furnace", tickLimit = 20)
    public void theStockFurnaceWaitsForTheSandstone(TestContext context) {
        Village village = new Village(context, ProfessionType.MASON);

        try {
            village.put(Items.COBBLESTONE, 64);
            context.assertFalse(ItemStock.takesWhatOthersNeed(village.world, village.colony, village.chests(), Items.FURNACE, Set.of()),
                    "sem obra de arenito a fornalha de estoque pode ser feita");

            village.build("smooth_sandstone", 5);
            context.assertTrue(ItemStock.takesWhatOthersNeed(village.world, village.colony, village.chests(), Items.FURNACE, Set.of()),
                    "Regra 644: a fornalha de estoque gastou o pedregulho que vira arenito");
            context.assertFalse(ItemStock.takesWhatOthersNeed(village.world, village.colony, village.chests(), Items.STONE_BRICKS, Set.of()),
                    "Regra 644: peça que não gasta pedregulho não espera");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    /** Regra 644: o lote de estoque do fundidor também espera; a peça pedida pela obra não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_supply_smelter", tickLimit = 20)
    public void theStockSmelterWaitsForTheSandstone(TestContext context) {
        Village village = new Village(context, ProfessionType.SMELTER);

        try {
            village.build("smooth_sandstone", 5);
            context.assertTrue(Crusher.isWaitingFor(village.world, village.colony, Items.COBBLESTONE, Items.STONE),
                    "Regra 644: a pedra de estoque gastou o pedregulho que vira arenito");
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(village.colony.id());
            village.build("smooth_sandstone", 5, "stone");
            context.assertFalse(Crusher.isWaitingFor(village.world, village.colony, Items.COBBLESTONE, Items.STONE),
                    "Regra 644: a pedra que a obra pede não pode esperar");
        } finally {
            village.cleanUp();
        }

        context.complete();
    }

    static final class Village {

        final TestContext context;
        final ServerWorld world;
        final ColonyPos own;
        final Colony colony;
        final UUID worker = UUID.randomUUID();
        final WorkerStorage storage;

        Village(TestContext context, ProfessionType trade) {
            this.context = context;
            world = context.getWorld();
            context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
            own = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
            colony = Colony.create(UUID.randomUUID(), own);
            VillageColonyMod.COLONIES.register(colony);
            VillageColonyMod.WORKERS.register(worker, colony.id()).assign(trade);
            storage = WorkerStorage.of(worker, own);
            VillageColonyMod.STORAGES.register(storage);
        }

        Inventory chest() {
            return (Inventory) context.getBlockEntity(CHEST);
        }

        List<ColonyPos> chests() {
            return List.of(own);
        }

        void put(Item item, int amount) {
            ChestDepositor.deposit(world, own, item, amount);
        }

        int count(Item item) {
            return ColonyChests.countIn(world, chests(), item);
        }

        /** As quantidades dos pedidos abertos deste recurso, uma por pedido. */
        List<Integer> open(TaskType type, ResourceType target) {
            return VillageColonyMod.TASKS.ofColony(colony.id()).stream()
                    .filter(task -> task.isOpen() && task.type() == type && task.targetResource() == target)
                    .map(com.villagecolony.core.task.model.Task::amount).toList();
        }

        void build(String block, int amount, String... others) {
            List<BlueprintBlock> wall = new ArrayList<>();
            for (int x = 0; x < amount; x++) {
                wall.add(new BlueprintBlock(new ColonyPos(x, 0, 0), ResourceId.vanilla(block)));
            }
            for (int up = 0; up < others.length; up++) {
                wall.add(new BlueprintBlock(new ColonyPos(0, up + 1, 0), ResourceId.vanilla(others[up])));
            }
            ConstructionProject project = ConstructionProject.plan(colony.id(), Blueprint.of(ResourceId.vanilla("test_wall"), wall),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(1, 2, 5))));
            project.moveTo(ConstructionState.PREPARING);
            project.moveTo(ConstructionState.BUILDING);
            VillageColonyMod.CONSTRUCTIONS.register(project);
        }

        void cleanUp() {
            chest().clear();
            VillageColonyMod.TASKS.ofColony(colony.id()).forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.STORAGES.remove(worker);
            VillageColonyMod.WORKERS.remove(worker);
            VillageColonyMod.COLONIES.remove(colony.id());
        }
    }
}
