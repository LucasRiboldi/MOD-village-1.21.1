package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LadderBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Regra 805: o caminho não passa onde o tapete ergue o aldeão e a cabeça bate na viga. */
public class LowCeilingPathGameTest implements FabricGameTest {

    private static final int FEET = 2;

    /** Só a peça baixa ergue: ao lado da escada de mão se passa de pé, e o tapete sem teto não atrapalha. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    public void onlyTheLowPieceUnderTheCeilingBlocks(TestContext context) {
        BlockPos feet = new BlockPos(3, FEET, 3);
        BlockPos at = context.getAbsolutePos(feet);
        float height = EntityType.VILLAGER.getHeight();

        context.setBlockState(feet.up(2), Blocks.STONE);
        context.setBlockState(feet, Blocks.WHITE_CARPET);
        context.assertTrue(ColonyPathing.hitsTheCeiling(context.getWorld(), at, height), "Regra 805: tapete embaixo da pedra é passagem");

        context.setBlockState(feet.north(), Blocks.STONE);
        context.setBlockState(feet, Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.SOUTH));
        context.assertFalse(ColonyPathing.hitsTheCeiling(context.getWorld(), at, height), "Regra 805: a escada de mão fechou a passagem");

        context.setBlockState(feet, Blocks.WHITE_CARPET);
        context.setBlockState(feet.up(2), Blocks.AIR);
        context.assertFalse(ColonyPathing.hitsTheCeiling(context.getWorld(), at, height), "Regra 805: tapete sem teto fechou a passagem");
        context.complete();
    }

    /**
     * A casa do pastor da taiga: tapete no chão, viga dois blocos acima. O caminho do jogo passava ali, e o aldeão parava
     * encostado nela; aqui há outra passagem, sem tapete, mais longe.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "low_ceiling_path", tickLimit = 400)
    public void theCarpetUnderTheBeamIsNotAWay(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos from = context.getAbsolutePos(new BlockPos(1, FEET, 1));
        BlockPos goal = context.getAbsolutePos(new BlockPos(6, FEET, 1));

        world.setTimeOfDay(1_000);
        for (BlockPos at : BlockPos.iterate(new BlockPos(0, 1, 0), new BlockPos(7, 6, 7))) {
            boolean wall = at.getX() == 3 && at.getY() >= FEET && !(at.getY() < FEET + 2 && (at.getZ() == 1 || at.getZ() == 6));
            context.setBlockState(at, at.getY() == 1 || wall ? Blocks.STONE : Blocks.AIR);
        }
        context.setBlockState(new BlockPos(3, FEET, 1), Blocks.WHITE_CARPET);

        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, FEET, 1));
        var worker = EntityType.VILLAGER.create(world);
        worker.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0, 0);
        world.spawnEntity(worker);
        fixture.owning(worker.getUuid());
        VillageColonyMod.WORKERS.register(worker.getUuid(), fixture.colony().id()).assign(ProfessionType.SHEPHERD);
        WorkTargets.set(worker.getUuid(), goal, 0);

        int[] tick = {0};

        context.forEachRemainingTick(() -> {
            if (worker.isRemoved()) {
                return;
            }

            boolean there = worker.getBlockPos().isWithinDistance(goal, 1.5);

            if (there || ++tick[0] == 360) {
                String at = worker.getBlockPos().subtract(from).toShortString();
                WorkTargets.clear(worker.getUuid());
                worker.discard();
                fixture.cleanUp();
                BlockPos.iterate(new BlockPos(0, 1, 0), new BlockPos(7, 6, 7)).forEach(cell -> context.setBlockState(cell, Blocks.AIR));
                context.assertTrue(there, "Regra 805: ele parou em " + at + ", com a cabeça na viga, e não deu a volta");
                context.complete();
            }
        });
    }
}
