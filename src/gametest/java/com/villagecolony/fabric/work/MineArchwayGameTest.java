package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFloor;
import com.villagecolony.fabric.integration.MineMouths;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.Set;
import java.util.UUID;

/** Regra 604: o vão do arco da mina fica livre — o piso da mina não o tampa, e o entulho que já está nele sai. */
public class MineArchwayGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_archway", tickLimit = 20)
    public void theArchwayStaysOpen(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(3, 3, 3));
        BlockPos from = mouth.add(-3, -1, -3);
        BlockPos to = mouth.add(4, 5, 4);
        UUID colony = UUID.randomUUID();
        for (BlockPos at : BlockPos.iterate(from, to)) {
            world.setBlockState(at, (at.getY() < mouth.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
        }
        VillageColonyMod.MINES.open(colony, MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH));
        MineMouths.remember(colony, mouth, Direction.SOUTH);
        try {
            // O vão tem as 3 pistas da boca, do lado anti-horário da descida, e a fileira de fora.
            BlockPos side = mouth.offset(Direction.SOUTH.rotateYCounterclockwise());
            BlockPos dug = side.up();
            context.assertFalse(MineFloor.patch(world, dug, Set.of(MinecraftTypeAdapter.toColonyPos(dug))),
                    "Regra 604: o piso da mina tampou o vão do arco em " + side.toShortString());
            context.assertTrue(world.getBlockState(side).isAir(), "Regra 604: o vão do arco ganhou bloco");

            BlockPos outside = side.offset(Direction.NORTH);
            world.setBlockState(side.up(2), Blocks.COBBLESTONE.getDefaultState());
            world.setBlockState(outside, Blocks.DIRT.getDefaultState());
            world.setBlockState(mouth, Blocks.OAK_PLANKS.getDefaultState());
            MineBunkers.clearAll();
            MineBunkers.pass(world);

            context.assertTrue(world.getBlockState(side.up(2)).isAir() && world.getBlockState(outside).isAir(),
                    "Regra 604: o entulho ficou no vão do arco");
            context.assertTrue(world.getBlockState(mouth).isOf(Blocks.OAK_PLANKS), "o bloco trabalhado fica");
            context.assertTrue(world.getBlockState(side.down()).isOf(Blocks.STONE), "o piso sob o vão fica");
        } finally {
            VillageColonyMod.MINES.removeOfColony(colony);
            MineMouths.forget(colony);
            for (BlockPos at : BlockPos.iterate(from, to)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
        }
        context.complete();
    }
}
