package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.GoToWorkTargetTask;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.ai.brain.task.MoveToTargetTask;
import net.minecraft.entity.ai.brain.task.MultiTickTask;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** Ocorrências M1 e M2 do playtest da 0.4.287 no deserto. */
public final class MinePlaytestGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_playtest_water", tickLimit = 115)
    public void outsideWaterDoesNotReachTheBunkerBed(TestContext context) {
        outsideFluidDoesNotEnterBunker(context, Blocks.WATER, Fluids.WATER);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_playtest_lava", tickLimit = 150)
    public void outsideLavaDoesNotEnterTheOldBunker(TestContext context) {
        outsideFluidDoesNotEnterBunker(context, Blocks.LAVA, Fluids.LAVA);
    }

    private static void outsideFluidDoesNotEnterBunker(TestContext context, Block fluidBlock, FlowableFluid fluid) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(2, 8, 2));
        BlockPos far = base.add(7, 7, MineBunker.Plan.ROOM_V1.lastRow + 1);
        MineBunker bunker = new MineBunker(MinecraftTypeAdapter.toColonyPos(base.add(4, 1, 0)), Side.SOUTH);
        UUID colony = UUID.randomUUID();
        Mine mine = VillageColonyMod.MINES.open(colony,
                MineShaft.from(MinecraftTypeAdapter.toColonyPos(base.west(48)), Side.SOUTH));
        fill(world, base, far, Blocks.STONE);

        Runnable cleanup = () -> {
            VillageColonyMod.MINES.removeOfColony(colony);
            fill(world, base, far, Blocks.AIR);
        };
        try {
            context.assertTrue(MineBunkers.open(world, bunker), "o bunker seco precisa abrir na rocha");
            MineBunkers.placeBed(world, bunker, 0);
            mine.graph().recordBunker(bunker);
            BlockPos bed = MinecraftTypeAdapter.toBlockPos(bunker.bedHead(0));
            BlockPos aisle = new BlockPos(bunker.wall().x(), bed.getY(), bed.getZ());
            boolean lava = fluid == Fluids.LAVA;
            BlockPos entry = aisle.up(bunker.plan().height - 1);
            BlockPos breach = entry.up();
            if (lava) {
                MineRelocation.move(world, mine, MineShaft.opening(
                        MinecraftTypeAdapter.toColonyPos(base.west(190)), Side.SOUTH));
            }
            BlockPos source = breach.up(2);
            context.assertTrue(world.getBlockState(bed).isOf(Blocks.RED_BED) && MineWalk.open(world, aisle),
                    "a cama precisa estar instalada com o corredor seco e livre");
            context.assertTrue(!bunker.protects(MinecraftTypeAdapter.toColonyPos(source)),
                    "a fonte precisa estar fora do bunker");

            world.setBlockState(breach, Blocks.AIR.getDefaultState());
            world.setBlockState(source.down(), Blocks.AIR.getDefaultState());
            world.setBlockState(source, fluidBlock.getDefaultState());
            world.scheduleFluidTick(source, fluid, 1);

            context.runAtTick(lava ? 120 : 65, () -> {
                try {
                    context.assertTrue(!world.getFluidState(source.down()).isEmpty(),
                            "o líquido de fora precisa chegar até o teto do bunker");
                    context.assertTrue(world.getFluidState(entry).isEmpty(),
                            fluidBlock.getName().getString() + " entrou pela abertura no teto do bunker");
                    MineBunkerCare.keep(world, mine, bunker);
                } catch (RuntimeException | AssertionError failure) {
                    cleanup.run();
                    throw failure;
                }
            });
            context.runAtTick(lava ? 140 : 95, () -> {
                try {
                    context.assertTrue(world.getFluidState(aisle).isEmpty(),
                            "o líquido de fora chegou ao corredor ao lado da cama e ficou após a manutenção");
                    context.assertTrue(world.getBlockState(bed).isOf(Blocks.RED_BED) && MineWalk.open(world, aisle),
                            "a cama e o corredor precisam continuar utilizáveis após a manutenção");
                } finally {
                    cleanup.run();
                }
                context.complete();
            });
        } catch (RuntimeException | AssertionError failure) {
            cleanup.run();
            throw failure;
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_playtest_old_tunnel", tickLimit = 820)
    public void theMinerLeavesTheOldTunnelAfterTheEntranceMoves(TestContext context) {
        ServerWorld world = context.getWorld();
        int steps = 40;
        BlockPos landing = context.getAbsolutePos(new BlockPos(5 + steps, 22, 8));
        BlockPos oldMouth = landing.west(steps).up(steps);
        BlockPos newMouth = oldMouth.east(150);
        MineShaft oldShaft = MineShaft.ramp(MinecraftTypeAdapter.toColonyPos(landing), Side.WEST, steps);
        MineShaft newShaft = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(newMouth), Side.SOUTH);
        BlockPos low = oldMouth.add(0, -steps - 1, -2);
        BlockPos high = landing.add(2, steps - 1, 2);
        BlockPos surfaceStart = oldMouth.down().north(5);
        BlockPos surfaceEnd = newMouth.down().south(5);
        BlockPos chunkStart = new BlockPos(0, 0, 0);
        BlockPos chunkEnd = new BlockPos(162, 0, 16);
        Arena.forceChunks(context, chunkStart, chunkEnd, true);
        fill(world, low, high, Blocks.STONE);
        fill(world, surfaceStart, surfaceEnd, Blocks.STONE);
        for (int step = 0; step <= steps; step++) {
            BlockPos feet = landing.west(step).up(step);
            fill(world, feet.north(), feet.up(2).south(), Blocks.AIR);
        }
        BlockPos stone = MinecraftTypeAdapter.toBlockPos(newShaft.positionAt(12));
        world.setBlockState(stone, Blocks.STONE.getDefaultState());

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(oldMouth.north(8));
        UUID colony = fixture.colony().id();
        VillagerEntity miner = new TestMiner(world);
        miner.refreshPositionAndAngles(landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5, 0, 0);
        world.spawnEntity(miner);
        UUID worker = miner.getUuid();
        fixture.owning(worker);
        VillageColonyMod.WORKERS.register(worker, colony).assign(ProfessionType.MINER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, newShaft.entry()));
        Task task = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_STONE,
                TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 16);
        task.reserveFor(worker);
        MinerWork.Job job = new MinerWork.Job(task, newMouth);
        job.approach = newMouth;
        long previousTime = world.getTimeOfDay();
        world.setTimeOfDay(Schedule.WORK_TIME);
        if (WorkHours.isDayOff(world, miner)) {
            world.setTimeOfDay(Schedule.WORK_TIME + 24_000);
        }
        Arena.holdWorkTime(context, world.getTimeOfDay());

        Runnable cleanup = () -> {
            MineEntrance.forget(colony);
            fixture.cleanUp();
            miner.discard();
            world.setTimeOfDay(previousTime);
            fill(world, low, high, Blocks.AIR);
            fill(world, surfaceStart, surfaceEnd, Blocks.AIR);
            world.setBlockState(stone, Blocks.AIR.getDefaultState());
            Arena.forceChunks(context, chunkStart, chunkEnd, false);
        };

        BlockPos[] firstOrder = {null};
        boolean[] usedOldMouth = {false};
        boolean[] keptTask = {false};
        GoToWorkTargetTask order = new GoToWorkTargetTask();
        MoveToTargetTask move = new MoveToTargetTask();
        int[] startAge = {-1};
        boolean[] done = {false};
        // O fim de outro lote solta os pedaços forçados: o mineiro só conta depois de voltar a ser atualizado (Arena.alive).
        context.runAtEveryTick(() -> {
            if (startAge[0] >= 0 || context.getTick() < 10
                    || (context.getTick() < 200 && !(Arena.alive(context, miner) && miner.isOnGround()))) {
                return;
            }
            startAge[0] = miner.age;
            try {
                context.assertTrue(miner.getBlockPos().equals(landing) && miner.isOnGround()
                        && WorkHours.isWorkTime(world, miner), "o mineiro precisa estar no patamar em expediente: "
                        + miner.getBlockPos().subtract(landing) + ", chão " + miner.isOnGround()
                        + ", hora " + world.getTimeOfDay());
                Mine oldMine = Mine.open(colony, oldShaft);
                VillageColonyMod.MINES.restore(oldMine);
                MineEntrance.opened(oldMine.id(), MinecraftTypeAdapter.toColonyPos(oldMouth));
                BlockPos firstStep = landing.west(6).up(6);
                Path wayOut = miner.getNavigation().findPathTo(firstStep, 0);
                context.assertTrue(wayOut != null && wayOut.reachesTarget(),
                        "o aldeão precisa conseguir planejar o primeiro trecho da escada antiga");

                Mine fresh = MineRelocation.move(world, oldMine, newShaft);
                context.assertTrue(MineWalk.inside(fresh, stone) && MineWalk.open(world, newMouth),
                        "a tarefa nova precisa apontar para a nova mina, com boca transitável na superfície");
                job.target = stone;
            } catch (RuntimeException | AssertionError failure) {
                done[0] = true;
                cleanup.run();
                throw failure;
            }
        });
        context.runAtEveryTick(() -> {
            BlockPos feet = miner.getBlockPos();
            if (!usedOldMouth[0] && feet.getY() >= oldMouth.getY() && feet.isWithinDistance(oldMouth, 2)) {
                usedOldMouth[0] = true;
                keptTask[0] = MinerWork.isOngoing(task) && task.executor().filter(worker::equals).isPresent();
            }
            if (job.target != null && Arena.alive(context, miner) && MinerWork.isOngoing(task)) {
                MinerSteps.step(world, worker, job, false);
                if (firstOrder[0] == null) {
                    firstOrder[0] = WorkTargets.of(worker).orElse(null);
                }
                // Mesmo par de tarefas usado no jogo, isolado das demais atividades Vanilla.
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
            }
        });

        context.runAtEveryTick(() -> {
            if (done[0] || startAge[0] < 0 || (miner.age - startAge[0] < 590 && context.getTick() < 800)) {
                return;
            }
            done[0] = true;
            try {
                context.assertTrue(miner.age - startAge[0] >= 550, "o aldeão precisa ficar ativo durante o teste");
                context.assertTrue(firstOrder[0] != null, "o mineiro precisa receber uma ordem após a troca da mina");
                context.assertTrue(usedOldMouth[0],
                        "o mineiro não saiu pela escada antiga e ficou em " + miner.getBlockPos().toShortString()
                                + " com saída em " + oldMouth.toShortString() + " e primeira ordem "
                                + firstOrder[0].toShortString()
                                + " após a troca para " + newMouth.toShortString());
                context.assertTrue(keptTask[0], "a tarefa deve continuar reservada ao mineiro quando ele sair");
            } finally {
                cleanup.run();
            }
            context.complete();
        });
    }

    private static final class TestMiner extends VillagerEntity {
        TestMiner(ServerWorld world) {
            super(EntityType.VILLAGER, world);
        }

        @Override
        protected void mobTick() {
            // Isola a agenda, preservando a navegação, os movimentos e as colisões.
        }
    }

    private static void fill(ServerWorld world, BlockPos from, BlockPos to, Block block) {
        for (BlockPos at : BlockPos.iterate(from, to)) {
            world.setBlockState(at, block.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        }
    }
}
