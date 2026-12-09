package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

/**
 * Regra 421 (ADR-073): com a escada única esperando água que não se veda, o mineiro cava a ronda de espera e a fila
 * segue oferecendo a coleta de pedra. Regra 422: a boca de toda galeria nova encosta inteira, com 3 pistas, numa
 * passagem aberta.
 */
public class MineWaitingRoundGameTest implements FabricGameTest {

    /** Rocha em volta do caracol, com folga para as galerias. */
    private static final int ROCK = 14;

    /** Altura própria: os lotes rodam em paralelo, e a rocha não pode cair na arena de outro teste. */
    private static final int HEIGHT = 300;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_waiting_round", tickLimit = 20)
    public void aWaitingStairStillGivesTheMinerARound(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos start = context.getAbsolutePos(new BlockPos(0, HEIGHT, 0));
        rock(world, start);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(start.add(3, -4, 2)));
        VillageColonyMod.COLONIES.register(colony);
        MineShaft shaft = MineShaft.from(MinecraftTypeAdapter.toColonyPos(start), Side.EAST);
        VillageColonyMod.MINES.restore(Mine.restore(colony.id(), shaft, 0));
        Mine mine = VillageColonyMod.MINES.of(colony.id()).orElseThrow();

        // Regra 423: a ronda sai do salão já aberto acima da escada que espera — aqui, no caracol do ramal zero.
        int blocked = MineShaft.SHARED_BLOCKS + 2 * MineShaft.STAIR_STEP_BLOCKS;
        for (int index = 0; index < blocked; index++) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)), Blocks.AIR.getDefaultState());
        }
        for (int index = MineShaft.ARM_END; index < MineShaft.ARM_END + MineShaft.HELIX_LANDING_BLOCKS; index++) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)), Blocks.AIR.getDefaultState());
        }
        mine.arm(0).rewindTo(blocked);
        ColonyPos hall = MineStairZone.hallCenter(shaft, MineShaft.CARVED, MineShaft.SHARED_BLOCKS);
        BlockPos stone = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(blocked));
        BlockPos spring = stone.down();
        world.setBlockState(spring, Blocks.WATER.getDefaultState());
        // Água da colônia não se veda (Regra 3): a escada tem de esperar.
        VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(),
                ResourceId.vanilla("waiting_round_well"), MinecraftTypeAdapter.toColonyPos(spring),
                MinecraftTypeAdapter.toColonyPos(spring)));
        UUID miner = UUID.randomUUID();
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());

        try {
            // A ronda do salão vem antes da escada (ADR-042 D2); a espera é posta direto, como o corte a deixaria.
            MineStairBypass.waitAt(world, mine, shaft, blocked, stone);
            context.assertTrue(MineStairBypass.waits(world, mine),
                    "o cenário devia deixar a escada esperando a água da colônia");

            Optional<BlockPos> target = MineDigging.nextTarget(world, miner, colony.id(), center);
            context.assertTrue(target.isPresent() && !target.get().equals(stone),
                    "Regra 421: com a escada esperando, o mineiro devia receber a ronda de espera: " + target);
            ColonyPos cell = MinecraftTypeAdapter.toColonyPos(target.get());
            context.assertTrue(mine.graph().rounds().stream().anyMatch(round -> round.contains(cell)
                            && Math.abs(round.feet().x() - hall.x()) + Math.abs(round.feet().z() - hall.z())
                            == MineShaft.HALL_SIDE / 2),
                    "Regra 423: o alvo " + target.get().toShortString() + " devia ser de uma ronda da parede do salão");
            Task task = Task.create(colony.id(), TaskType.COLLECT_STONE, TaskPriority.PRODUCTION,
                    ResourceType.COBBLESTONE, 1);
            context.assertTrue(MinerWork.accessAllows(world, UUID.randomUUID(), task),
                    "Regra 421: a fila suspendeu a coleta de pedra com a ronda de espera aberta");
            context.assertTrue(world.getBlockState(spring).isOf(Blocks.WATER), "a água da colônia foi vedada");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            MinerWork.forget(miner);
            fill(world, start, Blocks.AIR);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_waiting_round", tickLimit = 20)
    public void aGalleryMouthTouchesTheOpenPassageOnAllThreeLanes(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos feet = context.getAbsolutePos(new BlockPos(6, HEIGHT - 30, 6));
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -2; dy <= 4; dy++) {
                    world.setBlockState(feet.add(dx, dy, dz), Blocks.STONE.getDefaultState());
                }
            }
        }
        MineRound.Gallery north = new MineRound.Gallery(Side.NORTH, 5);
        ColonyPos at = MinecraftTypeAdapter.toColonyPos(feet);

        // Só a pista do meio aberta: a boca encostaria na passagem por um bloco.
        world.setBlockState(feet, Blocks.AIR.getDefaultState());
        world.setBlockState(feet.up(), Blocks.AIR.getDefaultState());
        context.assertFalse(MineGalleryPlanner.flushMouth(world, at, north, java.util.Set.of()),
                "Regra 422: a galeria nasceu de uma passagem de uma pista só");

        // As três pistas abertas, a de leste um degrau acima, como ao lado de uma escada.
        world.setBlockState(feet.west(), Blocks.AIR.getDefaultState());
        world.setBlockState(feet.west().up(), Blocks.AIR.getDefaultState());
        world.setBlockState(feet.east().up(), Blocks.AIR.getDefaultState());
        world.setBlockState(feet.east().up(2), Blocks.AIR.getDefaultState());
        boolean flush = MineGalleryPlanner.flushMouth(world, at, north, java.util.Set.of());
        for (BlockPos cell : BlockPos.iterate(feet.add(-3, -2, -3), feet.add(3, 4, 3))) {
            world.setBlockState(cell, Blocks.AIR.getDefaultState());
        }
        context.assertTrue(flush, "Regra 422: a boca de 3 pistas, com degrau de 1, devia valer");
        context.complete();
    }

    private static void rock(ServerWorld world, BlockPos start) {
        fill(world, start, Blocks.STONE);
    }

    private static void fill(ServerWorld world, BlockPos start, net.minecraft.block.Block block) {
        for (int dx = -ROCK; dx <= ROCK; dx++) {
            for (int dz = -ROCK; dz <= ROCK; dz++) {
                for (int dy = -MineShaft.DESCENT - 6; dy <= 4; dy++) {
                    world.setBlockState(start.add(dx, dy, dz), block.getDefaultState());
                }
            }
        }
    }
}
