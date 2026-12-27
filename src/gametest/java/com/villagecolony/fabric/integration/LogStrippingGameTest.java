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
import java.util.UUID;

/** A madeira descascada sai do machado também no pedido e no estoque da oficina (Regra 674). */
public class LogStrippingGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "log_stripping", tickLimit = 20)
    public void theWorkshopMakesStrippedWoodOutOfLogs(TestContext context) {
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
            context.assertFalse(ColonySupply.canProvide(world, colony.id(), chest, Items.STRIPPED_SPRUCE_WOOD),
                    "controle: sem tora nenhuma a oficina disse que fazia a peça");

            ChestDepositor.deposit(world, chest, Items.SPRUCE_LOG, 9);

            for (Item piece : List.of(Items.STRIPPED_SPRUCE_LOG, Items.STRIPPED_SPRUCE_WOOD)) {
                context.assertTrue(ColonySupply.canProvide(world, colony.id(), chest, piece),
                        "Regra 674: com 9 toras no baú, a oficina diz que não faz " + piece);
                context.assertTrue(ColonySupply.stock(world, colony.id(), chest, piece),
                        "Regra 674: com tora no baú, a oficina não fez " + piece);
            }

            context.assertTrue(count(world, chest, Items.STRIPPED_SPRUCE_WOOD) == 3, "Regra 674: quatro toras fazem três peças");
            context.assertTrue(count(world, chest, Items.SPRUCE_LOG) == 5,
                    "Regra 674: sobraram " + count(world, chest, Items.SPRUCE_LOG) + " toras de 9");
        } finally {
            VillageColonyMod.STORAGES.remove(carpenter);
            VillageColonyMod.WORKERS.remove(carpenter);
            VillageColonyMod.COLONIES.remove(colony.id());
        }

        context.complete();
    }

    private static int count(ServerWorld world, ColonyPos chest, Item item) {
        return ColonyChests.countIn(world, List.of(chest), item);
    }
}
