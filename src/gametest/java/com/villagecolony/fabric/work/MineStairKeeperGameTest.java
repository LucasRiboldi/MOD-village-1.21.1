package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Regra 423: a escada da mina é contínua, com 3 de largura em toda dobra, e se conserta quando estragam. */
public class MineStairKeeperGameTest implements FabricGameTest {

    /** Altura própria, longe das arenas dos outros lotes. */
    private static final int HEIGHT = 270;

    private static final int ROCK = 10;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_keeper", tickLimit = 20)
    public void theLandingOpensRightAfterItsFlight(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos start = context.getAbsolutePos(new BlockPos(0, HEIGHT, 0));
        MineShaft shaft = MineShaft.from(MinecraftTypeAdapter.toColonyPos(start), Side.EAST);
        Mine mine = Mine.open(UUID.randomUUID(), shaft);
        int flight = MineShaft.HELIX_SIDE * MineShaft.STAIR_STEP_BLOCKS;
        try {
            fill(world, start, Blocks.STONE);
            cut(world, shaft, 0, flight);
            mine.arm(0).rewindTo(flight);

            Set<ColonyPos> landing = new HashSet<>();
            for (int index = MineShaft.ARM_END; index < MineShaft.ARM_END + MineShaft.LANDING_BLOCKS; index++) {
                landing.add(shaft.positionAt(index));
            }
            Optional<BlockPos> next = MineStairKeeper.next(world, mine, mine.arm(0));
            context.assertTrue(next.isPresent() && landing.contains(MinecraftTypeAdapter.toColonyPos(next.get())),
                    "Regra 423: o patamar da dobra devia vir antes do lance seguinte: " + next);
        } finally {
            fill(world, start, Blocks.AIR);
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_keeper", tickLimit = 20)
    public void aDamagedStairGetsItsFloorBackAndItsPassageCleared(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos start = context.getAbsolutePos(new BlockPos(0, HEIGHT - 20, 0));
        MineShaft shaft = MineShaft.from(MinecraftTypeAdapter.toColonyPos(start), Side.EAST);
        Mine mine = Mine.open(UUID.randomUUID(), shaft);
        int flight = MineShaft.HELIX_SIDE * MineShaft.STAIR_STEP_BLOCKS;
        try {
            fill(world, start, Blocks.STONE);
            cut(world, shaft, 0, flight);
            mine.arm(0).rewindTo(flight);
            BlockPos intruder = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(MineShaft.STAIR_HEADROOM + 1));
            world.setBlockState(intruder, Blocks.STONE.getDefaultState());
            BlockPos floor = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(MineShaft.STAIR_STEP_BLOCKS)).down();
            world.setBlockState(floor, Blocks.AIR.getDefaultState());

            Optional<BlockPos> next = MineStairKeeper.next(world, mine, mine.arm(0));
            context.assertTrue(next.isPresent() && next.get().equals(intruder),
                    "Regra 423: o bloco no caminho da escada devia ser o próximo corte: " + next);
            context.assertTrue(world.getBlockState(floor).isSolidBlock(world, floor),
                    "Regra 423: o degrau sem piso devia receber o enchimento da mina");
        } finally {
            fill(world, start, Blocks.AIR);
        }
        context.complete();
    }

    private static void cut(ServerWorld world, MineShaft shaft, int from, int to) {
        for (int index = from; index < to; index++) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)), Blocks.AIR.getDefaultState());
        }
    }

    private static void fill(ServerWorld world, BlockPos start, Block block) {
        for (BlockPos cell : BlockPos.iterate(start.add(-ROCK, -8, -ROCK), start.add(ROCK, 4, ROCK))) {
            world.setBlockState(cell, block.getDefaultState());
        }
    }
}
