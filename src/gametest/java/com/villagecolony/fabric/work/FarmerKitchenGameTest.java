package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.coordination.SupplyException;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.telemetry.model.FoodBook.Kind;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CropPatch;
import com.villagecolony.fabric.integration.CropPatchTestHooks;
import com.villagecolony.fabric.integration.ItemCeilingTestHooks;
import com.villagecolony.fabric.integration.Supplies;
import com.villagecolony.gametest.ColonyFixture;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** Regras 784 a 787 (ADR-110): a cozinha do Fazendeiro, a procura do ingrediente, a troca da lavoura cheia e o registro. */
public class FarmerKitchenGameTest implements FabricGameTest {

    private static final int FLOOR = 190;

    private static final int HALF = 8;

    private record Site(ServerWorld world, BlockPos middle, ColonyFixture fixture, VillagerEntity farmer, FarmerWork.Job job,
                        WorkerStorage storage) {

        void store(Item item, int amount) {
            ChestDepositor.deposit(world, storage.chestPosition(), item, amount);
        }

        int stored(Item item) {
            return ColonyChests.countIn(world, List.of(storage.chestPosition()), item);
        }

        /** Todo o preparo, do primeiro gesto ao prato no baú. */
        void cook() {
            for (int tick = 0; tick <= FarmerKitchen.COOK_TICKS && job.target != null; tick++) {
                FarmerKitchen.cook(world, farmer, job, storage);
            }
        }

        java.util.UUID colony() {
            return fixture.colony().id();
        }
    }

    private interface Scene {
        void play(Site site);
    }

    private static void run(TestContext context, int x, Scene scene) {
        run(context, new BlockPos(x, FLOOR, 2_010_000), scene);
    }

    private static void run(TestContext context, BlockPos middle, Scene scene) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle.up());
        VillagerEntity farmer = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, middle.up().south());

        try {
            for (BlockPos at : BlockPos.iterate(middle.add(-HALF, 0, -HALF), middle.add(HALF, 0, HALF))) {
                world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            farmer.setAiDisabled(true);
            fixture.colony().restoreBounds(new VillageBounds(middle.getX() - 6, middle.getY() - 4, middle.getZ() - 6,
                    middle.getX() + 6, middle.getY() + 8, middle.getZ() + 6));
            BlockPos chest = middle.add(2, 1, 2);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            ColonyPos at = MinecraftTypeAdapter.toColonyPos(chest);
            WorkerStorage storage = WorkerStorage.of(farmer.getUuid(), at);
            fixture.owning(farmer.getUuid());
            VillageColonyMod.WORKERS.register(farmer.getUuid(), fixture.colony().id()).assign(ProfessionType.FARMER);
            VillageColonyMod.STORAGES.register(storage);
            Task task = Task.create(fixture.colony().id(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION, ResourceType.WHEAT, 64);

            scene.play(new Site(world, middle, fixture, farmer, new FarmerWork.Job(task, middle.up()), storage));
        } finally {
            ItemCeilingTestHooks.clear(fixture.colony().id());
            FarmerKitchen.forget(fixture.colony().id());
            CropPatch.forget(fixture.colony().id());
            FoodLog.forget(fixture.colony().id());
            fixture.cleanUp();
            farmer.discard();
            for (BlockPos at : BlockPos.iterate(middle.add(-HALF, 0, -HALF), middle.add(HALF, 4, HALF))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
        }
        context.complete();
    }

    /** Regra 785: com o cru no baú, sai o prato, a tigela nasce da tábua, e a reserva da roça fica crua. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_kitchen_dish", tickLimit = 20)
    public void theFarmerCooksWhatTheStockAllows(TestContext context) {
        run(context, 2_490_000, site -> {
            site.store(Items.BEETROOT, FarmerKitchen.CROP_RESERVE + 5);
            site.store(Items.OAK_PLANKS, 3);
            context.assertFalse(FarmerKitchen.aim(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 785: a sopa pede seis beterrabas, sobram cinco, e ele gastou a reserva da roça");
            FarmerKitchen.forget(site.colony());
            site.store(Items.BEETROOT, 1);

            context.assertTrue(FarmerKitchen.aim(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 785: com seis beterrabas de sobra e tábua, ele não foi cozinhar");
            context.assertTrue(site.job().chore == FarmerWork.Chore.COOK, "Regra 785: o serviço não é a cozinha");
            FarmerKitchen.cook(site.world(), site.farmer(), site.job(), site.storage());
            context.assertTrue(site.stored(Items.BEETROOT_SOUP) == 0, "Regra 785: o prato saiu sem tempo de preparo");
            site.cook();

            context.assertTrue(site.stored(Items.BEETROOT_SOUP) == 1 && site.stored(Items.BOWL) == 3
                            && site.stored(Items.BEETROOT) == FarmerKitchen.CROP_RESERVE && site.stored(Items.OAK_PLANKS) == 0,
                    "Regra 785: sopa " + site.stored(Items.BEETROOT_SOUP) + ", tigelas " + site.stored(Items.BOWL)
                            + ", beterrabas " + site.stored(Items.BEETROOT) + ", tábuas " + site.stored(Items.OAK_PLANKS));
            context.assertTrue(FoodLog.peek(site.colony()).stream().anyMatch(row -> row.kind() == Kind.COOKED
                            && row.item().equals("beetroot_soup") && row.ticks() >= FarmerKitchen.COOK_TICKS),
                    "Regra 787: o prato e o tempo dele não entraram no registro");
        });
    }

    /** Regra 785: longe do baú a roça vem antes do prato; ao lado dele, os pratos saem um atrás do outro. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_kitchen_far", tickLimit = 20)
    public void theFarmerFarFromHisChestCooksOnlyWithNothingToHarvest(TestContext context) {
        run(context, 2_495_000, site -> {
            net.minecraft.util.math.Vec3d home = site.farmer().getPos();
            site.store(Items.BEETROOT, FarmerKitchen.CROP_RESERVE + 18);
            site.store(Items.OAK_PLANKS, 6);
            site.farmer().setPosition(home.add(FarmerKitchen.NEAR + 4, 0, 0));
            context.assertFalse(FarmerKitchen.aim(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 785: longe do baú, com a roça por olhar, ele largou tudo para cozinhar");
            context.assertTrue(FarmerKitchen.aimWithNothingElse(site.farmer(), site.job(), site.storage(), site.world().getTime())
                    && site.job().chore == FarmerWork.Chore.COOK, "Regra 785: sem nada na roça, ele não foi cozinhar");
            site.cook();
            context.assertTrue(site.stored(Items.BEETROOT_SOUP) == 1, "Regra 785: o prato não saiu");

            site.farmer().setPosition(home);
            context.assertTrue(FarmerKitchen.aim(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 785: ao lado do baú, com cru de sobra, o prato seguinte esperou um minuto");
        });
    }

    /** Regra 786: o que falta entra na procura e, depois de um dia, aparece no baú; o que é da roça, não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_kitchen_pantry", tickLimit = 20)
    public void whatNobodyBringsInADayAppears(TestContext context) {
        run(context, 2_491_000, site -> {
            site.store(Items.WHEAT, 32);
            FarmerKitchen.aim(site.world(), site.farmer(), site.job(), site.storage());
            context.assertTrue(PantrySearch.wants(site.colony(), Items.EGG) && PantrySearch.wants(site.colony(), Items.COCOA_BEANS),
                    "Regra 786: o ovo do bolo e o cacau do biscoito não entraram na procura");
            context.assertTrue(PantrySearch.wants(site.colony(), Items.POTATO), "Regra 786: a batata que falta não foi registrada");

            long later = site.world().getTime() + PantrySearch.PATIENCE;
            context.assertTrue(PantrySearch.supply(site.world(), site.colony(), site.storage().chestPosition(), later - 1) == 0,
                    "Regra 786: o ingrediente apareceu antes do prazo");
            PantrySearch.supply(site.world(), site.colony(), site.storage().chestPosition(), later);

            context.assertTrue(site.stored(Items.EGG) == 1 && site.stored(Items.COCOA_BEANS) == 1
                            && site.stored(Items.MILK_BUCKET) == 3,
                    "Regra 786: ovo " + site.stored(Items.EGG) + ", cacau " + site.stored(Items.COCOA_BEANS));
            context.assertTrue(site.stored(Items.POTATO) == 0 && site.stored(Items.BEETROOT) == 0,
                    "Regra 786: a lavoura se planta, e não aparece");
            context.assertTrue(Supplies.sessionCount(site.colony(), SupplyException.KITCHEN_INGREDIENT) > 0,
                    "Regra 111: o que apareceu ficou fora da lista de exceções");
            context.assertTrue(FoodLog.peek(site.colony()).stream().anyMatch(row -> row.kind() == Kind.MISSING
                            && row.item().equals("egg") && row.detail().contains("cake")),
                    "Regra 787: o registro não diz o que faltou nem para quê");
        });
    }

    /** Regra 786: o Fazendeiro colhe do mato o cogumelo que a cozinha procura, e só ele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_kitchen_wild", tickLimit = 20)
    public void theFarmerGathersTheMushroomTheKitchenWants(TestContext context) {
        run(context, 2_492_000, site -> {
            BlockPos mushroom = site.middle().add(-3, 1, 0);
            site.world().setBlockState(mushroom, Blocks.BROWN_MUSHROOM.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            WildHarvest.clearAll();
            context.assertFalse(WildHarvest.aim(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 786: ninguém procura cogumelo, e ele foi colher");

            FarmerKitchen.aim(site.world(), site.farmer(), site.job(), site.storage());
            net.minecraft.util.math.Vec3d home = site.farmer().getPos();
            site.farmer().setPosition(home.add(WildHarvest.KITCHEN_NEAR + 8, 0, 0));
            context.assertFalse(WildHarvest.aim(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 786: ele largou a roça para buscar um cogumelo longe");
            context.assertTrue(WildHarvest.aimFarther(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 786: sem nada na roça, ele não foi buscar o cogumelo longe");
            site.job().target = null;
            site.farmer().setPosition(home);
            context.assertTrue(WildHarvest.aim(site.world(), site.farmer(), site.job(), site.storage())
                    && mushroom.equals(site.job().target), "Regra 786: a cozinha procura cogumelo, e ele não foi buscar");
            WildHarvest.harvest(site.world(), site.farmer(), site.job(), site.storage());
            context.assertTrue(site.stored(Items.BROWN_MUSHROOM) == 1 && site.world().isAir(mushroom),
                    "Regra 786: o cogumelo não foi para o baú");
            WildHarvest.clearAll();
        });
    }

    /** Regra 786: o Pastor ordenha a vaca ao lado dele quando a cozinha procura leite, com o balde guardado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_kitchen_milk", tickLimit = 20)
    public void theShepherdMilksTheCowForTheKitchen(TestContext context) {
        // Acima da arena, onde o pedaço do mundo já está carregado: longe dela a busca não vê a vaca recém-posta.
        run(context, context.getAbsolutePos(new BlockPos(4, 40, 4)), site -> {
            VillagerEntity shepherd = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, site.middle().add(-3, 1, -3));
            CowEntity cow = ColonyFixture.spawnAtWorld(context, EntityType.COW, site.middle().add(-3, 1, -4));
            try {
                shepherd.setAiDisabled(true);
                cow.setAiDisabled(true);
                cow.setBreedingAge(0);
                VillageColonyMod.WORKERS.register(shepherd.getUuid(), site.colony()).assign(ProfessionType.SHEPHERD);
                site.fixture().owning(shepherd.getUuid());
                site.store(Items.BUCKET, 2);
                context.assertTrue(ShepherdMilk.milk(site.world(), site.fixture().colony()) == 0,
                        "Regra 786: ninguém procura leite, e ele ordenhou");

                site.store(Items.WHEAT, 32);
                FarmerKitchen.aim(site.world(), site.farmer(), site.job(), site.storage());
                cow.setPosition(shepherd.getPos().add(ShepherdMilk.REACH + 4, 0, 0));
                context.assertTrue(ShepherdMilk.milk(site.world(), site.fixture().colony()) == 0,
                        "Regra 786: a vaca está longe do Pastor, e o leite veio");
                cow.setPosition(shepherd.getPos().add(0, 0, -1));
                context.assertTrue(ShepherdMilk.milk(site.world(), site.fixture().colony()) == 1
                        && site.stored(Items.MILK_BUCKET) == 1 && site.stored(Items.BUCKET) == 1,
                        "Regra 786: com a vaca ao lado e balde guardado, o leite não veio");
            } finally {
                shepherd.discard();
                cow.discard();
            }
        });
    }

    /** Regra 784: a planta madura do item cheio dá lugar à lavoura que a vila tem menos; dezesseis pés dela ficam. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_kitchen_swap", tickLimit = 20)
    public void theFullCropGivesItsPlaceToTheScarcestOne(TestContext context) {
        run(context, 2_494_000, site -> {
            List<BlockPos> plots = new java.util.ArrayList<>();
            for (int index = 0; index <= CropSwap.KEEP_PLANTS; index++) {
                BlockPos plot = site.middle().add(-6 + index % 6, 0, -6 + index / 6);
                site.world().setBlockState(plot, Blocks.FARMLAND.getDefaultState(), Block.NOTIFY_LISTENERS);
                site.world().setBlockState(plot.up(), ((CropBlock) Blocks.CARROTS).withAge(7),
                        Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                CropPatchTestHooks.learn(site.colony(), plot);
                plots.add(plot);
            }
            site.store(Items.BEETROOT_SEEDS, 4);
            context.assertFalse(CropSwap.aim(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 784: a cenoura não está cheia, e ele foi trocá-la");

            ItemCeilingTestHooks.stop(site.colony(), Items.CARROT);
            context.assertTrue(CropSwap.aim(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 784: com a cenoura cheia e semente de beterraba, ele não trocou nada");
            BlockPos plant = site.job().target;
            CropSwap.swap(site.world(), site.farmer(), site.job(), site.storage());
            context.assertTrue(site.world().getBlockState(plant).isOf(Blocks.BEETROOTS) && site.stored(Items.CARROT) == 0
                    && site.stored(Items.BEETROOT_SEEDS) == 3, "Regra 784: no lugar ficou " + site.world().getBlockState(plant));

            CropSwap.lookAgain(site.colony());
            context.assertFalse(CropSwap.aim(site.world(), site.farmer(), site.job(), site.storage()),
                    "Regra 784: restam " + CropSwap.KEEP_PLANTS + " pés de cenoura, e ele trocou mais um");
        });
    }
}
