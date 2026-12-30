package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.fabric.integration.EditLedger;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** Regra 792: sete filhotes morreram em arbustos de fruta doce colados numa casa, no jogo da 0.4.347. */
public class ThornBushesGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "thorn_bush_street", tickLimit = 20)
    public void theBushBesideTheStreetGoesAndTheFarOneStays(TestContext context) {
        Arena.floor(context, 8, 1, Blocks.GRASS_BLOCK.getDefaultState());
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = village(context);
        BlockPos beside = bush(context, new BlockPos(2, 2, 2));
        BlockPos far = bush(context, new BlockPos(6, 2, 6));
        BlockPos players = bush(context, new BlockPos(1, 2, 4));
        context.setBlockState(new BlockPos(2, 1, 3), Blocks.DIRT_PATH);
        EditLedger.player(world, players, Blocks.AIR.getDefaultState(), world.getBlockState(players));

        try {
            for (int pass = 0; pass < 4; pass++) {
                ThornBushes.pass(world, fixture.colony());
            }

            context.assertTrue(world.isAir(beside), "Regra 792: o arbusto encostado na rua ficou");
            context.assertTrue(world.getBlockState(far).isOf(Blocks.SWEET_BERRY_BUSH), "Regra 792: o arbusto longe da rua saiu");
            context.assertTrue(world.getBlockState(players).isOf(Blocks.SWEET_BERRY_BUSH), "Regra 792: o arbusto do jogador saiu");
        } finally {
            clean(context, fixture);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 20)
    public void theBushAgainstTheWallCounts(TestContext context) {
        BlockPos wall = context.getAbsolutePos(new BlockPos(4, 2, 4));
        BlockPos beside = bush(context, new BlockPos(3, 2, 4));
        BlockPos far = bush(context, new BlockPos(2, 2, 4));
        List<BlockBox> house = List.of(new BlockBox(wall));

        context.assertTrue(ThornBushes.touches(context.getWorld(), house, beside), "Regra 792: o arbusto colado na parede não conta");
        context.assertFalse(ThornBushes.touches(context.getWorld(), house, far), "Regra 792: o arbusto a dois blocos conta");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "thorn_bush_child", tickLimit = 40)
    public void theChildCaughtInABushIsFreed(TestContext context) {
        Arena.floor(context, 8, 1, Blocks.GRASS_BLOCK.getDefaultState());
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = village(context);
        BlockPos at = bush(context, new BlockPos(4, 2, 4));
        BlockPos other = bush(context, new BlockPos(6, 2, 6));
        VillagerEntity child = context.spawnEntity(EntityType.VILLAGER, new BlockPos(4, 2, 4));
        child.setBaby(true);
        child.setAiDisabled(true);

        context.waitAndRun(5, () -> {
            try {
                ThornBushes.freeTheCaught(world, fixture.colony());
                context.assertTrue(world.isAir(at), "Regra 792: o filhote continua dentro do arbusto");
                context.assertTrue(world.getBlockState(other).isOf(Blocks.SWEET_BERRY_BUSH), "Regra 792: saiu o arbusto vazio");
            } finally {
                child.discard();
                clean(context, fixture);
            }

            context.complete();
        });
    }

    private static ColonyFixture village(TestContext context) {
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 2, 4));
        BlockPos from = context.getAbsolutePos(new BlockPos(0, 1, 0));

        fixture.colony().restoreBounds(new VillageBounds(from.getX(), from.getY(), from.getZ(), from.getX() + 7, from.getY() + 4,
                from.getZ() + 7));

        return fixture;
    }

    private static BlockPos bush(TestContext context, BlockPos at) {
        BlockPos pos = context.getAbsolutePos(at);

        context.getWorld().setBlockState(pos.down(), Blocks.GRASS_BLOCK.getDefaultState());
        context.getWorld().setBlockState(pos, Blocks.SWEET_BERRY_BUSH.getDefaultState().with(SweetBerryBushBlock.AGE, 2));

        return pos;
    }

    private static void clean(TestContext context, ColonyFixture fixture) {
        fixture.cleanUp();
        Arena.clear(context, new BlockPos(0, 1, 0), new BlockPos(7, 4, 7));
    }
}
