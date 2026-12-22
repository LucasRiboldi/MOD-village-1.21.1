package com.villagecolony.fabric.work;

import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.content.ModContent;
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

/** Regra 532: o fundidor funde ao lado da forja, com o fogo aceso, e a fornalha da vila queima sem combustível. */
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

    /** Regra 532, emenda: o fogo da fornalha da vila é automático e não gasta o carvão dos baús. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_forge_fuel", tickLimit = 20)
    public void aVillageFurnaceBurnsWithoutFuel(TestContext context) {
        BlockPos furnace = context.getAbsolutePos(new BlockPos(4, 2, 4));
        context.setBlockState(new BlockPos(4, 2, 4), Blocks.FURNACE);
        var entity = (AbstractFurnaceBlockEntity) context.getWorld().getBlockEntity(furnace);

        context.assertTrue(BenchUpkeep.fire(context.getWorld(), List.of(furnace)) == 0, "fornalha vazia não acende");

        entity.setStack(0, new ItemStack(Items.DIRT, 4));
        context.assertTrue(BenchUpkeep.fire(context.getWorld(), List.of(furnace)) == 0
                && entity.getStack(1).isEmpty(), "terra não funde: não acende nem deixa carvão na fornalha");

        entity.setStack(0, new ItemStack(Items.RAW_IRON, 4));
        context.assertTrue(BenchUpkeep.fire(context.getWorld(), List.of(furnace)) == 1,
                "com ferro cru e sem combustível, a fornalha da vila devia acender");
        context.assertTrue(context.getWorld().getBlockState(furnace).get(AbstractFurnaceBlock.LIT),
                "a fornalha devia estar acesa");
        context.assertTrue(entity.getStack(1).isEmpty(), "sobrou carvão criado na fornalha");
        context.assertTrue(BenchUpkeep.fire(context.getWorld(), List.of(furnace)) == 0, "acesa, não acende de novo");

        context.complete();
    }

    /** O combustível que o jogador pôs é dele: a vila não mexe. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_forge_fuel", tickLimit = 20)
    public void theFuelThePlayerLeftIsNotTouched(TestContext context) {
        BlockPos furnace = context.getAbsolutePos(new BlockPos(4, 2, 4));
        context.setBlockState(new BlockPos(4, 2, 4), Blocks.FURNACE);
        var entity = (AbstractFurnaceBlockEntity) context.getWorld().getBlockEntity(furnace);
        entity.setStack(0, new ItemStack(Items.RAW_IRON, 4));
        entity.setStack(1, new ItemStack(Items.OAK_PLANKS, 5));

        context.assertTrue(BenchUpkeep.fire(context.getWorld(), List.of(furnace)) == 0
                && entity.getStack(1).isOf(Items.OAK_PLANKS) && entity.getStack(1).getCount() == 5,
                "o combustível do jogador foi trocado ou gasto pela vila");

        context.complete();
    }

    /** Com o fogo automático a fornalha chega ao fim da fundição, passada a queima de um carvão. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "smelter_forge_endless", tickLimit = 40)
    public void theFireLastsBeyondOneCoal(TestContext context) {
        BlockPos furnace = context.getAbsolutePos(new BlockPos(4, 2, 4));
        context.setBlockState(new BlockPos(4, 2, 4), Blocks.FURNACE);
        var world = context.getWorld();
        var entity = (AbstractFurnaceBlockEntity) world.getBlockEntity(furnace);
        entity.setStack(0, new ItemStack(Items.RAW_IRON, 10));

        // Um carvão queima 1600 tiques e funde 8; dez peças pedem 2000.
        for (int tick = 0; tick < 2100; tick++) {
            BenchUpkeep.fire(world, List.of(furnace));
            AbstractFurnaceBlockEntity.tick(world, furnace, world.getBlockState(furnace), entity);
        }

        context.assertTrue(entity.getStack(2).isOf(Items.IRON_INGOT) && entity.getStack(2).getCount() == 10,
                "deviam sair 10 lingotes sem combustível, saíram " + entity.getStack(2).getCount());

        context.complete();
    }
}
