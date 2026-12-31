package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * Regra 498 (autor, jogo da 0.4.244: "foi visto troncos de árvores soltos não cortados"; no mundo salvo, 12 toras de selva
 * no ar, sem folha, com as 3 de baixo cortadas): a árvore cortada pela metade não fica, e o tronco que sobrou no ar cai.
 */
public class LeftTrunksGameTest implements FabricGameTest {

    private static final int SIZE = 16;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "left_trunks_idle", tickLimit = 1200)
    public void theIdleLumberjackFellsTheTrunkLeftInTheAir(TestContext context) {
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_900_000, 0, 2_850_000);

        platform(context.getWorld(), origin, true);
        // O pedaço forçado só enxerga o aldeão quando o rastreio dele liga, fora do tique do servidor: espera-se por isso,
        // e não por um número de tiques, que a máquina rápida gasta antes. O fim de outro lote solta os pedaços forçados
        // do mundo, e por isso cada tentativa os força de novo.
        context.createTimedTaskRunner()
                .createAndAdd(() -> {
                    hold(context.getWorld(), origin);
                    context.assertTrue(context.getWorld().shouldTickEntity(origin.add(11, 1, 10)),
                            "o pedaço do cenário não passou a rastrear o aldeão");
                })
                .createAndAddReported(() -> fellsTheHangingTrunk(context, origin))
                .completeIfSuccessful();
    }

    private static void fellsTheHangingTrunk(TestContext context, BlockPos origin) {
        ServerWorld world = context.getWorld();
        BlockPos ground = origin.add(10, 0, 10);
        BlockPos hanging = ground.up(4);
        // Doze toras de pé, com um bloco de obra encostado: é construção, e fica.
        BlockPos beam = origin.add(3, 4, 10);

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(8, 1, 8));
        Colony colony = fixture.colony();
        Worker worker = fixture.emptyHandedWorker(context, ProfessionType.LUMBERJACK, new BlockPos(1, 2, 1));
        BlockPos chest = origin.add(1, 1, 1);
        long clock = world.getTimeOfDay();

        try {
            colony.restoreBounds(new VillageBounds(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + SIZE,
                    origin.getY() + 20, origin.getZ() + SIZE));
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            VillageColonyMod.STORAGES.register(WorkerStorage.of(worker.villagerId(), MinecraftTypeAdapter.toColonyPos(chest)));

            for (int y = 0; y < 12; y++) {
                world.setBlockState(hanging.up(y), Blocks.JUNGLE_LOG.getDefaultState(), 18);
                world.setBlockState(beam.up(y), Blocks.JUNGLE_LOG.getDefaultState(), 18);
            }
            world.setBlockState(beam.up(11).north(), Blocks.OAK_PLANKS.getDefaultState(), 18);

            context.assertTrue(TreeHarvester.plan(world, beam).isEmpty(), "a viga encostada numa obra virou árvore");

            VillagerEntity lumberjack = (VillagerEntity) world.getEntity(worker.villagerId());

            if (lumberjack == null) {
                throw new AssertionError("o lenhador do teste não existe");
            }

            lumberjack.setAiDisabled(true);
            lumberjack.refreshPositionAndAngles(ground.add(1, 1, 0), 0, 0);
            world.setTimeOfDay(Math.floorDiv(clock, 24_000L) * 24_000L + 3_000L);
            IdleHelps.idleSince(lumberjack.getUuid(), world.getTime() - IdleHelps.HELP_AFTER_IDLE);
            IdleHelps.lumberjackInTheGrove(world, colony);

            context.assertFalse(world.getBlockState(hanging).isIn(BlockTags.LOGS)
                    || world.getBlockState(hanging.up(11)).isIn(BlockTags.LOGS), "Regra 498: o tronco ficou pendurado no ar");
            context.assertTrue(ChestWithdrawer.countIn(world, MinecraftTypeAdapter.toColonyPos(chest), Items.JUNGLE_LOG) == 12,
                    "as 12 toras não foram para o baú do lenhador");
            context.assertTrue(world.getBlockState(beam.up(5)).isOf(Blocks.JUNGLE_LOG), "o lenhador desfez a viga da obra");
        } finally {
            world.setTimeOfDay(clock);
            world.removeBlock(chest, false);
            fixture.cleanUp();
            platform(world, origin, false);
        }
    }

    /**
     * Regra 801 (jogo da 0.4.347: com 573 toras no baú, o lenhador ficou 41% do expediente parado, e os outros ofícios cortaram
     * 217 folhas do próprio caminho): sem tronco pendurado, ele poda a folha natural baixa em cima da rua.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "left_trunks_branches", tickLimit = 1200)
    public void theIdleLumberjackPrunesTheLowBranchesOverTheStreet(TestContext context) {
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_900_000, 0, 2_850_300);

        platform(context.getWorld(), origin, true);
        context.createTimedTaskRunner()
                .createAndAdd(() -> {
                    hold(context.getWorld(), origin);
                    context.assertTrue(context.getWorld().shouldTickEntity(origin.add(11, 1, 10)),
                            "o pedaço do cenário não passou a rastrear o aldeão");
                })
                .createAndAddReported(() -> prunesTheStreet(context, origin))
                .completeIfSuccessful();
    }

    private static void prunesTheStreet(TestContext context, BlockPos origin) {
        ServerWorld world = context.getWorld();
        BlockPos street = origin.add(10, 0, 10);
        BlockPos low = street.up(2);
        BlockPos high = street.up(6);
        BlockPos planted = street.east().up(2);
        BlockPos garden = street.south(3).up(2);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(8, 1, 8));
        Colony colony = fixture.colony();
        Worker worker = fixture.emptyHandedWorker(context, ProfessionType.LUMBERJACK, new BlockPos(1, 2, 1));
        long clock = world.getTimeOfDay();
        net.minecraft.block.BlockState leaf = Blocks.OAK_LEAVES.getDefaultState();

        try {
            colony.restoreBounds(new VillageBounds(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + SIZE,
                    origin.getY() + 20, origin.getZ() + SIZE));
            world.setBlockState(street, Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(street.east(), Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(low, leaf, 18);
            world.setBlockState(high, leaf, 18);
            world.setBlockState(garden, leaf, 18);
            world.setBlockState(planted, leaf.with(net.minecraft.block.LeavesBlock.PERSISTENT, true), 18);
            com.villagecolony.fabric.integration.RoadIndexSeed.seed(colony.id(), MinecraftTypeAdapter.toColonyPos(street), List.of(
                    com.villagecolony.core.construction.model.ColonyRoads.column(street.getX(), street.getZ()),
                    com.villagecolony.core.construction.model.ColonyRoads.column(street.getX() + 1, street.getZ())));

            VillagerEntity lumberjack = (VillagerEntity) world.getEntity(worker.villagerId());

            if (lumberjack == null) {
                throw new AssertionError("o lenhador do teste não existe");
            }

            lumberjack.setAiDisabled(true);
            lumberjack.refreshPositionAndAngles(street.add(-1, 1, 0), 0, 0);
            world.setTimeOfDay(Math.floorDiv(clock, 24_000L) * 24_000L + 3_000L);
            IdleHelps.idleSince(lumberjack.getUuid(), world.getTime() - IdleHelps.HELP_AFTER_IDLE);
            IdleHelps.lumberjackInTheGrove(world, colony);

            context.assertTrue(world.isAir(low), "Regra 801: a folha a dois blocos do chão da rua ficou");
            context.assertTrue(world.getBlockState(high).isIn(BlockTags.LEAVES), "Regra 801: ele podou a copa alta, que não atrapalha");
            context.assertTrue(world.getBlockState(garden).isIn(BlockTags.LEAVES), "Regra 801: ele podou fora da rua");
            context.assertTrue(world.getBlockState(planted).isIn(BlockTags.LEAVES), "Regra 197: ele podou a folha posta à mão");
        } finally {
            world.setTimeOfDay(clock);
            IdleHelps.clearAll();
            com.villagecolony.fabric.integration.RoadIndexSeed.clear(colony.id());
            fixture.cleanUp();
            platform(world, origin, false);
        }
    }

    /** A tarefa que fecha fora do tique do lenhador também termina a árvore que ele começou. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "left_trunks", tickLimit = 20)
    public void aTaskCancelledMidTreeStillFellsTheRest(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_900_000, 0, 2_850_100);
        BlockPos tree = origin.add(10, 1, 10);

        platform(world, origin, true);

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(8, 1, 8));
        Worker worker = fixture.emptyHandedWorker(context, ProfessionType.LUMBERJACK, new BlockPos(1, 2, 1));
        Task task = VillageColonyMod.TASKS.create(fixture.colony().id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG, 64);

        try {
            for (int y = 0; y < 6; y++) {
                world.setBlockState(tree.up(y), Blocks.OAK_LOG.getDefaultState(), 18);
            }

            LumberjackWork.Job job = new LumberjackWork.Job(task, tree);

            job.plan = TreeHarvester.plan(world, tree);
            TreeHarvester.breakOne(world, job.plan, job.currentBlock());
            job.index = 1;
            LumberjackWork.JOBS.put(worker.villagerId(), job);
            task.cancel();
            LumberjackWork.run(world, fixture.colony());

            for (int y = 0; y < 6; y++) {
                context.assertFalse(world.getBlockState(tree.up(y)).isIn(BlockTags.LOGS),
                        "Regra 498: a tarefa fechou e a árvore ficou pela metade, com tora a " + y + " da base");
            }
        } finally {
            LumberjackWork.JOBS.remove(worker.villagerId());
            VillageColonyMod.TASKS.remove(task.id());
            fixture.cleanUp();
            platform(world, origin, false);
        }

        context.complete();
    }

    /** Regra 553: o tronco pelado longe do centro, com relva encostada no pé, aparece já na primeira olhada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "left_trunks", tickLimit = 20)
    public void theBareTrunkAtTheEdgeIsFoundAtOnce(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_900_000, 0, 2_850_200);
        BlockPos trunk = origin.add(12, 1, 12);
        // O centro da vila fica a 40 blocos dali: mais de mil colunas antes dele na varredura em anéis.
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(-28, 1, -28));

        platform(world, origin, true);

        try {
            fixture.colony().restoreBounds(new VillageBounds(origin.getX() - 72, origin.getY(), origin.getZ() - 72,
                    origin.getX() + SIZE, origin.getY() + 20, origin.getZ() + SIZE));

            for (int y = 0; y < 7; y++) {
                world.setBlockState(trunk.up(y), Blocks.SPRUCE_LOG.getDefaultState(), 18);
            }
            world.setBlockState(trunk.east(), Blocks.GRASS_BLOCK.getDefaultState(), 18);

            context.assertTrue(LeftTrunks.find(world, fixture.colony()).filter(trunk::equals).isPresent(),
                    "Regra 553: o tronco sem copa ficou para outra passada, ou a relva do lado o salvou");

            // Regra 828: depois da primeira olhada só a coluna mudada é lida, e a sobra nova aparece do mesmo jeito.
            for (int y = 0; y < 7; y++) {
                world.setBlockState(trunk.up(y), Blocks.AIR.getDefaultState(), 18);
            }
            context.assertTrue(LeftTrunks.find(world, fixture.colony()).isEmpty(), "Regra 828: o tronco cortado continuou na conta");

            BlockPos later = trunk.add(-6, 0, -6);
            for (int y = 0; y < 7; y++) {
                world.setBlockState(later.up(y), Blocks.SPRUCE_LOG.getDefaultState(), 18);
            }
            context.assertTrue(LeftTrunks.find(world, fixture.colony()).filter(later::equals).isPresent(),
                    "Regra 828: o tronco que apareceu depois da primeira olhada não foi visto");
        } finally {
            fixture.cleanUp();
            platform(world, origin, false);
        }

        context.complete();
    }

    /**
     * Regra 594 (autor 23-12, jogo da 0.4.295: "lenhador corta tronco isolado sem copa"): a árvore com copa ao lado do centro
     * não é sobra, e o tronco sem copa longe é o escolhido.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "left_trunks", tickLimit = 20)
    public void theTreeWithACanopyIsNotALeftover(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_900_000, 0, 2_850_300);
        BlockPos tree = origin.add(4, 1, 4);
        BlockPos bare = origin.add(13, 1, 13);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(2, 1, 2));
        net.minecraft.block.BlockState leaf = Blocks.SPRUCE_LEAVES.getDefaultState()
                .with(net.minecraft.block.LeavesBlock.DISTANCE, 1);

        platform(world, origin, true);

        try {
            fixture.colony().restoreBounds(new VillageBounds(origin.getX(), origin.getY(), origin.getZ(),
                    origin.getX() + SIZE, origin.getY() + 20, origin.getZ() + SIZE));

            for (int y = 0; y < 7; y++) {
                world.setBlockState(tree.up(y), Blocks.SPRUCE_LOG.getDefaultState(), 18);
                world.setBlockState(bare.up(y), Blocks.SPRUCE_LOG.getDefaultState(), 18);
            }
            for (net.minecraft.util.math.Direction side : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                world.setBlockState(tree.up(5).offset(side), leaf, 18);
                world.setBlockState(tree.up(6).offset(side), leaf, 18);
            }
            world.setBlockState(tree.up(7), leaf, 18);
            com.villagecolony.fabric.integration.VillageTrees.rememberTree(fixture.colony().id(), tree);

            context.assertFalse(TreeHarvester.isLeftover(world, tree), "Regra 594: a árvore com copa virou sobra");
            context.assertFalse(TreeHarvester.plan(world, tree).isEmpty(), "a árvore com copa deixou de ser árvore");
            context.assertTrue(LeftTrunks.find(world, fixture.colony()).filter(bare::equals).isPresent(),
                    "Regra 594: o lenhador sem tarefa não foi ao tronco sem copa");
        } finally {
            fixture.cleanUp();
            platform(world, origin, false);
        }

        context.complete();
    }

    /** Regra 595: o lenhador que não chega mais perto do tronco em 20 s o larga e segue para outra coisa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "left_trunks", tickLimit = 20)
    public void theTrunkHeCannotGetCloserToIsDropped(TestContext context) {
        IdleHelps.Approach approach = new IdleHelps.Approach();

        for (int walked = 0; walked < IdleHelps.TRUNK_STALL_AFTER; walked += 10) {
            context.assertFalse(approach.stalled(400 - walked, 10), "Regra 595: largou o tronco enquanto chegava mais perto");
        }

        boolean dropped = false;

        for (int stuck = 0; stuck <= IdleHelps.TRUNK_STALL_AFTER; stuck += 10) {
            dropped |= approach.stalled(9_000, 10);
        }

        context.assertTrue(dropped, "Regra 595: o tronco sem caminho segurou o lenhador");
        context.complete();
    }

    /** Força e carrega os pedaços do cenário. */
    private static void hold(ServerWorld world, BlockPos origin) {
        for (int cx = (origin.getX() >> 4) - 1; cx <= ((origin.getX() + SIZE) >> 4) + 1; cx++) {
            for (int cz = (origin.getZ() >> 4) - 1; cz <= ((origin.getZ() + SIZE) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, true);
                world.getChunk(cx, cz);
            }
        }
    }

    /** O chão do cenário, com o pedaço carregado; ou o cenário de volta a ar. */
    private static void platform(ServerWorld world, BlockPos origin, boolean build) {
        hold(world, origin);

        for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 17, SIZE))) {
            world.setBlockState(at, build && at.getY() == origin.getY() ? Blocks.GRASS_BLOCK.getDefaultState()
                    : Blocks.AIR.getDefaultState(), 18);
        }

        if (!build) {
            for (int cx = (origin.getX() >> 4) - 1; cx <= ((origin.getX() + SIZE) >> 4) + 1; cx++) {
                for (int cz = (origin.getZ() >> 4) - 1; cz <= ((origin.getZ() + SIZE) >> 4) + 1; cz++) {
                    world.setChunkForced(cx, cz, false);
                }
            }
        }
    }
}
