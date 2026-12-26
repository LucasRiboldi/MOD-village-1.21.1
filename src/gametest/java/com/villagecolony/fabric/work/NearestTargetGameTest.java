package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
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
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

/** O fazendeiro faz primeiro o que está ao lado dele, antes de atravessar a vila — Regra 741, ADR-103. */
public class NearestTargetGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(0, 2, 0);

    private static final BlockState RIPE = ((CropBlock) Blocks.WHEAT).withAge(((CropBlock) Blocks.WHEAT).getMaxAge());

    /** Duas lavouras maduras: a do centro, que a vila conheceu primeiro, e a que está ao lado dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "nearest_ripe_crop", tickLimit = 40)
    public void theRipeCropBesideHimComesFirst(TestContext context) {
        farmerBetweenTwoPlots(context, (world, farmer, job, storage, far, beside) -> {
            world.setBlockState(far, RIPE);
            world.setBlockState(beside, RIPE);
            FarmerChores.findWork(world, farmer.getUuid(), job, storage);

            context.assertTrue(beside.equals(job.target), "Regra 741: ele foi à lavoura longe: " + job.target + ", com uma em " + beside);
        });
    }

    /** O canteiro vazio ao lado dele é semeado antes de ele sair para a lavoura madura do outro lado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "nearest_empty_plot", tickLimit = 40)
    public void theEmptyPlotBesideHimComesBeforeTheFarCrop(TestContext context) {
        farmerBetweenTwoPlots(context, (world, farmer, job, storage, far, beside) -> {
            world.setBlockState(far, RIPE);
            world.setBlockState(beside, Blocks.AIR.getDefaultState());
            FarmerChores.findWork(world, farmer.getUuid(), job, storage);

            context.assertTrue(beside.down().equals(job.target) && job.chore == FarmerWork.Chore.SOW,
                    "Regra 741: ele deixou o canteiro ao lado: " + job.chore + " em " + job.target);
        });
    }

    /** Longe da roça dele, o fazendeiro termina a lavoura ao lado antes de voltar para casa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "nearest_before_home", tickLimit = 40)
    public void heFinishesTheFieldBesideHimBeforeGoingHome(TestContext context) {
        farmerBetweenTwoPlots(context, (world, farmer, job, storage, far, beside) -> {
            FarmOwners.own(farmer.getUuid(), new BlockBox(far.down()).expand(1));
            world.setBlockState(far, RIPE);
            world.setBlockState(beside, RIPE);
            FarmerChores.findWork(world, farmer.getUuid(), job, storage);

            context.assertTrue(beside.equals(job.target), "Regra 741: ele voltou para a roça dele com trabalho ao lado: " + job.target);

            // Sem nada ao lado, a roça dele vem primeiro, como sempre (Regra 52).
            world.setBlockState(beside, Blocks.WHEAT.getDefaultState());
            job.target = null;
            FarmerChores.findWork(world, farmer.getUuid(), job, storage);

            context.assertTrue(far.equals(job.target), "Regra 52: a roça dele ficou para trás: " + job.target);
        });
    }

    private interface Check {
        void run(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage, BlockPos far, BlockPos beside);
    }

    /** Dois canteiros de trigo verde já conhecidos, a 24 blocos um do outro, com o fazendeiro ao lado do segundo. */
    private static void farmerBetweenTwoPlots(TestContext context, Check check) {
        ServerWorld world = context.getWorld();
        BlockPos far = context.getAbsolutePos(new BlockPos(2, 50, 2));
        BlockPos beside = far.east(24);

        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        ((ChestBlockEntity) world.getBlockEntity(context.getAbsolutePos(CHEST))).setStack(0, new ItemStack(Items.WHEAT_SEEDS, 16));

        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(2, 50, 2));
        Colony colony = fixture.colony();
        VillagerEntity farmer = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 2, 6));

        farmer.setAiDisabled(true);
        farmer.refreshPositionAndAngles(beside.getX() + 2.5, beside.getY(), beside.getZ() + 0.5, 0, 0);
        fixture.owning(farmer.getUuid());
        VillageColonyMod.WORKERS.register(farmer.getUuid(), colony.id()).assign(ProfessionType.FARMER);

        WorkerStorage storage = WorkerStorage.of(farmer.getUuid(), MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST)));
        Task task = VillageColonyMod.TASKS.create(colony.id(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION, ResourceType.WHEAT, 8);

        VillageColonyMod.STORAGES.register(storage);
        task.reserveFor(farmer.getUuid());
        FarmerWork.shortenSearchTo(28);

        try {
            for (BlockPos crop : new BlockPos[] {far, beside}) {
                world.setBlockState(crop.down(), Blocks.FARMLAND.getDefaultState());
                world.setBlockState(crop, Blocks.WHEAT.getDefaultState());
            }

            for (int pass = 0; pass < 10 && CropPatch.survey(world, colony.id(), far, 28).incomplete(); pass++) {
                context.assertTrue(pass < 9, "a volta que conhece os canteiros não fechou");
            }
            context.assertTrue(CropPatch.knownOf(colony.id()).size() == 2, "a vila conhece " + CropPatch.knownOf(colony.id()));

            check.run(world, farmer, new FarmerWork.Job(task, far), storage, far, beside);
        } finally {
            for (BlockPos crop : new BlockPos[] {far, beside}) {
                world.setBlockState(crop, Blocks.AIR.getDefaultState());
                world.setBlockState(crop.down(), Blocks.AIR.getDefaultState());
            }

            FarmOwners.forget(farmer.getUuid());
            FarmerWork.forget(farmer.getUuid());
            farmer.discard();
            FarmerWork.forgetColony(colony.id());
            FarmerWork.restoreSearch();
            CropPatch.forget(colony.id());
            fixture.cleanUp();
        }

        context.complete();
    }
}
