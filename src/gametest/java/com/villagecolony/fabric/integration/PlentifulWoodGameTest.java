package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A receita que aceita várias madeiras usa a que dá para a conta inteira, e não a primeira que aparece (Regra 716). */
public class PlentifulWoodGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "plentiful_wood", tickLimit = 20)
    public void oneOakPlankDoesNotHoldTheBed(TestContext context) {
        makes(context, Items.WHITE_BED, Map.of(Items.OAK_PLANKS, 1, Items.SPRUCE_PLANKS, 12, Items.WHITE_WOOL, 3),
                Items.SPRUCE_PLANKS, 9);
        context.complete();
    }

    /** Sem tábua que chegue, a oficina serra a tora que há, e não espera a madeira da tábua solta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "plentiful_wood", tickLimit = 20)
    public void theMissingPlanksComeFromTheLogsAtHand(TestContext context) {
        makes(context, Items.WHITE_BED, Map.of(Items.OAK_PLANKS, 1, Items.SPRUCE_LOG, 4, Items.WHITE_WOOL, 3),
                Items.SPRUCE_LOG, 3);
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "plentiful_wood", tickLimit = 20)
    public void oneBirchLogDoesNotHoldTheSmoker(TestContext context) {
        makes(context, Items.SMOKER, Map.of(Items.BIRCH_LOG, 1, Items.SPRUCE_LOG, 10, Items.FURNACE, 1), Items.SPRUCE_LOG, 6);
        context.complete();
    }

    private static void makes(TestContext context, Item piece, Map<Item, Integer> stored, Item spent, int left) {
        ServerWorld world = context.getWorld();
        BlockPos chestAt = context.getAbsolutePos(new BlockPos(3, 2, 3));
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(chestAt);
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        UUID carpenter = UUID.randomUUID();

        world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(carpenter, colony.id());
        VillageColonyMod.STORAGES.register(WorkerStorage.of(carpenter, chest));

        try {
            stored.forEach((item, count) -> ChestDepositor.deposit(world, chest, item, count));
            context.assertTrue(ColonySupply.canProvide(world, colony.id(), chest, piece),
                    "Regra 716: a oficina diz que não faz " + piece + " com " + stored);
            context.assertTrue(ColonySupply.stock(world, colony.id(), chest, piece),
                    "Regra 716: a oficina não fez " + piece + " com " + stored);
            int have = ColonyChests.countIn(world, List.of(chest), spent);
            context.assertTrue(have == left, "Regra 716: sobraram " + have + " de " + spent + ", e deviam ser " + left);
        } finally {
            VillageColonyMod.STORAGES.remove(carpenter);
            VillageColonyMod.WORKERS.remove(carpenter);
            VillageColonyMod.COLONIES.remove(colony.id());
        }
    }
}
