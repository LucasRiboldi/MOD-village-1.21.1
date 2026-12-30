package com.villagecolony.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/**
 * {@link Arena#clear} deixa a caixa vazia como o jogo deixa a da estrutura: só ar, baú esvaziado antes de sumir
 * (nada cai no chão) e nenhuma entidade que não seja jogador.
 */
public class ArenaClearGameTest implements FabricGameTest {

    private static final int Y = 40;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "arena_clear")
    public void theClearLeavesOnlyAirWithNoDropsAndNoEntities(TestContext context) {
        BlockPos stone = new BlockPos(2, Y, 2);
        BlockPos chest = new BlockPos(4, Y, 4);
        context.setBlockState(stone, Blocks.STONE.getDefaultState());
        context.setBlockState(chest, Blocks.CHEST.getDefaultState());
        ((ChestBlockEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(chest)))
                .setStack(0, new ItemStack(Items.COBBLESTONE, 64));
        BlockPos itemAt = context.getAbsolutePos(new BlockPos(6, Y + 1, 6));
        context.getWorld().spawnEntity(new ItemEntity(context.getWorld(), itemAt.getX() + 0.5, itemAt.getY(),
                itemAt.getZ() + 0.5, new ItemStack(Items.SNOWBALL, 16)));

        Arena.clear(context, new BlockPos(0, Y - 1, 0), new BlockPos(8, Y + 3, 8));

        context.assertTrue(context.getBlockState(stone).isAir(), "a pedra ficou na arena");
        context.assertTrue(context.getBlockState(chest).isAir(), "o baú ficou na arena");
        BlockPos low = context.getAbsolutePos(new BlockPos(-2, Y - 2, -2));
        BlockPos high = context.getAbsolutePos(new BlockPos(10, Y + 5, 10));
        Box around = new Box(low.getX(), low.getY(), low.getZ(), high.getX(), high.getY(), high.getZ());
        var left = context.getWorld().getEntitiesByClass(Entity.class, around, entity -> !(entity instanceof PlayerEntity));
        context.assertTrue(left.isEmpty(), "sobrou entidade na arena (item do chão ou o conteúdo do baú derramado): " + left);
        context.complete();
    }
}
