package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import java.util.List;

/** O construtor que ainda se aproxima e o segundo construtor da vila grande — Regras 619 e 620. */
public final class BuildersGameTest implements FabricGameTest {

    private static final ResourceId PLANKS = ResourceId.vanilla("oak_planks");

    private static final int FLOOR = 1;

    /** Regra 619: quem chega mais perto a cada passo não larga a peça. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builders_nearing", tickLimit = 40)
    public void theBuilderWhoGetsNearerKeepsThePiece(TestContext context) {
        Site site = new Site(context, new BlockPos(28, FLOOR + 1, 4), 1);

        try {
            BuilderWork.Job job = site.job(0);
            VillagerEntity builder = site.builders.getFirst();
            double x = builder.getX();

            for (int step = 0; step < BuilderWork.SET_ASIDE_AFTER + 40; step++) {
                builder.refreshPositionAndAngles(x + step * 0.05, builder.getY(), builder.getZ(), 0, 0);
                context.assertTrue(BuilderWork.step(site.world, builder.getUuid(), job), "o construtor soltou a obra no passo " + step);
            }

            context.assertTrue(site.project.deferredPieces().isEmpty(),
                    "o construtor andou 12 blocos rumo à peça e mesmo assim a largou: " + site.project.deferredPieces());

            for (int step = 0; step < BuilderWork.SET_ASIDE_AFTER + 1; step++) {
                BuilderWork.step(site.world, builder.getUuid(), job);
            }

            context.assertFalse(site.project.deferredPieces().isEmpty(), "parado, ele deve largar a peça como antes");
        } finally {
            site.cleanUp();
        }

        context.complete();
    }

    /** Regra 620: dois construtores, duas tarefas na mesma obra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builders_two_tasks", tickLimit = 40)
    public void twoBuildersGetATaskEachInTheSameBuild(TestContext context) {
        Site site = new Site(context, new BlockPos(28, FLOOR + 1, 4), 2);

        try {
            for (int cycle = 0; cycle < 3; cycle++) {
                ConstructionPlanner.ensureTask(site.fixture.colony(), site.project);
            }

            long open = VillageColonyMod.TASKS.ofColony(site.fixture.colony().id()).stream()
                    .filter(task -> task.type() == TaskType.BUILD && task.isOpen()).count();

            context.assertTrue(open == 2, "a obra devia ter uma tarefa por construtor, tem " + open);
        } finally {
            site.cleanUp();
        }

        context.complete();
    }

    /** Regra 620: o segundo construtor pega a peça seguinte, e não a que o primeiro já foi pôr. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builders_two_pieces", tickLimit = 40)
    public void theSecondBuilderTakesTheNextPiece(TestContext context) {
        Site site = new Site(context, new BlockPos(9, FLOOR + 1, 4), 2);

        try {
            BuilderWork.Job first = site.job(0);
            BuilderWork.Job second = site.job(1);
            VillagerEntity one = site.builders.get(0);
            VillagerEntity two = site.builders.get(1);
            BlockPos far = MinecraftTypeAdapter.toBlockPos(site.project.worldPositionOf(site.far));
            BlockPos near = MinecraftTypeAdapter.toBlockPos(site.project.worldPositionOf(site.near));

            context.assertTrue(!BuilderZone.isInsideZone(site.project, two.getPos())
                            && !BuilderApproach.isWithinReach(two.getPos(), far) && BuilderApproach.isWithinReach(two.getPos(), near),
                    "o cenário pede a primeira peça longe e a segunda ao alcance");

            for (int step = 0; step <= BuilderWork.TICKS_PER_BLOCK; step++) {
                BuilderWork.step(site.world, one.getUuid(), first);
                BuilderWork.step(site.world, two.getUuid(), second);
            }

            context.assertTrue(site.world.getBlockState(near).isOf(Blocks.OAK_PLANKS),
                    "o segundo construtor foi atrás da peça do primeiro e não pôs a seguinte");
            context.assertTrue(site.world.getBlockState(far).isAir(), "a peça longe ainda não podia estar posta");
        } finally {
            site.cleanUp();
        }

        context.complete();
    }

    /** Uma obra de duas peças sobre um chão plano, com os construtores parados na ponta oeste. */
    private static final class Site {

        final ServerWorld world;
        final TestContext context;
        final ColonyFixture fixture;
        final ConstructionProject project;
        final BlueprintBlock far = new BlueprintBlock(new ColonyPos(1, 0, 0), PLANKS);
        final BlueprintBlock near = new BlueprintBlock(new ColonyPos(0, 0, 0), PLANKS);
        final List<VillagerEntity> builders = new java.util.ArrayList<>();
        final BlockPos origin;

        Site(TestContext context, BlockPos at, int hands) {
            this.context = context;
            world = context.getWorld();
            origin = context.getAbsolutePos(at);
            Arena.holdWorkTime(context, Schedule.WORK_TIME);

            for (int x = 0; x <= 36; x++) {
                for (int z = 0; z <= 8; z++) {
                    context.setBlockState(new BlockPos(x, FLOOR, z), Blocks.STONE.getDefaultState());
                    for (int y = FLOOR + 1; y <= FLOOR + 5; y++) {
                        context.setBlockState(new BlockPos(x, y, z), Blocks.AIR.getDefaultState());
                    }
                }
            }

            BlockPos start = context.getAbsolutePos(new BlockPos(4, FLOOR + 1, 4));
            BlockPos chest = start.west(2);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            ((ChestBlockEntity) world.getBlockEntity(chest)).setStack(0, new ItemStack(Items.OAK_PLANKS, 8));
            fixture = ColonyFixture.colonyAtWorld(start);

            for (int hand = 0; hand < hands; hand++) {
                VillagerEntity villager = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, start);
                villager.setBreedingAge(0);
                villager.setAiDisabled(true);
                fixture.owning(villager.getUuid());
                VillageColonyMod.WORKERS.register(villager.getUuid(), fixture.colony().id()).assign(ProfessionType.BUILDER);
                VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), MinecraftTypeAdapter.toColonyPos(chest)));
                builders.add(villager);
            }

            project = ConstructionProject.plan(fixture.colony().id(), Blueprint.of(
                    ResourceId.vanilla("village/plains/houses/builders"), List.of(far, near)),
                    MinecraftTypeAdapter.toColonyPos(origin));
            project.moveTo(ConstructionState.PREPARING);
            project.moveTo(ConstructionState.BUILDING);
            VillageColonyMod.CONSTRUCTIONS.register(project);
        }

        BuilderWork.Job job(int builder) {
            java.util.UUID id = builders.get(builder).getUuid();
            Task task = Task.create(fixture.colony().id(), TaskType.BUILD, TaskPriority.CONSTRUCTION, ResourceType.OAK_PLANKS, 2);
            task.reserveFor(id);
            BuilderWork.Job job = new BuilderWork.Job(task, project.id());
            BuilderWork.JOBS.put(id, job);

            return job;
        }

        void cleanUp() {
            builders.forEach(villager -> {
                BuilderWork.JOBS.remove(villager.getUuid());
                villager.discard();
            });
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(fixture.colony().id());
            fixture.cleanUp();
            Arena.clear(context, new BlockPos(0, FLOOR, 0), new BlockPos(36, FLOOR + 5, 8));
        }
    }
}
