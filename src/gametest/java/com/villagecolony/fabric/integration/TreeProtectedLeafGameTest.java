package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.UUID;

/**
 * Regra 431 (V2): a folha da copa que encosta numa obra da colônia fica, mas não segura o tronco — a árvore sai
 * inteira e não sobra pedaço de tronco no mundo.
 */
public class TreeProtectedLeafGameTest implements FabricGameTest {

    private static final int HEIGHT = 6;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_protected_leaf")
    public void aLeafTouchingABuildingDoesNotKeepTheTrunk(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = context.getAbsolutePos(new BlockPos(4, 2, 4));
        BlockState leaf = Blocks.SPRUCE_LEAVES.getDefaultState().with(LeavesBlock.DISTANCE, 1);

        try {
            world.setBlockState(base.down(), Blocks.DIRT.getDefaultState());
            for (int y = 0; y < HEIGHT; y++) {
                world.setBlockState(base.up(y), Blocks.SPRUCE_LOG.getDefaultState());
            }
            for (int y = HEIGHT - 2; y < HEIGHT; y++) {
                for (Direction side : Direction.Type.HORIZONTAL) {
                    world.setBlockState(base.up(y).offset(side), leaf);
                }
            }
            world.setBlockState(base.up(HEIGHT), leaf);
            BlockPos touching = base.up(HEIGHT - 1).east();
            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colonyId, ResourceId.vanilla("hut"),
                    MinecraftTypeAdapter.toColonyPos(touching), MinecraftTypeAdapter.toColonyPos(touching.east(2))));
            context.assertTrue(BlockProtection.isColonyBuilt(touching), "a folha devia estar dentro da obra");

            TreeHarvester.Plan plan = TreeHarvester.plan(world, base);

            context.assertTrue(!plan.isEmpty() && plan.blocks().size() == HEIGHT,
                    "Regra 431: a folha dentro da obra não pode segurar o tronco; o tronco inteiro devia sair: "
                            + plan.blocks());
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colonyId);
            for (BlockPos at : BlockPos.iterate(base.add(-2, -1, -2), base.add(4, HEIGHT + 1, 2))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }
}
