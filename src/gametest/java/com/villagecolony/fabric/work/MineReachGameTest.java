package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O mineiro só escolhe pedra que alcança a pé, e a galeria é cavada em ordem — Regras 631 a 633 (jogo da 0.4.302,
 * deserto: 25 pedidos pegos e 1 entregue, com os mineiros mirando bolsões fechados do outro lado da rocha).
 */
public class MineReachGameTest implements FabricGameTest {

    private static final int RUN = 8;

    /** A caverna debaixo do corredor: ela ganha piso, e o corredor segue antes de qualquer galeria mais à frente. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_reach", tickLimit = 40)
    public void theCorridorGetsAFloorWhereItCrossesACave(TestContext context) {
        try (Level level = new Level(context, 2_300_000)) {
            for (int row = 4; row <= 6; row++) {
                for (int lane = -1; lane <= 1; lane++) {
                    level.set(level.corridor(row, lane, -1), Blocks.AIR);
                }
            }
            level.openCorridor(1, 3);

            Optional<BlockPos> next = MineRounds.nextInPieces(level.world, level.mine, level.pieces);

            context.assertTrue(next.filter(at -> level.isInCorridorRow(at, 4)).isPresent(),
                    "Regra 633: a fileira 4 do corredor devia ser a próxima; veio " + next);
            context.assertTrue(MineRounds.solid(level.world, level.corridor(4, 0, -1)),
                    "Regra 633: o vão debaixo da fileira 4 devia ganhar piso");
        }
        context.complete();
    }

    /** O salão natural no caminho: piso, teto e paredes, para a galeria atravessar sem cair nem se abrir. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_reach", tickLimit = 40)
    public void theCorridorIsWalledWhereACaveAlreadyOpenedIt(TestContext context) {
        try (Level level = new Level(context, 2_310_000)) {
            for (int row = 4; row <= 6; row++) {
                for (int lane = -2; lane <= 2; lane++) {
                    for (int height = -1; height <= MineShaft.HEADROOM; height++) {
                        level.set(level.corridor(row, lane, height), Blocks.AIR);
                    }
                }
            }
            level.openCorridor(1, 3);

            Optional<BlockPos> next = MineRounds.nextInPieces(level.world, level.mine, level.pieces);

            context.assertTrue(next.filter(at -> level.isInCorridorRow(at, 7)).isPresent(),
                    "Regra 633: a galeria devia atravessar a caverna e seguir na fileira 7; veio " + next);
            // As fileiras 5 a 7 são da galeria lateral: a parede dela é a boca, e fica aberta.
            context.assertTrue(MineRounds.solid(level.world, level.corridor(4, 2, 0))
                            && MineRounds.solid(level.world, level.corridor(5, 0, MineShaft.HEADROOM)),
                    "Regra 633: a parede e o teto do trecho na caverna deviam fechar");
        }
        context.complete();
    }

    /** O corredor parado na lava não deixa cavar a galeria que só ele alcança: seria um bolsão atrás da rocha. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_reach", tickLimit = 40)
    public void noGalleryIsDugPastTheEndOfTheCorridor(TestContext context) {
        try (Level level = new Level(context, 2_320_000)) {
            level.set(level.corridor(4, 0, 1), Blocks.LAVA);
            level.openCorridor(1, 2);

            Optional<BlockPos> next = MineRounds.nextInPieces(level.world, level.mine, level.pieces);

            context.assertTrue(next.isEmpty(),
                    "Regra 632: a galeria depois do corredor parado não se alcança e não devia ser cavada; veio " + next);

            level.set(level.corridor(4, 0, 1), Blocks.STONE);
            level.openCorridor(3, 6);
            Optional<BlockPos> after = MineRounds.nextInPieces(level.world, level.mine, level.pieces.subList(1, 2));
            context.assertTrue(after.isPresent(), "Regra 632: com o corredor aberto até ela, a galeria é cavada");
        }
        context.complete();
    }

    /** Longe da pedra também se confere o caminho: a que só tem lugar de pé num bolsão fechado não vira alvo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_reach", tickLimit = 40)
    public void aStoneInASealedPocketIsNotATargetFromAfar(TestContext context) {
        try (Level level = new Level(context, 2_330_000)) {
            level.openCorridor(1, 10);
            level.openCorridor(20, 24);
            BlockPos stone = level.corridor(25, 0, 0);
            BlockPos miner = level.hall;
            context.assertTrue(!MiningTarget.isNear(miner, stone), "a pedra do teste precisa estar longe do mineiro");

            MiningTarget.Verdict closed = MiningTarget.judge(level.world, stone, miner);
            context.assertTrue(closed.rejection() == MiningTarget.Rejection.NO_PATH,
                    "Regra 631: o bolsão fechado devia recusar a pedra por falta de caminho; veio " + closed);

            BlockPos wall = level.corridor(11, 0, 0);
            MiningTarget.Verdict front = MiningTarget.judge(level.world, wall, miner);
            context.assertTrue(front.eligible() && MineWalk.toward(level.world, level.mine, miner, front.workPosition()).isPresent(),
                    "Regra 631: a frente do corredor se alcança a pé e devia servir; veio " + front);

            level.openCorridor(11, 19);
            MineReach.dug(level.mine);
            MiningTarget.Verdict open = MiningTarget.judge(level.world, stone, miner);
            context.assertTrue(open.eligible() && MineWalk.toward(level.world, level.mine, miner, open.workPosition()).isPresent(),
                    "Regra 631: aberta a rocha do meio, a mesma pedra serve na hora; veio " + open);
        }
        context.complete();
    }

    /** O caminho é tão longe quanto a escolha: a rede grande tem rota até a ponta mais distante. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_reach", tickLimit = 60)
    public void theRouteReachesTheFarEndOfAWholeNetwork(TestContext context) {
        try (Level level = new Level(context, 2_340_000)) {
            level.openAllPieces(level.pieces);
            level.openAllPieces(MineRounds.piecesFrom(level.mine,
                    MineRounds.atWall(MinecraftTypeAdapter.toColonyPos(level.hall), level.out.clockwise()), level.out.clockwise()));
            MineRound last = level.pieces.getLast();
            MineRound.Gallery gallery = last.galleries().getLast();
            BlockPos end = MinecraftTypeAdapter.toBlockPos(gallery.cell(last.feet(), gallery.length(), 0, 0));
            int size = MineWalk.reachable(level.world, level.mine, level.hall, null, Integer.MAX_VALUE).size();
            context.assertTrue(size > 768, "a rede do teste precisa passar do limite antigo; tem " + size);

            context.assertTrue(MineWalk.toward(level.world, level.mine, level.hall, end).isPresent(),
                    "Regra 631: a ponta da rede em " + end.toShortString() + " devia ter rota a pé");
        }
        context.complete();
    }

    /** Alvo que ficou sem caminho: o mineiro o larga na hora, em vez de ir e voltar entre dois blocos. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_reach", tickLimit = 40)
    public void theMinerDropsATargetThatHasNoWay(TestContext context) {
        try (Level level = new Level(context, 2_350_000)) {
            level.openCorridor(1, 10);
            level.openCorridor(20, 24);
            VillagerEntity miner = EntityType.VILLAGER.create(level.world);
            miner.refreshPositionAndAngles(level.hall, 0, 0);
            UUID worker = miner.getUuid();
            Task task = VillageColonyMod.TASKS.create(level.colony, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION,
                    ResourceType.COBBLESTONE, 4);
            task.reserveFor(worker);
            MinerWork.Job job = new MinerWork.Job(task, level.hall);
            job.target = level.corridor(25, 0, 0);
            job.approach = level.corridor(24, 0, 0);

            try {
                context.assertTrue(MineReach.dropIfUnreachable(level.world, miner, job) && job.target == null,
                        "Regra 631: o alvo sem caminho devia ser largado");
                context.assertTrue(MineMarks.isOutOfReach(level.world, level.corridor(25, 0, 0)),
                        "Regra 631: a pedra largada fica de fora por um prazo");

                job.target = level.corridor(11, 0, 0);
                job.approach = level.corridor(10, 0, 0);
                context.assertTrue(!MineReach.dropIfUnreachable(level.world, miner, job) && job.target != null,
                        "Regra 631: o alvo com caminho fica");
            } finally {
                VillageColonyMod.TASKS.remove(task.id());
            }
        }
        context.complete();
    }

    /** Um nível com um salão aberto e a rede da parede dele planejada, dentro de um bloco de pedra. */
    private static final class Level implements AutoCloseable {
        private final ServerWorld world;
        private final UUID colony = UUID.randomUUID();
        private final Mine mine;
        private final BlockPos hall;
        private final ColonyPos wall;
        private final List<MineRound> pieces;
        private final List<BlockPos> box;
        private final Side out;
        private final Set<BlockPos> touched = new HashSet<>();

        private Level(TestContext context, int away) {
            world = context.getWorld();
            BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 3));
            MineShaft shaft = MineShaft.opening(
                    new ColonyPos(at.getX() + away, 40, at.getZ() + away), Side.SOUTH, RUN);
            mine = Mine.restore(colony, shaft, 0);
            VillageColonyMod.MINES.restore(mine);
            ColonyPos floor = shaft.hallFloor();
            ColonyPos center = new ColonyPos(floor.x(), floor.y() + 1, floor.z());
            hall = MinecraftTypeAdapter.toBlockPos(center);
            out = shaft.gallery();
            wall = MineRounds.atWall(center, out);

            BlockPos end = hall.add(out.offsetX() * 42, 0, out.offsetZ() * 42);
            int sideX = out.offsetX() == 0 ? 24 : 8;
            int sideZ = out.offsetZ() == 0 ? 24 : 8;
            box = BlockPos.stream(BlockPos.min(hall, end).add(-sideX, -3, -sideZ), BlockPos.max(hall, end).add(sideX, 8, sideZ))
                    .map(BlockPos::toImmutable).toList();
            box.forEach(cell -> world.setBlockState(cell, Blocks.STONE.getDefaultState(), 18));
            for (int index = shaft.shared(); index < shaft.armEnd(); index++) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)), Blocks.AIR.getDefaultState(), 18);
            }
            pieces = MineRounds.piecesFrom(mine, wall, out);
        }

        private BlockPos corridor(int row, int lane, int height) {
            return MinecraftTypeAdapter.toBlockPos(pieces.getFirst().galleries().getFirst().cell(wall, row, lane, height));
        }

        private boolean isInCorridorRow(BlockPos at, int row) {
            for (int lane = -1; lane <= 1; lane++) {
                for (int height = 0; height < MineShaft.HEADROOM; height++) {
                    if (corridor(row, lane, height).equals(at)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private void openCorridor(int from, int to) {
            open(pieces.getFirst(), pieces.getFirst().galleries().getFirst(), from, to);
        }

        private void openAllPieces(List<MineRound> network) {
            network.forEach(piece -> piece.galleries().forEach(gallery -> open(piece, gallery, 1, gallery.length())));
        }

        private void open(MineRound piece, MineRound.Gallery gallery, int from, int to) {
            for (int row = from; row <= to; row++) {
                for (int lane = -1; lane <= 1; lane++) {
                    set(MinecraftTypeAdapter.toBlockPos(gallery.cell(piece.feet(), row, lane, -1)), Blocks.STONE);
                    for (int height = 0; height < MineShaft.HEADROOM; height++) {
                        set(MinecraftTypeAdapter.toBlockPos(gallery.cell(piece.feet(), row, lane, height)), Blocks.AIR);
                    }
                }
            }
        }

        private void set(BlockPos at, Block block) {
            touched.add(at);
            world.setBlockState(at, block.getDefaultState(), 18);
        }

        @Override
        public void close() {
            MineEntrance.forget(colony);
            VillageColonyMod.MINES.removeOfColony(colony);
            box.forEach(cell -> world.setBlockState(cell, Blocks.AIR.getDefaultState(), 18));
            touched.forEach(cell -> world.setBlockState(cell, Blocks.AIR.getDefaultState(), 18));
        }
    }
}
