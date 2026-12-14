package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.MineStair;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.MineYard;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * O caminho do mineiro na escadaria circular — Regras 119, 348 e 468 (jogo da 0.4.225, deserto): o salão do primeiro
 * nível fica 48 blocos abaixo da boca, e o mineiro anda até ele pelos trechos curtos da escadaria; nunca cava uma
 * descida própria nem um atalho fora do plano da mina.
 */
public class MineCircleRouteGameTest implements FabricGameTest {

    private static final int RUN = 8;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_circle_route", tickLimit = 20)
    public void aMinerBelowTheMouthApproachesTheArchBeforeTheFirstCut(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(3, 50, 3));
        BlockPos archFloor = MineYard.underTheArch(mouth, Direction.SOUTH);
        BlockPos arch = archFloor.up();
        BlockPos surface = mouth.north(12).down(2);
        UUID colonyId = UUID.randomUUID();
        MineShaft level = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH, RUN);
        BlockPos target = MinecraftTypeAdapter.toBlockPos(level.positionAt(0));

        try {
            VillageColonyMod.MINES.open(colonyId, level);
            world.setBlockState(archFloor, Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(surface.down(), Blocks.GRASS_BLOCK.getDefaultState(), 18);
            world.setBlockState(target, Blocks.STONE.getDefaultState(), 18);

            context.assertTrue(MineEntrance.legDown(world, colonyId, surface, target).filter(arch::equals).isPresent(),
                    "o mineiro na superfície mais baixa precisa ir ao vão do arco antes do primeiro corte");
            context.assertTrue(MineEntrance.legDown(world, colonyId, arch, target).isEmpty(),
                    "ao chegar ao arco, o mineiro precisa seguir para o primeiro corte");
            context.assertTrue(MineEntrance.legDown(world, colonyId, surface, surface.east()).isEmpty(),
                    "um alvo fora da mina não deve puxar o mineiro para o arco");
        } finally {
            cleanUp(world, colonyId, new Box(archFloor, archFloor));
            world.setBlockState(surface.down(), Blocks.AIR.getDefaultState(), 18);
            world.setBlockState(target, Blocks.AIR.getDefaultState(), 18);
        }

        context.complete();
    }

    /** Com só o primeiro nível, o caminho a pé já desce a escadaria inteira até o patamar. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_circle_route", tickLimit = 20)
    public void theFirstLevelRouteWalksDownTheWholeStair(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(3, 50, 3));
        UUID colonyId = UUID.randomUUID();
        MineShaft level = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH, RUN);
        Box box = carve(world, mouth, level);

        try {
            Mine mine = VillageColonyMod.MINES.open(colonyId, level);
            List<BlockPos> route = MineEntrance.route(world, colonyId, mine);
            BlockPos landing = MinecraftTypeAdapter.toBlockPos(level.deepened().entry());
            BlockPos hall = MinecraftTypeAdapter.toBlockPos(level.positionAt(level.armEnd() - 1));
            BlockPos surface = new BlockPos(mouth.getX(), box.high().getY() + 1, mouth.getZ() - 2);

            context.assertTrue(route.size() > 2 && route.getLast().equals(landing),
                    "Regra 468: o caminho do primeiro nível devia descer a escadaria até o patamar em "
                            + landing.toShortString() + "; foi " + route);
            context.assertTrue(MineEntrance.legDown(world, colonyId, surface, hall).isPresent(),
                    "Regra 119: o mineiro na superfície não recebeu o primeiro trecho rumo ao salão em "
                            + hall.toShortString());
        } finally {
            cleanUp(world, colonyId, box);
        }

        context.complete();
    }

    /** A faixa mais perto do marco está isolada, mas a faixa do outro lado liga os dois lances. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_circle_route", tickLimit = 40)
    public void theMinerUsesTheConnectedLaneInBothDirections(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(3, 50, 3));
        UUID colonyId = UUID.randomUUID();
        MineShaft level = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH, RUN);
        Box box = carve(world, mouth, level);

        try {
            Mine mine = VillageColonyMod.MINES.open(colonyId, level);
            BlockPos checkpoint = mouth.south(4).down(4);
            BlockPos isolated = checkpoint.west();
            for (BlockPos feet : List.of(checkpoint, isolated.north().up(), isolated.south().down())) {
                world.setBlockState(feet, Blocks.COBBLESTONE.getDefaultState(), 18);
                world.setBlockState(feet.up(), Blocks.COBBLESTONE.getDefaultState(), 18);
            }
            BlockPos start = mouth.south(2).down(2);
            BlockPos below = mouth.south(6).east().down(6);
            context.assertTrue(MineWalk.open(world, isolated) && MineWalk.toward(world, mine, start, below).isPresent(),
                    "o trecho de teste precisa de uma faixa isolada e outra com passagem");

            BlockPos hall = MinecraftTypeAdapter.toBlockPos(level.positionAt(level.armEnd() - 1));
            BlockPos down = MineEntrance.legDown(world, colonyId, start, hall).orElseThrow();
            context.assertTrue(MineWalk.toward(world, mine, start, down).isPresent() && down.getY() < start.getY(),
                    "a descida escolheu pés sem passagem pela escada: " + down.toShortString());

            BlockPos up = MineWalk.exit(world, mine, below);
            context.assertTrue(MineWalk.toward(world, mine, below, up).isPresent() && up.getY() > below.getY(),
                    "a subida escolheu pés sem passagem pela escada: " + up.toShortString());
            context.assertTrue(world.getBlockState(checkpoint).isOf(Blocks.COBBLESTONE),
                    "a rota a pé mexeu no bloqueio");
        } finally {
            cleanUp(world, colonyId, box);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_circle_sand_ascent", tickLimit = 40)
    public void aMinerBelowTheSurfaceClimbsTheStairForSand(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(3, 50, 3));
        UUID colonyId = UUID.randomUUID();
        MineShaft level = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH, RUN);
        Box box = carve(world, mouth, level);
        Mine mine = VillageColonyMod.MINES.open(colonyId, level);
        BlockPos start = mouth.south(7).east().down(7);
        BlockPos sand = mouth.east(10).down(3);
        VillagerEntity miner = EntityType.VILLAGER.create(world);
        UUID worker = miner.getUuid();
        Task task = VillageColonyMod.TASKS.create(
                colonyId, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION, ResourceType.SAND, 1);
        long time = world.getTimeOfDay();

        try {
            world.setTimeOfDay(4_000);
            world.setBlockState(sand, Blocks.SAND.getDefaultState(), 18);
            world.setBlockState(sand.up(), Blocks.AIR.getDefaultState(), 18);
            world.setBlockState(sand.up(2), Blocks.AIR.getDefaultState(), 18);
            miner.setAiDisabled(true);
            miner.refreshPositionAndAngles(start, 0, 0);
            world.spawnEntity(miner);
            VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, MinecraftTypeAdapter.toColonyPos(mouth)));
            task.reserveFor(worker);
            MinerWork.Job job = new MinerWork.Job(task, sand.up());
            job.target = sand;
            job.approach = sand.up();
            context.assertTrue(MineWalk.open(world, start) && !MineWalk.inside(mine, sand)
                            && sand.getY() > start.getY() && sand.getY() < mouth.getY(),
                    "o teste precisa de um mineiro na escada e um alvo fora dela");

            for (int step = 0; step < RUN && miner.getBlockPos().getY() < mouth.getY(); step++) {
                BlockPos here = miner.getBlockPos();
                MinerSteps.step(world, worker, job, false);
                BlockPos next = WorkTargets.of(worker).orElseThrow();
                context.assertTrue(next.getY() > here.getY() && MineWalk.toward(world, mine, here, next).isPresent(),
                        "para subir de " + here + " o mineiro escolheu uma posição sem passagem na escada: " + next);
                miner.refreshPositionAndAngles(next, 0, 0);
            }
            context.assertTrue(miner.getBlockPos().getY() == mouth.getY() && job.detour == null
                            && task.executor().filter(worker::equals).isPresent(),
                    "o mineiro precisa chegar à boca pela escada com o pedido ainda reservado");
        } finally {
            world.setTimeOfDay(time);
            WorkTargets.clear(worker);
            VillageColonyMod.STORAGES.remove(worker);
            VillageColonyMod.TASKS.remove(task.id());
            miner.discard();
            cleanUp(world, colonyId, box);
        }

        context.complete();
    }

    /** Na descida reta já aberta, o próximo trecho fica à frente e abaixo dele: ele anda, não cava escada nova. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_circle_route", tickLimit = 40)
    public void aMinerOnTheOpenRunWalksInsteadOfDiggingItsOwnWayDown(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(3, 50, 3));
        UUID colonyId = UUID.randomUUID();
        MineShaft level = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH, RUN);
        Box box = carve(world, mouth, level);
        VillagerEntity miner = EntityType.VILLAGER.create(world);
        Task task = VillageColonyMod.TASKS.create(
                colonyId, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 4);

        try {
            VillageColonyMod.MINES.open(colonyId, level);
            BlockPos feet = mouth.south(3).down(3);
            BlockPos leg = mouth.south(4).down(4);
            BlockPos hall = MinecraftTypeAdapter.toBlockPos(level.positionAt(level.armEnd() - 1));

            miner.setAiDisabled(true);
            miner.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 0, 0);
            world.spawnEntity(miner);

            MinerWork.Job job = new MinerWork.Job(task, hall);
            job.target = hall;

            context.assertTrue(!MinerDetours.digTheWayDown(world, miner, job, leg) && job.stepDown == null,
                    "Regra 468: na escadaria circular aberta o mineiro começou uma descida cavada de "
                            + feet.toShortString() + " rumo a " + leg.toShortString());
        } finally {
            miner.discard();
            VillageColonyMod.TASKS.remove(task.id());
            cleanUp(world, colonyId, box);
        }

        context.complete();
    }

    /** Fundo na mina circular: a rocha fora do plano continua travada para o atalho; a do plano, não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_circle_route", tickLimit = 20)
    public void deepInTheCircleMineOnlyThePlanMayBeCut(TestContext context) {
        MineShaft top = MineShaft.opening(new ColonyPos(0, 90, 0), Side.SOUTH, RUN);
        MineShaft second = top.deepened();
        MineShaft third = second.deepened();
        Mine mine = Mine.restore(UUID.randomUUID(), third, 0);
        MineDigLimit limit = MineDigLimit.of(List.of(top, second, third), mine);
        ColonyPos stair = third.positionAt(third.carved() / 2);
        ColonyPos landing = third.deepened().entry();
        ColonyPos offPlan = new ColonyPos(landing.x() + 8, landing.y() + 1, landing.z() + 14);

        context.assertTrue(limit.mayCut(stair), "Regra 468: a escada do terceiro nível é do plano e devia poder sair");
        context.assertTrue(!limit.mayCut(offPlan),
                "ADR-079: a rocha fora do plano, no terceiro nível, ficou livre para o atalho em " + offPlan);

        context.complete();
    }

    /** O pedregulho da fuga ocupa o próximo passo depois do planejamento, com uma galeria livre ao lado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_detour_replan", tickLimit = 40)
    public void anEscapeBlockOnTheDetourDoesNotReleaseTheOrder(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos start = context.getAbsolutePos(new BlockPos(2, 3, 2));
        BlockPos obstruction = start.east();
        BlockPos approach = start.east(4);
        BlockPos ore = approach.east();
        BlockPos chest = start.north();
        Box box = new Box(chest.west().down(), ore.east().south(2).up(2));
        UUID colonyId = UUID.randomUUID();
        Task task = VillageColonyMod.TASKS.create(
                colonyId, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION, ResourceType.RAW_IRON, 1);
        VillagerEntity miner = EntityType.VILLAGER.create(world);
        UUID worker = miner.getUuid();
        long time = world.getTimeOfDay();

        try {
            for (BlockPos at : BlockPos.iterate(box.low(), box.high())) {
                world.setBlockState(at, Blocks.BEDROCK.getDefaultState(), 18);
            }
            for (BlockPos at : BlockPos.iterate(start, ore.south().up())) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }
            world.setBlockState(ore, Blocks.IRON_ORE.getDefaultState(), 18);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState(), 18);
            world.setTimeOfDay(4000);
            miner.setAiDisabled(true);
            miner.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
            miner.refreshPositionAndAngles(start, 0, 0);
            world.spawnEntity(miner);

            task.reserveFor(worker);
            MinerWork.Job job = new MinerWork.Job(task, ore);
            job.target = ore;
            WorkerStorage storage = WorkerStorage.of(worker, MinecraftTypeAdapter.toColonyPos(chest));
            WorkTargets.set(worker, approach, 0);
            context.assertTrue(MinerDetours.tryDetour(world, miner, job, "test detour"), "faltou o desvio inicial");
            context.assertTrue(job.detour.cells().getFirst().equals(MinecraftTypeAdapter.toColonyPos(obstruction)),
                    "o primeiro passo devia passar pela posição que será obstruída");
            MinerDetours.tick(world, miner, job, storage);
            world.setBlockState(obstruction, Blocks.COBBLESTONE.getDefaultState(), 18);

            MinerDetours.tick(world, miner, job, storage);
            context.assertTrue(job.detour != null && task.executor().filter(worker::equals).isPresent(),
                    "o mineiro devolveu o pedido assim que o pedregulho bloqueou o passo");

            for (int tick = 0; tick < 30 && job.detour != null; tick++) {
                MinerDetours.tick(world, miner, job, storage);
                walkRequestedStep(world, miner);
            }
            context.assertTrue(job.detour == null && miner.getBlockPos().equals(approach),
                    "o desvio não alcançou a aproximação pela galeria lateral");
            context.assertTrue(world.getBlockState(obstruction).isOf(Blocks.COBBLESTONE),
                    "o desvio removeu o pedregulho da fuga");

            job.required = 1;
            MinerHands.mine(world, miner, job, storage);
            var inventory = (ChestBlockEntity) world.getBlockEntity(chest);
            context.assertTrue(task.state() == TaskState.COMPLETED && inventory.count(Items.RAW_IRON) == 1,
                    "o pedido preservado ficou sem entrega no baú");

            DetourWalker back = DetourWalker.plan(world, worker, approach, start, start::equals, Set.of(), false)
                    .orElseThrow();
            DetourWalker.Status status = DetourWalker.Status.WALKING;
            for (int tick = 0; tick < 30 && status == DetourWalker.Status.WALKING; tick++) {
                status = back.tick(world, miner, storage.chestPosition());
                walkRequestedStep(world, miner);
            }
            context.assertTrue(status == DetourWalker.Status.DONE && miner.getBlockPos().equals(start),
                    "a galeria lateral não permitiu voltar ao início do desvio");
        } finally {
            world.setTimeOfDay(time);
            WorkTargets.clear(worker);
            miner.discard();
            VillageColonyMod.TASKS.remove(task.id());
            cleanUp(world, colonyId, box);
        }

        context.complete();
    }

    /** Executa só o vizinho livre pedido pelo desvio, sem depender dos tiques da navegação Vanilla. */
    private static void walkRequestedStep(ServerWorld world, VillagerEntity miner) {
        WorkTargets.of(miner.getUuid())
                .filter(at -> miner.getBlockPos().getManhattanDistance(at) == 1)
                .filter(at -> world.getBlockState(at).isAir() && world.getBlockState(at.up()).isAir())
                .ifPresent(at -> miner.refreshPositionAndAngles(at, 0, 0));
    }

    private record Box(BlockPos low, BlockPos high) {
    }

    /** Um bloco de pedra com o primeiro nível aberto: a descida reta, a escadaria e os quatro salões. */
    private static Box carve(ServerWorld world, BlockPos mouth, MineShaft level) {
        int reach = MineStair.OUTER + 1 + 18;
        BlockPos landing = MinecraftTypeAdapter.toBlockPos(level.deepened().entry());
        BlockPos low = new BlockPos(mouth.getX() - reach, landing.getY() - 2, mouth.getZ() - 4);
        BlockPos high = new BlockPos(mouth.getX() + reach, mouth.getY() + 3, mouth.getZ() + RUN + 2 * reach + 1);

        for (BlockPos at : BlockPos.iterate(low, high)) {
            world.setBlockState(at, Blocks.STONE.getDefaultState(), 18);
        }

        MineShaft arm = level;
        for (int side = 0; side < Mine.ARMS; side++) {
            for (int index = 0; index < arm.armEnd(); index++) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(arm.positionAt(index)),
                        Blocks.AIR.getDefaultState(), 18);
            }
            arm = arm.turned();
        }

        for (int height = 0; height < MineShaft.HEADROOM; height++) {
            world.setBlockState(mouth.up(height), Blocks.AIR.getDefaultState(), 18);
        }

        return new Box(low, high);
    }

    private static void cleanUp(ServerWorld world, UUID colonyId, Box box) {
        MineEntrance.forget(colonyId);
        VillageColonyMod.MINES.removeOfColony(colonyId);

        for (BlockPos at : BlockPos.iterate(box.low(), box.high())) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
        }
    }
}
