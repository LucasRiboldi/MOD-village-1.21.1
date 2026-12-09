package com.villagecolony.fabric.integration;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.Arena;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * Regra 393 (ADR-066): o centro da vila é o lugar do sino, fixo para sempre. Com dois sinos vale o mais perto do meio
 * das camas; sem sino o mod põe um no chão livre a céu aberto, nunca num telhado. Cada teste tem lote próprio: a busca
 * do sino alcança 32 blocos e enxergaria o sino da arena vizinha.
 */
public class BellCenterGameTest implements FabricGameTest {

    /** A altura do chão de grama das arenas, longe da laje do mundo de teste. */
    private static final int FLOOR = 41;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bell_center_two")
    public void twoBellsPickTheOneNearestToTheBeds(TestContext context) {
        ServerWorld world = context.getWorld();
        grass(context);
        BlockPos near = context.getAbsolutePos(new BlockPos(3, FLOOR + 1, 4));
        BlockPos far = context.getAbsolutePos(new BlockPos(7, FLOOR + 1, 8));
        world.setBlockState(near, Blocks.BELL.getDefaultState());
        world.setBlockState(far, Blocks.BELL.getDefaultState());

        List<ColonyPos> beds = beds(context, new BlockPos(2, FLOOR + 1, 2), new BlockPos(4, FLOOR + 1, 2));

        context.assertTrue(BellCenter.bellFor(world, beds).orElseThrow().equals(MinecraftTypeAdapter.toColonyPos(near)),
                "o sino escolhido não é o mais perto do meio das camas");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bell_center_fixed")
    public void theCenterIsAnchoredOnceAndNeverMovesAgain(TestContext context) {
        ServerWorld world = context.getWorld();
        grass(context);
        BlockPos bell = context.getAbsolutePos(new BlockPos(6, FLOOR + 1, 6));
        world.setBlockState(bell, Blocks.BELL.getDefaultState());
        List<ColonyPos> beds = beds(context, new BlockPos(5, FLOOR + 1, 5), new BlockPos(7, FLOOR + 1, 7));
        Colony colony = Colony.create(UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(1, FLOOR - 8, 1))));

        context.assertTrue(BellCenter.ensure(world, colony, beds), "a colônia gravada antes da regra não foi ancorada");
        context.assertTrue(colony.center().equals(MinecraftTypeAdapter.toColonyPos(bell)), "o centro não foi ao sino");

        // Um sino novo, mais perto das camas, não move o centro fixo.
        BlockPos newer = context.getAbsolutePos(new BlockPos(6, FLOOR + 1, 7));
        world.setBlockState(newer, Blocks.BELL.getDefaultState());
        context.assertFalse(BellCenter.ensure(world, colony, beds), "o centro fixo aceitou outro sino");
        context.assertTrue(colony.center().equals(MinecraftTypeAdapter.toColonyPos(bell)), "o centro fixo andou");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bell_center_place")
    public void aVillageWithoutBellGetsOneOnTheGroundNotOnARoof(TestContext context) {
        ServerWorld world = context.getWorld();
        grass(context);

        // Um telhado de tábua cobre o meio das camas: o sino não pode ir para cima dele.
        for (int x = 3; x <= 5; x++) {
            for (int z = 3; z <= 5; z++) {
                world.setBlockState(context.getAbsolutePos(new BlockPos(x, FLOOR + 3, z)),
                        Blocks.OAK_PLANKS.getDefaultState());
            }
        }
        List<ColonyPos> beds = beds(context, new BlockPos(3, FLOOR + 1, 3), new BlockPos(5, FLOOR + 1, 5));
        Colony colony = Colony.create(UUID.randomUUID(), beds.get(0));

        context.assertTrue(BellCenter.ensure(world, colony, beds), "a vila sem sino ficou sem centro fixo");
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        context.assertTrue(world.getBlockState(center).isOf(Blocks.BELL), "o mod não pôs o sino no centro");
        context.assertTrue(world.getBlockState(center.down()).isOf(Blocks.GRASS_BLOCK), "o sino não está no chão");
        context.assertTrue(world.isSkyVisible(center), "o sino ficou debaixo do telhado");
        context.complete();
    }

    /** Limpa a arena antes do piso: o cenário fica acima de y 27, fora da limpeza do jogo. */
    private static void grass(TestContext context) {
        Arena.clear(context, new BlockPos(-3, FLOOR - 10, -3), new BlockPos(11, FLOOR + 8, 11));

        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                context.getWorld().setBlockState(context.getAbsolutePos(new BlockPos(x, FLOOR, z)),
                        Blocks.GRASS_BLOCK.getDefaultState());
            }
        }
    }

    private static List<ColonyPos> beds(TestContext context, BlockPos... relative) {
        return java.util.Arrays.stream(relative)
                .map(pos -> MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(pos)))
                .toList();
    }
}
