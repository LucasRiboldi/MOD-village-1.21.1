package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.fabric.integration.BenchPresence;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** Regras 533 e 534: o bosque do lenhador, as folhas soltas, a plantação inteira e o adubo da compostagem. */
public class BenchGrowthGameTest implements FabricGameTest {

    private static Colony colonyAt(TestContext context, BlockPos center) {
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(center)));
        VillageColonyMod.COLONIES.register(colony);
        BenchPresence.forget(colony.id());
        return colony;
    }

    private static void forget(Colony colony) {
        BenchPresence.forget(colony.id());
        VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        VillageColonyMod.COLONIES.remove(colony.id());
    }

    private static Building building(TestContext context, Colony colony, ResourceId blueprint, BlockPos min, BlockPos max) {
        ColonyPos from = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(min));
        ColonyPos to = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(max));
        Building house = new Building(UUID.randomUUID(), colony.id(), blueprint, from, to, true);
        VillageColonyMod.BUILDINGS.register(house);
        return house;
    }

    private static void sapling(TestContext context, BlockPos at) {
        context.setBlockState(at.down(), Blocks.DIRT);
        context.setBlockState(at, Blocks.OAK_SAPLING);
    }

    private static boolean grew(TestContext context, BlockPos at) {
        var state = context.getBlockState(at);
        return !state.isOf(Blocks.OAK_SAPLING) || state.get(SaplingBlock.STAGE) > 0;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_growth_loose", tickLimit = 20)
    public void aSaplingOutsideTheGroveNoLongerGrows(TestContext context) {
        context.setBlockState(new BlockPos(1, 2, 1), ModContent.LUMBERJACK_BENCH);
        Colony colony = colonyAt(context, new BlockPos(4, 2, 4));
        sapling(context, new BlockPos(3, 2, 3));

        try {
            context.assertTrue(BenchGrowth.growGrove(context.getWorld(), colony) == 0,
                    "sem casa do lenhador e sem bosque da vila, nada cresce pela bancada (Regra 533)");
            context.assertFalse(grew(context, new BlockPos(3, 2, 3)), "a muda fora do bosque cresceu");
        } finally {
            forget(colony);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_growth_grove", tickLimit = 20)
    public void aSaplingInTheLumberjackGroveGrowsTwoSteps(TestContext context) {
        context.setBlockState(new BlockPos(0, 2, 0), ModContent.LUMBERJACK_BENCH);
        Colony colony = colonyAt(context, new BlockPos(4, 2, 4));
        building(context, colony, new ResourceId("villagecolony", "colony/plains/majest_lumberjack"),
                new BlockPos(1, 2, 1), new BlockPos(2, 4, 2));
        sapling(context, new BlockPos(6, 2, 6));

        try {
            context.assertTrue(BenchGrowth.growGrove(context.getWorld(), colony) >= 1,
                    "a muda do bosque da casa do lenhador devia crescer (Regra 533)");
            context.assertTrue(grew(context, new BlockPos(6, 2, 6)), "a muda do bosque não mudou");
        } finally {
            forget(colony);
        }

        context.complete();
    }

    // Longe da arena, no céu aberto: a arena tem teto, e a folha solta é achada pela altura do mapa.
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_growth_leaves", tickLimit = 20)
    public void leavesWithoutATrunkFallNearTheBench(TestContext context) {
        var world = context.getWorld();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(4_600_000, 100, 4_600_000);
        world.getChunk(base);
        world.setBlockState(base, ModContent.LUMBERJACK_BENCH.getDefaultState());
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(base));
        VillageColonyMod.COLONIES.register(colony);
        BenchPresence.forget(colony.id());
        BlockPos loose = base.add(3, 6, 3);
        BlockPos kept = base.add(2, 6, 2);
        world.setBlockState(loose, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.DISTANCE, 7));
        world.setBlockState(kept, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));

        try {
            context.assertTrue(BenchGrowth.dropLooseLeaves(world, colony) >= 1, "a folha sem tronco devia cair (Regra 533)");
            context.assertTrue(world.getBlockState(loose).isAir(), "a folha solta ficou");
            context.assertTrue(world.getBlockState(kept).isOf(Blocks.OAK_LEAVES), "a folha posta à mão fica");
        } finally {
            for (BlockPos at : java.util.List.of(base, loose, kept)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            forget(colony);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "bench_growth_farm", tickLimit = 20)
    public void theWholeFarmGrowsAndTakesTheCompost(TestContext context) {
        context.setBlockState(new BlockPos(0, 2, 0), ModContent.FARMER_BENCH);
        Colony colony = colonyAt(context, new BlockPos(4, 2, 4));
        building(context, colony, new ResourceId("minecraft", "village/plains/houses/plains_small_farm_1"),
                new BlockPos(6, 2, 6), new BlockPos(6, 2, 7));

        try {
            for (BlockPos at : java.util.List.of(new BlockPos(6, 2, 6), new BlockPos(6, 2, 7))) {
                context.setBlockState(at.down(), Blocks.FARMLAND);
                context.setBlockState(at, Blocks.WHEAT);
            }

            // A farinha primeiro: os sorteios do crescimento amadurecem num instante os dois pés do teste.
            context.assertTrue(BenchGrowth.fertilize(context.getWorld(), colony, 1) == 1,
                    "a farinha da compostagem devia ir para a plantação (Regra 534)");
            context.assertTrue(BenchGrowth.growFarms(context.getWorld(), colony) >= 1,
                    "a plantação da vila devia crescer pela bancada, onde quer que esteja (Regra 534)");

            int ages = 0;
            for (BlockPos at : java.util.List.of(new BlockPos(6, 2, 6), new BlockPos(6, 2, 7))) {
                ages += context.getBlockState(at).get(CropBlock.AGE);
            }
            context.assertTrue(ages >= 3, "o trigo devia ter subido com o passo e a farinha, somou " + ages);
        } finally {
            forget(colony);
        }

        context.complete();
    }
}
