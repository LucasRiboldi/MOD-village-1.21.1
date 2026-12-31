package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MinePlan;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.gametest.ColonyFixture;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Regras 692 e 693, ADR-096 (jogo da 0.4.312 na savana, "a mina está no andar 88 e pode descer até 130 mas não desceu"):
 * a escada vai ao fundo antes de qualquer rede, e depois cada pedido é cavado na altura do minério dele.
 */
public class MineStairFirstGameTest implements FabricGameTest {

    /** A mina do jogo: níveis em y 32, 8, -16, -40 e -58. */
    private static MineShaft top(int away) {
        return MineShaft.opening(new ColonyPos(away, 71, away), Side.SOUTH, 15);
    }

    /** A mina no nível {@code depth}, com os de cima gravados. */
    private static Mine mineAt(UUID colony, MineShaft top, int depth) {
        List<MineShaft> above = new ArrayList<>();
        MineShaft now = top;
        for (int level = 0; level < depth; level++) {
            above.add(now);
            now = now.deepened();
        }
        Mine mine = Mine.restore(colony, now, 0);
        above.forEach(mine.graph()::recordStage);
        VillageColonyMod.MINES.restore(mine);
        return mine;
    }

    private static void order(UUID colony, UUID worker, ResourceType wanted) {
        Task task = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION, wanted, 4);
        task.reserveFor(worker);
        MinerWork.JOBS.put(worker, new MinerWork.Job(task, BlockPos.ORIGIN));
    }

    private static void cleanUp(UUID colony, UUID... workers) {
        for (UUID worker : workers) {
            MineClaims.release(worker);
            MinerWork.Job job = MinerWork.JOBS.remove(worker);
            if (job != null) {
                VillageColonyMod.TASKS.remove(job.task.id());
            }
        }
        MineEntrance.forget(colony);
        VillageColonyMod.MINES.removeOfColony(colony);
    }

    /** Uma caixa de pedra em volta da escada deste nível até o salão de um lado. */
    private static List<BlockPos> rock(ServerWorld world, MineShaft level) {
        BlockPos hall = MinecraftTypeAdapter.toBlockPos(level.hallFloor());
        List<BlockPos> box = new ArrayList<>();
        for (BlockPos at : BlockPos.iterate(hall.add(-6, -1, -6), hall.add(6, 6, 6))) {
            box.add(at.toImmutable());
        }
        box.forEach(at -> world.setBlockState(at, Blocks.STONE.getDefaultState(), 18));
        return box;
    }

    private static void clear(ServerWorld world, List<BlockPos> box) {
        box.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
    }

    /** Regra 692: o pedido de pedregulho não tira da escada o único mineiro; o segundo vai ao salão de cima. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_first", tickLimit = 40)
    public void theStairComesBeforeAnyOrder(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colony = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        Mine mine = mineAt(colony, top(2_300_000), 2);

        try {
            order(colony, first, ResourceType.COBBLESTONE);
            order(colony, second, ResourceType.COBBLESTONE);
            context.assertTrue(MineStairFirst.takesTheStair(world, mine, first),
                    "Regra 692: com a escada livre, o pedido de pedregulho devia esperar por ela");
            context.assertTrue(MineClaims.claimArm(mine.id(), first, 1).isPresent(), "a escada devia estar livre");
            context.assertTrue(MineStairFirst.takesTheStair(world, mine, first), "quem tem a escada fica nela");
            context.assertFalse(MineStairFirst.takesTheStair(world, mine, second),
                    "Regra 692: a escada é de um mineiro só; o segundo trabalha nos níveis prontos");
        } finally {
            cleanUp(colony, first, second);
        }
        context.complete();
    }

    /** Regra 738: em todo nível a escada abre o salão principal, onde nasce o bunker, antes de seguir. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_first", tickLimit = 40)
    public void everyLevelOpensTheHallOfItsBunkerBeforeTheStairGoesOn(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colony = UUID.randomUUID();
        UUID miner = UUID.randomUUID();
        Mine mine = mineAt(colony, top(2_310_000), 1);
        MineShaft level = mine.shaft();
        List<BlockPos> box = rock(world, level);

        try {
            order(colony, miner, ResourceType.RAW_IRON);
            mine.arm(0).rewindTo(level.shared());
            Optional<BlockPos> cut = MineCuts.nextCut(world, miner, mine, mine.arm(0), true);
            context.assertTrue(cut.isPresent() && !mine.arm(0).isDone(),
                    "Regra 738: a escada passou pelo segundo nível sem abrir o salão do bunker");

            mine.arm(0).rewindTo(level.armEnd());
            mine.arm(0).finish();
            context.assertTrue(mine.advanceIfEveryOpenArmIsDone() == Mine.LevelAdvance.DEEPENED,
                    "Regra 692: aberto o salão principal, a mina devia descer sem abrir os outros três");
        } finally {
            clear(world, box);
            cleanUp(colony, miner);
        }
        context.complete();
    }

    /** Regra 702: o primeiro nível com salões, debaixo do patamar sem salões, abre os quatro antes de a escada seguir. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_first", tickLimit = 40)
    public void theFirstLevelWithHallsUnderTheBareLandingOpensThem(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colony = UUID.randomUUID();
        UUID miner = UUID.randomUUID();
        MineShaft bare = top(2_350_000).bare();
        Mine mine = Mine.restore(colony, bare.deepened(), 0);
        mine.graph().recordStage(bare);
        VillageColonyMod.MINES.restore(mine);
        List<BlockPos> box = rock(world, mine.shaft());

        try {
            order(colony, miner, ResourceType.RAW_IRON);
            mine.arm(0).rewindTo(mine.shaft().shared());
            context.assertTrue(mine.isFirstWithHalls(), "Regra 702: o patamar sem salões contou como nível");
            context.assertTrue(MineCuts.nextCut(world, miner, mine, mine.arm(0), true).isPresent(),
                    "Regra 702: a escada passou pelo primeiro nível com salões sem abri-los");
        } finally {
            clear(world, box);
            cleanUp(colony, miner);
        }
        context.complete();
    }

    /** Regra 692: enquanto a mina desce, o salão aberto não ganha rede. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_first", tickLimit = 40)
    public void theNetworkWaitsForTheBottom(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colony = UUID.randomUUID();
        Mine mine = mineAt(colony, top(2_320_000), 1);
        MineShaft level = mine.shaft();
        List<BlockPos> box = rock(world, level);

        try {
            for (int index = level.shared(); index < level.armEnd(); index++) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(level.positionAt(index)), Blocks.AIR.getDefaultState(), 18);
            }
            mine.arm(0).rewindTo(level.armEnd());
            context.assertTrue(MineRounds.next(world, mine, mine.arm(0)).isEmpty(),
                    "Regra 692: a rede começou com nível por descer");
            ColonyPos floor = level.hallFloor();
            context.assertTrue(MineRounds.hallNetwork(world, mine,
                    new ColonyPos(floor.x(), floor.y() + 1, floor.z())).isPresent(), "o exemplo devia ter rede a cavar");
        } finally {
            clear(world, box);
            cleanUp(colony);
        }
        context.complete();
    }

    /** Regra 693: a ordem dos níveis de cada minério, com a mina no fundo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_first", tickLimit = 40)
    public void eachOreHasItsOwnLevel(TestContext context) {
        UUID colony = UUID.randomUUID();
        Mine mine = mineAt(colony, top(2_330_000), 4);

        try {
            context.assertFalse(mine.isDescending(), "o exemplo está no fundo");
            assertLevels(context, mine, MineOreLevels.IRON_FEET, 8, 32, -16, -40);
            assertLevels(context, mine, MineOreLevels.COAL_FEET, 32, 8, -16, -40);
            assertLevels(context, mine, MineOreLevels.GOLD_FEET, -16, 8, -40);
            assertLevels(context, mine, MinePlan.LOWEST_FEET);
            context.assertTrue(MineOreLevels.scarcer(16, 16).isEmpty(), "com 16 de cada não falta tesouro");
            context.assertTrue(MineOreLevels.scarcer(3, 9).equals(OptionalInt.of(MineOreLevels.GOLD_FEET)), "falta mais ouro");
            context.assertTrue(MineOreLevels.scarcer(9, 9).equals(OptionalInt.of(MinePlan.LOWEST_FEET)), "no empate, diamante");
        } finally {
            cleanUp(colony);
        }
        context.complete();
    }

    private static void assertLevels(TestContext context, Mine mine, int feet, Integer... expected) {
        List<Integer> levels = MineOreLevels.nearerThanNow(mine, feet).stream()
                .map(level -> level.hallFloor().y() + 1).toList();
        context.assertTrue(levels.equals(List.of(expected)), "Regra 693: para y " + feet + " a ordem veio " + levels);
    }

    /** Regra 837: com três mineiros, os dois ajudantes cavam andares diferentes; acabado o do outro, dividem o que resta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_floor_each", tickLimit = 40)
    public void everyHelperDigsAFloorOfHisOwn(TestContext context) {
        ServerWorld world = context.getWorld();
        MineShaft top = top(2_362_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(MinecraftTypeAdapter.toBlockPos(top.entry()));
        UUID colony = fixture.colony().id();
        long half = UUID.randomUUID().getMostSignificantBits();
        List<UUID> miners = List.of(new UUID(half, 1), new UUID(half, 2), new UUID(half, 3));
        Mine mine = mineAt(colony, top, 4);
        List<BlockPos> upper = rock(world, top);
        List<BlockPos> upperSide = rock(world, top.turned());
        List<BlockPos> lower = rock(world, top.deepened());

        try {
            for (UUID miner : miners) {
                VillageColonyMod.WORKERS.register(miner, colony).assign(ProfessionType.MINER);
                order(colony, miner, ResourceType.COBBLESTONE);
            }

            Optional<BlockPos> second = MineOreLevels.next(world, mine, miners.get(1));
            Optional<BlockPos> third = MineOreLevels.next(world, mine, miners.get(2));
            context.assertTrue(second.filter(at -> at.getY() >= 32).isPresent(),
                    "Regra 721: o primeiro ajudante devia começar pelo andar de cima; veio " + second);
            context.assertTrue(third.filter(at -> at.getY() >= 8 && at.getY() < 14).isPresent(),
                    "Regra 837: o outro ajudante devia cavar o andar livre, em y 8; veio " + third);

            clear(world, lower);
            third = MineOreLevels.next(world, mine, miners.get(2));
            context.assertTrue(third.filter(at -> at.getY() >= 32).isPresent(),
                    "Regra 837: sem outro andar com pedra, os dois deviam dividir o de cima; veio " + third);
        } finally {
            clear(world, upper);
            clear(world, upperSide);
            clear(world, lower);
            cleanUp(colony, miners.toArray(UUID[]::new));
            miners.forEach(VillageColonyMod.WORKERS::remove);
            fixture.cleanUp();
        }
        context.complete();
    }

    /** Regra 721: do segundo mineiro em diante, os níveis prontos são abertos por inteiro de cima para baixo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_second_miner", tickLimit = 40)
    public void theSecondMinerOpensTheLevelsFromTheTop(TestContext context) {
        ServerWorld world = context.getWorld();
        MineShaft top = top(2_360_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(MinecraftTypeAdapter.toBlockPos(top.entry()));
        UUID colony = fixture.colony().id();
        long half = UUID.randomUUID().getMostSignificantBits();
        UUID first = new UUID(half, 1);
        UUID second = new UUID(half, 2);
        Mine mine = mineAt(colony, top, 4);
        List<BlockPos> box = rock(world, top);
        List<BlockPos> iron = rock(world, top.deepened());
        long time = world.getTimeOfDay();

        try {
            for (UUID miner : List.of(first, second)) {
                VillageColonyMod.WORKERS.register(miner, colony).assign(ProfessionType.MINER);
            }
            order(colony, first, ResourceType.RAW_IRON);
            order(colony, second, ResourceType.COBBLESTONE);
            for (long day : new long[] {10, 11}) {
                world.setTimeOfDay(24_000L * day);
                Optional<BlockPos> stone = MineOreLevels.next(world, mine, second);
                context.assertTrue(stone.filter(at -> at.getY() >= 32 && at.getY() < 38).isPresent(),
                        "Regra 721: o segundo mineiro devia abrir o nível mais alto, em y 32; veio " + stone);
            }
            world.setTimeOfDay(24_000L * 10);
            Optional<BlockPos> stone = MineOreLevels.next(world, mine, first);
            context.assertTrue(stone.filter(at -> at.getY() >= 8 && at.getY() < 12).isPresent(),
                    "Regra 693: o primeiro mineiro segue no nível do ferro; veio " + stone);

            // Regra 781: com pedido de ferro, o ajudante também vai à faixa dele, e não ao nível mais alto.
            VillageColonyMod.TASKS.remove(MinerWork.JOBS.remove(first).task.id());
            VillageColonyMod.TASKS.remove(MinerWork.JOBS.remove(second).task.id());
            order(colony, second, ResourceType.RAW_IRON);
            stone = MineOreLevels.next(world, mine, second);
            context.assertTrue(stone.filter(at -> at.getY() >= 8 && at.getY() < 12).isPresent(),
                    "Regra 781: o pedido de ferro do ajudante devia sair de y 8; veio " + stone);
            order(colony, first, ResourceType.RAW_IRON);
            VillageColonyMod.TASKS.remove(MinerWork.JOBS.remove(second).task.id());
            order(colony, second, ResourceType.COBBLESTONE);

            clear(world, box);
            stone = MineOreLevels.next(world, mine, second);
            context.assertTrue(stone.isEmpty() || stone.get().getY() < 32,
                    "Regra 721: com o nível de cima aberto, o segundo mineiro devia descer; veio " + stone);
        } finally {
            world.setTimeOfDay(time);
            clear(world, box);
            clear(world, iron);
            cleanUp(colony, first, second);
            VillageColonyMod.WORKERS.remove(first);
            VillageColonyMod.WORKERS.remove(second);
            fixture.cleanUp();
        }
        context.complete();
    }

    /** Regra 693: o ferro sai do nível dele; no dia do tesouro, com o baú sem diamante, o mineiro fica no fundo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_treasure_day", tickLimit = 40)
    public void theIronOrderGoesUpAndTheTreasureDayStaysDeep(TestContext context) {
        ServerWorld world = context.getWorld();
        MineShaft top = top(2_340_000);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(MinecraftTypeAdapter.toBlockPos(top.entry()));
        UUID colony = fixture.colony().id();
        UUID miner = UUID.randomUUID();
        Mine mine = mineAt(colony, top, 4);
        List<BlockPos> box = rock(world, top.deepened());
        long time = world.getTimeOfDay();

        try {
            order(colony, miner, ResourceType.RAW_IRON);
            world.setTimeOfDay(24_000L * 10);
            Optional<BlockPos> stone = MineOreLevels.next(world, mine, miner);
            context.assertTrue(stone.filter(at -> at.getY() >= 8 && at.getY() < 12).isPresent(),
                    "Regra 693: o pedido de ferro devia ser cavado no nível de y 8; veio " + stone);
            world.setTimeOfDay(24_000L * 11);
            context.assertTrue(MineOreLevels.next(world, mine, miner).isEmpty(),
                    "Regra 693: sem diamante no baú, no dia seguinte ele cava o fundo");
        } finally {
            world.setTimeOfDay(time);
            clear(world, box);
            cleanUp(colony, miner);
            fixture.cleanUp();
        }
        context.complete();
    }
}
