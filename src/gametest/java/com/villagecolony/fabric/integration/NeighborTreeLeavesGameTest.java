package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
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

import java.util.List;
import java.util.UUID;

/**
 * Regra 457 (G4 C do jogo da 0.4.209 na taiga: tronco sem copa ao lado da casa do fazendeiro): a árvore vizinha cuja
 * copa entra no lote sai inteira, e não só a folha; não sobra tronco sem copa ao lado da obra.
 */
public class NeighborTreeLeavesGameTest implements FabricGameTest {

    private static final int HEIGHT = 6;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "neighbor_tree_leaves", tickLimit = 20)
    public void theNeighborTreeWhoseCanopyFillsTheLotLeavesWhole(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 2, 1));
        BlockPos trunk = origin.add(6, 0, 2);
        BlockState leaf = Blocks.SPRUCE_LEAVES.getDefaultState().with(LeavesBlock.DISTANCE, 1);
        ConstructionProject project = ConstructionProject.plan(UUID.randomUUID(),
                Blueprint.of(ResourceId.vanilla("test_hut"), List.of(
                        new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("oak_planks")),
                        new BlueprintBlock(new ColonyPos(4, HEIGHT - 1, 4), ResourceId.vanilla("oak_planks")))),
                MinecraftTypeAdapter.toColonyPos(origin));

        try {
            for (BlockPos at : BlockPos.iterate(origin.add(-1, -1, -1), origin.add(9, -1, 6))) {
                world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState());
            }
            world.setBlockState(trunk.down(), Blocks.DIRT.getDefaultState());
            for (int y = 0; y < HEIGHT; y++) {
                world.setBlockState(trunk.up(y), Blocks.SPRUCE_LOG.getDefaultState());
            }
            // A copa vai 2 blocos para cada lado no alto do tronco: a parte oeste cai dentro do lote (x = 4).
            for (BlockPos at : BlockPos.iterate(trunk.add(-2, HEIGHT - 2, -2), trunk.add(2, HEIGHT - 1, 2))) {
                if (world.getBlockState(at).isAir()) {
                    world.setBlockState(at, leaf);
                }
            }
            world.setBlockState(trunk.up(HEIGHT), leaf);

            boolean ready = SitePreparation.prepareTreesForOpening(world, project);

            context.assertTrue(ready, "o lote não ficou pronto");
            for (int y = 0; y < HEIGHT; y++) {
                context.assertTrue(!world.getBlockState(trunk.up(y)).isOf(Blocks.SPRUCE_LOG),
                        "Regra 457: sobrou tronco sem copa da árvore vizinha em " + trunk.up(y).toShortString());
            }
        } finally {
            for (BlockPos at : BlockPos.iterate(origin.add(-2, -1, -2), origin.add(10, HEIGHT + 2, 7))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }
}
