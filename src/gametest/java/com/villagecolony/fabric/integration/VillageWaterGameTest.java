package com.villagecolony.fabric.integration;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** Regra 722: a fonte dos canteiros da vila tem parede em todos os lados, e a água que já escorreu seca. */
public class VillageWaterGameTest implements FabricGameTest {

    /** O canteiro da rua numa encosta: a fonte em y 3, e o lado leste um bloco mais baixo. */
    private static BlockPos bed(TestContext context) {
        ServerWorld world = context.getWorld();

        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                int top = x <= 3 ? 3 : 2;
                for (int y = 1; y <= top; y++) {
                    world.setBlockState(context.getAbsolutePos(new BlockPos(x, y, z)), Blocks.DIRT.getDefaultState());
                }
            }
        }

        BlockPos source = context.getAbsolutePos(new BlockPos(3, 3, 3));

        world.setBlockState(source.west(), Blocks.FARMLAND.getDefaultState());
        world.setBlockState(source.west().up(), Blocks.WHEAT.getDefaultState());

        return source;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 200)
    public void theOpenSideGetsAWallAndTheLooseWaterDries(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos source = bed(context);
        BlockPos open = source.east();

        world.setBlockState(source, Blocks.WATER.getDefaultState(), Block.NOTIFY_ALL);

        context.runAtTick(40, () -> {
            context.assertFalse(world.getFluidState(open).isEmpty(), "o cenário não escorreu: o teste não mede nada");
            context.assertTrue(VillageWater.sourcesIn(world, BlockBox.create(source.add(-2, -2, -2), source.add(2, 1, 2)), false)
                    .equals(List.of(source)), "a fonte do canteiro não foi achada");
            VillageWater.close(world, source);
            context.assertTrue(world.getBlockState(open).isSideSolidFullSquare(world, open,
                    net.minecraft.util.math.Direction.WEST), "Regra 722: o lado aberto ficou sem parede");
            context.assertTrue(world.getFluidState(source).isStill(), "a fonte do canteiro sumiu");
        });
        context.runAtTick(160, () -> {
            for (BlockPos at : BlockPos.iterate(context.getAbsolutePos(new BlockPos(4, 1, 0)),
                    context.getAbsolutePos(new BlockPos(7, 4, 7)))) {
                context.assertTrue(world.getFluidState(at).isEmpty(), "a água solta não secou em " + at.toShortString());
            }
            context.complete();
        });
    }

    /** Na rua não se põe parede: o canteiro perde a fonte, e o caminho fica. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 40)
    public void theSourceBesideTheStreetIsDried(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos source = bed(context);

        world.setBlockState(source.east().down(), Blocks.DIRT_PATH.getDefaultState());
        world.setBlockState(source, Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
        VillageWater.close(world, source);

        context.assertTrue(world.getFluidState(source).isEmpty(), "Regra 722: a fonte aberta para a rua continuou");
        context.assertTrue(world.getBlockState(source.east().down()).isOf(Blocks.DIRT_PATH), "a rua foi tapada");
        context.complete();
    }

    /** A fonte já fechada e a do jogador ficam como estão. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 40)
    public void theClosedSourceAndThePlayersGroundStay(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos source = bed(context);

        world.setBlockState(source.east(), Blocks.DIRT.getDefaultState());
        world.setBlockState(source, Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
        context.assertTrue(VillageWater.close(world, source) == 0, "a fonte fechada foi mexida");

        var marks = PlayerGround.snapshot();
        try {
            world.setBlockState(source.east(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            PlayerGround.broke(source.east(), Blocks.DIRT.getDefaultState());
            context.assertTrue(VillageWater.close(world, source) == 0 && world.getBlockState(source.east()).isAir(),
                    "o lado que o jogador abriu foi fechado");
        } finally {
            PlayerGround.restore(marks);
        }
        context.complete();
    }
}
