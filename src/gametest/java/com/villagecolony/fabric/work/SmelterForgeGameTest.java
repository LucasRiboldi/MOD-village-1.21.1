package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** Regra 532: o fundidor funde ao lado da forja, com o fogo aceso, e a fornalha da vila pega carvão do baú. */
public class SmelterForgeGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_forge", tickLimit = 20)
    public void theSmelterWalksToTheForgeAndLightsIt(TestContext context) {
        BlockPos forge = context.getAbsolutePos(new BlockPos(8, 2, 8));
        context.setBlockState(new BlockPos(8, 2, 8), ModContent.BLACKSMITH_FORGE);
        VillagerEntity smelter = context.spawnEntity(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        smelter.setAiDisabled(true);

        try {
            SmelterForge.start(smelter.getUuid());

            context.assertFalse(SmelterForge.atForge(context.getWorld(), smelter.getUuid(), smelter.getBlockPos()),
                    "longe da forja ele ainda caminha, não funde");
            context.assertTrue(WorkTargets.of(smelter.getUuid()).filter(forge::equals).isPresent(),
                    "o destino dele devia ser a forja");

            smelter.refreshPositionAndAngles(forge.getX() + 1.5, forge.getY(), forge.getZ() + 0.5, 0, 0);

            context.assertTrue(SmelterForge.atForge(context.getWorld(), smelter.getUuid(), smelter.getBlockPos()),
                    "ao lado da forja ele funde");
            context.assertTrue(context.getWorld().getBlockState(forge).get(AbstractFurnaceBlock.LIT),
                    "a forja devia estar acesa enquanto ele funde");
        } finally {
            WorkTargets.clear(smelter.getUuid());
            SmelterForge.start(smelter.getUuid());
            smelter.discard();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_forge_fuel", tickLimit = 20)
    public void aColonyFurnaceWithOreTakesCoalFromTheChest(TestContext context) {
        BlockPos furnace = context.getAbsolutePos(new BlockPos(4, 2, 4));
        context.setBlockState(new BlockPos(4, 2, 4), Blocks.FURNACE);
        context.setBlockState(new BlockPos(1, 2, 1), Blocks.CHEST);
        List<ColonyPos> chests = List.of(MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(1, 2, 1))));
        ChestDepositor.deposit(context.getWorld(), chests.getFirst(), Items.COAL, 3);
        var entity = (AbstractFurnaceBlockEntity) context.getWorld().getBlockEntity(furnace);

        context.assertTrue(BenchUpkeep.fuel(context.getWorld(), chests, List.of(furnace)) == 0,
                "fornalha vazia não gasta carvão");

        entity.setStack(0, new ItemStack(Items.RAW_IRON, 4));

        context.assertTrue(BenchUpkeep.fuel(context.getWorld(), chests, List.of(furnace)) == 1,
                "a fornalha com minério e sem carvão devia receber um carvão do baú");
        context.assertTrue(entity.getStack(1).isOf(Items.COAL)
                        && ColonyChests.countIn(context.getWorld(), chests, Items.COAL) == 2,
                "o carvão saiu do baú para a fornalha");
        context.assertTrue(BenchUpkeep.fuel(context.getWorld(), chests, List.of(furnace)) == 0,
                "com carvão no lugar, não recebe outro");

        context.complete();
    }
}
