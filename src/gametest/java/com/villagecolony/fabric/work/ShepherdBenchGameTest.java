package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** Regra 535: o animal solto volta andando ao curral, e a lã recolhida sai na cor que a obra pede. */
public class ShepherdBenchGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_bench_pen", tickLimit = 20)
    public void aLooseAnimalWalksBackThroughTheGate(TestContext context) {
        BlockPos gate = context.getAbsolutePos(new BlockPos(4, 2, 4));
        BlockPos inside = gate.north();
        BlockPos outside = gate.south();
        context.setBlockState(new BlockPos(4, 2, 4), Blocks.OAK_FENCE_GATE);
        ShepherdPens.Pen pen = new ShepherdPens.Pen(gate, inside, outside, Set.of(inside), false);
        SheepEntity sheep = context.spawnEntity(EntityType.SHEEP, new BlockPos(1, 2, 7));

        try {
            ShepherdBench.step(context.getWorld(), sheep, pen);

            context.assertTrue(ShepherdBench.targetOf(sheep).filter(outside::equals).isPresent(),
                    "longe do portão, a ovelha devia andar até a frente dele (Regra 535)");
            context.assertFalse(context.getWorld().getBlockState(gate).get(FenceGateBlock.OPEN),
                    "o portão só abre com o animal na frente");

            sheep.refreshPositionAndAngles(outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5, 0, 0);
            ShepherdBench.step(context.getWorld(), sheep, pen);

            context.assertTrue(context.getWorld().getBlockState(gate).get(FenceGateBlock.OPEN),
                    "com a ovelha na frente, o portão abre");
            context.assertTrue(ShepherdBench.targetOf(sheep).filter(inside::equals).isPresent(),
                    "na frente do portão, ela devia andar para dentro");
        } finally {
            sheep.discard();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_bench_wool", tickLimit = 20)
    public void gatheredWoolTakesTheColourTheBuildWants(TestContext context) {
        BlockPos chestAt = new BlockPos(2, 2, 2);
        context.setBlockState(chestAt, Blocks.CHEST);
        List<ColonyPos> chests = List.of(MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chestAt)));
        ChestDepositor.deposit(context.getWorld(), chests.getFirst(), Items.RED_DYE, 2);

        int left = ShepherdBench.dyeInto(context.getWorld(), chests, Map.of(Items.RED_WOOL, 3), 5);

        context.assertTrue(left == 3, "duas lãs brancas deviam virar vermelhas com os dois corantes, sobraram " + left);
        context.assertTrue(ColonyChests.countIn(context.getWorld(), chests, Items.RED_WOOL) == 2
                        && ColonyChests.countIn(context.getWorld(), chests, Items.RED_DYE) == 0,
                "a lã vermelha devia estar no baú e os corantes gastos (Regra 535)");

        context.complete();
    }
}
