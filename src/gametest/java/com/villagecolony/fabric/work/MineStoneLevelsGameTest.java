package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Regras 564 a 566 (jogo da 0.4.276): o pedregulho sai dos níveis de rocha comum, quem saiu da mina debaixo da terra
 * volta a ela pela caverna, e o teto do salão fecha onde a mina cruzou uma fenda.
 */
public class MineStoneLevelsGameTest implements FabricGameTest {

    private static final int RUN = 8;

    /** A boca em y 40: o primeiro patamar fica em y 8 e o nível de agora, em y -16. */
    private static final int MOUTH_Y = 40;

    private static MineShaft topLevel(TestContext context) {
        BlockPos mouth = context.getAbsolutePos(new BlockPos(3, 2, 3));
        return MineShaft.opening(new ColonyPos(mouth.getX(), MOUTH_Y, mouth.getZ()), Side.SOUTH, RUN);
    }

    private static Mine deepMine(UUID colonyId, MineShaft top) {
        Mine mine = Mine.restore(colonyId, top.deepened(), 0);
        mine.graph().recordStage(top);
        VillageColonyMod.MINES.restore(mine);
        return mine;
    }

    private static MinerWork.Job order(UUID colonyId, UUID worker, ResourceType wanted) {
        Task task = VillageColonyMod.TASKS.create(
                colonyId, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION, wanted, 4);
        task.reserveFor(worker);
        MinerWork.Job job = new MinerWork.Job(task, BlockPos.ORIGIN);
        MinerWork.JOBS.put(worker, job);
        return job;
    }

    /** Uma caixa de pedra com a passagem e o salão deste ramal fechados e o patamar em frente aberto. */
    private static List<BlockPos> rock(ServerWorld world, MineShaft arm, boolean openHall) {
        List<BlockPos> hall = new ArrayList<>();
        for (int index = arm.shared(); index < arm.armEnd(); index++) {
            hall.add(MinecraftTypeAdapter.toBlockPos(arm.positionAt(index)));
        }
        List<BlockPos> box = boxOf(hall, 4);
        for (BlockPos at : box) {
            world.setBlockState(at, Blocks.STONE.getDefaultState(), 18);
        }
        for (int index = 0; index < arm.shared(); index++) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(arm.positionAt(index));
            if (box.contains(at)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }
        }
        if (openHall) {
            hall.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
        }
        return box;
    }

    private static List<BlockPos> boxOf(List<BlockPos> cells, int margin) {
        BlockPos low = cells.getFirst();
        BlockPos high = low;
        for (BlockPos at : cells) {
            low = BlockPos.min(low, at);
            high = BlockPos.max(high, at);
        }
        List<BlockPos> box = new ArrayList<>();
        for (BlockPos at : BlockPos.iterate(low.add(-margin, -2, -margin), high.add(margin, 12, margin))) {
            box.add(at.toImmutable());
        }
        return box;
    }

    private static void cleanUp(ServerWorld world, UUID colonyId, List<BlockPos> box, UUID... workers) {
        for (UUID worker : workers) {
            MinerWork.Job job = MinerWork.JOBS.remove(worker);
            if (job != null) {
                VillageColonyMod.TASKS.remove(job.task.id());
            }
        }
        MineEntrance.forget(colonyId);
        VillageColonyMod.MINES.removeOfColony(colonyId);
        box.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
    }

    /** Regra 564: com a mina na ardósia, o pedregulho vem do salão de cima, e o minério continua no fundo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stone_levels", tickLimit = 40)
    public void cobblestoneComesFromTheStoneLevelsAndOreStaysDeep(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        UUID mason = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID smelter = UUID.randomUUID();
        MineShaft top = topLevel(context);
        Mine mine = deepMine(colonyId, top);
        List<BlockPos> box = new ArrayList<>(rock(world, top, false));

        try {
            order(colonyId, mason, ResourceType.COBBLESTONE);
            order(colonyId, second, ResourceType.COBBLESTONE);
            order(colonyId, smelter, ResourceType.RAW_IRON);
            BlockPos first = MinecraftTypeAdapter.toBlockPos(top.positionAt(top.shared()));

            // A escada é de outro mineiro (Regra 692): o pedido de pedregulho sobe ao nível de cima.
            context.assertTrue(MineClaims.claimArm(mine.id(), smelter, 1).isPresent(), "a escada devia estar livre");
            Optional<BlockPos> stone = MineDigging.nextTarget(world, mason, colonyId, BlockPos.ORIGIN);
            context.assertTrue(stone.filter(at -> at.getY() >= 8 && at.isWithinDistance(first, 3)).isPresent(),
                    "Regra 564: o pedido de pedregulho devia sair do salão de rocha comum em " + first.toShortString()
                            + "; veio " + stone);
            context.assertTrue(MineWalk.inside(mine, stone.orElseThrow()) && MineFlooding.isPassage(stone.get()),
                    "Regra 564: o salão de cima é mina: caminho e casca valem nele");
            context.assertTrue(MineStoneLevels.next(world, mine, second).filter(at -> at.isWithinDistance(first, 12)).isEmpty(),
                    "Regra 564: o salão é de um mineiro por vez");
            context.assertTrue(MineStoneLevels.next(world, mine, smelter).isEmpty(),
                    "Regra 564: o pedido de minério fica no nível de agora");
        } finally {
            cleanUp(world, colonyId, box, mason, second, smelter);
        }
        context.complete();
    }

    /** Regra 776: o salão em que não se achou pedra não é relido a cada busca; depois do descanso ele volta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stone_levels", tickLimit = 40)
    public void theHallWithoutStoneRestsBeforeTheNextReading(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        UUID worker = UUID.randomUUID();
        MineShaft top = topLevel(context);
        Mine mine = deepMine(colonyId, top);
        // Os outros três salões ficam no ar: outra mina de teste pode ter deixado pedra neles.
        MineShaft arm = top;
        for (int side = 0; side < Mine.ARMS; side++, arm = arm.turned()) {
            List<BlockPos> hall = new ArrayList<>();
            for (int index = arm.shared(); index < arm.armEnd(); index++) {
                hall.add(MinecraftTypeAdapter.toBlockPos(arm.positionAt(index)));
            }
            boxOf(hall, 1).forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
        }
        List<BlockPos> box = rock(world, top, true);
        // Em volta do salão aberto, só rocha que não se cava: nem ele nem as peças da rede dele têm pedra.
        box.stream().filter(at -> world.getBlockState(at).isOf(Blocks.STONE))
                .forEach(at -> world.setBlockState(at, Blocks.BEDROCK.getDefaultState(), 18));

        try {
            order(colonyId, worker, ResourceType.COBBLESTONE);
            context.assertTrue(MineStoneLevels.rooms(world, mine, worker, List.of(top)).isEmpty(), "o salão aberto não tem pedra");

            rock(world, top, false);
            context.assertTrue(MineStoneLevels.rooms(world, mine, worker, List.of(top)).isEmpty(),
                    "Regra 776: o salão que acabou de ser lido foi lido de novo na busca seguinte");
            context.assertTrue(MineStoneLevels.rooms(world, deepMine(colonyId, top), worker, List.of(top)).isPresent(),
                    "a pedra posta de volta é cavável: só o descanso a segura");

            long until = 10_000;
            context.assertTrue(MineStoneLevels.rests(until, until - 1) && MineStoneLevels.rests(until, until - MineStoneLevels.REST_TICKS),
                    "Regra 776: o descanso vale até o fim do prazo");
            context.assertFalse(MineStoneLevels.rests(until, until), "acabado o prazo, o salão volta à busca");
            context.assertFalse(MineStoneLevels.rests(until, 5), "o relógio que voltou não segura o salão");
        } finally {
            cleanUp(world, colonyId, box, worker);
        }
        context.complete();
    }

    /** Regra 564: do fundo, o mineiro sobe a escadaria até a pedra do nível de cima, em vez de ficar sem trecho. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stone_levels", tickLimit = 40)
    public void theMinerClimbsTheStairToTheStoneLevel(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        MineShaft top = topLevel(context);
        Mine mine = deepMine(colonyId, top);
        List<BlockPos> stair = new ArrayList<>();
        for (int index = 0; index < top.deepened().carved(); index++) {
            stair.add(MinecraftTypeAdapter.toBlockPos(top.deepened().positionAt(index)));
        }
        List<BlockPos> box = boxOf(stair, 2);
        box.forEach(at -> world.setBlockState(at, Blocks.STONE.getDefaultState(), 18));
        stair.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
        VillagerEntity miner = EntityType.VILLAGER.create(world);
        UUID worker = miner.getUuid();
        BlockPos quarry = MinecraftTypeAdapter.toBlockPos(top.deepened().entry()).add(70, -30, 0);

        try {
            MinerWork.Job job = order(colonyId, worker, ResourceType.COBBLESTONE);
            job.target = MinecraftTypeAdapter.toBlockPos(top.positionAt(top.armEnd() - 1));
            job.approach = job.target;
            BlockPos start = mine.graph().stairWaypoints(top.deepened()).stream().map(MinecraftTypeAdapter::toBlockPos)
                    .map(BlockPos::up).filter(at -> at.getY() < 0 && MineWalk.open(world, at)).findFirst().orElseThrow();
            miner.setAiDisabled(true);
            miner.refreshPositionAndAngles(start, 0, 0);
            world.spawnEntity(miner);

            context.assertTrue(MineWalk.followAscent(world, miner, job),
                    "Regra 564: de " + start.toShortString() + " o mineiro não subiu rumo a " + job.target.toShortString());
            BlockPos next = com.villagecolony.fabric.brain.WorkTargets.of(worker).orElseThrow();
            context.assertTrue(next.getY() > start.getY() && MineWalk.toward(world, mine, start, next).isPresent(),
                    "Regra 564: o trecho da subida devia ser alcançável: " + next.toShortString());

            // Regra 780: a pedreira da superfície fica fora da mina e mais baixa que ele. Também se sobe para ela.
            job.target = quarry;
            job.approach = quarry.up();
            world.setBlockState(quarry, Blocks.SANDSTONE.getDefaultState(), 18);
            com.villagecolony.fabric.brain.WorkTargets.clear(worker);
            context.assertTrue(MineWalk.followAscent(world, miner, job)
                            && com.villagecolony.fabric.brain.WorkTargets.of(worker).orElseThrow().getY() > start.getY(),
                    "Regra 780: com o alvo na superfície em " + quarry.toShortString() + ", ele não subiu de " + start.toShortString());
            context.assertTrue(MineEntrance.legDown(world, colonyId, start, quarry).isEmpty(),
                    "Regra 780: o alvo na superfície o mandou descer a escadaria");
        } finally {
            world.setBlockState(quarry, Blocks.AIR.getDefaultState(), 18);
            com.villagecolony.fabric.brain.WorkTargets.clear(worker);
            miner.discard();
            cleanUp(world, colonyId, box, worker);
        }
        context.complete();
    }

    /**
     * Regra 780: do fundo de um salão, com os quatro abertos, o lance de baixo só aparece depois de centenas de lugares. O
     * mineiro recebe um passo de verdade, e não o marco cru; o caminho achado vale até o mapa da mina mudar.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stone_levels", tickLimit = 40)
    public void theNextFlightIsFoundBeyondTheOpenHalls(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        MineShaft top = topLevel(context);
        Mine mine = deepMine(colonyId, top);
        List<BlockPos> open = new ArrayList<>();
        MineShaft arm = top;
        for (int side = 0; side < Mine.ARMS; side++, arm = arm.turned()) {
            for (int index = arm.shared(); index < arm.armEnd(); index++) {
                open.add(MinecraftTypeAdapter.toBlockPos(arm.positionAt(index)));
            }
        }
        for (int index = 0; index < top.deepened().carved(); index++) {
            open.add(MinecraftTypeAdapter.toBlockPos(top.deepened().positionAt(index)));
        }
        int landing = top.hallFloor().y() + 1;
        for (int index = 0; index < top.carved(); index++) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(top.positionAt(index));
            if (at.getY() < landing + 6) {
                open.add(at);
            }
        }
        List<BlockPos> box = boxOf(open, 2);
        box.forEach(at -> world.setBlockState(at, Blocks.STONE.getDefaultState(), 18));
        open.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));

        try {
            BlockPos center = MinecraftTypeAdapter.toBlockPos(top.hallFloor()).up();
            BlockPos start = open.stream().filter(at -> at.getY() == landing && MineWalk.open(world, at))
                    .max(java.util.Comparator.comparingInt(at -> at.getManhattanDistance(
                            MinecraftTypeAdapter.toBlockPos(top.deepened().entry())))).orElseThrow();
            context.assertTrue(MineWalk.reachable(world, mine, start, null, 256).keySet().stream()
                            .allMatch(at -> at.getY() >= landing),
                    "controle: a 256 lugares do fundo do salão, a busca já chega ao lance de baixo");
            BlockPos target = MinecraftTypeAdapter.toBlockPos(top.deepened().positionAt(top.deepened().carved() - 1));
            BlockPos leg = MineEntrance.legDown(world, colonyId, start, target).orElseThrow();
            Optional<MineWalk.Leg> way = MineWalk.toward(world, mine, start, leg);
            context.assertTrue(way.filter(found -> found.remaining() <= MineWalk.LEG).isPresent(),
                    "Regra 780: de " + start.toShortString() + " o mineiro devia receber um passo perto; veio o marco "
                            + leg.toShortString());

            // Com o lance fechado lá na frente, quem já está no caminho segue nele; o mapa que muda refaz a busca.
            List<BlockPos> stair = open.stream().filter(at -> at.getY() < landing).toList();
            stair.forEach(at -> world.setBlockState(at, Blocks.STONE.getDefaultState(), 18));
            BlockPos onward = MineEntrance.legDown(world, colonyId, leg, target).orElseThrow();
            context.assertTrue(onward.getY() == landing && onward.isWithinDistance(leg, MineWalk.LEG + 1),
                    "Regra 780: o caminho achado devia valer para quem está nele; veio " + onward.toShortString());
            mine.graph().recordRound(new com.villagecolony.core.construction.model.MineRound(
                    MinecraftTypeAdapter.toColonyPos(center), List.of(), true));
            context.assertTrue(MineEntrance.legDown(world, colonyId, leg, target).orElseThrow().getY() < landing,
                    "Regra 780: com o mapa mudado e o lance fechado, resta o marco, e o guarda de descida espera");
        } finally {
            cleanUp(world, colonyId, box);
        }
        context.complete();
    }

    /** Regras 565 e 566: a fenda no teto do salão. Quem está nela volta à mina; vazia, o teto fecha. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stone_levels", tickLimit = 40)
    public void theMinerInTheFissureComesBackAndTheCeilingCloses(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        MineShaft top = topLevel(context);
        Mine mine = deepMine(colonyId, top);
        List<BlockPos> box = rock(world, top, true);
        ColonyPos floor = top.hallFloor();
        BlockPos hole = new BlockPos(floor.x(), floor.y() + 1 + MineShaft.HEADROOM, floor.z());
        List<BlockPos> steps = new ArrayList<>();
        for (int step = 0; step < 4; step++) {
            BlockPos at = hole.offset(Direction.EAST, step).up(step);
            for (int height = 0; height < 3; height++) {
                steps.add(at.up(height));
            }
        }
        steps.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
        // A pedra solta no salão, por onde ele subiu à fenda: a volta é uma queda de três blocos.
        BlockPos rubble = new BlockPos(floor.x(), floor.y() + 1, floor.z());
        world.setBlockState(rubble, Blocks.COBBLESTONE.getDefaultState(), 18);
        BlockPos deadEnd = hole.offset(Direction.EAST, 3).up(3);
        VillagerEntity miner = EntityType.VILLAGER.create(world);

        try {
            miner.setAiDisabled(true);
            miner.refreshPositionAndAngles(deadEnd, 0, 0);
            world.spawnEntity(miner);
            BlockPos target = MinecraftTypeAdapter.toBlockPos(top.positionAt(top.armEnd() - 1));
            context.assertTrue(MineWalk.open(world, deadEnd) && !MineWalk.inside(mine, deadEnd),
                    "o beco da fenda fica fora da mina e tem lugar de pé");

            BlockPos leg = MineEntrance.legDown(world, colonyId, deadEnd, target).orElseThrow();
            context.assertTrue(leg.getY() < deadEnd.getY() && leg.isWithinDistance(deadEnd, 8),
                    "Regra 565: do beco " + deadEnd.toShortString() + " o mineiro devia voltar à mina pela fenda; foi mandado a "
                            + leg.toShortString());

            closeAll(world, mine);
            context.assertTrue(world.getBlockState(hole).isAir(),
                    "Regra 566: o teto fechou com o mineiro preso do outro lado");

            miner.refreshPositionAndAngles(rubble.up(), 0, 0);
            closeAll(world, mine);
            context.assertTrue(world.getBlockState(hole).isOf(MineShell.stoneAt(hole)),
                    "Regra 566: o vão no teto do salão em " + hole.toShortString() + " devia fechar; está "
                            + world.getBlockState(hole));
            context.assertTrue(world.getBlockState(hole.down()).isAir(),
                    "Regra 566: o salão continua aberto");
        } finally {
            miner.discard();
            cleanUp(world, colonyId, box);
        }
        context.complete();
    }

    private static void closeAll(ServerWorld world, Mine mine) {
        for (int pass = 0; pass < 12; pass++) {
            MineGuard.pass(world, mine);
        }
    }

    /** Regra 659: a parede do salão que dá para uma caverna fecha; o que o mineiro alargou de propósito fica (Regra 193). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stone_levels", tickLimit = 40)
    public void theHallWallOverACaveCloses(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        MineShaft top = topLevel(context);
        Mine mine = deepMine(colonyId, top);
        List<BlockPos> box = rock(world, top, true);
        List<BlockPos> hall = new ArrayList<>();
        for (int index = top.shared(); index < top.armEnd(); index++) {
            hall.add(MinecraftTypeAdapter.toBlockPos(top.positionAt(index)));
        }

        try {
            // De cada lado do salão, um vão de pedra que não é passagem: um dá numa caverna sem chão, o outro só foi alargado.
            List<BlockPos> gaps = new ArrayList<>();
            for (Direction side : Direction.Type.HORIZONTAL) {
                hall.stream().filter(cell -> cell.getY() == top.hallFloor().y() + 1).map(cell -> cell.offset(side))
                        .filter(at -> !hall.contains(at) && !MineFlooding.isPassage(at) && !MineFlooding.isPassage(at.offset(side))
                                && MineShell.wallFor(world, at, Blocks.AIR.getDefaultState()).isPresent()
                                && world.getBlockState(at).isOf(Blocks.STONE)
                                && world.getBlockState(at.offset(side)).isOf(Blocks.STONE)
                                && gaps.stream().noneMatch(gap -> gap.isWithinDistance(at, 4)))
                        .findFirst().ifPresent(at -> {
                            gaps.add(at);
                            world.setBlockState(at, Blocks.AIR.getDefaultState());
                            world.setBlockState(at.offset(side), Blocks.AIR.getDefaultState());
                            if (gaps.size() == 1) {
                                world.setBlockState(at.offset(side).down(), Blocks.AIR.getDefaultState());
                                world.setBlockState(at.offset(side).down(2), Blocks.AIR.getDefaultState());
                            }
                        });
            }
            context.assertTrue(gaps.size() >= 2, "a arena não tem dois lados do salão livres: " + gaps.size());
            BlockPos gap = gaps.get(0);
            BlockPos widened = gaps.get(1);

            closeAll(world, mine);

            context.assertTrue(world.getBlockState(widened).isAir(), "Regra 193: o alargamento do salão foi tapado");

            context.assertTrue(!world.getBlockState(gap).isAir(), "Regra 659: a parede do salão em " + gap.toShortString()
                    + " ficou aberta para a caverna");
        } finally {
            cleanUp(world, colonyId, box);
        }
        context.complete();
    }

    /** Regra 680: quem caiu numa caverna de onde não se volta a pé não segura o vão aberto para os outros caírem. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stone_levels", tickLimit = 40)
    public void theHoleOverADeepCaveClosesAboveTheFallenMiner(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        MineShaft top = topLevel(context);
        Mine mine = deepMine(colonyId, top);
        List<BlockPos> box = new ArrayList<>(rock(world, top, true));
        ColonyPos floor = top.hallFloor();
        BlockPos hole = new BlockPos(floor.x(), floor.y(), floor.z());
        // O poço: seis blocos abaixo do piso do salão, com um quarto no fundo e pedra em volta.
        for (BlockPos at : BlockPos.iterate(hole.add(-3, -9, -3), hole.add(3, -1, 3))) {
            box.add(at.toImmutable());
            world.setBlockState(at, Blocks.STONE.getDefaultState(), 18);
        }
        for (int depth = 0; depth <= 6; depth++) {
            world.setBlockState(hole.down(depth), Blocks.AIR.getDefaultState(), 18);
        }
        VillagerEntity miner = EntityType.VILLAGER.create(world);

        try {
            miner.setAiDisabled(true);
            miner.refreshPositionAndAngles(hole.down(6), 0, 0);
            world.spawnEntity(miner);
            context.assertTrue(MineWalk.isLost(world, mine, hole.down(6)) && MineWalk.wayBack(world, mine, hole.down(6)).isEmpty(),
                    "o fundo do poço devia estar fora da mina e sem volta a pé");

            closeAll(world, mine);

            context.assertTrue(!world.getBlockState(hole).isAir(),
                    "Regra 680: o buraco no piso do salão ficou aberto por causa de quem já caiu nele");
        } finally {
            miner.discard();
            cleanUp(world, colonyId, box);
        }
        context.complete();
    }

    /** Regra 683: quem está dentro da mina, longe do chão da vila, não entra no turno de nivelamento. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stone_levels", tickLimit = 40)
    public void theMinerDownInTheMineIsNotCalledToLevelTheVillage(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        MineShaft top = topLevel(context);
        Mine mine = deepMine(colonyId, top);
        List<BlockPos> box = rock(world, top, true);
        BlockPos hall = MinecraftTypeAdapter.toBlockPos(top.hallFloor()).up();

        try {
            context.assertTrue(MineWalk.inside(mine, hall) && LevelingShift.isDownTheMine(world, colonyId, hall),
                    "Regra 683: o salão da mina, a " + (MOUTH_Y - hall.getY()) + " blocos da boca, contou como chão da vila");
            context.assertFalse(LevelingShift.isDownTheMine(world, colonyId, world.getTopPosition(
                    net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, context.getAbsolutePos(new BlockPos(3, 2, 3)))),
                    "Regra 683: quem está no chão da vila ficou sem o turno");
        } finally {
            cleanUp(world, colonyId, box);
        }
        context.complete();
    }
}
