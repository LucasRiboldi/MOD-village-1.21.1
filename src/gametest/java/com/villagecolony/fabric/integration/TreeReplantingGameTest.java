package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/** O replantio do lenhador diante de uma obra da colônia. */
public final class TreeReplantingGameTest implements FabricGameTest {

    /**
     * Árvore cortada dentro de uma obra aberta não volta como rebento —
     * regra do autor, 2026-09-30.
     *
     * <p>No espaço escolhido para uma obra não nasce rebento de outra regra.
     * O replantio do lenhador era a segunda porta, ao lado do viveiro do
     * fazendeiro: ele só olhava se o lugar estava livre e se o chão aceitava.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_replanting")
    public void aTreeCutInsideAnOpenBuildIsNotReplanted(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(3, 2, 3));

        world.setBlockState(base.down(), Blocks.GRASS_BLOCK.getDefaultState());
        world.setBlockState(base, Blocks.AIR.getDefaultState());

        UUID colony = UUID.randomUUID();
        ConstructionProject project = ConstructionProject.plan(
                colony,
                Blueprint.of(
                        ResourceId.vanilla("village/plains/houses/replant_lot"),
                        List.of(
                                new BlueprintBlock(new ColonyPos(-1, -1, -1), ResourceId.vanilla("oak_planks")),
                                new BlueprintBlock(new ColonyPos(1, 2, 1), ResourceId.vanilla("oak_planks")))),
                MinecraftTypeAdapter.toColonyPos(base));
        VillageColonyMod.CONSTRUCTIONS.register(project);

        try {
            TreeReplanting.replant(world, TreeSpecies.OAK, base);

            context.assertTrue(
                    world.getBlockState(base).isAir(),
                    "o lenhador replantou dentro de uma obra aberta: "
                            + world.getBlockState(base).getBlock());
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony);
        }

        context.complete();
    }

    /** Regras 199 e 826: até 5 blocos de uma estrutura, onde a copa ainda a alcança, a árvore não volta; a partir de 6, volta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_replanting_near", tickLimit = 20)
    public void noSaplingWhereTheCrownWouldReachAStructure(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(1, 54, 1));

        world.setBlockState(base.down(), Blocks.DIRT.getDefaultState());

        Building near = buildingAt(base.east(5));
        Building far = buildingAt(base.east(6));

        try {
            VillageColonyMod.BUILDINGS.register(near);
            TreeReplanting.replant(world, TreeSpecies.OAK, base);
            context.assertTrue(world.getBlockState(base).isAir(), "replantou a 5 blocos de uma estrutura");
            VillageColonyMod.BUILDINGS.remove(near.id());

            VillageColonyMod.BUILDINGS.register(far);
            TreeReplanting.replant(world, TreeSpecies.OAK, base);
            context.assertTrue(world.getBlockState(base).isOf(Blocks.OAK_SAPLING), "não replantou a 6 blocos da estrutura");
        } finally {
            VillageColonyMod.BUILDINGS.remove(near.id());
            VillageColonyMod.BUILDINGS.remove(far.id());
            world.setBlockState(base, Blocks.AIR.getDefaultState());
            world.setBlockState(base.down(), Blocks.AIR.getDefaultState());
        }

        context.complete();
    }

    /** Regra 637: onde o lenhador não chegou, a muda não volta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_replanting_far", tickLimit = 20)
    public void noSaplingWhereTheLumberjackCouldNotReach(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(1, 60, 1));
        BlockPos other = base.east(2);

        for (BlockPos at : List.of(base, other)) {
            world.setBlockState(at.down(), Blocks.DIRT.getDefaultState());
        }

        try {
            TreeReplanting.refuseAt(world, base);
            TreeReplanting.replant(world, TreeSpecies.OAK, base);
            TreeReplanting.replant(world, TreeSpecies.OAK, other);
            context.assertTrue(world.getBlockState(base).isAir(), "Regra 637: a muda voltou onde o lenhador não chega");
            context.assertTrue(world.getBlockState(other).isOf(Blocks.OAK_SAPLING), "controle: a árvore alcançada não voltou");
        } finally {
            for (BlockPos at : List.of(base, other)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
                world.setBlockState(at.down(), Blocks.AIR.getDefaultState());
            }
        }

        context.complete();
    }

    private static Building buildingAt(BlockPos at) {
        ColonyPos pos = new ColonyPos(at.getX(), at.getY(), at.getZ());

        return new Building(UUID.randomUUID(), UUID.randomUUID(), ResourceId.vanilla("replant_test"), pos, pos, false);
    }
}
