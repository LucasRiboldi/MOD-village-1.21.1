package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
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
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * Regra 782 (ADR-109, jogo da 0.4.343): as salas de arenito saem dos dois lados da descida reta, na altura em que há mais
 * arenito, e atendem o pedido de arenito antes da pedreira da superfície.
 */
public class SandstoneRoomsGameTest implements FabricGameTest {

    private static final int RUN = 14;

    /** Quanto de chão há em volta da descida: o corredor de 32 blocos cabe inteiro. */
    private static final int WIDE = 37;
    private static final int LONG = 34;

    /** Um chão de {@code ground} com a descida reta aberta, longe das outras estruturas de teste. */
    private static final class Site implements AutoCloseable {

        final ServerWorld world;
        final UUID colonyId = UUID.randomUUID();
        final BlockPos mouth;
        final Mine mine;

        Site(TestContext context, Block ground) {
            world = context.getWorld();
            mouth = context.getAbsolutePos(new BlockPos(1, 2, 1)).add(1_700_000, 0, 2_100_000).withY(90);
            // A escolha da sala espera o terreno em volta estar carregado (ADR-002).
            for (int x = -64; x <= 64; x += 16) {
                for (int z = -64; z <= 64; z += 16) {
                    world.getChunk(mouth.add(x, 0, z));
                }
            }
            fill(ground);
            MineShaft shaft = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(mouth), Side.NORTH, RUN);
            for (int index = 0; index < RUN * MineShaft.STAIR_STEP_BLOCKS; index++) {
                world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)), Blocks.AIR.getDefaultState(), 18);
            }
            mine = Mine.restore(colonyId, shaft, RUN * MineShaft.STAIR_STEP_BLOCKS);
            VillageColonyMod.MINES.restore(mine);
        }

        private void fill(Block ground) {
            for (BlockPos at : BlockPos.iterate(mouth.add(-WIDE, -RUN - 3, -LONG), mouth.add(WIDE, -1, 8))) {
                world.setBlockState(at, ground.getDefaultState(), 18);
            }
        }

        UUID miner() {
            UUID worker = UUID.randomUUID();
            Task task = VillageColonyMod.TASKS.create(
                    colonyId, TaskType.COLLECT_STONE, TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.SANDSTONE, 64);
            task.reserveFor(worker);
            MinerWork.JOBS.put(worker, new MinerWork.Job(task, BlockPos.ORIGIN));
            return worker;
        }

        @Override
        public void close() {
            MinerWork.JOBS.values().removeIf(job -> job.task.colonyId().equals(colonyId));
            VillageColonyMod.TASKS.ofColony(colonyId).forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
            VillageColonyMod.MINES.removeOfColony(colonyId);
            fill(Blocks.AIR);
        }
    }

    /** Dois mineiros com pedido de arenito cavam um de cada lado, e dali se volta à escada a pé. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "sandstone_rooms", tickLimit = 40)
    public void eachMinerDigsSandstoneOnOneSideOfTheStair(TestContext context) {
        try (Site site = new Site(context, Blocks.SANDSTONE)) {
            UUID first = site.miner();
            UUID second = site.miner();
            BlockPos last = null;

            for (int block = 0; block < 60; block++) {
                BlockPos one = SandstoneRooms.next(site.world, site.mine, first).orElse(null);
                BlockPos other = SandstoneRooms.next(site.world, site.mine, second).orElse(null);

                context.assertTrue(one != null && other != null, "Regra 782: a sala de arenito acabou no bloco " + block);
                context.assertTrue((one.getX() - site.mouth.getX()) * (other.getX() - site.mouth.getX()) < 0,
                        "Regra 782: os dois mineiros cavam do mesmo lado: " + one.toShortString() + " e " + other.toShortString());
                context.assertTrue(site.world.getBlockState(one).isOf(Blocks.SANDSTONE), "Regra 782: o alvo não é arenito");
                context.assertFalse(site.mine.graph().stairFloors().contains(MinecraftTypeAdapter.toColonyPos(one)),
                        "Regra 119: a sala tirou um degrau da descida");
                site.world.setBlockState(one, Blocks.AIR.getDefaultState(), 18);
                site.world.setBlockState(other, Blocks.AIR.getDefaultState(), 18);
                last = one;
            }

            BlockPos floor = last;
            while (site.world.getBlockState(floor.down()).isAir()) {
                floor = floor.down();
            }
            ColonyPos step = site.mine.shaft().positionAt(0);
            context.assertTrue(MineWalk.toward(site.world, site.mine, floor, MinecraftTypeAdapter.toBlockPos(step)).isPresent(),
                    "Regra 782: da sala, em " + floor.toShortString() + ", não se volta a pé à descida");
        }
        context.complete();
    }

    /** Sem arenito em volta da descida não há sala: o pedido vai à superfície, como antes. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "sandstone_rooms_stone", tickLimit = 40)
    public void withoutSandstoneThereIsNoRoom(TestContext context) {
        try (Site site = new Site(context, Blocks.STONE)) {
            context.assertTrue(SandstoneRooms.next(site.world, site.mine, site.miner()).isEmpty(),
                    "Regra 782: a sala de arenito abriu na pedra comum");
            context.assertTrue(site.mine.graph().rounds().isEmpty(), "Regra 782: uma rede sem arenito ficou gravada na mina");
        }
        context.complete();
    }
}
