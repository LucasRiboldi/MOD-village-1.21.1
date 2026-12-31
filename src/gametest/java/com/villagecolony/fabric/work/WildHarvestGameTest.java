package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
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
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.level.ServerWorldProperties;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;

/** Regra 662: o fazendeiro sem roça a cuidar colhe cacto, bambu, baga e mel, e deixa a planta viva. */
public class WildHarvestGameTest implements FabricGameTest {

    /** A altura da plataforma: nenhum teto de arena acima dela. */
    private static final int FLOOR = 190;

    private static final int HALF = 12;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wild_harvest_gather", tickLimit = 20)
    public void theFarmerGathersCactusBambooBerriesAndHoney(TestContext context) {
        run(context, new BlockPos(2_480_000, FLOOR, 2_000_000), (world, middle, farmer, job, storage) -> {
            BlockPos cactus = middle.add(3, 1, 0);
            BlockPos bamboo = middle.add(-3, 1, 0);
            BlockPos bush = middle.add(0, 1, 3);
            BlockPos hive = middle.add(0, 1, -3);

            world.setBlockState(cactus.down(), Blocks.SAND.getDefaultState());
            stack(world, cactus, Blocks.CACTUS, 3);
            stack(world, bamboo, Blocks.BAMBOO, 5);
            world.setBlockState(bush, Blocks.SWEET_BERRY_BUSH.getDefaultState().with(SweetBerryBushBlock.AGE, 3));
            world.setBlockState(hive, Blocks.BEE_NEST.getDefaultState().with(BeehiveBlock.HONEY_LEVEL, 5));

            int rounds = 0;

            while (WildHarvest.aim(world, farmer, job, storage) && rounds++ < 10) {
                WildHarvest.harvest(world, farmer, job, storage);
            }

            context.assertTrue(rounds == 4, "Regra 662: esperava quatro colheitas, foram " + rounds);
            context.assertTrue(world.getBlockState(cactus).isOf(Blocks.CACTUS) && world.isAir(cactus.up())
                    && world.isAir(cactus.up(2)), "Regra 662: o cacto não ficou só com a base");
            context.assertTrue(world.getBlockState(bamboo).isOf(Blocks.BAMBOO) && world.isAir(bamboo.up()),
                    "Regra 662: o bambu não ficou só com a base");
            context.assertTrue(world.getBlockState(bush).isOf(Blocks.SWEET_BERRY_BUSH)
                    && world.getBlockState(bush).get(SweetBerryBushBlock.AGE) == 1, "Regra 662: o arbusto não ficou vivo");
            context.assertTrue(world.getBlockState(hive).get(BeehiveBlock.HONEY_LEVEL) == 0, "Regra 662: o mel ficou");
            context.assertTrue(stored(world, job, storage, Items.CACTUS) == 2 && stored(world, job, storage, Items.BAMBOO) == 4
                            && stored(world, job, storage, Items.SWEET_BERRIES) >= 2
                            && stored(world, job, storage, Items.HONEYCOMB) == 3,
                    "Regra 662: a colheita não foi toda para o baú");
        });
    }

    /** Regra 818: o mato longe se colhe todo numa ronda por dia; perto dele, a qualquer hora. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wild_harvest_round", tickLimit = 20)
    public void theFarPlantsWaitForOneRoundADay(TestContext context) {
        run(context, new BlockPos(2_485_000, FLOOR, 2_000_000), (world, middle, farmer, job, storage) -> {
            BlockPos first = middle.add(10, 1, 0);
            BlockPos second = middle.add(10, 1, 9);
            long hour = world.getTimeOfDay();

            for (BlockPos foot : List.of(first, second)) {
                world.setBlockState(foot.down(), Blocks.SAND.getDefaultState());
                stack(world, foot, Blocks.CACTUS, 2);
            }

            try {
                farmer.setPosition(middle.add(-11, 1, 0).toCenterPos());
                context.assertFalse(WildHarvest.onRound(world, farmer, job, storage), "ele começou o dia já em ronda");
                context.assertTrue(WildHarvest.aim(world, farmer, job, storage), "Regra 818: a primeira ronda do dia não saiu");
                WildHarvest.harvest(world, farmer, job, storage);
                context.assertTrue(WildHarvest.onRound(world, farmer, job, storage),
                        "Regra 818: com outro cacto maduro, ele voltou à roça no meio da ronda");
                WildHarvest.harvest(world, farmer, job, storage);
                context.assertFalse(WildHarvest.onRound(world, farmer, job, storage), "a ronda não acabou");

                stack(world, first, Blocks.CACTUS, 2);
                context.assertFalse(WildHarvest.aim(world, farmer, job, storage),
                        "Regra 818: ele saiu de novo no mesmo dia por um cacto só");
                farmer.setPosition(middle.add(0, 1, 0).toCenterPos());
                context.assertTrue(WildHarvest.aim(world, farmer, job, storage), "o cacto perto dele ficou sem colheita");
                FarmerWork.release(farmer.getUuid(), job);
                farmer.setPosition(middle.add(-11, 1, 0).toCenterPos());
                world.setTimeOfDay(hour + 24_000L);
                context.assertTrue(WildHarvest.aim(world, farmer, job, storage), "Regra 818: no dia seguinte não houve ronda");
            } finally {
                world.setTimeOfDay(hour);
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wild_harvest_reserve", tickLimit = 20)
    public void theFarmerLeavesTheYoungPlantAndStopsAtTheReserve(TestContext context) {
        run(context, new BlockPos(2_481_000, FLOOR, 2_000_000), (world, middle, farmer, job, storage) -> {
            BlockPos lone = middle.add(3, 1, 0);
            BlockPos bush = middle.add(0, 1, 3);

            world.setBlockState(lone.down(), Blocks.SAND.getDefaultState());
            stack(world, lone, Blocks.CACTUS, 1);
            world.setBlockState(bush, Blocks.SWEET_BERRY_BUSH.getDefaultState().with(SweetBerryBushBlock.AGE, 1));
            context.assertFalse(WildHarvest.aim(world, farmer, job, storage), "Regra 662: ele foi colher planta nova");

            stack(world, lone, Blocks.CACTUS, 3);
            context.assertTrue(WildHarvest.aim(world, farmer, job, storage), "Regra 662: o cacto crescido ficou sem colheita");

            FarmerWork.release(farmer.getUuid(), job);
            ChestDepositor.deposit(world, storage.chestPosition(), Items.CACTUS, WildHarvest.KEEP);
            context.assertFalse(WildHarvest.aim(world, farmer, job, storage),
                    "Regra 662: com " + WildHarvest.KEEP + " cactos guardados, ele foi buscar mais");
        });
    }

    /** Fora da vila, uma parte da colheita volta para o chão como muda nova; dentro dela, não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wild_harvest_seedling", tickLimit = 20)
    public void aSeedlingIsPlantedOnlyOutsideTheVillage(TestContext context) {
        run(context, new BlockPos(2_482_000, FLOOR, 2_000_000), (world, middle, farmer, job, storage) -> {
            BlockPos inside = middle.add(0, 1, 0);
            BlockPos outside = middle.add(9, 1, 0);

            stack(world, inside, Blocks.BAMBOO, 4);
            stack(world, outside, Blocks.BAMBOO, 4);

            int rounds = 0;

            while (WildHarvest.aim(world, farmer, job, storage) && rounds++ < 10) {
                WildHarvest.harvest(world, farmer, job, storage);
            }

            context.assertTrue(rounds == 2, "Regra 662: esperava duas colheitas, foram " + rounds);
            context.assertTrue(count(world, inside, Blocks.BAMBOO_SAPLING) == 0, "Regra 662: plantou dentro da vila");
            context.assertTrue(count(world, outside, Blocks.BAMBOO_SAPLING) == 1, "Regra 662: não plantou fora da vila");
        });
    }

    /** Abóbora e melancia soltas dentro da vila saem inteiras; ficam a de fora, a da haste e a que faz parte de uma casa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wild_harvest_gourds", tickLimit = 20)
    public void theFarmerGathersTheLoosePumpkinsOfTheVillage(TestContext context) {
        run(context, new BlockPos(2_483_000, FLOOR, 2_000_000), (world, middle, farmer, job, storage) -> {
            BlockPos pumpkin = middle.add(3, 1, 0);
            BlockPos melon = middle.add(-3, 1, 0);
            BlockPos outside = middle.add(10, 1, 0);
            BlockPos grown = middle.add(0, 1, 3);
            BlockPos ofAHouse = middle.add(0, 1, -4);
            UUID colony = job.task.colonyId();
            Building house = new Building(UUID.randomUUID(), colony, new ResourceId("minecraft", "test_house"),
                    MinecraftTypeAdapter.toColonyPos(ofAHouse), MinecraftTypeAdapter.toColonyPos(ofAHouse.up(2)));

            for (BlockPos at : List.of(pumpkin, outside, grown, ofAHouse)) {
                world.setBlockState(at, Blocks.PUMPKIN.getDefaultState());
            }

            world.setBlockState(pumpkin.up(), Blocks.SNOW.getDefaultState());
            world.setBlockState(melon, Blocks.MELON.getDefaultState());
            world.setBlockState(grown.east().down(), Blocks.FARMLAND.getDefaultState());
            world.setBlockState(grown.east(), Blocks.ATTACHED_PUMPKIN_STEM.getDefaultState()
                    .with(Properties.HORIZONTAL_FACING, Direction.WEST), Block.NOTIFY_LISTENERS);
            VillageColonyMod.BUILDINGS.register(house);
            // A casa registrada alarga a caixa da vila; o cenário precisa da caixa pequena.
            VillageColonyMod.COLONIES.find(colony).orElseThrow().restoreBounds(new VillageBounds(middle.getX() - 6,
                    middle.getY() - 4, middle.getZ() - 6, middle.getX() + 6, middle.getY() + 8, middle.getZ() + 6));

            try {
                int rounds = 0;

                while (WildHarvest.aim(world, farmer, job, storage) && rounds++ < 10) {
                    WildHarvest.harvest(world, farmer, job, storage);
                }

                context.assertTrue(rounds == 2, "Regra 673: esperava duas colheitas, foram " + rounds
                        + "; na abóbora ficou " + world.getBlockState(pumpkin) + " e na melancia " + world.getBlockState(melon));
                context.assertTrue(world.isAir(pumpkin) && world.isAir(pumpkin.up()) && world.isAir(melon),
                        "Regra 673: a abóbora ou a melancia solta ficou no chão");
                context.assertTrue(stored(world, job, storage, Items.PUMPKIN) == 1
                        && stored(world, job, storage, Items.MELON_SLICE) >= 3, "Regra 673: a colheita não foi toda para o baú");
                context.assertTrue(world.getBlockState(outside).isOf(Blocks.PUMPKIN), "Regra 673: colheu fora da vila");
                context.assertTrue(world.getBlockState(grown).isOf(Blocks.PUMPKIN), "Regra 673: colheu a fruta da haste (Regra 478)");
                context.assertTrue(world.getBlockState(ofAHouse).isOf(Blocks.PUMPKIN), "Regra 673: tirou a abóbora de uma casa");
            } finally {
                VillageColonyMod.BUILDINGS.remove(house.id());
            }
        });
    }

    /** Regra 829: sem nada na roça nem no mato, o Fazendeiro só procura de novo depois de {@link FarmerWork#LOOK_AGAIN} tiques. */
    /** Regra 838: uma vez por semana ele sai para o mato mesmo com a roça cheia de trabalho. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wild_harvest_week", tickLimit = 20)
    public void onceAWeekTheFarmerLeavesTheFieldForTheWild(TestContext context) {
        run(context, new BlockPos(2_487_000, FLOOR, 2_000_000), (world, middle, farmer, job, storage) -> {
            long hour = world.getTimeOfDay();
            long tick = world.getTime();
            BlockPos bush = middle.add(5, 1, 0);

            world.setBlockState(bush, Blocks.SWEET_BERRY_BUSH.getDefaultState().with(SweetBerryBushBlock.AGE, 3));

            try {
                context.assertFalse(WildHarvest.onRound(world, farmer, job, storage), "a vila nova já saiu para o mato");

                for (long day : new long[] {1, 8}) {
                    world.setBlockState(bush, Blocks.SWEET_BERRY_BUSH.getDefaultState().with(SweetBerryBushBlock.AGE, 3));
                    world.setTimeOfDay(hour + 24_000L * day);
                    context.assertTrue(asks(world, farmer, job, storage), "Regra 838: no dia " + day + " ele não saiu para o mato");
                    WildHarvest.harvest(world, farmer, job, storage);
                    context.assertFalse(WildHarvest.onRound(world, farmer, job, storage), "a ronda da semana não acabou");
                }

                world.setBlockState(bush, Blocks.SWEET_BERRY_BUSH.getDefaultState().with(SweetBerryBushBlock.AGE, 3));
                world.setTimeOfDay(hour + 24_000L * 14);
                context.assertFalse(asks(world, farmer, job, storage), "Regra 838: ele saiu duas vezes na mesma semana");
            } finally {
                world.setTimeOfDay(hour);
                ((ServerWorldProperties) world.getLevelProperties()).setTime(tick);
            }
        });
    }

    /** Pergunta até a varredura da vila acabar, com o relógio andando um segundo entre um pedaço e outro. */
    private static boolean asks(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage) {
        for (int piece = 0; piece < 10; piece++) {
            ((ServerWorldProperties) world.getLevelProperties()).setTime(world.getTime() + 20);

            if (WildHarvest.onRound(world, farmer, job, storage)) {
                return true;
            }
        }

        return false;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "wild_harvest_pause", tickLimit = 20)
    public void theFarmerWithNothingToDoWaitsBeforeLookingAgain(TestContext context) {
        // Em cima da própria arena: o passo busca o aldeão no mundo, e longe dela ele não é achado.
        run(context, context.getAbsolutePos(new BlockPos(4, 120, 4)), (world, center, farmer, job, storage) -> {
            BlockPos cactus = center.add(-2, 1, 0);
            world.setBlockState(cactus.down(), Blocks.SAND.getDefaultState());
            stack(world, cactus, Blocks.CACTUS, 3);

            job.lookAgainAt = world.getTime() + 1;
            FarmerWork.step(world, farmer.getUuid(), job);
            context.assertTrue(job.target == null, "Regra 829: ele procurou antes do fim da espera");

            job.lookAgainAt = world.getTime();
            FarmerWork.step(world, farmer.getUuid(), job);
            context.assertTrue(job.target != null, "Regra 829: passada a espera, o cacto não foi visto");

            FarmerWork.release(farmer.getUuid(), job);
            world.setBlockState(cactus.up(), Blocks.AIR.getDefaultState());
            FarmerWork.step(world, farmer.getUuid(), job);
            context.assertTrue(job.target == null && job.lookAgainAt == world.getTime() + FarmerWork.LOOK_AGAIN,
                    "Regra 829: sem nada a colher, ele não esperou: " + job.target);
        });
    }

    private interface Scene {
        void play(ServerWorld world, BlockPos middle, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage);
    }

    /** Uma plataforma de grama no alto, com a vila de 13 por 13 no meio, o fazendeiro e o baú dele. */
    private static void run(TestContext context, BlockPos middle, Scene scene) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(middle.up());
        VillagerEntity farmer = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, middle.up().south());

        try {
            for (int x = -HALF; x <= HALF; x++) {
                for (int z = -HALF; z <= HALF; z++) {
                    world.setBlockState(middle.add(x, 0, z), Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }

            farmer.setAiDisabled(true);
            fixture.colony().restoreBounds(new VillageBounds(middle.getX() - 6, middle.getY() - 4, middle.getZ() - 6,
                    middle.getX() + 6, middle.getY() + 8, middle.getZ() + 6));
            BlockPos chest = middle.add(2, 1, 2);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            WorkerStorage storage = WorkerStorage.of(farmer.getUuid(), MinecraftTypeAdapter.toColonyPos(chest));

            fixture.owning(farmer.getUuid());
            VillageColonyMod.WORKERS.register(farmer.getUuid(), fixture.colony().id()).assign(ProfessionType.FARMER);
            VillageColonyMod.STORAGES.register(storage);

            Task task = Task.create(fixture.colony().id(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION,
                    ResourceType.WHEAT, 64);

            WildHarvest.clearAll();
            scene.play(world, middle, farmer, new FarmerWork.Job(task, middle.up()), storage);
        } finally {
            WildHarvest.clearAll();
            FarmerSetAside.clearAll();
            fixture.cleanUp();
            farmer.discard();

            for (BlockPos at : BlockPos.iterate(middle.add(-HALF, 0, -HALF), middle.add(HALF, 8, HALF))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
        }

        context.complete();
    }

    private static void stack(ServerWorld world, BlockPos foot, Block block, int height) {
        for (int up = 0; up < height; up++) {
            world.setBlockState(foot.up(up), block.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }

    private static int stored(ServerWorld world, FarmerWork.Job job, WorkerStorage storage, Item item) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, job.task.colonyId(), storage.chestPosition());

        return ColonyChests.countIn(world, chests, item);
    }

    private static int count(ServerWorld world, BlockPos around, Block block) {
        int found = 0;

        for (BlockPos at : BlockPos.iterate(around.add(-3, -2, -3), around.add(3, 2, 3))) {
            found += world.getBlockState(at).isOf(block) ? 1 : 0;
        }

        return found;
    }
}
