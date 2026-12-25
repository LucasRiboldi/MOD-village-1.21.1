package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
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

    /**
     * Regra 490 (jogo da 0.4.244: a vedação secou o mesmo degrau mais de 19 mil vezes e a água voltou pelos degraus
     * vizinhos): a escada que atravessa uma caverna alagada seca inteira, de uma vez, e continua seca.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_flood", tickLimit = 100)
    public void aFloodedStairDriesWholeAndStaysDry(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos start = context.getAbsolutePos(new BlockPos(0, HEIGHT, 0)).add(60_000, -60, 0);
        MineShaft shaft = MineShaft.from(MinecraftTypeAdapter.toColonyPos(start), Side.EAST);
        UUID colonyId = UUID.randomUUID();
        Mine mine = Mine.restore(colonyId, shaft, 27);
        VillageColonyMod.MINES.restore(mine);
        world.setChunkForced(start.getX() >> 4, start.getZ() >> 4, true);
        fill(world, start, Blocks.STONE);
        cut(world, shaft, 0, 27);
        java.util.List<BlockPos> wet = new java.util.ArrayList<>();
        for (int index = 27; index < 54; index++) {
            wet.add(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)));
        }
        for (BlockPos cell : wet) {
            // A caverna passa da escada: um bloco de água para cada lado dela.
            for (net.minecraft.util.math.Direction face : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                if (cell.offset(face).getY() < start.getY() - 2) {
                    world.setBlockState(cell.offset(face), Blocks.WATER.getDefaultState());
                }
            }
            world.setBlockState(cell, Blocks.WATER.getDefaultState());
        }

        context.assertTrue(MineStairSeal.dryUp(world, mine, wet.getFirst()), "o primeiro degrau alagado não secou");
        context.runAtTick(60, () -> {
            try {
                for (BlockPos cell : wet) {
                    context.assertTrue(world.getFluidState(cell).isEmpty(),
                            "a água voltou ao degrau " + cell.toShortString());
                }
            } finally {
                VillageColonyMod.MINES.removeOfColony(colonyId);
                fill(world, start, Blocks.AIR);
                world.setChunkForced(start.getX() >> 4, start.getZ() >> 4, false);
            }
            context.complete();
        });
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

    /** Regra 658: o pedregulho de fuga que virou degrau da mina não some, e a escada é conferida de qualquer ramal. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stair_keeper", tickLimit = 20)
    public void theEscapeStepInTheStairBecomesItsFloor(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos start = context.getAbsolutePos(new BlockPos(0, HEIGHT - 40, 0));
        MineShaft shaft = MineShaft.from(MinecraftTypeAdapter.toColonyPos(start), Side.EAST);
        UUID colonyId = UUID.randomUUID();
        int flight = MineShaft.HELIX_SIDE * MineShaft.STAIR_STEP_BLOCKS;
        Mine mine = Mine.restore(colonyId, shaft, flight);
        VillageColonyMod.MINES.restore(mine);
        long placed = 5_000_000;
        try {
            fill(world, start, Blocks.STONE);
            cut(world, shaft, 0, flight);
            BlockPos step = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(MineShaft.STAIR_STEP_BLOCKS)).down();
            BlockPos broken = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(2 * MineShaft.STAIR_STEP_BLOCKS)).down();
            world.setBlockState(step, Blocks.COBBLESTONE.getDefaultState());
            world.setBlockState(broken, Blocks.AIR.getDefaultState());
            TemporarySteps.placed(step, placed);

            TemporarySteps.sweep(world, placed + TemporarySteps.LIFETIME + 1);
            context.assertTrue(world.getBlockState(step).isSolidBlock(world, step),
                    "Regra 658: o pedregulho de fuga deixou um buraco na escada");

            MineStairKeeper.next(world, mine, mine.arm(1));
            context.assertTrue(world.getBlockState(broken).isSolidBlock(world, broken),
                    "Regra 658: com o mineiro em outro ramal, o degrau sem piso ficou aberto");
        } finally {
            VillageColonyMod.MINES.removeOfColony(colonyId);
            fill(world, start, Blocks.AIR);
        }
        context.complete();
    }
}
