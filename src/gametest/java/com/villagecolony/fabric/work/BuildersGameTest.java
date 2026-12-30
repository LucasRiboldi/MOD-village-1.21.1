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

/** O construtor que se aproxima, o segundo construtor da vila grande e o que não chega à obra — Regras 619, 620 e 775. */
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
            BlockPos far = MinecraftTypeAdapter.toBlockPos(site.project.worldPositionOf(Site.FAR));
            BlockPos near = MinecraftTypeAdapter.toBlockPos(site.project.worldPositionOf(Site.NEAR));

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

    /** Regra 775: preso longe da obra, entre dois blocos, ele vai ao centro da vila e continua com a obra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builders_pinned", tickLimit = 40)
    public void theBuilderPinnedFarFromTheSiteIsTakenToTheCenter(TestContext context) {
        Site site = new Site(context, new BlockPos(28, FLOOR + 1, 2), 1, new BlockPos(16, FLOOR + 1, 4), manyPieces());

        try {
            BuilderWork.Job job = site.job(0);
            VillagerEntity builder = site.builders.getFirst();
            double x = builder.getX();
            int step = 0;

            while (builder.getX() < x + 3 && step <= 2 * SiteWalk.PINNED_AFTER) {
                builder.refreshPositionAndAngles(x + (step / 40) % 2, builder.getY(), builder.getZ(), 0, 0);
                context.assertTrue(BuilderWork.step(site.world, builder.getUuid(), job), "o construtor soltou a obra no passo " + step);
                step++;
            }

            context.assertTrue(builder.getX() > x + 3,
                    "Regra 775: o construtor trocou de peça sem parar e ficou preso em " + builder.getBlockPos().toShortString());
            context.assertTrue(step >= SiteWalk.PINNED_AFTER, "o resgate veio cedo demais, no passo " + step);
            context.assertTrue(job.task.isHeld(), "resgatado, ele continua com a obra");
        } finally {
            site.cleanUp();
        }

        context.complete();
    }

    /** Regra 775: quem anda pela vila sem chegar mais perto da obra a solta em um minuto, mesmo trocando de peça. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builders_lost", tickLimit = 40)
    public void theBuilderWhoNeverGetsToTheSiteLetsTheBuildGo(TestContext context) {
        Site site = new Site(context, new BlockPos(28, FLOOR + 1, 2), 1, new BlockPos(4, FLOOR + 1, 4), manyPieces());

        try {
            BuilderWork.Job job = site.job(0);
            VillagerEntity builder = site.builders.getFirst();
            double x = builder.getX();
            int step = 0;
            boolean working = true;

            while (working && step <= BuilderWork.STALL_LIMIT + BuilderWork.SET_ASIDE_AFTER) {
                // Para dentro da estrutura do teste: fora dela o pedaço pode não estar na simulação, e aí o prazo não corre.
                builder.refreshPositionAndAngles(x - 4 * ((step / 100) % 2), builder.getY(), builder.getZ(), 0, 0);
                working = BuilderWork.step(site.world, builder.getUuid(), job);
                step++;
            }

            context.assertFalse(working, "Regra 775: a troca de peça zerou o prazo, e ele nunca soltou a obra");
            context.assertTrue(step > BuilderWork.STALL_LIMIT, "ele soltou a obra cedo demais, no passo " + step);
        } finally {
            site.cleanUp();
        }

        context.complete();
    }

    /** Regra 814: pôr peça é progresso; o prazo de cinco minutos não tira a tarefa de quem constrói. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builders_progress", tickLimit = 40)
    public void theBuilderWhoKeepsPlacingKeepsTheTask(TestContext context) {
        assertThatThePieceIsWork(context, new BlueprintBlock(new ColonyPos(0, 0, 0), PLANKS), Blocks.OAK_PLANKS);
    }

    /** Regra 814: o canteiro moldado no lugar também é trabalho, e aparece como tal. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builders_shaping", tickLimit = 40)
    public void shapingTheFieldIsWork(TestContext context) {
        assertThatThePieceIsWork(context, new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("farmland")), Blocks.FARMLAND);
    }

    private static void assertThatThePieceIsWork(TestContext context, BlueprintBlock piece, net.minecraft.block.Block expected) {
        BlueprintBlock far = new BlueprintBlock(new ColonyPos(20, 0, 0), PLANKS);
        Site site = new Site(context, new BlockPos(7, FLOOR + 1, 4), 1, new BlockPos(4, FLOOR + 1, 4), List.of(piece, far));

        try {
            VillagerEntity builder = site.builders.getFirst();
            Task task = VillageColonyMod.TASKS.create(site.fixture.colony().id(), TaskType.BUILD, TaskPriority.CONSTRUCTION,
                    ResourceType.OAK_PLANKS, 2);
            task.reserveFor(builder.getUuid());
            BuilderWork.Job job = new BuilderWork.Job(task, site.project.id());
            BuilderWork.JOBS.put(builder.getUuid(), job);
            BlockPos target = MinecraftTypeAdapter.toBlockPos(site.project.worldPositionOf(piece));

            for (long second = 1; second < TaskProgressWatch.LIMIT_SECONDS; second++) {
                TaskProgressWatch.sample(site.world, builder.getUuid(), WorkTime.State.WORK);
            }
            WorkTime.swungSinceLastSample(builder);

            for (int step = 0; step <= BuilderWork.TICKS_PER_BLOCK && !site.world.getBlockState(target).isOf(expected); step++) {
                BuilderWork.step(site.world, builder.getUuid(), job);
            }

            context.assertTrue(site.world.getBlockState(target).isOf(expected), "o cenário pede a peça posta, há " + site.world.getBlockState(target));
            context.assertTrue(WorkTime.swungSinceLastSample(builder), "Regra 814: ele pôs a peça e o relógio o contou como parado");
            TaskProgressWatch.sample(site.world, builder.getUuid(), WorkTime.State.WORK);
            context.assertTrue(job.task.isHeld(), "Regra 814: ele acabou de pôr uma peça e perdeu a tarefa por falta de progresso");
        } finally {
            site.cleanUp();
        }

        context.complete();
    }

    /** Regra 815: faltou o material de uma peça, todas as do mesmo material saem da frente juntas. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builders_missing", tickLimit = 40)
    public void theMissingMaterialIsSetAsideAtOnce(TestContext context) {
        List<BlueprintBlock> pieces = new java.util.ArrayList<>();
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 4; z++) {
                pieces.add(new BlueprintBlock(new ColonyPos(x, 0, z), ResourceId.vanilla("smooth_sandstone")));
            }
        }
        BlueprintBlock planks = new BlueprintBlock(new ColonyPos(0, 1, 0), PLANKS);
        pieces.add(planks);
        Site site = new Site(context, new BlockPos(6, FLOOR + 1, 3), 1, new BlockPos(4, FLOOR + 1, 4), pieces);

        try {
            BuilderWork.Job job = site.job(0);
            VillagerEntity builder = site.builders.getFirst();
            BlockPos target = MinecraftTypeAdapter.toBlockPos(site.project.worldPositionOf(planks));
            int step = 0;

            while (!site.world.getBlockState(target).isOf(Blocks.OAK_PLANKS) && step < 20 * BuilderWork.TICKS_PER_BLOCK) {
                BuilderWork.step(site.world, builder.getUuid(), job);
                step++;
            }

            context.assertTrue(step <= 3 * BuilderWork.TICKS_PER_BLOCK,
                    "Regra 815: ele gastou " + step + " tiques com peças do arenito que não há antes de pôr a tábua que há");
            context.assertTrue(site.project.deferredPieces().size() == 12,
                    "as doze peças de arenito deviam esperar de lado, esperam " + site.project.deferredPieces().size());
        } finally {
            site.cleanUp();
        }

        context.complete();
    }

    /** Peças de sobra para o construtor trocar de uma para outra durante todo o teste. */
    private static List<BlueprintBlock> manyPieces() {
        List<BlueprintBlock> pieces = new java.util.ArrayList<>();

        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 4; z++) {
                pieces.add(new BlueprintBlock(new ColonyPos(x, 0, z), PLANKS));
            }
        }

        return pieces;
    }

    /** Uma obra de duas peças sobre um chão plano, com os construtores parados na ponta oeste. */
    private static final class Site {

        final ServerWorld world;
        final TestContext context;
        final ColonyFixture fixture;
        final ConstructionProject project;
        static final BlueprintBlock FAR = new BlueprintBlock(new ColonyPos(1, 0, 0), PLANKS);
        static final BlueprintBlock NEAR = new BlueprintBlock(new ColonyPos(0, 0, 0), PLANKS);
        final List<VillagerEntity> builders = new java.util.ArrayList<>();
        final BlockPos origin;

        Site(TestContext context, BlockPos at, int hands) {
            this(context, at, hands, new BlockPos(4, FLOOR + 1, 4), List.of(FAR, NEAR));
        }

        Site(TestContext context, BlockPos at, int hands, BlockPos center, List<BlueprintBlock> pieces) {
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
            fixture = ColonyFixture.colonyAtWorld(context.getAbsolutePos(center));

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
                    ResourceId.vanilla("village/plains/houses/builders"), pieces),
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
