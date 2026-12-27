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
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Dois fazendeiros não fazem o mesmo serviço no mesmo lugar — Regras 734 e 735, ADR-103. */
public class FarmSharesGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(0, 2, 0);

    /** Uma fileira de trigo maduro ao longo da plantação; cada um dos dois donos fica com uma ponta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farm_shares_two_owners", tickLimit = 40)
    public void theTwoOwnersTakeDifferentHalves(TestContext context) {
        List<BlockPos> crops = wheat(context, 1, 2, 5, 6);
        BlockBox farm = BlockBox.create(crops.getFirst().down().add(0, 0, -1), crops.getLast().down().add(0, 0, 1));

        twoFarmers(context, (world, colony, farmers, jobs) -> {
            farmers.forEach(farmer -> FarmOwners.own(farmer.getUuid(), farm));

            List<BlockPos> targets = targets(world, farmers, jobs);
            int middle = farm.getMinX() + farm.getBlockCountX() / 2;

            context.assertTrue(targets.stream().allMatch(at -> at != null) && targets.stream().filter(at -> at.getX() < middle).count() == 1,
                    "Regra 734: os dois donos foram para a mesma metade: " + targets);

            // Só a metade de um dono tem trabalho: o outro não o disputa.
            crops.stream().filter(at -> at.getX() >= middle).forEach(at -> world.setBlockState(at, Blocks.WHEAT.getDefaultState()));
            jobs.forEach(job -> {
                job.target = null;
                job.ownFarmQuietUntil = 0;
            });

            long there = targets(world, farmers, jobs).stream().filter(at -> at != null).count();
            context.assertTrue(there == 1, "Regra 734: " + there + " donos na metade de um só");
        });
    }

    /** Duas roças soltas da vila: o segundo fazendeiro vai para a que está livre; com uma só, ele não entra nela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farm_shares_loose_patch", tickLimit = 40)
    public void theLoosePatchTakesOneFarmer(TestContext context) {
        List<BlockPos> crops = wheat(context, 1, 2, 3);

        twoFarmers(context, (world, colony, farmers, jobs) -> {
            List<BlockPos> targets = targets(world, farmers, jobs);
            long busy = targets.stream().filter(at -> at != null).count();

            context.assertTrue(busy == 1, "Regra 735: " + busy + " fazendeiros na mesma roça solta: " + targets);
            context.assertTrue(crops.containsAll(targets.stream().filter(at -> at != null).toList()), "o alvo não é da roça: " + targets);
        });
    }

    private interface Check {
        void run(net.minecraft.server.world.ServerWorld world, Colony colony, List<VillagerEntity> farmers, List<FarmerWork.Job> jobs);
    }

    private static List<BlockPos> targets(net.minecraft.server.world.ServerWorld world, List<VillagerEntity> farmers,
                                          List<FarmerWork.Job> jobs) {
        List<BlockPos> targets = new ArrayList<>();

        for (int i = 0; i < farmers.size(); i++) {
            UUID id = farmers.get(i).getUuid();
            FarmerChores.findWork(world, id, jobs.get(i), VillageColonyMod.STORAGES.of(id).orElseThrow());
            targets.add(jobs.get(i).target);
        }

        return targets;
    }

    private static void twoFarmers(TestContext context, Check check) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 2, 4));
        Colony colony = fixture.colony();
        List<VillagerEntity> farmers = new ArrayList<>();
        List<FarmerWork.Job> jobs = new ArrayList<>();

        for (int i = 0; i < 2; i++) {
            VillagerEntity farmer = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3 + i, 2, 6));
            farmer.setAiDisabled(true);
            fixture.owning(farmer.getUuid());
            VillageColonyMod.WORKERS.register(farmer.getUuid(), colony.id()).assign(ProfessionType.FARMER);
            VillageColonyMod.STORAGES.register(WorkerStorage.of(farmer.getUuid(),
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST))));
            Task task = VillageColonyMod.TASKS.create(colony.id(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION, ResourceType.WHEAT, 8);
            task.reserveFor(farmer.getUuid());
            farmers.add(farmer);
            jobs.add(new FarmerWork.Job(task, context.getAbsolutePos(new BlockPos(4, 2, 4))));
        }

        FarmerWork.shortenSearchTo(6);

        try {
            check.run(context.getWorld(), colony, farmers, jobs);
        } finally {
            farmers.forEach(farmer -> {
                FarmOwners.forget(farmer.getUuid());
                FarmerWork.forget(farmer.getUuid());
                farmer.discard();
            });
            FarmerWork.forgetColony(colony.id());
            FarmerWork.restoreSearch();
            fixture.cleanUp();
        }

        context.complete();
    }

    /** Trigo maduro em terra arada, nestas colunas da linha do meio. */
    private static List<BlockPos> wheat(TestContext context, int... columns) {
        List<BlockPos> crops = new ArrayList<>();

        for (int x : columns) {
            BlockPos at = new BlockPos(x, 2, 3);
            context.setBlockState(at.down(), Blocks.FARMLAND.getDefaultState());
            context.setBlockState(at, ((CropBlock) Blocks.WHEAT).withAge(((CropBlock) Blocks.WHEAT).getMaxAge()));
            crops.add(context.getAbsolutePos(at));
        }

        context.assertTrue(CropPatch.isRipe(context.getWorld().getBlockState(crops.getFirst())), "o trigo do exemplo não está maduro");

        return crops;
    }
}
