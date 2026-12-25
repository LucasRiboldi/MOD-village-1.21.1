package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.fabric.work.WalkLegs;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

/** Regra 698: a caminhada longa dá a volta no lago em vez de atravessá-lo em linha reta. */
public class DryLegsGameTest implements FabricGameTest {

    private static final int LENGTH = 80;
    private static final int WIDTH = 64;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "dry_legs", tickLimit = 40)
    public void theLongWalkGoesAroundTheLake(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = new BlockPos(2_700_000, 120, 2_700_000);
        BlockPos from = base.add(4, 1, 32);
        BlockPos to = base.add(76, 1, 32);

        force(world, base, true);
        for (int x = 0; x <= LENGTH; x++) {
            for (int z = 0; z <= WIDTH; z++) {
                // O lago ocupa o meio; a passagem seca fica no sul, a 24 blocos da linha reta.
                boolean lake = x >= 20 && x <= 60 && z <= 54;
                world.setBlockState(base.add(x, -1, z), Blocks.STONE.getDefaultState(), 18);
                world.setBlockState(base.add(x, 0, z), lake ? Blocks.WATER.getDefaultState()
                        : Blocks.STONE.getDefaultState(), 18);
            }
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(from);
        VillagerEntity villager = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, from);
        villager.setAiDisabled(true);

        try {
            DryLegs.clearAll();
            BlockPos at = from;
            StringBuilder walked = new StringBuilder();

            for (int leg = 0; leg < 12 && at.getSquaredDistance(to) > 24 * 24; leg++) {
                Optional<BlockPos> next = WalkLegs.towards(world, at, to);
                context.assertTrue(next.isPresent(), "Regra 698: sem perna em " + at + ", depois de" + walked);
                walked.append(' ').append(next.get().subtract(base).toShortString());
                context.assertTrue(world.getFluidState(next.get().down()).isEmpty(), "Regra 698: perna na água:" + walked);
                context.assertFalse(DryLegs.crossesWater(world, at, next.get()) && next.get().getSquaredDistance(at) > 32 * 32,
                        "Regra 698: a perna atravessa o lago:" + walked);
                at = next.get();
            }

            context.assertTrue(at.getSquaredDistance(to) <= 24 * 24, "Regra 698: as pernas não chegaram ao outro lado:" + walked);

            context.assertTrue(ColonyPathing.legToward(villager, to).equals(to), "ADR-004: o aldeão de fora anda como no jogo");
            VillageColonyMod.WORKERS.register(villager.getUuid(), fixture.colony().id());
            fixture.owning(villager.getUuid());
            BlockPos leg = ColonyPathing.legToward(villager, to);
            context.assertFalse(leg.equals(to), "Regra 698: sem rua, o cérebro do jogo mandou o aldeão direto pelo lago");
            context.assertTrue(DryLegs.around(world, from, base.add(12, 1, 32)).isEmpty(), "a linha seca não pede volta");

            // Sem passagem seca, ele vai como antes.
            for (int x = 20; x <= 60; x++) {
                for (int z = 55; z <= WIDTH; z++) {
                    world.setBlockState(base.add(x, 0, z), Blocks.WATER.getDefaultState(), 18);
                }
            }
            DryLegs.clearAll();
            context.assertTrue(DryLegs.around(world, from, to).isEmpty(), "sem volta a seco, a caminhada segue como antes");
        } finally {
            DryLegs.clearAll();
            villager.discard();
            fixture.cleanUp();
            for (BlockPos at : BlockPos.iterate(base.down(), base.add(LENGTH, 0, WIDTH))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }
            force(world, base, false);
        }

        context.complete();
    }

    private static void force(ServerWorld world, BlockPos base, boolean forced) {
        for (int cx = (base.getX() >> 4) - 1; cx <= ((base.getX() + LENGTH) >> 4) + 1; cx++) {
            for (int cz = (base.getZ() >> 4) - 1; cz <= ((base.getZ() + WIDTH) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, forced);
                world.getChunk(cx, cz);
            }
        }
    }
}
