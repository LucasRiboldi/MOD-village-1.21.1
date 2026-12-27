package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;

/** Regra 607: a fuga não abre bloco com água atrás, e o tampão dela fecha todos os furos. */
public class EscapeFloodGameTest implements FabricGameTest {

    private static final int DEEP = 12;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "escape_flood", tickLimit = 20)
    public void theTunnelNeverOpensARockWithWaterBehind(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos feet = context.getAbsolutePos(new BlockPos(3, 3, 3));
        block(world, feet, DEEP);
        world.setBlockState(feet, Blocks.AIR.getDefaultState());
        world.setBlockState(feet.up(), Blocks.AIR.getDefaultState());
        // Água atrás da primeira pedra em cada rumo, menos no oeste.
        for (Direction way : Direction.Type.HORIZONTAL) {
            if (way != Direction.WEST) {
                world.setBlockState(feet.offset(way, 2), Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
        try {
            context.assertTrue(ClimbTerrain.tunnelWay(world, feet, feet.east(20)).filter(Direction.WEST::equals).isPresent(),
                    "Regra 607: o túnel da fuga ia abrir a pedra com água atrás: "
                            + ClimbTerrain.tunnelWay(world, feet, feet.east(20)));
        } finally {
            clear(world, feet, DEEP);
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "escape_backfill_all", tickLimit = 20)
    public void theBackfillClosesEveryHole(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos feet = context.getAbsolutePos(new BlockPos(3, 3, 3));
        block(world, feet, DEEP);
        BlockPos chest = feet.west(2);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(feet);
        VillagerEntity digger = EntityType.VILLAGER.create(world);
        VillageColonyMod.WORKERS.register(digger.getUuid(), fixture.colony().id());
        BlockPos busy = feet;
        BlockPos flooded = feet.east();
        BlockPos unpaid = feet.east().up();
        VillagerEntity standing = EntityType.VILLAGER.create(world);
        try {
            for (BlockPos at : List.of(busy, flooded, unpaid)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            // O baú paga um furo só: os outros usam a pedra da mina, porque ficam debaixo da terra.
            ChestDepositor.deposit(world, MinecraftTypeAdapter.toColonyPos(chest), Items.COBBLESTONE, 1);
            for (BlockPos at : List.of(busy, flooded, unpaid)) {
                EscapeBackfill.dug(digger.getUuid(), at, List.of(new ItemStack(Items.COBBLESTONE)));
            }
            world.setBlockState(flooded, Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
            standing.refreshPositionAndAngles(busy, 0, 0);
            standing.setAiDisabled(true);
            world.spawnEntity(standing);

            EscapeBackfill.begin(digger.getUuid(), MinecraftTypeAdapter.toColonyPos(chest));
            for (int pass = 0; pass < 4; pass++) {
                EscapeBackfill.tick(world);
            }
            context.assertTrue(world.getBlockState(busy).isAir(), "o tampão enterrou quem estava no furo");
            context.assertTrue(world.getBlockState(flooded).isOf(Blocks.COBBLESTONE),
                    "Regra 607: o furo com água ficou aberto");
            context.assertTrue(world.getBlockState(unpaid).isOf(Blocks.COBBLESTONE),
                    "Regra 607: o furo sem pedregulho no baú ficou aberto debaixo da terra");
            standing.discard();
            for (int pass = 0; pass < 4; pass++) {
                EscapeBackfill.tick(world);
            }
            context.assertTrue(world.getBlockState(busy).isOf(Blocks.COBBLESTONE),
                    "Regra 607: o tampão desistiu do furo onde havia alguém");
            context.assertTrue(ChestWithdrawer.countIn(world, MinecraftTypeAdapter.toColonyPos(chest),
                    Items.COBBLESTONE) == 0, "o tampão gasta primeiro o que há no baú");
        } finally {
            standing.discard();
            EscapeBackfill.forget(digger.getUuid());
            VillageColonyMod.WORKERS.remove(digger.getUuid());
            fixture.cleanUp();
            clear(world, feet, DEEP);
        }
        context.complete();
    }

    private static void block(ServerWorld world, BlockPos feet, int up) {
        for (BlockPos at : BlockPos.iterate(feet.add(-3, -1, -3), feet.add(3, up, 3))) {
            world.setBlockState(at, Blocks.STONE.getDefaultState());
        }
    }

    private static void clear(ServerWorld world, BlockPos feet, int up) {
        for (BlockPos at : BlockPos.iterate(feet.add(-3, -1, -3), feet.add(3, up, 3))) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        }
    }
}
