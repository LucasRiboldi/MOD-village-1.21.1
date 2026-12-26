package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.CropPatch;
import com.villagecolony.fabric.integration.StemFruit;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.entity.EntityType;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Optional;
import java.util.UUID;

/** O pasto do curral não é roça (Regra 332), e o fazendeiro sem tarefa faz a ronda da roça (Regra 333). */
public class FarmRoundGameTest implements FabricGameTest {

    private static final int FLOOR = 28;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_skips_blocked_crop", tickLimit = 30)
    public void aCropSetAsideDoesNotHideTheNextHarvest(TestContext context) throws Exception {
        var world = context.getWorld();
        BlockPos blocked = context.getAbsolutePos(new BlockPos(2, 2, 2));
        BlockPos available = blocked.east(2);
        BlockPos chest = available.south(2);
        var fixture = ColonyFixture.colonyAtWorld(blocked);
        var colony = fixture.colony();
        var farmer = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, available.south());
        UUID worker = farmer.getUuid();
        fixture.owning(worker);
        VillageColonyMod.WORKERS.register(worker, colony.id()).assign(ProfessionType.FARMER);
        var storage = WorkerStorage.of(worker, MinecraftTypeAdapter.toColonyPos(chest));
        VillageColonyMod.STORAGES.register(storage);
        var wheat = Blocks.WHEAT.getDefaultState().with(CropBlock.AGE, CropBlock.MAX_AGE);

        try {
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            for (BlockPos crop : java.util.List.of(blocked, available)) {
                world.setBlockState(crop.down(), Blocks.FARMLAND.getDefaultState());
                world.setBlockState(crop, wheat);
            }
            for (Direction side : Direction.Type.HORIZONTAL) {
                world.setBlockState(blocked.offset(side), Blocks.STONE.getDefaultState());
                world.setBlockState(blocked.offset(side).up(), Blocks.STONE.getDefaultState());
            }
            world.setBlockState(blocked.up(), Blocks.STONE.getDefaultState());
            var task = Task.create(colony.id(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION, ResourceType.WHEAT, 1);
            var constructor = FarmerWork.Job.class.getDeclaredConstructor(Task.class, BlockPos.class);
            constructor.setAccessible(true);
            var first = constructor.newInstance(task, blocked);
            FarmerChores.findWork(world, worker, first, storage);
            context.assertTrue(blocked.equals(first.target), "a primeira busca deve encontrar a lavoura cercada");
            FarmerSetAside.refuse(worker, blocked, world.getTime());

            var next = constructor.newInstance(task, blocked);
            FarmerChores.findWork(world, worker, next, storage);
            context.assertTrue(available.equals(next.target), "depois da recusa, a busca precisa achar o outro trigo");
            FarmerChores.harvest(world, farmer, next, storage);
            context.assertTrue(world.getBlockState(blocked).equals(wheat)
                            && !CropPatch.isRipe(world.getBlockState(available))
                            && ((Inventory) world.getBlockEntity(chest)).count(Items.WHEAT) == 1,
                    "o trigo acessível deve ir para o baú sem alterar o cercado");
        } finally {
            farmer.discard();
            fixture.cleanUp();
        }

        context.complete();
    }

    /** Regra 744: a desistência de três fazendeiros tira a planta da lista de todos. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_out_of_reach", tickLimit = 20)
    public void threeFarmersGivingUpTakeTheCropOffEveryList(TestContext context) {
        var world = context.getWorld();
        BlockPos crop = context.getAbsolutePos(new BlockPos(2, 2, 2));
        var farmer = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, crop.east(3));

        try {
            for (int walk = 0; walk < FarmerSetAside.WALKS; walk++) {
                var task = Task.create(UUID.randomUUID(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION, ResourceType.WHEAT, 1);
                var job = new FarmerWork.Job(task, crop);

                job.target = crop;
                FarmerWork.giveUp(UUID.randomUUID(), job, farmer);
            }

            context.assertTrue(FarmerSetAside.isSetAside(UUID.randomUUID(), crop, world.getTime() + FarmerSetAside.TICKS),
                    "Regra 744: a planta que três fazendeiros não alcançaram voltou à lista");
        } finally {
            FarmerSetAside.reached(crop);
            farmer.discard();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_harvest_storage", tickLimit = 20)
    public void harvestWaitsForStorageAndResumesWithAPublicChest(TestContext context) throws Exception {
        var world = context.getWorld();
        BlockPos crop = context.getAbsolutePos(new BlockPos(2, 2, 2));
        BlockPos ownAt = crop.west(2);
        BlockPos publicAt = crop.east(2);
        BlockPos reservedAt = crop.north(2);
        BlockPos reservedPair = reservedAt.east();
        var fixture = ColonyFixture.colonyAtWorld(crop);
        var colony = fixture.colony();
        colony.measure(new VillageBounds(crop.getX() - 4, crop.getY() - 2, crop.getZ() - 4,
                crop.getX() + 4, crop.getY() + 4, crop.getZ() + 4));
        var farmer = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, crop.south());
        VillageColonyMod.WORKERS.register(farmer.getUuid(), colony.id()).assign(ProfessionType.FARMER);
        fixture.owning(farmer.getUuid());
        var storage = WorkerStorage.of(farmer.getUuid(), MinecraftTypeAdapter.toColonyPos(ownAt));
        VillageColonyMod.STORAGES.register(storage);
        UUID otherWorker = UUID.randomUUID();
        fixture.owning(otherWorker);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(otherWorker, MinecraftTypeAdapter.toColonyPos(reservedAt)));
        var chest = Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.NORTH);
        world.setBlockState(reservedAt, chest.with(ChestBlock.CHEST_TYPE, ChestType.LEFT), 0);
        world.setBlockState(reservedPair, chest.with(ChestBlock.CHEST_TYPE, ChestType.RIGHT), 0);
        world.setBlockState(ownAt, Blocks.CHEST.getDefaultState());
        world.setBlockState(publicAt, Blocks.CHEST.getDefaultState());
        var own = (Inventory) world.getBlockEntity(ownAt);
        var shared = (Inventory) world.getBlockEntity(publicAt);

        try {
            for (int slot = 0; slot < own.size(); slot++) {
                own.setStack(slot, new ItemStack(Items.COBBLESTONE, 64));
                shared.setStack(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            var ripe = Blocks.WHEAT.getDefaultState().with(CropBlock.AGE, CropBlock.MAX_AGE);
            world.setBlockState(crop.down(), Blocks.FARMLAND.getDefaultState());
            world.setBlockState(crop, ripe);
            var task = Task.create(colony.id(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION, ResourceType.WHEAT, 1);
            var constructor = FarmerWork.Job.class.getDeclaredConstructor(Task.class, BlockPos.class);
            constructor.setAccessible(true);
            var job = constructor.newInstance(task, crop);
            job.target = crop;

            FarmerChores.harvest(world, farmer, job, storage);

            context.assertTrue(world.getBlockState(crop).equals(ripe),
                    "a lavoura deve ficar madura enquanto todos os baús estão cheios");
            context.assertTrue(job.collected == 0, "a colheita adiada não é progresso");
            context.assertTrue(((Inventory) world.getBlockEntity(reservedAt)).isEmpty()
                            && ((Inventory) world.getBlockEntity(reservedPair)).isEmpty(),
                    "o baú duplo de outro trabalhador não é público");

            context.assertTrue(job.harvestRetryAt > world.getTime(), "a nova tentativa deve aguardar");
            shared.clear();
            FarmerChores.harvest(world, farmer, job, storage);
            context.assertTrue(world.getBlockState(crop).equals(ripe), "a pausa deve valer mesmo com vaga no baú");

            job.harvestRetryAt = world.getTime();
            FarmerChores.harvest(world, farmer, job, storage);

            context.assertFalse(CropPatch.isRipe(world.getBlockState(crop)), "a colheita não voltou com baú público livre");
            context.assertTrue(shared.count(Items.WHEAT) == 1 && own.count(Items.WHEAT) == 0,
                    "o trigo precisava ir inteiro para o baú público");
            context.assertTrue(job.collected == shared.count(Items.WHEAT) + shared.count(Items.WHEAT_SEEDS),
                    "só a colheita guardada deve contar como progresso");
        } finally {
            own.clear();
            shared.clear();
            world.setBlockState(ownAt, Blocks.AIR.getDefaultState());
            world.setBlockState(publicAt, Blocks.AIR.getDefaultState());
            world.setBlockState(reservedAt, Blocks.AIR.getDefaultState());
            world.setBlockState(reservedPair, Blocks.AIR.getDefaultState());
            world.setBlockState(crop, Blocks.AIR.getDefaultState());
            world.setBlockState(crop.down(), Blocks.AIR.getDefaultState());
            farmer.discard();
            fixture.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farm_stem_fruit", tickLimit = 20)
    public void theFarmerFindsAndStoresFruitWithoutReplantingIt(TestContext context) throws Exception {
        var world = context.getWorld();
        BlockPos fruit = context.getAbsolutePos(new BlockPos(2, 110, 2));
        BlockPos stem = fruit.west();
        BlockPos decoration = fruit.north();
        BlockPos chest = fruit.south(2);
        var fixture = ColonyFixture.colonyAtWorld(fruit);
        var colony = fixture.colony();
        colony.measure(new VillageBounds(fruit.getX() - 4, fruit.getY() - 2, fruit.getZ() - 4,
                fruit.getX() + 4, fruit.getY() + 4, fruit.getZ() + 4));
        var farmer = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, fruit.south());
        fixture.owning(farmer.getUuid());
        var storage = WorkerStorage.of(farmer.getUuid(), MinecraftTypeAdapter.toColonyPos(chest));
        VillageColonyMod.STORAGES.register(storage);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        world.setBlockState(decoration, Blocks.PUMPKIN.getDefaultState());

        try {
            var task = Task.create(colony.id(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION, ResourceType.WHEAT, 1);
            var constructor = FarmerWork.Job.class.getDeclaredConstructor(Task.class, BlockPos.class);
            constructor.setAccessible(true);
            for (int crop = 0; crop < 2; crop++) {
                var block = crop == 0 ? Blocks.PUMPKIN : Blocks.MELON;
                var attached = crop == 0 ? Blocks.ATTACHED_PUMPKIN_STEM : Blocks.ATTACHED_MELON_STEM;
                var item = crop == 0 ? Items.PUMPKIN : Items.MELON_SLICE;
                world.setBlockState(fruit.down(), Blocks.DIRT.getDefaultState());
                world.setBlockState(stem.down(), Blocks.FARMLAND.getDefaultState());
                world.setBlockState(fruit, block.getDefaultState());
                world.setBlockState(stem, attached.getDefaultState()
                        .with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, Direction.EAST));
                context.assertTrue(StemFruit.canHarvest(world, colony.id(), fruit), "a haste montada não habilitou " + block);
                context.assertTrue(drain(world, colony.id(), decoration).filter(fruit::equals).isPresent(),
                        "a ronda não achou " + block + " com haste ou escolheu a decoração");
                var job = constructor.newInstance(task, fruit);
                job.target = fruit;
                FarmerChores.harvest(world, farmer, job, storage);
                context.assertTrue(world.getBlockState(fruit).isAir(), "o fruto voltou para o chão depois da colheita");
                context.assertTrue(((Inventory) world.getBlockEntity(chest)).count(item) > 0, "o fruto não chegou ao baú");
                context.assertTrue(world.getBlockState(stem).getBlock() instanceof net.minecraft.block.StemBlock,
                        "a colheita tirou a haste");
            }
            context.assertTrue(world.getBlockState(decoration).isOf(Blocks.PUMPKIN), "a decoração virou colheita");
        } finally {
            for (BlockPos at : new BlockPos[] {fruit, fruit.down(), stem, stem.down(), decoration, chest}) {
                world.removeBlock(at, false);
            }
            farmer.discard();
            CropPatch.forget(colony.id());
            fixture.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farm_stem_seed", tickLimit = 20)
    public void theFarmerSowsStemSeedsOnlyInAFinishedFarm(TestContext context) throws Exception {
        var world = context.getWorld();
        BlockPos inside = context.getAbsolutePos(new BlockPos(2, 120, 2));
        BlockPos outside = inside.west(2);
        BlockPos chest = inside.south(2);
        var fixture = ColonyFixture.colonyAtWorld(inside);
        var colony = fixture.colony();
        colony.measure(new VillageBounds(inside.getX() - 4, inside.getY() - 2, inside.getZ() - 4,
                inside.getX() + 4, inside.getY() + 4, inside.getZ() + 4));
        var farmer = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, inside.up());
        VillageColonyMod.WORKERS.register(farmer.getUuid(), colony.id()).assign(ProfessionType.FARMER);
        fixture.owning(farmer.getUuid());
        var storage = WorkerStorage.of(farmer.getUuid(), MinecraftTypeAdapter.toColonyPos(chest));
        VillageColonyMod.STORAGES.register(storage);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        var inventory = (Inventory) world.getBlockEntity(chest);
        inventory.setStack(0, new ItemStack(Items.MELON_SEEDS));
        var farmId = UUID.randomUUID();
        VillageColonyMod.BUILDINGS.register(new com.villagecolony.core.construction.model.Building(
                farmId, colony.id(), LargeFarmPlans.MODEL, MinecraftTypeAdapter.toColonyPos(inside),
                MinecraftTypeAdapter.toColonyPos(inside.add(2, 1, 1))));
        FarmOwners.assign(world, colony);

        try {
            world.setBlockState(inside, Blocks.FARMLAND.getDefaultState());
            world.setBlockState(inside.east(), Blocks.DIRT.getDefaultState());
            world.setBlockState(outside, Blocks.FARMLAND.getDefaultState());
            world.setBlockState(outside.south(), Blocks.DIRT.getDefaultState());
            var task = Task.create(colony.id(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION, ResourceType.WHEAT, 1);
            var constructor = FarmerWork.Job.class.getDeclaredConstructor(Task.class, BlockPos.class);
            constructor.setAccessible(true);
            var job = constructor.newInstance(task, inside);
            job.target = outside;
            FarmerChores.sow(world, farmer, job, storage);
            context.assertTrue(!world.getBlockState(outside.up()).isOf(Blocks.MELON_STEM)
                            && inventory.count(Items.MELON_SEEDS) == 1,
                    "a semente de melancia foi gasta fora da fazenda");
            job.target = inside;
            FarmerChores.sow(world, farmer, job, storage);
            context.assertTrue(world.getBlockState(inside.up()).isOf(Blocks.MELON_STEM)
                            && inventory.count(Items.MELON_SEEDS) == 0,
                    "o fazendeiro não plantou a semente no canteiro com espaço da fazenda");
        } finally {
            VillageColonyMod.BUILDINGS.remove(farmId);
            for (BlockPos at : new BlockPos[] {inside.up(), inside, inside.east(), outside.up(), outside, outside.south(), chest}) {
                world.removeBlock(at, false);
            }
            farmer.discard();
            fixture.cleanUp();
        }

        context.complete();
    }

    /** Regra 496: na plantação grande, o quarto da batata volta a receber batata, mesmo com o trigo em falta na vila. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farm_quarter_seed", tickLimit = 20)
    public void theFarmerReplantsEachQuarterWithItsCrop(TestContext context) throws Exception {
        var world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(2, 120, 2));
        BlockPos plot = corner.add(2, 0, 13);
        BlockPos chest = corner.add(1, 0, 15);
        var fixture = ColonyFixture.colonyAtWorld(corner);
        var colony = fixture.colony();
        colony.measure(new VillageBounds(corner.getX() - 4, corner.getY() - 2, corner.getZ() - 4,
                corner.getX() + 20, corner.getY() + 4, corner.getZ() + 20));
        var farmer = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, corner.up());
        VillageColonyMod.WORKERS.register(farmer.getUuid(), colony.id()).assign(ProfessionType.FARMER);
        fixture.owning(farmer.getUuid());
        var storage = WorkerStorage.of(farmer.getUuid(), MinecraftTypeAdapter.toColonyPos(chest));
        VillageColonyMod.STORAGES.register(storage);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        var inventory = (Inventory) world.getBlockEntity(chest);
        inventory.setStack(0, new ItemStack(Items.WHEAT_SEEDS, 8));
        inventory.setStack(1, new ItemStack(Items.POTATO, 8));
        var farmId = UUID.randomUUID();
        VillageColonyMod.BUILDINGS.register(new com.villagecolony.core.construction.model.Building(
                farmId, colony.id(), LargeFarmPlans.MODEL, MinecraftTypeAdapter.toColonyPos(corner),
                MinecraftTypeAdapter.toColonyPos(corner.add(15, 1, 15))));
        FarmOwners.assign(world, colony);

        try {
            var constructor = FarmerWork.Job.class.getDeclaredConstructor(Task.class, BlockPos.class);
            constructor.setAccessible(true);
            var job = constructor.newInstance(Task.create(colony.id(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION,
                    ResourceType.WHEAT, 1), plot);

            world.setBlockState(plot, Blocks.FARMLAND.getDefaultState());
            job.target = plot;
            FarmerChores.sow(world, farmer, job, storage);
            context.assertTrue(world.getBlockState(plot.up()).isOf(Blocks.POTATOES) && inventory.count(Items.POTATO) == 7,
                    "Regra 496: o quarto da batata recebeu " + world.getBlockState(plot.up()));

            // Sem batata em baú nenhum, o canteiro não fica vazio.
            world.removeBlock(plot.up(), false);
            inventory.setStack(1, ItemStack.EMPTY);
            job.target = plot;
            FarmerChores.sow(world, farmer, job, storage);
            context.assertTrue(world.getBlockState(plot.up()).isOf(Blocks.WHEAT),
                    "sem batata, o canteiro ficou com " + world.getBlockState(plot.up()));
        } finally {
            VillageColonyMod.BUILDINGS.remove(farmId);
            LargeFarmBeds.clearAll();
            for (BlockPos at : new BlockPos[] {plot.up(), plot, chest}) {
                world.removeBlock(at, false);
            }
            farmer.discard();
            fixture.cleanUp();
        }

        context.complete();
    }

    /** Regra 332: o trigo maduro dentro do curral não é colheita do fazendeiro; o de fora é. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farm_round_pen", tickLimit = 20)
    public void theWheatInsideAPenIsNotTheFarmersCrop(TestContext context) {
        ServerWorld world = context.getWorld();
        int y = 230;

        try {
            for (int x = 0; x <= FLOOR; x++) {
                for (int z = 0; z <= FLOOR; z++) {
                    world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.GRASS_BLOCK.getDefaultState());
                    world.setBlockState(context.getAbsolutePos(new BlockPos(x, y + 1, z)), Blocks.AIR.getDefaultState());

                    boolean ring = (x == 1 || x == 7 || z == 1 || z == 7) && x >= 1 && x <= 7 && z >= 1 && z <= 7;

                    if (ring) {
                        world.setBlockState(context.getAbsolutePos(new BlockPos(x, y + 1, z)), Blocks.OAK_FENCE.getDefaultState());
                    }
                }
            }

            BlockPos gate = context.getAbsolutePos(new BlockPos(4, y + 1, 1));
            world.setBlockState(gate, Blocks.OAK_FENCE_GATE.getDefaultState());

            // O trigo maduro só no meio do curral.
            BlockPos inPen = context.getAbsolutePos(new BlockPos(4, y + 1, 4));
            world.setBlockState(inPen.down(), Blocks.FARMLAND.getDefaultState());
            world.setBlockState(inPen, Blocks.WHEAT.getDefaultState().with(CropBlock.AGE, CropBlock.MAX_AGE));

            BlockPos low = context.getAbsolutePos(new BlockPos(0, y - 2, 0));
            BlockPos high = context.getAbsolutePos(new BlockPos(FLOOR, y + 4, FLOOR));
            Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(gate));

            colony.measure(new VillageBounds(Math.min(low.getX(), high.getX()), low.getY(), Math.min(low.getZ(), high.getZ()),
                    Math.max(low.getX(), high.getX()), high.getY(), Math.max(low.getZ(), high.getZ())));
            context.assertTrue(ShepherdPens.pensOf(world, colony).size() == 1, "o curral não foi lido");

            BlockPos center = context.getAbsolutePos(new BlockPos(14, y + 1, 14));
            UUID survey = UUID.randomUUID();
            Optional<BlockPos> ripe = drain(world, survey, center);

            context.assertTrue(ripe.isEmpty(), "Regra 332: o trigo do curral virou colheita do fazendeiro: " + ripe);

            // O mesmo trigo fora do curral é colheita.
            BlockPos outside = context.getAbsolutePos(new BlockPos(20, y + 1, 20));
            world.setBlockState(outside.down(), Blocks.FARMLAND.getDefaultState());
            world.setBlockState(outside, Blocks.WHEAT.getDefaultState().with(CropBlock.AGE, CropBlock.MAX_AGE));
            CropPatch.forget(survey);

            context.assertTrue(drain(world, survey, center).filter(outside::equals).isPresent(),
                    "o trigo de fora do curral não foi visto");
            CropPatch.forget(survey);
        } finally {
            for (int x = 0; x <= FLOOR; x++) {
                for (int z = 0; z <= FLOOR; z++) {
                    world.setBlockState(context.getAbsolutePos(new BlockPos(x, y + 1, z)), Blocks.AIR.getDefaultState());
                    world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.AIR.getDefaultState());
                }
            }
        }

        context.complete();
    }

    /** A varredura é dividida em passadas; repete até ela terminar. */
    private static Optional<BlockPos> drain(ServerWorld world, UUID survey, BlockPos center) {
        for (int pass = 0; pass < 64; pass++) {
            CropPatch.Field field = CropPatch.survey(world, survey, center, 20);

            if (field.ripe().isPresent() || !field.incomplete()) {
                return field.ripe();
            }
        }

        return Optional.empty();
    }

    /** Regra 333: sem tarefa de comida na fila, o fazendeiro faz a ronda da roça; sem nada a fazer, descansa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farm_round_clock", tickLimit = 20)
    public void aFarmerWithoutATaskWorksTheFarm(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 1, 1));
        Colony colony = fixture.colony();
        long before = world.getTimeOfDay();

        try {
            world.setTimeOfDay(2_000);

            var farmer = fixture.equippedWorker(context, ProfessionType.FARMER, new BlockPos(2, 1, 2));

            FarmerWork.run(world, colony);

            context.assertTrue(FarmRound.isOnRound(farmer.villagerId()), "Regra 333: sem tarefa, o fazendeiro ficou parado");

            FarmRound.nothingLeft(world, farmer.villagerId());
            context.assertFalse(FarmRound.isOnRound(farmer.villagerId()), "a ronda não acabou com nada a fazer");
            context.assertTrue(FarmRound.offer(world, colony, java.util.Set.of()).isEmpty(),
                    "Regra 333: a ronda recomeçou sem o descanso");
        } finally {
            world.setTimeOfDay(before);
            fixture.cleanUp();
        }

        context.complete();
    }
}
