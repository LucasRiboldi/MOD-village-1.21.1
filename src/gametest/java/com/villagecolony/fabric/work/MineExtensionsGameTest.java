package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.MineSpine;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.service.ProfessionDemand;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Regra 606: a mina que não desce mais alonga as galerias, em vez de deixar o mineiro parado. */
public class MineExtensionsGameTest implements FabricGameTest {

    private static final int RUN = 8;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_extensions", tickLimit = 40)
    public void theFinishedBottomGrowsSideways(TestContext context) {
        MineShaft bottom = opening(context, 2_000_000, 40);
        while (bottom.mayDeepen()) {
            bottom = bottom.deepened();
        }
        UUID colony = UUID.randomUUID();
        Mine mine = Mine.restore(colony, bottom, 0);
        for (int arm = 0; arm < Mine.ARMS; arm++) {
            while (mine.arm(arm).cut() < bottom.armEnd()) {
                mine.arm(arm).nextPosition();
            }
            mine.arm(arm).finish();
        }
        assertGrows(context, mine, mine.arm(0).shaft(), ResourceType.RAW_IRON);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_extensions", tickLimit = 40)
    public void theFinishedStoneLevelGrowsSideways(TestContext context) {
        MineShaft top = opening(context, 2_100_000, 40);
        Mine mine = Mine.restore(UUID.randomUUID(), top.deepened(), 0);
        mine.graph().recordStage(top);
        assertGrows(context, mine, top, ResourceType.COBBLESTONE);
    }

    /** Sem pedra em lugar nenhum: a vila não contrata mais mineiro e já pode abrir a segunda mina. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_extensions", tickLimit = 40)
    public void theSpentMineStopsHiringAndAsksForTheSecond(TestContext context) {
        ServerWorld world = context.getWorld();
        MineShaft bottom = opening(context, 2_200_000, 40);
        while (bottom.mayDeepen()) {
            bottom = bottom.deepened();
        }
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(MinecraftTypeAdapter.toBlockPos(bottom.entry()).withY(40));
        UUID colony = fixture.colony().id();
        Mine mine = Mine.restore(colony, bottom, 0);
        for (int arm = 0; arm < Mine.ARMS; arm++) {
            while (mine.arm(arm).cut() < bottom.armEnd()) {
                mine.arm(arm).nextPosition();
            }
            mine.arm(arm).finish();
            BlockPos hall = MinecraftTypeAdapter.toBlockPos(mine.arm(arm).shaft().hallFloor()).up();
            world.setBlockState(hall, Blocks.BEDROCK.getDefaultState(), 18);
        }
        roof(world, bottom, Blocks.STONE);
        VillageColonyMod.MINES.restore(mine);
        UUID miner = UUID.randomUUID();

        try {
            order(colony, miner, ResourceType.RAW_IRON);
            MineWorkSites.update(world, fixture.colony());
            context.assertFalse(ProfessionDemand.atCap(colony, ProfessionType.MINER, 1), "a mina ainda não foi conferida");

            context.assertTrue(MineDigging.nextTarget(world, miner, colony, BlockPos.ORIGIN).isEmpty(), "não há pedra");
            MineWorkSites.update(world, fixture.colony());
            context.assertTrue(ProfessionDemand.atCap(colony, ProfessionType.MINER, 1),
                    "Regra 606: a mina esgotada não ganha mineiro novo");
            context.assertTrue(SecondMineCamp.isDue(List.of(), mine),
                    "Regra 606: a mina esgotada libera a segunda antes das 26 obras");
        } finally {
            VillageColonyMod.TASKS.remove(MinerWork.JOBS.remove(miner).task.id());
            MineEntrance.forget(colony);
            VillageColonyMod.MINES.removeOfColony(colony);
            for (int arm = 0; arm < Mine.ARMS; arm++) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(mine.arm(arm).shaft().hallFloor()).up(),
                        Blocks.AIR.getDefaultState(), 18);
            }
            roof(world, bottom, Blocks.AIR);
            fixture.cleanUp();
        }
        context.complete();
    }

    /**
     * O teto de rocha da mina deste teste: a mina no ar perde os salões na conferência da Regra 465, e a resposta passava
     * a depender de os pedaços do mapa em volta estarem carregados.
     */
    private static void roof(ServerWorld world, MineShaft bottom, net.minecraft.block.Block block) {
        BlockPos center = MinecraftTypeAdapter.toBlockPos(bottom.hallFloor()).up(10);
        for (BlockPos at : BlockPos.iterate(center.add(-45, 0, -45), center.add(45, 0, 45))) {
            world.setBlockState(at, block.getDefaultState(), 18);
        }
    }

    private static MineShaft opening(TestContext context, int away, int mouthY) {
        BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 3));
        return MineShaft.opening(new ColonyPos(at.getX() + away, mouthY, at.getZ() + away), Side.SOUTH, RUN);
    }

    /** O salão {@code arm} com o corredor de 32 pronto: a próxima pedra é a que alonga o corredor. */
    private static void assertGrows(TestContext context, Mine mine, MineShaft arm, ResourceType wanted) {
        ServerWorld world = context.getWorld();
        UUID colony = mine.colonyId();
        UUID miner = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        VillageColonyMod.MINES.restore(mine);
        ColonyPos floor = arm.hallFloor();
        ColonyPos center = new ColonyPos(floor.x(), floor.y() + 1, floor.z());
        Side out = arm.gallery();
        ColonyPos wall = MineRounds.atWall(center, out);
        MineRound.Gallery corridor = new MineRound.Gallery(out, MineSpine.MAIN_LENGTH);
        ColonyPos far = ahead(wall, out, MineSpine.MAIN_LENGTH + 10);
        BlockPos from = MinecraftTypeAdapter.toBlockPos(center).add(-8, -2, -8);
        BlockPos to = MinecraftTypeAdapter.toBlockPos(center).add(8, 6, 8);
        BlockPos end = MinecraftTypeAdapter.toBlockPos(far);
        List<BlockPos> box = BlockPos.stream(BlockPos.min(from, end.add(-4, -2, -4)), BlockPos.max(to, end.add(4, 6, 4)))
                .map(BlockPos::toImmutable).toList();

        try {
            box.forEach(at -> world.setBlockState(at, Blocks.STONE.getDefaultState(), 18));
            for (int index = arm.shared(); index < arm.armEnd(); index++) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(arm.positionAt(index)), Blocks.AIR.getDefaultState(), 18);
            }
            for (int row = 1; row <= corridor.length(); row++) {
                for (int lane = -1; lane <= 1; lane++) {
                    for (int height = 0; height < MineShaft.HEADROOM; height++) {
                        world.setBlockState(MinecraftTypeAdapter.toBlockPos(corridor.cell(wall, row, lane, height)),
                                Blocks.AIR.getDefaultState(), 18);
                    }
                }
            }
            for (Side side : Side.values()) {
                mine.graph().recordRound(side == out ? new MineRound(wall, List.of(corridor), true)
                        : new MineRound(MineRounds.atWall(center, side), List.of(), true));
            }
            order(colony, miner, wanted);
            order(colony, second, wanted);
            if (mine.isDescending()) {
                // A escada já é de outro mineiro (Regra 692): estes dois trabalham nos níveis prontos.
                context.assertTrue(MineClaims.claimArm(mine.id(), UUID.randomUUID(), 1).isPresent(), "escada ocupada");
            }

            Optional<BlockPos> next = MineDigging.nextTarget(world, miner, colony, BlockPos.ORIGIN);
            BlockPos expected = MinecraftTypeAdapter.toBlockPos(ahead(wall, out, MineSpine.MAIN_LENGTH + 1));
            context.assertTrue(next.filter(expected::equals).isPresent(),
                    "Regra 606: a galeria devia seguir em " + expected.toShortString() + "; veio " + next);
            context.assertTrue(MineWalk.inside(mine, expected), "Regra 606: a galeria nova é da mina");
            context.assertTrue(MineDigging.nextTarget(world, second, colony, BlockPos.ORIGIN)
                    .filter(at -> at.isWithinDistance(expected, 8)).isEmpty(), "Regra 606: a galeria é de um mineiro por vez");
        } finally {
            for (UUID worker : List.of(miner, second)) {
                MinerWork.Job job = MinerWork.JOBS.remove(worker);
                if (job != null) {
                    VillageColonyMod.TASKS.remove(job.task.id());
                }
            }
            MineEntrance.forget(colony);
            VillageColonyMod.MINES.removeOfColony(colony);
            box.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
        }
        context.complete();
    }

    private static ColonyPos ahead(ColonyPos wall, Side out, int row) {
        return new ColonyPos(wall.x() + out.offsetX() * row, wall.y(), wall.z() + out.offsetZ() * row);
    }

    private static void order(UUID colony, UUID worker, ResourceType wanted) {
        Task task = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION, wanted, 4);
        task.reserveFor(worker);
        MinerWork.JOBS.put(worker, new MinerWork.Job(task, BlockPos.ORIGIN));
    }
}
