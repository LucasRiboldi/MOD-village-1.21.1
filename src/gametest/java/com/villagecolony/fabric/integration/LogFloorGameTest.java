package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.gametest.ColonyFixture;
import com.villagecolony.gametest.GeneratedPiece;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

/** Regra 728: o piso de tora em pé da casa da vila é chão. Quem sobe no baú dela acha o caminho da porta. */
public class LogFloorGameTest implements FabricGameTest {

    private static final String HOUSE = "village/savanna/houses/savanna_small_house_7";
    private static final BlockPos CHEST = new BlockPos(2, 1, 4);
    private static final BlockPos OUTSIDE = new BlockPos(3, 1, 6);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "log_floor_house", tickLimit = 80)
    public void whoStandsOnTheChestOfTheSmallHouseWalksOut(TestContext context) {
        ServerWorld world = context.getWorld();
        // No mundo, e não na arena: a arena girada giraria a casa.
        BlockPos corner = context.getAbsolutePos(BlockPos.ORIGIN).add(0, 40, 0);
        var template = world.getStructureTemplateManager().getTemplateOrBlank(Identifier.ofVanilla(HOUSE));

        template.place(world, corner, corner, new StructurePlacementData(), world.getRandom(), Block.NOTIFY_LISTENERS);

        GeneratedPiece piece = new GeneratedPiece(world, HOUSE, BlockBox.create(corner, corner.add(6, 6, 6)));
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(corner);
        VillagerEntity villager = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, corner.add(CHEST).up());

        // O chão só é medido dentro da caixa da vila (ColonyPathing).
        fixture.colony().restoreBounds(new VillageBounds(corner.getX() - 2, corner.getY(), corner.getZ() - 2, corner.getX() + 8,
                corner.getY() + 8, corner.getZ() + 8));
        VillageColonyMod.WORKERS.register(villager.getUuid(), fixture.colony().id());
        fixture.owning(villager.getUuid());
        villager.setAiDisabled(true);

        context.waitAndRun(5, () -> {
            try {
                context.assertTrue(world.getBlockState(corner.add(CHEST)).isOf(Blocks.CHEST), "a planta não pôs o baú onde se esperava");

                // De pé no baú, como o construtor ficou no jogo.
                villager.refreshPositionAndAngles(corner.getX() + 2.5, corner.getY() + 1.875, corner.getZ() + 4.5, 0, 0);
                villager.setOnGround(true);

                var path = villager.getNavigation().findPathTo(corner.add(OUTSIDE), 0);

                context.assertTrue(path != null && path.reachesTarget(),
                        "Regra 728: de cima do baú não há caminho até a porta: " + (path == null ? "sem caminho"
                                : "parou em " + path.getEnd()));
            } finally {
                villager.discard();
                fixture.cleanUp();
                piece.close();
                for (BlockPos at : BlockPos.iterate(corner, corner.add(6, 6, 6))) {
                    world.setBlockState(at.toImmutable(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                }
            }

            context.complete();
        });
    }

    /** O tronco solto continua fora do caminho (Regra 287). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "log_floor_trunk", tickLimit = 20)
    public void theTopOfATrunkIsStillNoGround(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos trunk = context.getAbsolutePos(new BlockPos(3, 2, 3));

        world.setBlockState(trunk, Blocks.ACACIA_LOG.getDefaultState());

        try {
            context.assertFalse(ColonyPathing.isHouseFloor(world, trunk), "o tronco solto virou piso de casa");
        } finally {
            world.setBlockState(trunk, Blocks.AIR.getDefaultState());
        }

        context.complete();
    }
}
