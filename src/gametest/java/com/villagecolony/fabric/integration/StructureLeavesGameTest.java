package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.GeneratedPiece;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Folha natural não encosta em construção da vila (Regra 718). */
public class StructureLeavesGameTest implements FabricGameTest {

    private static final int WALL_X = 6;

    private static final BlockState LEAF = Blocks.SPRUCE_LEAVES.getDefaultState();

    /** A árvore cresce ao lado da parede, e a copa fica a um bloco dela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "structure_leaves", tickLimit = 60)
    public void theTreeGrowsWithoutTouchingTheWall(TestContext context) {
        ServerWorld world = context.getWorld();
        Colony colony = wall(context);
        BlockPos trunk = new BlockPos(4, 2, 4);

        context.setBlockState(trunk.down(), Blocks.GRASS_BLOCK.getDefaultState());
        // Bétula: um carvalho em dez nasce do tamanho grande, com a copa acima do que o teste olha.
        boolean grew = SaplingGenerator.BIRCH.generate(world, world.getChunkManager().getChunkGenerator(),
                context.getAbsolutePos(trunk), Blocks.AIR.getDefaultState(), world.getRandom());
        int before = touching(context);

        context.waitAndRun(5, () -> {
            try {
                context.assertTrue(grew && context.getBlockState(trunk).isIn(BlockTags.LOGS), "controle: a árvore não nasceu");
                context.assertTrue(before > 0, "controle: a copa nasceu longe da parede e o teste não prova nada");
                context.assertTrue(touching(context) == 0,
                        "Regra 718: " + touching(context) + " folha(s) encostadas na parede depois de a árvore crescer");
                context.assertTrue(context.getBlockState(new BlockPos(3, 6, 4)).isIn(BlockTags.LEAVES)
                                || context.getBlockState(new BlockPos(4, 7, 4)).isIn(BlockTags.LEAVES)
                                || context.getBlockState(new BlockPos(4, 6, 4)).isIn(BlockTags.LEAVES),
                        "Regra 718: a árvore perdeu a copa inteira");
            } finally {
                remove(context, colony);
            }
            context.complete();
        });
    }

    /** A folha posta pelo jogador fica, e a que está a dois blocos também. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "structure_leaves", tickLimit = 60)
    public void thePlayersLeafAndTheFarLeafStay(TestContext context) {
        Colony colony = wall(context);
        BlockPos natural = new BlockPos(WALL_X - 1, 4, 2);
        BlockPos player = new BlockPos(WALL_X - 1, 4, 6);
        BlockPos far = new BlockPos(WALL_X - 2, 4, 2);

        context.setBlockState(far, LEAF);
        context.setBlockState(natural, LEAF);
        context.setBlockState(player, LEAF.with(LeavesBlock.PERSISTENT, true));

        context.waitAndRun(5, () -> {
            try {
                context.assertTrue(context.getBlockState(natural).isAir(), "Regra 718: a folha natural ficou na parede");
                context.assertTrue(context.getBlockState(player).isIn(BlockTags.LEAVES), "Regra 718: a folha do jogador saiu");
                context.assertTrue(context.getBlockState(far).isIn(BlockTags.LEAVES), "Regra 718: a folha a dois blocos saiu");
            } finally {
                remove(context, colony);
            }
            context.complete();
        });
    }

    /** Regra 756: a caixa da rua que passa por cima da casa gerada não segura a folha na parede dela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "structure_leaves_street", tickLimit = 60)
    public void theLeafOnTheHouseUnderTheStreetBoxGoes(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(1, 60, 1));
        BlockPos wall = base.add(2, 2, 2);
        BlockPos road = base.add(12, 2, 2);
        BlockBox house = BlockBox.create(base, base.add(5, 5, 5));
        BlockBox street = BlockBox.create(base, base.add(15, 5, 5));

        world.setBlockState(wall, Blocks.SPRUCE_PLANKS.getDefaultState());
        world.setBlockState(road, Blocks.SPRUCE_PLANKS.getDefaultState());

        GeneratedPiece village = new GeneratedPiece(world, Map.of("village/taiga/houses/taiga_small_house_1", house,
                "village/taiga/streets/straight_01", street));

        world.setBlockState(wall.up(), LEAF);
        world.setBlockState(road.up(), LEAF);

        context.waitAndRun(5, () -> {
            try {
                context.assertTrue(BlockProtection.isVillageStreet(world, wall), "controle: a caixa da rua não cobre a casa");
                context.assertTrue(world.getBlockState(wall.up()).isAir(), "Regra 756: a folha ficou na parede debaixo da caixa da rua");
                context.assertTrue(world.getBlockState(road.up()).isIn(BlockTags.LEAVES), "Regra 718: a folha encostada só na rua saiu");
            } finally {
                village.close();
                for (BlockPos at : List.of(wall, wall.up(), road, road.up())) {
                    world.setBlockState(at, Blocks.AIR.getDefaultState());
                }
            }
            context.complete();
        });
    }

    private static Colony wall(TestContext context) {
        BlockPos low = context.getAbsolutePos(new BlockPos(WALL_X, 2, 0));
        BlockPos high = context.getAbsolutePos(new BlockPos(WALL_X + 1, 12, 8));
        ColonyPos center = MinecraftTypeAdapter.toColonyPos(low);
        Colony colony = Colony.create(UUID.randomUUID(), center);

        for (BlockPos at : BlockPos.iterate(new BlockPos(0, 1, 0), new BlockPos(8, 13, 8))) {
            context.setBlockState(at, Blocks.AIR.getDefaultState());
        }
        for (int y = 2; y <= 12; y++) {
            for (int z = 0; z <= 8; z++) {
                context.setBlockState(new BlockPos(WALL_X, y, z), Blocks.COBBLESTONE.getDefaultState());
            }
        }

        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(),
                new ResourceId("minecraft", "village/taiga/houses/taiga_small_house_1"),
                MinecraftTypeAdapter.toColonyPos(new BlockPos(Math.min(low.getX(), high.getX()), low.getY(),
                        Math.min(low.getZ(), high.getZ()))),
                MinecraftTypeAdapter.toColonyPos(new BlockPos(Math.max(low.getX(), high.getX()), high.getY(),
                        Math.max(low.getZ(), high.getZ())))));

        return colony;
    }

    private static void remove(TestContext context, Colony colony) {
        VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        VillageColonyMod.COLONIES.remove(colony.id());
        for (BlockPos at : BlockPos.iterate(new BlockPos(0, 1, 0), new BlockPos(8, 13, 8))) {
            context.setBlockState(at, Blocks.AIR.getDefaultState());
        }
    }

    private static int touching(TestContext context) {
        int leaves = 0;
        for (BlockPos at : BlockPos.iterate(new BlockPos(WALL_X - 1, 2, 0), new BlockPos(WALL_X - 1, 13, 8))) {
            leaves += context.getBlockState(at).isIn(BlockTags.LEAVES) ? 1 : 0;
        }
        return leaves;
    }
}
