package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** A folha que já estava encostada na construção sai na volta da varredura (Regra 718). */
public class LeafSweepGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "leaf_sweep", tickLimit = 60)
    public void theOldLeafOnTheWallIsSweptAway(TestContext context) {
        sweeps(context, "village/taiga/houses/taiga_small_house_1", true);
    }

    /** A praça da planície tem árvore na planta: a folha dentro dela é peça da construção. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "leaf_sweep", tickLimit = 60)
    public void theLeafOfThePlanStays(TestContext context) {
        sweeps(context, "village/plains/town_centers/plains_meeting_point_3", false);
    }

    private static void sweeps(TestContext context, String plan, boolean goes) {
        ServerWorld world = context.getWorld();
        BlockPos wall = new BlockPos(4, 3, 4);
        BlockPos leaf = new BlockPos(5, 3, 4);
        BlockPos corner = context.getAbsolutePos(wall);
        BlockPos other = context.getAbsolutePos(leaf);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(corner));

        context.setBlockState(leaf, Blocks.ACACIA_LEAVES.getDefaultState());
        context.waitAndRun(3, () -> {
            context.setBlockState(wall, Blocks.COBBLESTONE.getDefaultState());
            VillageColonyMod.COLONIES.register(colony);
            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(), new ResourceId("minecraft", plan),
                    MinecraftTypeAdapter.toColonyPos(new BlockPos(Math.min(corner.getX(), other.getX()), corner.getY(),
                            Math.min(corner.getZ(), other.getZ()))),
                    MinecraftTypeAdapter.toColonyPos(new BlockPos(Math.max(corner.getX(), other.getX()), corner.getY(),
                            Math.max(corner.getZ(), other.getZ())))));

            try {
                context.assertTrue(context.getBlockState(leaf).isIn(BlockTags.LEAVES), "controle: a folha saiu antes da varredura");
                int removed = StructureLeaves.sweepNext(world, colony);
                context.assertTrue((removed == 1) == goes && context.getBlockState(leaf).isAir() == goes,
                        "Regra 718: a varredura tirou " + removed + " folha(s) da planta " + plan);
            } finally {
                VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
                VillageColonyMod.COLONIES.remove(colony.id());
                context.setBlockState(leaf, Blocks.AIR.getDefaultState());
                context.setBlockState(wall, Blocks.AIR.getDefaultState());
            }
            context.complete();
        });
    }
}
