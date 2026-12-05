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
