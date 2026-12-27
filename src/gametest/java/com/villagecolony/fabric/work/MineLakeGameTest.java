package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.VillageFoundation;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Regras 668 a 670 (jogo da 0.4.308): a escadaria circular que encontra um lago seca a água e segue; barrada de vez, a
 * mina fica onde está e cresce para os lados; quem espera a escada trabalha; e ninguém fica preso na mina velha.
 */
public class MineLakeGameTest implements FabricGameTest {

    private static final int RUN = 8;

    /** Os patamares ficam em y 56 e 32, e a escada de agora desce até y 8. */
    private static final int MOUTH_Y = 88;

    private static final int DUG = 30;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_lake", tickLimit = 40)
    public void theDeepStairDriesTheLakeAndGoesOn(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colony = UUID.randomUUID();
        UUID miner = UUID.randomUUID();
        MineShaft top = opening(context, 2_400_000);
        Mine mine = thirdLevel(colony, top);
        MineShaft stair = mine.shaft();
        List<BlockPos> cells = stairCells(stair);
        List<BlockPos> box = stairRock(world, cells, top.deepened());
        List<BlockPos> lake = cells.subList(DUG, DUG + 30);

        try {
            for (BlockPos cell : lake) {
                for (Direction side : Direction.Type.HORIZONTAL) {
                    if (!cells.contains(cell.offset(side))) {
                        world.setBlockState(cell.offset(side), Blocks.WATER.getDefaultState(), 18);
                    }
                }
                world.setBlockState(cell, Blocks.WATER.getDefaultState(), 18);
            }
            order(colony, miner, ResourceType.RAW_IRON);

            Optional<BlockPos> next = Optional.empty();
            for (int pass = 0; pass < 10 && next.isEmpty(); pass++) {
                next = MineDigging.nextTarget(world, miner, colony, BlockPos.ORIGIN);
            }
            context.assertTrue(next.filter(cells::contains).isPresent() && mine.shaft().equals(stair),
                    "Regra 668: a escada devia seguir na mesma descida depois do lago; veio " + next);
            context.assertTrue(lake.stream().allMatch(cell -> world.getFluidState(cell).isEmpty()),
                    "Regra 668: sobrou água no caminho da escada");
            context.assertTrue(mine.helicesTried() == 0, "Regra 668: a escada circular não gira");
        } finally {
            cleanUp(world, colony, box, miner);
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_lake", tickLimit = 40)
    public void theBarredStairKeepsTheMineAndTheMinerDigsAbove(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colony = UUID.randomUUID();
        UUID miner = UUID.randomUUID();
        MineShaft top = opening(context, 2_450_000);
        Mine mine = thirdLevel(colony, top);
        MineShaft stair = mine.shaft();
        List<BlockPos> cells = stairCells(stair);
        List<BlockPos> box = stairRock(world, cells, top.deepened());
        box.addAll(hallRock(world, top));
        // O ferro sai do salão pronto mais perto de y 16 (Regra 693): o do segundo nível, ou o do primeiro.
        List<BlockPos> hall = hallCells(top);
        hall.addAll(hallCells(top.deepened()));

        try {
            cells.subList(DUG, DUG + 90).forEach(
                    cell -> world.setBlockState(cell, Blocks.BEDROCK.getDefaultState(), 18));
            order(colony, miner, ResourceType.RAW_IRON);

            Optional<BlockPos> above = Optional.empty();
            for (int pass = 0; pass < 60; pass++) {
                above = MineDigging.nextTarget(world, miner, colony, BlockPos.ORIGIN);
                if (above.filter(hall::contains).isPresent()) {
                    break;
                }
            }
            context.assertTrue(mine.helicesTried() == 0 && VillageColonyMod.MINES.of(colony)
                            .filter(now -> now == mine && now.shaft().entry().equals(stair.entry())
                                    && now.shaft().descent() == stair.descent()).isPresent(),
                    "Regra 668: a mina barrada fica na mesma boca e na mesma escada; era " + stair + ", ficou "
                            + mine.shaft() + ", giros " + mine.helicesTried());
            context.assertTrue(above.filter(hall::contains).isPresent(),
                    "Regra 668: com a escada barrada, o mineiro devia cavar o salão de cima; veio " + above);
        } finally {
            cleanUp(world, colony, box, miner);
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_lake", tickLimit = 40)
    public void theMinerWhoWaitsForTheStairDigsTheReadyLevels(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colony = UUID.randomUUID();
        UUID digger = UUID.randomUUID();
        UUID waiting = UUID.randomUUID();
        MineShaft top = opening(context, 2_500_000);
        Mine mine = thirdLevel(colony, top);
        List<BlockPos> cells = stairCells(mine.shaft());
        List<BlockPos> box = stairRock(world, cells, top.deepened());
        box.addAll(hallRock(world, top));
        // O ferro sai do salão pronto mais perto de y 16 (Regra 693): o do segundo nível, ou o do primeiro.
        List<BlockPos> hall = hallCells(top);
        hall.addAll(hallCells(top.deepened()));

        try {
            order(colony, digger, ResourceType.RAW_IRON);
            order(colony, waiting, ResourceType.RAW_IRON);
            Optional<BlockPos> first = MineDigging.nextTarget(world, digger, colony, BlockPos.ORIGIN);
            context.assertTrue(first.filter(cells::contains).isPresent(), "o primeiro devia estar na escada: " + first);

            Optional<BlockPos> second = MineDigging.nextTarget(world, waiting, colony, BlockPos.ORIGIN);
            context.assertTrue(second.filter(hall::contains).isPresent(),
                    "Regra 669: quem espera a escada devia cavar o salão pronto de cima; veio " + second);
            context.assertTrue(MineSideWork.whileBarred(world, waiting, colony, mine).filter(hall::contains).isPresent(),
                    "Regra 669: a mesma escolha vale para quem já sabe que o ramal é de outro");
        } finally {
            cleanUp(world, colony, box, digger, waiting);
        }
        context.complete();
    }

    /** O jogo: a rede tinha uns 700 lugares entre o fim da galeria e o degrau, e a busca parava em 256. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_lake_old", tickLimit = 40)
    public void theMinerAtTheEndOfAnOldGalleryFindsTheWayOut(TestContext context) {
        ServerWorld world = context.getWorld();
        MineShaft level = opening(context, 2_550_000);
        UUID colony = UUID.randomUUID();
        Mine old = Mine.restore(colony, level, level.armEnd());
        Set<BlockPos> open = openLevel(world, old);
        BlockPos far = farthest(old);
        VillagerEntity miner = EntityType.VILLAGER.create(world);

        try {
            VillageColonyMod.MINES.restore(old);
            MineEntrance.opened(old.id(), level.entry());
            BlockPos landing = MinecraftTypeAdapter.toBlockPos(level.hallFloor()).up();
            context.assertTrue(MineWalk.toward(world, old, far, landing).isPresent(),
                    "o fim da galeria precisa ter caminho até o salão");
            context.assertTrue(MineWalk.reachable(world, old, far, landing, 8192).size() > 256,
                    "o cenário precisa passar do limite antigo de 256 lugares");
            Mine fresh = MineRelocation.move(world, old, MineShaft.opening(new ColonyPos(
                    level.entry().x() + 400, MOUTH_Y, level.entry().z()), Side.SOUTH, RUN));
            miner.setAiDisabled(true);
            miner.refreshPositionAndAngles(far, 0, 0);
            miner.setOnGround(true);
            world.spawnEntity(miner);

            context.assertTrue(!MineWalk.inside(fresh, far) && MineRelocation.guide(world, miner, colony),
                    "Regra 670: o mineiro no fim da galeria velha ficou sem saída");
            BlockPos next = WorkTargets.of(miner.getUuid()).orElseThrow();
            context.assertTrue(MineWalk.toward(world, old, far, next).isPresent(),
                    "Regra 670: o próximo passo precisa ser um lugar aberto da galeria: " + next.toShortString());
        } finally {
            WorkTargets.clear(miner.getUuid());
            miner.discard();
            MineEntrance.forget(colony);
            VillageColonyMod.MINES.removeOfColony(colony);
            removeLevel(world, open);
        }
        context.complete();
    }

    /** Fora do expediente a tarefa não guia ninguém: sem cama lá embaixo, ele sobe sozinho. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_lake_night", tickLimit = 1000)
    public void theMinerLeavesTheOldMineAtNight(TestContext context) {
        ServerWorld world = context.getWorld();
        MineShaft level = opening(context, 90_000);
        UUID colony = UUID.randomUUID();
        Mine old = Mine.restore(colony, level, level.armEnd());
        BlockPos landing = MinecraftTypeAdapter.toBlockPos(level.hallFloor()).up();
        Set<BlockPos> chunks = new LinkedHashSet<>();
        BlockPos.iterate(-2, 0, -2, 2, 0, 2).forEach(at -> chunks.add(at.add(landing.getX() >> 4, 0, landing.getZ() >> 4)));
        chunks.forEach(at -> world.setChunkForced(at.getX(), at.getZ(), true));
        Set<BlockPos> open = openLevel(world, old);
        long time = world.getTimeOfDay();
        world.setTimeOfDay(14_000);
        VillageColonyMod.MINES.restore(old);
        MineEntrance.opened(old.id(), level.entry());
        MineRelocation.move(world, old, MineShaft.opening(new ColonyPos(
                level.entry().x() + 400, MOUTH_Y, level.entry().z()), Side.SOUTH, RUN));
        VillagerEntity miner = EntityType.VILLAGER.create(world);
        miner.refreshPositionAndAngles(landing, 0, 0);
        miner.setPersistent();
        world.spawnEntity(miner);
        VillageColonyMod.WORKERS.register(miner.getUuid(), colony).assign(ProfessionType.MINER);
        Runnable cleanup = () -> {
            miner.discard();
            VillageColonyMod.WORKERS.remove(miner.getUuid());
            MineEntrance.forget(colony);
            VillageColonyMod.MINES.removeOfColony(colony);
            world.setTimeOfDay(time);
            removeLevel(world, open);
            chunks.forEach(at -> world.setChunkForced(at.getX(), at.getZ(), false));
        };
        boolean[] done = {false};
        context.runAtEveryTick(() -> {
            if (done[0]) {
                return;
            }
            world.setTimeOfDay(14_000);
            MineRelocation.climbAtRest(world, colony);
            boolean up = miner.getBlockY() >= landing.getY() + 8;
            if (up || context.getTick() > 900) {
                done[0] = true;
                String where = miner.getBlockPos().subtract(landing).toShortString();
                cleanup.run();
                context.assertTrue(up, "Regra 670: à noite, o mineiro não subiu a escada da mina velha; andou " + where);
                context.complete();
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_lake_bed", tickLimit = 40)
    public void theOldBunkerBedIsLeftBehindWhenTheMineMoves(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(2, 8, 2));
        BlockPos far = base.add(8, 8, MineBunker.Plan.ROOM_V1.lastRow + 2);
        MineBunker bunker = new MineBunker(MinecraftTypeAdapter.toColonyPos(base.add(4, 1, 0)), Side.SOUTH);
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(base);
        UUID colony = fixture.colony().id();
        VillagerEntity miner = EntityType.VILLAGER.create(world);
        Mine old = VillageColonyMod.MINES.open(colony,
                MineShaft.from(MinecraftTypeAdapter.toColonyPos(base.west(48)), Side.SOUTH));
        fill(world, base.add(-1, -1, -1), far, Blocks.STONE);

        try {
            context.assertTrue(MineBunkers.open(world, bunker), "o bunker precisa abrir na rocha");
            MineBunkers.placeBed(world, bunker, 0);
            old.graph().recordBunker(bunker);
            BlockPos foot = MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(0));
            BlockPos head = MinecraftTypeAdapter.toBlockPos(bunker.bedHead(0));
            miner.setAiDisabled(true);
            miner.refreshPositionAndAngles(base.up(12), 0, 0);
            world.spawnEntity(miner);
            fixture.owning(miner.getUuid());
            VillageColonyMod.WORKERS.register(miner.getUuid(), colony).assign(ProfessionType.MINER);
            VillageFoundation.giveHome(world, miner, foot);
            context.assertTrue(BedChoice.homeOf(world, miner).filter(head::equals).isPresent(), "a cama devia ser dele");

            MineRelocation.move(world, old, MineShaft.opening(
                    MinecraftTypeAdapter.toColonyPos(base.west(190)), Side.SOUTH));

            context.assertTrue(BedChoice.homeOf(world, miner).isEmpty(),
                    "Regra 670: o mineiro seguiu com a cama da mina velha");
            context.assertTrue(world.getPointOfInterestStorage().getFreeTickets(head) == 0,
                    "Regra 670: a cama do bunker velho ficou livre para a vila");
        } finally {
            miner.discard();
            MineEntrance.forget(colony);
            VillageColonyMod.MINES.removeOfColony(colony);
            fixture.cleanUp();
            fill(world, base.add(-1, -1, -1), far, Blocks.AIR);
        }
        context.complete();
    }

    private static MineShaft opening(TestContext context, int away) {
        BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 3));
        return MineShaft.opening(new ColonyPos(at.getX() + away, MOUTH_Y, at.getZ() + away), Side.SOUTH, RUN);
    }

    /** Dois níveis prontos em cima e a escada do terceiro com os primeiros degraus cavados: já não é o topo. */
    private static Mine thirdLevel(UUID colony, MineShaft top) {
        MineShaft second = top.deepened();
        Mine mine = Mine.restore(colony, second.deepened(), DUG);
        mine.graph().recordStage(top);
        mine.graph().recordStage(second);
        VillageColonyMod.MINES.restore(mine);
        return mine;
    }

    private static List<BlockPos> stairCells(MineShaft stair) {
        List<BlockPos> cells = new ArrayList<>();
        for (int index = 0; index < stair.carved(); index++) {
            cells.add(MinecraftTypeAdapter.toBlockPos(stair.positionAt(index)));
        }
        return cells;
    }

    private static List<BlockPos> stairRock(ServerWorld world, List<BlockPos> cells, MineShaft above) {
        List<BlockPos> box = around(cells, 3, 4);
        box.forEach(at -> world.setBlockState(at, Blocks.STONE.getDefaultState(), 18));
        cells.subList(0, DUG).forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
        openStair(world, box, above);
        return box;
    }

    private static List<BlockPos> hallCells(MineShaft arm) {
        List<BlockPos> hall = new ArrayList<>();
        for (int index = arm.shared(); index < arm.armEnd(); index++) {
            hall.add(MinecraftTypeAdapter.toBlockPos(arm.positionAt(index)));
        }
        return hall;
    }

    /** O salão deste ramal fechado em pedra, com o patamar em frente aberto. */
    private static List<BlockPos> hallRock(ServerWorld world, MineShaft arm) {
        List<BlockPos> box = around(hallCells(arm), 4, 12);
        box.forEach(at -> world.setBlockState(at, Blocks.STONE.getDefaultState(), 18));
        openStair(world, box, arm);
        openStair(world, box, arm.deepened());
        return box;
    }

    /** A escada de um nível pronto continua aberta onde a caixa de pedra a cobriu. */
    private static void openStair(ServerWorld world, List<BlockPos> box, MineShaft stage) {
        Set<BlockPos> inBox = new HashSet<>(box);
        for (int index = 0; index < stage.shared(); index++) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(stage.positionAt(index));
            if (inBox.contains(at)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }
        }
    }

    private static List<BlockPos> around(List<BlockPos> cells, int margin, int above) {
        BlockPos low = cells.getFirst();
        BlockPos high = low;
        for (BlockPos at : cells) {
            low = BlockPos.min(low, at);
            high = BlockPos.max(high, at);
        }
        List<BlockPos> box = new ArrayList<>();
        BlockPos.iterate(low.add(-margin, -2, -margin), high.add(margin, above, margin))
                .forEach(at -> box.add(at.toImmutable()));
        return box;
    }

    /** O nível inteiro aberto: a escadaria, os quatro salões e a rede das paredes do primeiro. */
    private static Set<BlockPos> openLevel(ServerWorld world, Mine mine) {
        Set<BlockPos> open = new LinkedHashSet<>();
        MineShaft arm = mine.shaft();
        for (int side = 0; side < Mine.ARMS; side++, arm = arm.turned()) {
            for (int index = 0; index < arm.armEnd(); index++) {
                open.add(MinecraftTypeAdapter.toBlockPos(arm.positionAt(index)));
            }
        }
        for (MineRound round : network(mine)) {
            for (MineRound.Gallery gallery : round.galleries()) {
                for (int row = 1; row <= gallery.length(); row++) {
                    for (int lane = -1; lane <= 1; lane++) {
                        for (int height = 0; height < MineShaft.HEADROOM; height++) {
                            open.add(MinecraftTypeAdapter.toBlockPos(gallery.cell(round.feet(), row, lane, height)));
                        }
                    }
                }
            }
        }
        shellOf(open).forEach(at -> world.setBlockState(at, Blocks.STONE.getDefaultState(), 18));
        open.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
        return open;
    }

    /** Piso, paredes e teto do que está aberto: solto no ar, o mineiro caía da escada. */
    private static Set<BlockPos> shellOf(Set<BlockPos> open) {
        Set<BlockPos> shell = new LinkedHashSet<>();
        for (BlockPos cell : open) {
            for (Direction side : Direction.values()) {
                if (!open.contains(cell.offset(side))) {
                    shell.add(cell.offset(side));
                }
            }
        }
        return shell;
    }

    private static void removeLevel(ServerWorld world, Set<BlockPos> open) {
        shellOf(open).forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
    }

    private static List<MineRound> network(Mine mine) {
        ColonyPos floor = mine.shaft().hallFloor();
        Side out = mine.shaft().gallery();
        return MineRounds.piecesFrom(mine, MineRounds.atWall(new ColonyPos(floor.x(), floor.y() + 1, floor.z()), out), out);
    }

    private static BlockPos farthest(Mine mine) {
        MineRound last = network(mine).stream().filter(round -> !round.galleries().isEmpty())
                .reduce((before, after) -> after).orElseThrow();
        MineRound.Gallery gallery = last.galleries().getLast();
        return MinecraftTypeAdapter.toBlockPos(gallery.cell(last.feet(), gallery.length(), 0, 0));
    }

    private static void order(UUID colony, UUID worker, ResourceType wanted) {
        Task task = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION, wanted, 4);
        task.reserveFor(worker);
        MinerWork.JOBS.put(worker, new MinerWork.Job(task, BlockPos.ORIGIN));
    }

    private static void cleanUp(ServerWorld world, UUID colony, List<BlockPos> box, UUID... workers) {
        for (UUID worker : workers) {
            MinerWork.Job job = MinerWork.JOBS.remove(worker);
            if (job != null) {
                VillageColonyMod.TASKS.remove(job.task.id());
            }
        }
        MineEntrance.forget(colony);
        VillageColonyMod.MINES.removeOfColony(colony);
        box.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
    }

    private static void fill(ServerWorld world, BlockPos from, BlockPos to, Block block) {
        BlockPos.iterate(from, to).forEach(at -> world.setBlockState(at, block.getDefaultState()));
    }
}
