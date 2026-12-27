package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A obra aberta reserva o cru que ainda vai pôr — P3b, 2026-10-11: a laje de
 * estoque não come o pedregulho que a parede espera.
 */
public class BuildReserveGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(1, 2, 1);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_reserve", tickLimit = 20)
    public void aStockSlabDoesNotEatTheCobblestoneTheWallNeeds(TestContext context) {
        Optional<Item> withTen = reservedWith(context, 10);
        Optional<Item> withThirty = reservedWith(context, 30);

        context.assertTrue(withTen.filter(Items.COBBLESTONE::equals).isPresent(),
                "a obra pede 10 pedregulhos e o baú tem 10: a laje de estoque não podia sair: " + withTen);
        context.assertTrue(withThirty.isEmpty(),
                "com 30 no baú sobram 20 acima da obra: a laje podia sair: " + withThirty);
        context.complete();
    }

    /** O que a laje de estoque tiraria da obra, com {@code cobblestone} pedregulhos no baú. */
    private static Optional<Item> reservedWith(TestContext context, int cobblestone) {
        UUID worker = UUID.randomUUID();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        List<BlueprintBlock> wall = new ArrayList<>();

        for (int x = 0; x < 10; x++) {
            wall.add(new BlueprintBlock(new ColonyPos(x, 0, 0), ResourceId.vanilla("cobblestone")));
        }

        ConstructionProject project = ConstructionProject.plan(
                colony.id(), Blueprint.of(ResourceId.vanilla("test_wall"), wall),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(4, 2, 4))));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        context.setBlockState(CHEST, Blocks.AIR.getDefaultState());
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        ChestDepositor.deposit(context.getWorld(), chest, Items.COBBLESTONE, cobblestone);

        try {
            VillageColonyMod.COLONIES.register(colony);
            VillageColonyMod.WORKERS.register(worker, colony.id());
            VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, chest));
            VillageColonyMod.CONSTRUCTIONS.register(project);

            return BuildReserve.takenFromTheBuild(context.getWorld(), colony,
                    ColonyChests.nearestFirst(context.getWorld(), colony.id(), chest), Items.COBBLESTONE_SLAB);
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.STORAGES.remove(worker);
            VillageColonyMod.WORKERS.remove(worker);
            VillageColonyMod.COLONIES.remove(colony.id());
        }
    }

    /** Regra 666: o baú de estoque sai de tábua, a tábua sai do tronco, e o tronco é da obra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_reserve_logs_goods", tickLimit = 20)
    public void aStockChestDoesNotEatTheLogsTheBuildNeeds(TestContext context) {
        boolean[] tight = withLogs(context, 10, Items.ACACIA_LOG, 10);
        boolean[] spare = withLogs(context, 10, Items.ACACIA_LOG, 20);

        context.assertTrue(tight[0], "Regra 666: a obra pede 10 troncos, há 10, e o baú de estoque podia gastá-los");
        context.assertTrue(tight[1], "Regra 666: a obra pede 10 troncos, há 10, e o defumador de estoque podia gastá-los");
        context.assertTrue(!spare[0] && !spare[1], "com 20 troncos sobram 10 acima da obra: o estoque podia sair");
        context.complete();
    }

    /** Regra 666: a tábua que a obra não usa só gasta o tronco que sobra acima do que ela vai pôr. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_reserve_logs_planks", tickLimit = 20)
    public void planksForTheStockWaitForTheLogsOfTheBuild(TestContext context) {
        boolean[] tight = withLogs(context, 10, Items.OAK_LOG, 10);
        boolean[] spare = withLogs(context, 10, Items.OAK_LOG, 11);

        context.assertFalse(tight[2], "Regra 666: a obra pede os 10 troncos, e a tábua de estoque podia gastá-los");
        context.assertTrue(spare[2], "com um tronco acima da obra, a tábua podia sair");
        context.complete();
    }

    /** Se o tronco fica para a obra, no lugar do baú e do defumador de estoque, e se a tábua de estoque pode sair. */
    private static boolean[] withLogs(TestContext context, int needed, Item log, int logs) {
        UUID worker = UUID.randomUUID();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
        Colony colony = Colony.create(UUID.randomUUID(), chest);
        List<BlueprintBlock> fence = new ArrayList<>();

        for (int x = 0; x < needed; x++) {
            fence.add(new BlueprintBlock(new ColonyPos(x, 0, 0), ResourceId.vanilla("oak_log")));
        }

        ConstructionProject project = ConstructionProject.plan(
                colony.id(), Blueprint.of(ResourceId.vanilla("test_log_fence"), fence),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(4, 2, 4))));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        context.setBlockState(CHEST, Blocks.AIR.getDefaultState());
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        ChestDepositor.deposit(context.getWorld(), chest, log, logs);
        ChestDepositor.deposit(context.getWorld(), chest, Items.FURNACE, 1);

        try {
            VillageColonyMod.COLONIES.register(colony);
            VillageColonyMod.WORKERS.register(worker, colony.id());
            VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, chest));
            VillageColonyMod.CONSTRUCTIONS.register(project);
            CraftInput.clearAll();

            List<ColonyPos> chests = ColonyChests.nearestFirst(context.getWorld(), colony.id(), chest);
            var planks = com.villagecolony.core.task.model.Task.create(colony.id(),
                    com.villagecolony.core.task.model.TaskType.CRAFT_WOOD_MATERIAL,
                    com.villagecolony.core.task.model.TaskPriority.PRODUCTION,
                    com.villagecolony.core.type.ResourceType.OAK_PLANKS, 4);

            return new boolean[] {
                    BuildReserve.takenFromTheBuild(context.getWorld(), colony, chests, Items.CHEST).isPresent(),
                    BuildReserve.takenFromTheBuild(context.getWorld(), colony, chests, Items.SMOKER).isPresent(),
                    CraftInput.ready(context.getWorld(), planks)};
        } finally {
            CraftInput.clearAll();
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.STORAGES.remove(worker);
            VillageColonyMod.WORKERS.remove(worker);
            VillageColonyMod.COLONIES.remove(colony.id());
        }
    }
}
