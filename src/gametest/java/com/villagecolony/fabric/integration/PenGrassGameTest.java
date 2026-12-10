package com.villagecolony.fabric.integration;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Set;

/** Regra 450: o piso de grama do curral ganha capim baixo, na grade, e o que a ovelha come volta. */
public class PenGrassGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_grass")
    public void thePenFloorGrowsShortGrassForTheSheep(TestContext context) {
        var world = context.getWorld();
        Set<BlockPos> reach = new HashSet<>();

        for (int x = 1; x <= 6; x++) {
            for (int z = 1; z <= 6; z++) {
                BlockPos at = context.getAbsolutePos(new BlockPos(x, 2, z));
                // Uma fileira de areia: capim só nasce em grama.
                world.setBlockState(at.down(), x == 6 ? Blocks.SAND.getDefaultState() : Blocks.GRASS_BLOCK.getDefaultState());
                world.setBlockState(at, Blocks.AIR.getDefaultState());
                reach.add(at);
            }
        }

        int first = PenGrass.tend(world, reach);
        int second = PenGrass.tend(world, reach);
        int third = PenGrass.tend(world, reach);
        long tufts = reach.stream().filter(at -> world.getBlockState(at).isOf(Blocks.SHORT_GRASS)).count();
        long onGrid = reach.stream().filter(PenGrass::isTuft)
                .filter(at -> world.getBlockState(at.down()).isOf(Blocks.GRASS_BLOCK)).count();

        context.assertTrue(first == PenGrass.PER_PASS, "a primeira passada pôs " + first);
        context.assertTrue(tufts == onGrid && first + second + third == onGrid,
                "o capim não fechou a grade: " + tufts + " de " + onGrid);
        context.assertTrue(reach.stream().filter(at -> world.getBlockState(at.down()).isOf(Blocks.SAND))
                .noneMatch(at -> world.getBlockState(at).isOf(Blocks.SHORT_GRASS)), "capim na areia");

        BlockPos eaten = reach.stream().filter(at -> world.getBlockState(at).isOf(Blocks.SHORT_GRASS)).findFirst()
                .orElseThrow();
        world.setBlockState(eaten, Blocks.AIR.getDefaultState());
        context.assertTrue(PenGrass.tend(world, reach) == 1 && world.getBlockState(eaten).isOf(Blocks.SHORT_GRASS),
                "o capim comido não voltou");

        context.complete();
    }
}
