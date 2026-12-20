package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.RoadLines;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.GoToWorkTargetTask;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.integration.MineMouth;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.MineYard;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.ai.brain.task.MoveToTargetTask;
import net.minecraft.entity.ai.brain.task.MultiTickTask;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Regra 574: a estrada vence a encosta e o mineiro chega ao arco com a mesma tarefa. */
public class MineHighEntranceGameTest implements FabricGameTest {

    private static final int RISE = 40;
    private static final int LEDGE = 8;
    private static final int MOUTH_X = 64;
    private static final int LENGTH = MOUTH_X + 8;
    private static final int WIDTH = 9;
    private static final int DEADLINE = 1_800;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_high_entrance", tickLimit = DEADLINE + 20)
    public void theMinerReachesTheEntranceFortyBlocksAboveTheVillageWithTheSameTask(TestContext context) {
        ServerWorld world = context.getWorld();
        // Céu livre longe das outras arenas; a navegação usa o mundo real e o aldeão não é teleportado.
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN).withY(155).add(2_800_000, 0, 2_800_000);
        BlockPos mouth = origin.east(MOUTH_X).up(RISE);
        BlockPos chest = origin.south(2);
        long previousTime = world.getTimeOfDay();
        chunks(world, origin, true);
        terrain(world, origin);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin);
        Colony colony = fixture.colony();
        UUID colonyId = colony.id();
        var surface = MinecraftTypeAdapter.toColonyPos(mouth);
        MineShaft shaft = MineShaft.from(surface, Side.EAST).deepened();
        Mine mine = Mine.restore(colonyId, shaft, 0);
        VillageColonyMod.MINES.restore(mine);
        MineEntrance.opened(colonyId, surface);
        MineMouth.furnish(world, mouth, Direction.EAST, false);
        MineYard.layOnce(world, mouth, Direction.EAST);
        addHouse(world, colony, mouth.west(13).north(3));

        VillagerEntity miner = new TestMiner(world);
        miner.refreshPositionAndAngles(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0, 0);
        world.spawnEntity(miner);
        UUID worker = miner.getUuid();
        fixture.owning(worker);
        VillageColonyMod.WORKERS.register(worker, colonyId).assign(ProfessionType.MINER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, MinecraftTypeAdapter.toColonyPos(chest)));
        Task task = VillageColonyMod.TASKS.create(colonyId, TaskType.COLLECT_STONE,
                TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 16);
        task.reserveFor(worker);
        BlockPos stone = MinecraftTypeAdapter.toBlockPos(shaft.entry()).east(5);
        world.setBlockState(stone, Blocks.STONE.getDefaultState());
        MinerWork.Job job = new MinerWork.Job(task, mouth);
        job.target = stone;
        job.approach = stone.west();
        job.judged = true;
        MinerWork.JOBS.put(worker, job);

        Runnable cleanUp = () -> {
            world.setTimeOfDay(previousTime);
            MineMarks.dug(stone);
            fixture.cleanUp();
            MineEntrance.forget(colonyId);
            MineMouths.forget(colonyId);
            miner.discard();
            chunks(world, origin, false);
        };

        RoadLines.Result road;
        try {
            long workTime = Schedule.WORK_TIME;
            world.setTimeOfDay(workTime);
            if (WorkHours.isDayOff(world, miner)) {
                workTime += 24_000;
            }
            Arena.holdWorkTime(context, workTime);
            context.assertTrue(WorkHours.isWorkTime(world, miner), "o mineiro está fora do expediente");
            context.assertTrue(MineEntrance.legDown(world, colonyId, origin, stone).filter(mouth::equals).isPresent(),
                    "a primeira ordem precisa apontar para a entrada 40 blocos acima");

            // A medição anterior à obra continua registrada durante toda a subida.
            VillageBounds bounds = new VillageBounds(origin.getX() - 4, origin.getY() - 4, origin.getZ() - WIDTH,
                    origin.getX() + LENGTH, mouth.getY() + 5, origin.getZ() + WIDTH);
            ReachMap.Sweep beforePaving = new ReachMap.Sweep(origin, ReachMap.areaOf(bounds), true);
            context.assertTrue(ReachMap.step(world, beforePaving, ReachMap.BUDGET),
                    "a medição precisa concluir antes do calçamento");
            ReachMap.finish(world, colony, beforePaving);
            context.assertTrue(ReachMap.of(colonyId).stream().flatMap(result -> result.unreached().stream())
                            .anyMatch(MineGates.entranceLabel(surface)::equals),
                    "o mapa antes do calçamento precisa registrar o arco como inalcançável");
            road = buildRoad(context, colony, origin);
            colony.restoreBounds(bounds);
            context.assertTrue(road.loose().isEmpty(), "a rua precisa ligar a casa e o arco: " + road.loose());
        } catch (RuntimeException | AssertionError failure) {
            cleanUp.run();
            throw failure;
        }

        walk(context, origin, mouth, miner, job, stone, road, cleanUp);
    }

    private static void walk(TestContext context, BlockPos origin, BlockPos mouth, VillagerEntity miner,
                             MinerWork.Job job, BlockPos stone, RoadLines.Result road, Runnable cleanUp) {
        ServerWorld world = context.getWorld();
        UUID worker = miner.getUuid();
        Task task = job.task;
        GoToWorkTargetTask order = new GoToWorkTargetTask();
        MoveToTargetTask move = new MoveToTargetTask();
        boolean[] done = {false};
        context.runAtEveryTick(() -> {
            if (done[0]) {
                return;
            }
            MinerSteps.step(world, worker, job, false);
            if (job.accessDetour || (task.state() != TaskState.RESERVED && task.state() != TaskState.EXECUTING)
                    || task.executor().filter(worker::equals).isEmpty() || MinerWork.JOBS.get(worker) != job
                    || !stone.equals(job.target) || context.getTick() >= DEADLINE) {
                done[0] = true;
                String at = miner.getBlockPos().subtract(origin).toShortString();
                TaskState state = task.state();
                cleanUp.run();
                context.assertTrue(false, "o mineiro saiu da rota em " + at + " antes da boca a +40; tarefa "
                        + state + ", túnel alternativo " + job.accessDetour);
                return;
            }
            if (miner.getBlockPos().getY() >= mouth.getY() && MineEntrance.arrived(miner.getBlockPos(), mouth)) {
                done[0] = true;
                try {
                    context.assertTrue(road.loose().isEmpty(), "a casa e o arco devem estar ligados à rua da vila");
                    context.assertTrue(road.toPave().stream().filter(step -> step.x() == origin.getX() + LEDGE)
                                    .anyMatch(step -> step.floorY() == origin.getY()
                                            && world.getBlockState(new BlockPos(step.x(), step.floorY() + 1, step.z())).isAir()),
                            "o calçamento deve baixar o degrau de dois blocos na encosta");
                    VillageColonyMod.LOGGER.info("Mine high entrance reached at +{} blocks in {} ticks with task {}",
                            RISE, context.getTick(), task.state());
                    context.complete();
                } finally {
                    cleanUp.run();
                }
                return;
            }

            // Mesmo par de tasks de movimento do jogo, isolado das outras atividades Vanilla.
            long now = world.getTime();
            if (order.getStatus() == MultiTickTask.Status.STOPPED) {
                order.tryStarting(world, miner, now);
            }
            if (move.getStatus() == MultiTickTask.Status.STOPPED) {
                move.tryStarting(world, miner, now);
            }
            if (order.getStatus() == MultiTickTask.Status.RUNNING) {
                order.tick(world, miner, now);
            }
            if (move.getStatus() == MultiTickTask.Status.RUNNING) {
                move.tick(world, miner, now);
            }
        });
    }

    private static void addHouse(ServerWorld world, Colony colony, BlockPos door) {
        world.setBlockState(door, Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH), 18);
        world.setBlockState(door.up(), world.getBlockState(door).with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);
        VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(),
                new ResourceId("villagecolony", "colony/plains/" + MineHomePlans.MODEL),
                MinecraftTypeAdapter.toColonyPos(door.west(2).north(4)),
                MinecraftTypeAdapter.toColonyPos(door.east(2).up(3)), true));
    }

    private static RoadLines.Result buildRoad(TestContext context, Colony colony, BlockPos origin) {
        ServerWorld world = context.getWorld();
        UUID id = colony.id();
        var store = ColonySavedData.get(world.getServer()).roadGraphs();
        WorldPathTerrain terrain = new WorldPathTerrain(world, id);
        var reading = StructureFronts.read(world, colony, terrain, Set.of());
        context.assertTrue(reading.mineHome().isPresent(), "o grafo precisa ler a porta e o arco da mina");
        terrain.floorAnywhereAt(reading.fronts());
        List<Integer> limits = List.of(origin.getX() - 4, origin.getZ() - WIDTH,
                origin.getX() + LENGTH, origin.getZ() + WIDTH);
        var result = RoadGraphBuilds.build(new RoadGraphBuilds.Input(id, Set.of(), reading.planned(),
                colony.center(), reading.fronts(), Set.of(), terrain, 16, 1, Set.of(), Set.of(), store.graph(id),
                limits, 0, reading.far(), store, List.of(), reading.mineHome()));
        result.graph().ifPresent(graph -> store.update(id, graph));
        // A bancada executa as mesmas colunas e as mesmas validações do calçamento, sem esperar a escala do Zelador.
        result.toPave().forEach(step -> PathPaving.layStep(world, id, step));
        return result;
    }

    private static void terrain(ServerWorld world, BlockPos origin) {
        for (int x = -4; x <= LENGTH; x++) {
            int height = x < LEDGE ? 0 : Math.min(RISE, Math.max(2, x - LEDGE + 1));
            int width = height == RISE ? WIDTH : 3;
            for (int z = -width; z <= width; z++) {
                BlockPos top = origin.add(x, height - 1, z);
                world.setBlockState(top, Blocks.GRASS_BLOCK.getDefaultState(), 18);
                world.setBlockState(top.down(), Blocks.DIRT.getDefaultState(), 18);
                world.setBlockState(top.down(2), Blocks.DIRT.getDefaultState(), 18);
            }
        }
    }

    private static void chunks(ServerWorld world, BlockPos origin, boolean force) {
        for (int x = (origin.getX() - 4) >> 4; x <= (origin.getX() + LENGTH) >> 4; x++) {
            for (int z = (origin.getZ() - WIDTH) >> 4; z <= (origin.getZ() + WIDTH) >> 4; z++) {
                world.setChunkForced(x, z, force);
            }
        }
    }

    private static final class TestMiner extends VillagerEntity {
        TestMiner(ServerWorld world) {
            super(EntityType.VILLAGER, world);
        }

        @Override
        protected void mobTick() {
            // Suprime a agenda, mantendo navegação, movimentos e colisões do aldeão.
        }
    }
}
