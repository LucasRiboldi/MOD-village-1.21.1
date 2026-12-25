package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.fabric.world.ColonyTrees;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * Regras 655 e 656 (jogo da 0.4.306, notas 2 a 6): feno solto, vaso no buraco e planta sem apoio saem do chão antes do plano
 * de alturas, e a muda plantada anda com o chão em vez de ficar num poço.
 */
public class GroundClutterGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_clutter", tickLimit = 60)
    public void whatHoldsTheColumnLeavesBeforeTheLevelling(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 3_710_000, (x, z) -> 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID house = GradeRampGameTest.house(world, colonyId, base, 10, 20, 10);
        BlockPos hay = base.add(12, 11, 12);
        BlockPos pot = base.add(16, 10, 12);
        BlockPos levelPot = base.add(20, 11, 12);
        BlockPos bush = base.add(8, 13, 12);
        BlockPos roofHay = base.add(12, 14, 22);

        world.setBlockState(hay, Blocks.HAY_BLOCK.getDefaultState());
        world.setBlockState(hay.up(), Blocks.HAY_BLOCK.getDefaultState());
        world.setBlockState(pot, Blocks.POTTED_CACTUS.getDefaultState());
        world.setBlockState(levelPot, Blocks.POTTED_CACTUS.getDefaultState());
        world.setBlockState(roofHay, Blocks.HAY_BLOCK.getDefaultState());
        world.setBlockState(bush, Blocks.DEAD_BUSH.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);

        context.waitAndRun(2, () -> {
            try {
                context.assertTrue(world.getBlockState(bush).isOf(Blocks.DEAD_BUSH), "o arbusto caiu antes do teste");
                GradeRampGameTest.apply(world, colony);

                context.assertTrue(world.getBlockState(hay).isAir() && world.getBlockState(hay.up()).isAir(),
                        "Regra 655: o feno solto ficou no chão");
                context.assertTrue(world.getBlockState(bush).isAir(), "Regra 655: a planta sem apoio ficou no ar");
                context.assertTrue(world.getBlockState(pot).isOf(Blocks.GRASS_BLOCK),
                        "Regra 655: o buraco do vaso devia ser chão, é " + world.getBlockState(pot));
                context.assertTrue(world.getBlockState(levelPot).isOf(Blocks.POTTED_CACTUS), "o vaso no nível do chão saiu");
                context.assertTrue(world.getBlockState(roofHay).isOf(Blocks.HAY_BLOCK), "o feno da casa saiu");
            } finally {
                VillageColonyMod.BUILDINGS.remove(house);
                GradeWork.forget(colonyId);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "ground_clutter_sapling", tickLimit = 60)
    public void thePlantedSaplingRisesWithTheGround(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 3_711_000, (x, z) -> x == 14 && z == 14 ? 7 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID house = GradeRampGameTest.house(world, colonyId, base, 10, 20, 10);
        BlockPos bed = base.add(14, 7, 14);

        world.setBlockState(bed, Blocks.ROOTED_DIRT.getDefaultState());
        world.setBlockState(bed.up(), Blocks.OAK_SAPLING.getDefaultState());
        ColonyTrees.planted(bed);

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);

                int top = GradeRampGameTest.top(world, bed.getX(), bed.getZ());
                BlockPos ground = bed.withY(top);

                context.assertTrue(top == base.getY() + 10, "Regra 656: a muda ficou no buraco, com o chão em "
                        + (top - base.getY()) + " e as vizinhas em 10");
                context.assertTrue(world.getBlockState(ground.up()).isOf(Blocks.OAK_SAPLING),
                        "Regra 656: a muda não subiu com o chão");
                context.assertTrue(ColonyTrees.isPlanted(ground) && !ColonyTrees.isPlanted(bed),
                        "Regra 656: a marca da muda da vila não andou com ela");
            } finally {
                ColonyTrees.forget(bed);
                VillageColonyMod.BUILDINGS.remove(house);
                GradeWork.forget(colonyId);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }
}
