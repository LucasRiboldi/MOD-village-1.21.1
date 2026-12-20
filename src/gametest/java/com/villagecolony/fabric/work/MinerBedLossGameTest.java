package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.VillageFoundation;
import com.villagecolony.gametest.Arena;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.ai.brain.ScheduleBuilder;
import net.minecraft.entity.ai.brain.task.MoveToTargetTask;
import net.minecraft.entity.ai.brain.task.VillagerTaskListProvider;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Reproduz a perda observada na 0.4.286 e verifica a retomada da caminhada (Regras 572 e 579). */
public class MinerBedLossGameTest implements FabricGameTest {

    private static final int NO_PATH_LIMIT = 1_200;
    private static final int REOPEN_AT = NO_PATH_LIMIT + 20;
    private static final int WALK_LIMIT = 1_200;
    private static final String BATCH = "miner_bed_loss";

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = 2_450)
    public void minerKeepsBunkerBedAndWalksBackWhenTheTunnelReopens(TestContext context) {
        MineBunker bunker = new MineBunker(MinecraftTypeAdapter.toColonyPos(
                context.getAbsolutePos(new BlockPos(3, 26, 0))), Side.SOUTH);
        BlockPos head = MinecraftTypeAdapter.toBlockPos(bunker.bedHead(0));
        BlockPos foot = MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(0));
        BlockPos start = head.down(24);
        var scenario = startBlocked(context, ProfessionType.MINER, start, head, foot, bunker);
        holdRouteChunks(context, scenario, new BlockPos(30, 0, 10));
        checkRetry(context, scenario, () -> openMineRamp(context.getWorld(), scenario));
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = 2_450)
    public void masonKeepsVillageBedAndWalksBackWhenThePassageReopens(TestContext context) {
        var scenario = blockedMason(context, 8);
        holdRouteChunks(context, scenario, new BlockPos(10, 0, 2));
        checkRetry(context, scenario, () -> {
            for (int x = scenario.start().getX() + 1; x < scenario.head().getX(); x++) {
                openWalkingCell(context.getWorld(), scenario.before(),
                        new BlockPos(x, scenario.start().getY(), scenario.start().getZ()));
            }
        });
    }

    private static void holdRouteChunks(TestContext context, Scenario scenario, BlockPos farCorner) {
        context.runAtEveryTick(() -> {
            if (!scenario.villager().isRemoved()) {
                Arena.forceChunks(context, BlockPos.ORIGIN, farCorner, true);
                Arena.alive(context, scenario.villager());
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = 1_250)
    public void masonStillReleasesAnOccupiedBed(TestContext context) {
        // Fora dos 16 blocos em que outra task Vanilla libera uma cama ocupada.
        var scenario = blockedMason(context, 20);
        holdRouteChunks(context, scenario, new BlockPos(21, 0, 2));
        ServerWorld world = context.getWorld();
        context.waitAndRun(NO_PATH_LIMIT + 1, () -> {
            try {
                context.assertTrue(world.isChunkLoaded(scenario.head()), "a cama ocupada precisa estar carregada");
                world.setBlockState(scenario.head(), world.getBlockState(scenario.head()).with(BedBlock.OCCUPIED, true));
                scenario.villager().getBrain().tick(world, scenario.villager());
                context.assertTrue(BedChoice.homeOf(world, scenario.villager()).isEmpty(),
                        "o pedreiro continuou com uma cama ocupada");
                context.assertTrue(world.getPointOfInterestStorage().getFreeTickets(scenario.head()) == 1,
                        "a cama ocupada não teve sua reserva anterior liberada");
            } finally {
                restore(world, scenario);
            }
            context.complete();
        });
    }

    private static Scenario blockedMason(TestContext context, int distance) {
        BlockPos start = context.getAbsolutePos(new BlockPos(1, 2, 1));
        BlockPos head = start.east(distance);
        return startBlocked(context, ProfessionType.MASON, start, head, head.north(), null);
    }

    private static Scenario startBlocked(TestContext context, ProfessionType profession, BlockPos start,
                                         BlockPos head, BlockPos foot, MineBunker bunker) {
        ServerWorld world = context.getWorld();
        Map<BlockPos, BlockState> before = new LinkedHashMap<>();
        for (BlockPos cell : BlockPos.iterate(start.add(-1, -1, -1), start.add(1, 2, 1))) {
            boolean empty = cell.equals(start) || cell.equals(start.up());
            setBlock(world, before, cell, empty ? Blocks.AIR : Blocks.STONE);
        }
        for (BlockPos bed : new BlockPos[]{head, foot}) {
            setBlock(world, before, bed.down(), Blocks.STONE);
            setBlock(world, before, bed, Blocks.AIR);
        }

        VillagerEntity villager = EntityType.VILLAGER.create(world);
        var scenario = new Scenario(villager, start, head, before);
        villager.refreshPositionAndAngles(start.getX() + 0.5, start.getY(), start.getZ() + 0.5, 0, 0);
        // Usa o prazo real de caminhada sem mexer no horário global dos outros testes.
        villager.setAiDisabled(true);
        var brain = villager.getBrain();
        brain.setSchedule(new ScheduleBuilder(new Schedule()).withActivity(0, Activity.REST).build());
        brain.doExclusively(Activity.REST);
        UUID colony = UUID.randomUUID();
        var worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony);
        worker.assign(profession);
        try {
            context.assertTrue(world.spawnEntity(villager) && villager.getBlockPos().equals(start),
                    "o trabalhador começou fora do ponto bloqueado");
            if (bunker != null) {
                Mine mine = Mine.open(colony, MineShaft.from(bunker.wall(), Side.SOUTH));
                mine.graph().recordBunker(bunker);
                context.assertTrue(MineBunkers.bind(world, mine, villager), "o mineiro não recebeu a cama do bunker");
            } else {
                var bed = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.SOUTH);
                world.setBlockState(foot, bed.with(BedBlock.PART, BedPart.FOOT), Block.NOTIFY_ALL);
                world.setBlockState(head, bed.with(BedBlock.PART, BedPart.HEAD), Block.NOTIFY_ALL);
                VillageFoundation.giveHome(world, villager, foot);
            }
            assertReservation(context, scenario);
            BedLossLog.sample(world, worker, villager);
            long failedAt = world.getTime();
            tryWalkingHome(world, villager);
            context.assertTrue(brain.getOptionalRegisteredMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE)
                    .filter(since -> since == failedAt).isPresent(), "a caminhada não registrou a rota bloqueada");
            return scenario;
        } catch (RuntimeException | AssertionError failure) {
            restore(world, scenario);
            throw failure;
        }
    }

    private static void checkRetry(TestContext context, Scenario scenario, Runnable reopen) {
        ServerWorld world = context.getWorld();
        VillagerEntity villager = scenario.villager();
        var brain = villager.getBrain();
        context.waitAndRun(NO_PATH_LIMIT, () -> {
            try {
                tryWalkingHome(world, villager);
                assertReservation(context, scenario);
            } catch (RuntimeException | AssertionError failure) {
                restore(world, scenario);
                throw failure;
            }
        });
        context.waitAndRun(NO_PATH_LIMIT + 1, () -> {
            try {
                brain.tick(world, villager);
                BedLossLog.sample(world, VillageColonyMod.WORKERS.find(villager.getUuid()).orElseThrow(), villager);
                assertReservation(context, scenario);
                context.assertTrue(brain.getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET)
                                .filter(target -> target.getLookTarget().getBlockPos().equals(scenario.head())).isPresent(),
                        "o trabalhador manteve a cama, mas não tentou o caminho de novo");
                villager.setAiDisabled(false);
            } catch (RuntimeException | AssertionError failure) {
                restore(world, scenario);
                throw failure;
            }
        });
        context.waitAndRun(REOPEN_AT, () -> {
            try {
                context.assertTrue(villager.getBlockPos().equals(scenario.start()), "a passagem já estava aberta");
                reopen.run();
                context.assertFalse(NightHome.check(world, villager, villager.getUuid()),
                        "o retorno usou o resgate em vez da passagem reaberta");
                var path = villager.getNavigation().getCurrentPath();
                context.assertTrue(path != null && path.reachesTarget(), "o caminho reaberto não levou à cama");
            } catch (RuntimeException | AssertionError failure) {
                restore(world, scenario);
                throw failure;
            }
        });
        context.runAtEveryTick(() -> {
            if (villager.isRemoved()) {
                return;
            }
            try {
                assertReservation(context, scenario);
                if (villager.getSleepingPosition().filter(scenario.head()::equals).isPresent()) {
                    NightHome.check(world, villager, villager.getUuid());
                    restore(world, scenario);
                    context.complete();
                }
            } catch (RuntimeException | AssertionError failure) {
                restore(world, scenario);
                throw failure;
            }
        });
        context.waitAndRun(REOPEN_AT + WALK_LIMIT, () -> {
            try {
                context.throwGameTestException("o trabalhador não dormiu na própria cama após reabrir a passagem. Posição "
                        + villager.getBlockPos().toShortString());
            } finally {
                restore(world, scenario);
            }
        });
    }

    private static void assertReservation(TestContext context, Scenario scenario) {
        ServerWorld world = context.getWorld();
        GlobalPos home = GlobalPos.create(world.getRegistryKey(), scenario.head());
        context.assertTrue(scenario.villager().getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME)
                .filter(home::equals).isPresent(), "o trabalhador perdeu HOME com a cama intacta no tique "
                + context.getTick());
        var pois = world.getPointOfInterestStorage();
        context.assertTrue(pois.test(scenario.head(), type -> type.matchesKey(PointOfInterestTypes.HOME))
                        && pois.getFreeTickets(scenario.head()) == 0,
                "o trabalhador perdeu a reserva da cama intacta");
    }

    private static void openMineRamp(ServerWorld world, Scenario scenario) {
        BlockPos start = scenario.start();
        BlockPos head = scenario.head();
        int rise = head.getY() - start.getY();
        openWalkingCell(world, scenario.before(), start);
        for (int step = 1; step <= rise; step++) {
            BlockPos pos = start.east(step).up(step);
            openWalkingCell(world, scenario.before(), pos);
            world.setBlockState(pos.down(), Blocks.STONE_BRICK_STAIRS.getDefaultState()
                    .with(StairsBlock.FACING, Direction.EAST), Block.NOTIFY_ALL);
        }
        for (int z = 1; z <= 3; z++) {
            openWalkingCell(world, scenario.before(), head.east(rise).south(z));
        }
        for (int x = rise - 1; x >= 0; x--) {
            openWalkingCell(world, scenario.before(), head.east(x).south(3));
        }
        openWalkingCell(world, scenario.before(), head.south(2));
        openWalkingCell(world, scenario.before(), head.south());
    }

    private static void openWalkingCell(ServerWorld world, Map<BlockPos, BlockState> before, BlockPos pos) {
        setBlock(world, before, pos.down(), Blocks.STONE);
        setBlock(world, before, pos, Blocks.AIR);
        setBlock(world, before, pos.up(), Blocks.AIR);
        setBlock(world, before, pos.up(2), Blocks.AIR);
    }

    private static void tryWalkingHome(ServerWorld world, VillagerEntity villager) {
        var restTasks = VillagerTaskListProvider.createRestTasks(villager.getVillagerData().getProfession(), 0.5F);
        restTasks.getFirst().getSecond().tryStarting(world, villager, world.getTime());
        var move = new MoveToTargetTask();
        if (move.tryStarting(world, villager, world.getTime())) {
            move.stop(world, villager, world.getTime());
        }
    }

    private static void setBlock(ServerWorld world, Map<BlockPos, BlockState> before, BlockPos pos, Block block) {
        before.putIfAbsent(pos.toImmutable(), world.getBlockState(pos));
        world.setBlockState(pos, block.getDefaultState(), Block.NOTIFY_ALL);
    }

    private static void restore(ServerWorld world, Scenario scenario) {
        var villager = scenario.villager();
        VillageColonyMod.WORKERS.remove(villager.getUuid());
        villager.discard();
        scenario.before().forEach((pos, state) ->
                world.setBlockState(pos, state, Block.FORCE_STATE | Block.NOTIFY_LISTENERS));
    }

    private record Scenario(VillagerEntity villager, BlockPos start, BlockPos head, Map<BlockPos, BlockState> before) {
    }
}
