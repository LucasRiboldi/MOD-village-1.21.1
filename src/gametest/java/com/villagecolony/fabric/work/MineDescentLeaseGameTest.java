package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * Quem vai e volta na superfície a caminho da boca, sem chegar mais perto da
 * pedra nem descer, larga a pedra no prazo da descida — 2.2 do roteiro de
 * 10-10 ({@link MineLease#outOfTimeOnRoute}).
 *
 * <p>Antes, na descida os dois prazos eram zerados a cada tique, e o dono do
 * único ramal da colônia ficou três sessões indo e voltando entre a boca e um
 * patamar de pedra maciça.
 *
 * <p>O cenário: uma mina de dois níveis no alto da arena (a boca a trinta do
 * piso, o nível de agora dez abaixo), e o mineiro num patamar ao lado da boca,
 * mudado de bloco a cada tique para o guarda de imobilidade não falar.
 */
public class MineDescentLeaseGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(2, 2, 2);

    private static final BlockPos MOUTH = new BlockPos(2, 30, 6);

    private static final BlockPos PERCH = new BlockPos(6, 30, 6);

    private static final BlockPos STEP = new BlockPos(6, 30, 7);

    /** O prazo normal, encurtado: a descida tem três vezes ele. */
    private static final int LEASE = 40;

    private static final int DESCENT = LEASE * MineLease.DESCENT_FACTOR;

    private static final int SLACK = 20;

    /** Regra 573: mudar de ordem no degrau não renova o prazo do único ramal. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_alternating_step", tickLimit = 40)
    public void theMinerWhoAlternatesDescentAndApproachYieldsTheOnlyBranch(TestContext context) {
        ServerWorld world = context.getWorld();
        long previousTime = world.getTimeOfDay();
        BlockPos mouth = context.getAbsolutePos(MOUTH);
        MineShaft shaft = MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth), Side.EAST).deepened();
        BlockPos level = MinecraftTypeAdapter.toBlockPos(shaft.entry());
        BlockPos lower = level.south().up();
        BlockPos upper = lower.north().up(2);
        BlockPos stone = level.east(9);
        BlockPos chest = context.getAbsolutePos(CHEST);
        UUID colony = UUID.randomUUID();
        Mine mine = Mine.restore(colony, shaft, 0);
        VillagerEntity first = spawnMiner(context, colony, upper, chest);
        VillagerEntity second = spawnMiner(context, colony, lower.south(), chest);
        UUID worker = first.getUuid();
        UUID next = second.getUuid();
        Task task = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_STONE,
                TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 16);
        task.reserveFor(worker);
        MinerWork.Job job = new MinerWork.Job(task, mouth);
        job.target = stone;
        job.approach = stone.west();
        job.judged = true; // A pedra já tinha sido aceita quando o mineiro começou a alternar.
        MinerWork.JOBS.put(worker, job);

        try {
            world.setTimeOfDay(Schedule.WORK_TIME);
            if (WorkHours.isDayOff(world, first)) {
                world.setTimeOfDay(Schedule.WORK_TIME + 24000);
            }
            MineLease.shortenTo(LEASE);
            VillageColonyMod.MINES.restore(mine);
            MineEntrance.opened(colony, MinecraftTypeAdapter.toColonyPos(mouth));
            world.setBlockState(mouth.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(lower.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(upper.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(stone, Blocks.STONE.getDefaultState());
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());

            context.assertTrue(WorkHours.isWorkTime(world, first), "o mineiro está fora do expediente");
            context.assertTrue(MineEntrance.legDown(world, colony, upper, stone).isPresent(),
                    "na parte alta, o mineiro deveria receber a ordem de descer");
            context.assertTrue(MineEntrance.legDown(world, colony, lower, stone).isEmpty(),
                    "na parte baixa, o mineiro deveria receber a ordem de ir à pedra");
            int open = mine.branchesOpenNow();
            context.assertTrue(open == 1 && MineClaims.claimArm(colony, worker, open).orElse(-1) == 0,
                    "o primeiro mineiro deve reservar o único ramal");
            context.assertTrue(MineClaims.claimArm(colony, next, open).isEmpty(),
                    "o segundo mineiro deveria aguardar enquanto o ramal está reservado");

            for (int pass = 0; pass <= DESCENT + 2 && job.target != null; pass++) {
                BlockPos at = pass % 2 == 0 ? upper : lower;
                first.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                MinerSteps.step(world, worker, job, false);
            }

            context.assertTrue(task.state() != TaskState.RESERVED && task.state() != TaskState.EXECUTING,
                    "o mineiro alternou entre descer e ir à pedra e ainda segurava a tarefa após o prazo");
            context.assertTrue(MineClaims.claimArm(colony, next, open).orElse(-1) == 0,
                    "o segundo mineiro não recebeu o ramal liberado");
        } finally {
            world.setTimeOfDay(previousTime);
            MineLease.restoreLimit();
            MineMarks.dug(stone);
            MineEntrance.forget(colony);
            VillageColonyMod.MINES.removeOfColony(colony);
            ColonyFixture.create().owning(colony).owning(worker).owning(next).cleanUp();
            first.discard();
            second.discard();
        }
        context.complete();
    }

    /** Regra 623: vencido o prazo na rota, o mineiro tenta um desvio curto antes de soltar a tarefa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_route_detour", tickLimit = 40)
    public void theMinerTriesAShortDetourBeforeDroppingTheTask(TestContext context) {
        ServerWorld world = context.getWorld();
        long previousTime = world.getTimeOfDay();
        BlockPos start = context.getAbsolutePos(new BlockPos(3, 30, 6));
        BlockPos stone = start.east(8);
        BlockPos chest = context.getAbsolutePos(CHEST);
        UUID colony = UUID.randomUUID();
        VillagerEntity miner = spawnMiner(context, colony, start, chest);
        UUID worker = miner.getUuid();
        Task task = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_STONE,
                TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 16);
        task.reserveFor(worker);
        MinerWork.Job job = new MinerWork.Job(task, start);
        job.target = stone;
        job.approach = stone.west();
        job.judged = true;
        MinerWork.JOBS.put(worker, job);

        try {
            world.setTimeOfDay(Schedule.WORK_TIME);
            if (WorkHours.isDayOff(world, miner)) {
                world.setTimeOfDay(Schedule.WORK_TIME + 24000);
            }
            MineLease.shortenTo(LEASE);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            for (BlockPos floor : BlockPos.iterate(start.add(-1, -1, -1), stone.add(0, -1, 1))) {
                world.setBlockState(floor, Blocks.STONE.getDefaultState());
            }
            world.setBlockState(stone, Blocks.STONE.getDefaultState());

            for (int pass = 0; pass <= DESCENT + 2 && job.target != null && job.detour == null; pass++) {
                BlockPos at = pass % 2 == 0 ? start : start.south();
                miner.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
                MinerSteps.step(world, worker, job, false);
            }

            context.assertTrue(job.detour != null, "o mineiro soltou a tarefa sem tentar um desvio até a pedra");
            context.assertTrue(task.executor().filter(worker::equals).isPresent(), "no desvio a tarefa continua dele");
        } finally {
            world.setTimeOfDay(previousTime);
            MineLease.restoreLimit();
            MineMarks.dug(stone);
            MinerWork.JOBS.remove(worker);
            ColonyFixture.create().owning(worker).cleanUp();
            VillageColonyMod.TASKS.remove(task.id());
            miner.discard();
        }
        context.complete();
    }

    private static VillagerEntity spawnMiner(TestContext context, UUID colony, BlockPos at, BlockPos chest) {
        VillagerEntity miner = context.spawnEntity(EntityType.VILLAGER, context.getRelativePos(at));
        miner.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        miner.setAiDisabled(true);
        VillageColonyMod.WORKERS.register(miner.getUuid(), colony).assign(ProfessionType.MINER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(miner.getUuid(), MinecraftTypeAdapter.toColonyPos(chest)));
        return miner;
    }

    /** Regra 573: a queda no corredor é removida sem largar uma frente que ainda tem caminho. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_passage_repair", tickLimit = 40)
    public void theMinerClearsFallenSandAndGravelFromTheGallery(TestContext context) {
        assertGalleryCleared(context, false);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_high_step_repair", tickLimit = 40)
    public void theMinerLowersATwoBlockStepWithoutRemovingItsFloor(TestContext context) {
        assertGalleryCleared(context, true);
    }

    private static void assertGalleryCleared(TestContext context, boolean highStep) {
        ServerWorld world = context.getWorld();
        long previousTime = world.getTimeOfDay();
        BlockPos start = context.getAbsolutePos(new BlockPos(2, 3, 5));
        BlockPos fall = start.east();
        BlockPos stone = start.east(8);
        BlockPos chest = context.getAbsolutePos(CHEST);
        ColonyPos entry = MinecraftTypeAdapter.toColonyPos(start);
        UUID colony = UUID.randomUUID();
        Mine mine = Mine.restore(colony, MineShaft.from(entry, Side.EAST), 0);
        mine.graph().recordRound(new MineRound(entry, List.of(new MineRound.Gallery(Side.EAST, 8)), true));
        BlockPos landing = highStep ? fall.up() : fall;
        if (highStep) {
            mine.graph().recordRound(new MineRound(MinecraftTypeAdapter.toColonyPos(landing), List.of(), true));
        }
        VillagerEntity miner = spawnMiner(context, colony, start, chest);
        UUID worker = miner.getUuid();
        Task task = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_STONE,
                TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 16);
        task.reserveFor(worker);
        MinerWork.Job job = new MinerWork.Job(task, start);
        job.target = stone;
        job.approach = stone.west();
        job.judged = true; // A queda fechou a galeria depois da escolha da frente.
        MinerWork.JOBS.put(worker, job);

        try {
            world.setTimeOfDay(Schedule.WORK_TIME);
            if (WorkHours.isDayOff(world, miner)) {
                world.setTimeOfDay(Schedule.WORK_TIME + 24000);
            }
            VillageColonyMod.MINES.restore(mine);
            int ceiling = highStep ? 4 : 2;
            for (int i = 0; i <= 8; i++) {
                BlockPos cell = start.east(i);
                world.setBlockState(cell.down(), Blocks.STONE.getDefaultState());
                world.setBlockState(cell.up(ceiling), Blocks.STONE.getDefaultState());
                for (int y = 0; y <= ceiling; y++) {
                    world.setBlockState(cell.north().up(y), Blocks.STONE.getDefaultState());
                    world.setBlockState(cell.south().up(y), Blocks.STONE.getDefaultState());
                }
            }
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            world.setBlockState(start.west(), Blocks.STONE.getDefaultState());
            world.setBlockState(start.west().up(), Blocks.STONE.getDefaultState());
            world.setBlockState(fall, (highStep ? Blocks.STONE : Blocks.GRAVEL).getDefaultState());
            world.setBlockState(fall.up(), (highStep ? Blocks.STONE : Blocks.SAND).getDefaultState());
            world.setBlockState(stone, Blocks.STONE.getDefaultState());
            context.assertTrue(MineClaims.claimArm(colony, worker, mine.branchesOpenNow()).isPresent(),
                    "o mineiro deveria estar trabalhando neste ramal");
            context.assertTrue(WorkHours.isWorkTime(world, miner), "o mineiro está fora do expediente");
            context.assertTrue(MineWalk.inside(mine, miner.getBlockPos()),
                    "o mineiro deve estar dentro da galeria planejada: " + miner.getBlockPos());
            context.assertTrue(MineWalk.inside(mine, fall),
                    "a queda deve estar dentro da galeria planejada: " + fall);
            context.assertTrue(!MineRoute.protects(fall) && !MineRoute.protects(fall.up()),
                    "o entulho do teste não deve ser suporte da mina");
            context.assertTrue(!MinerDirectPath.reaches(world, miner, job.approach),
                    "o cenário deve impedir que o mineiro contorne o entulho");

            for (int pass = 0; pass < 180 && !MineWalk.open(world, landing) && job.target != null; pass++) {
                MinerSteps.step(world, worker, job, false);
            }

            context.assertTrue(world.getBlockState(landing).isAir() && world.getBlockState(landing.up()).isAir(),
                    "o mineiro deixou a passagem bloqueada: "
                            + world.getBlockState(fall) + ", " + world.getBlockState(fall.up()));
            context.assertTrue(MineWalk.open(world, landing)
                            && world.getBlockState(landing.down()).isOf(Blocks.STONE),
                    "a abertura deveria preservar o piso do corredor");
            context.assertTrue(stone.equals(job.target) && MineClaims.armAlreadyHeld(colony, worker).isPresent(),
                    "o mineiro largou a frente mesmo com o caminho limpo");
        } finally {
            world.setTimeOfDay(previousTime);
            VillageColonyMod.MINES.removeOfColony(colony);
            ColonyFixture.create().owning(colony).owning(worker).cleanUp();
            miner.discard();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_descent_lease",
            tickLimit = DESCENT + 4 * SLACK)
    public void theMinerWhoGoesBackAndForthOnTheWayDownLosesTheStone(TestContext context) {
        context.getWorld().setTimeOfDay(Schedule.WORK_TIME);

        ServerWorld world = context.getWorld();

        for (int x = 0; x <= 7; x++) {
            for (int z = 0; z <= 7; z++) {
                context.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT.getDefaultState());
            }
        }

        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        context.setBlockState(MOUTH.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(PERCH.down(), Blocks.DIRT.getDefaultState());
        context.setBlockState(STEP.down(), Blocks.DIRT.getDefaultState());

        MineLease.shortenTo(LEASE);
        MinerDetours.allowDetoursPerTarget(0);

        Colony colony = Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST)));

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create().owning(colony);

        ColonyPos mouth = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(MOUTH));
        MineShaft now = MineShaft.from(mouth, Side.EAST).deepened();

        // As primeiras posições da ordem de escavação do nível de agora são pedra.
        for (int index = 0; index < 9; index++) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(now.positionAt(index)), Blocks.STONE.getDefaultState());
        }

        VillageColonyMod.MINES.restore(Mine.restore(colony.id(), now, 0));
        MineEntrance.opened(colony.id(), mouth);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, PERCH);
        villager.setBreedingAge(0);

        UUID minerId = villager.getUuid();
        Worker worker = VillageColonyMod.WORKERS.register(minerId, colony.id());
        worker.assign(ProfessionType.MINER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(minerId,
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST))));
        owned.owning(minerId);

        Task task = VillageColonyMod.TASKS.create(colony.id(), TaskType.COLLECT_STONE,
                TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 16);
        task.reserveFor(minerId);

        MinerWork.run(world, colony);

        int[] passes = { 0 };
        int[] releasedAt = { -1 };
        int[] stillnessAtRelease = { -1 };
        BlockPos[] stone = { null };
        boolean[] descending = { false };
        BlockPos absolutePerch = context.getAbsolutePos(PERCH);
        BlockPos absoluteStep = context.getAbsolutePos(STEP);

        context.runAtEveryTick(() -> {
            passes[0]++;

            BlockPos at = passes[0] % 2 == 0 ? absolutePerch : absoluteStep;

            villager.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5,
                    villager.getYaw(), villager.getPitch());

            if (stone[0] == null) {
                MinerProbe.targetOf(minerId).ifPresent(target -> {
                    stone[0] = target;
                    descending[0] = MineEntrance.legDown(world, colony.id(), at, target).isPresent();
                });
            }

            if (releasedAt[0] < 0 && task.state() != TaskState.RESERVED && task.state() != TaskState.EXECUTING) {
                releasedAt[0] = passes[0];
                stillnessAtRelease[0] = MinerProbe.stillnessOf(minerId);
            }
        });

        context.runAtTick(DESCENT + 3 * SLACK, () -> {
            try {
                context.assertTrue(WorkHours.isWorkTime(world, villager),
                        "a arena não está em expediente, e fora dele nenhum prazo corre");
                context.assertTrue(stone[0] != null,
                        "o mineiro nunca mirou uma pedra — o cenário não montou");
                context.assertTrue(descending[0],
                        "a pedra " + stone[0].toShortString() + " não pedia a descida pela boca,"
                                + " e o que este teste mede é o prazo da descida");
                context.assertTrue(releasedAt[0] >= 0,
                        "o mineiro foi e voltou " + passes[0] + " tiques na descida e a tarefa nunca"
                                + " voltou para a fila: " + MinerReport.report(world, colony).orElse("(sem relatório)"));
                context.assertTrue(releasedAt[0] > LEASE + SLACK,
                        "a tarefa voltou no tique " + releasedAt[0] + ": na descida o prazo normal"
                                + " não corre, e quem falou não foi o prazo da descida");
                context.assertTrue(releasedAt[0] <= DESCENT + SLACK,
                        "a tarefa voltou no tique " + releasedAt[0] + ", e o prazo da descida é de " + DESCENT);
                context.assertTrue(stillnessAtRelease[0] < MinerWork.STILL_LIMIT,
                        "quem devolveu foi o guarda de imobilidade (" + stillnessAtRelease[0] + ")");
            } finally {
                if (stone[0] != null) {
                    MineMarks.dug(stone[0]);
                }

                MineLease.restoreLimit();
                MinerDetours.restoreDetours();
                MineEntrance.forget(colony.id());
                VillageColonyMod.MINES.removeOfColony(colony.id());

                for (int index = 0; index < 9; index++) {
                    world.setBlockState(MinecraftTypeAdapter.toBlockPos(now.positionAt(index)),
                            Blocks.AIR.getDefaultState());
                }

                owned.cleanUp();
            }

            context.complete();
        });
    }
}
