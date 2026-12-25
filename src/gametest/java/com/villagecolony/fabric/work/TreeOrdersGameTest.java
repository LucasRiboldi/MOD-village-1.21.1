package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BuildSiteScanner;
import com.villagecolony.fabric.integration.ItemCeilingTestHooks;
import com.villagecolony.fabric.integration.SweepPersistence;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.Optional;

/**
 * Regras 510 e 511 (escolha C do autor, jogo da 0.4.248): o lenhador sem pedido limpa as árvores de dentro da vila, e as do
 * lote caem pela mão dele antes de a obra abrir.
 */
public class TreeOrdersGameTest implements FabricGameTest {

    private static final BlockPos TREE = new BlockPos(3, 2, 3);

    /** Cada teste mexe na hora do mundo: um lote só para cada um. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_orders_village", tickLimit = 5)
    public void theIdleLumberjackClearsTheVillage(TestContext context) {
        scene(context, true, (world, colony, lumberjack) -> {
            BlockPos tree = context.getAbsolutePos(TREE);

            LumberjackWork.run(world, colony);

            List<Task> orders = VillageColonyMod.TASKS.assignedTo(lumberjack.villagerId());

            context.assertTrue(orders.size() == 1 && TreeOrders.isOrder(orders.getFirst()),
                    "Regra 510: o lenhador sem pedido não recebeu a ordem de limpar a vila: " + orders);
            context.assertTrue(TreeOrders.treeFor(world, colony, tree).filter(at -> at.getX() == tree.getX()
                    && at.getZ() == tree.getZ()).isPresent(), "Regra 510: a ordem não achou a árvore da vila");
            context.assertTrue(TreeOrders.keepsClear(orders.getFirst(), tree), "Regra 510: a muda voltaria para o lugar");

            BlockPos chest = MinecraftTypeAdapter.toBlockPos(VillageColonyMod.STORAGES.of(lumberjack.villagerId())
                    .orElseThrow().chestPosition());

            context.assertTrue(TreeOrders.isKept(colony.id(), chest.east(5)), "Regra 510: o viveiro do baú não ficou de fora");

            TreeHarvester.fell(world, tree);
            context.assertTrue(TreeOrders.treeFor(world, colony, tree).isEmpty(), "a vila limpa ainda tem árvore na ordem");
        });
        context.complete();
    }

    /**
     * Regra 524 (autor, jogo da 0.4.252 na taiga): a árvore a até 20 blocos do centro cai mesmo dentro do viveiro do baú
     * do lenhador, e a muda não volta para lá.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_orders_center", tickLimit = 5)
    public void theCentralTreeFallsEvenBesideTheLumberjackChest(TestContext context) {
        scene(context, true, (world, colony, lumberjack) -> {
            BlockPos tree = context.getAbsolutePos(TREE);
            BlockPos chest = tree.east(8);

            // O baú a 8 blocos da árvore: o viveiro dele cobre a árvore do centro.
            VillageColonyMod.STORAGES.register(WorkerStorage.of(lumberjack.villagerId(), MinecraftTypeAdapter.toColonyPos(chest)));

            context.assertFalse(TreeOrders.isKept(colony.id(), tree), "Regra 524: o viveiro segurou a árvore do centro");
            context.assertTrue(TreeOrders.treeFor(world, colony, tree.west(2)).filter(at -> at.getX() == tree.getX()
                    && at.getZ() == tree.getZ()).isPresent(), "Regra 524: a ordem não achou a árvore do centro");
            context.assertFalse(LumberjackNursery.spotNearTheChest(world, colony.id(), chest)
                    .filter(spot -> TreeOrders.isCentral(colony.id(), spot)).isPresent(),
                    "Regra 524: o viveiro plantaria no centro");
        });
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_orders_lot", tickLimit = 5)
    public void theLumberjackFellsTheLotBeforeTheWorkOpens(TestContext context) {
        scene(context, true, (world, colony, lumberjack) -> {
            BlockPos tree = context.getAbsolutePos(TREE);

            context.assertTrue(open(context, colony).isEmpty() && LotFelling.isWaiting(world, colony.id()),
                    "Regra 511: a obra abriu com a árvore em pé e o lenhador livre");
            context.assertTrue(world.getBlockState(tree).isIn(BlockTags.LOGS), "a árvore do lote sumiu sem ninguém cortar");
            context.assertTrue(LotFelling.treeFor(world, colony.id(), tree).isPresent()
                    && LotFelling.isOnTheLot(colony.id(), tree), "Regra 511: o lenhador não recebeu a árvore do lote");
            context.assertTrue(LotSeeking.seek(world, colony, 1).isEmpty(), "a vila procurou outro lote durante a espera");

            TreeHarvester.fell(world, tree);

            context.assertTrue(LotSeeking.seek(world, colony, 1).isPresent() && !LotFelling.isWaiting(world, colony.id()),
                    "Regra 511: o lote ficou limpo e a obra não abriu");
        });
        context.complete();
    }

    /** Sem lenhador, ou com a espera gasta, a obra abre e a preparação limpa o lote como antes (Regra 22). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_orders_fallback", tickLimit = 5)
    public void theWorkNeverWaitsForever(TestContext context) {
        scene(context, false, (world, colony, nobody) -> context.assertTrue(open(context, colony).isPresent(),
                "Regra 511: a vila sem lenhador ficou sem obra"));
        scene(context, true, (world, colony, lumberjack) -> {
            context.assertTrue(open(context, colony).isEmpty(), "a obra não esperou o lenhador");
            LotFelling.HOLDS.get(colony.id()).waited = LotFelling.PATIENCE;
            context.assertTrue(LotSeeking.seek(world, colony, 1).isPresent(), "Regra 511: a espera gasta segurou a obra");
            context.assertFalse(world.getBlockState(context.getAbsolutePos(TREE)).isIn(BlockTags.LOGS),
                    "Regra 22: a obra abriu com a árvore no lote");
        });
        context.complete();
    }

    private static Optional<ConstructionProject> open(TestContext context, Colony colony) {
        Blueprint plan = Blueprint.of(ResourceId.vanilla("test_center_house"), List.of(
                new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("oak_planks")),
                new BlueprintBlock(new ColonyPos(2, 0, 2), ResourceId.vanilla("oak_planks")),
                new BlueprintBlock(new ColonyPos(1, 1, 2), ResourceId.vanilla("oak_door"), true, Optional.of(Side.SOUTH)),
                new BlueprintBlock(new ColonyPos(1, 2, 2), ResourceId.vanilla("oak_door"), true, Optional.of(Side.SOUTH))));
        ColonyPos lot = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 2, 2)));

        return SiteOpening.open(context.getWorld(), colony, new BuildSiteScanner.Site(lot, Direction.SOUTH, plan.size()),
                List.of(plan), plan, 1);
    }

    private interface Body {
        void run(ServerWorld world, Colony colony, Worker lumberjack);
    }

    /** Um chão de terra com rua dos dois lados e uma árvore no meio; o baú fica longe, para o viveiro dele não a cobrir. */
    private static void scene(TestContext context, boolean withLumberjack, Body body) {
        ServerWorld world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(0, 1, 0));
        BlockPos chest = corner.add(24, 40, 0);
        long clock = world.getTimeOfDay();
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(3, 2, 0));
        Colony colony = fixture.colony();

        try {
            for (BlockPos at : BlockPos.iterate(0, 1, 0, 6, 1, 6)) {
                context.setBlockState(at.toImmutable(), Blocks.DIRT);
            }
            for (int z : new int[] {1, 5}) {
                context.setBlockState(new BlockPos(3, 1, z), Blocks.DIRT_PATH);
            }
            for (BlockPos leaf : BlockPos.iterate(TREE.add(-1, 2, -1), TREE.add(1, 4, 1))) {
                context.setBlockState(leaf.toImmutable(), Blocks.OAK_LEAVES);
            }
            for (int y = 0; y < 4; y++) {
                context.setBlockState(TREE.up(y), Blocks.OAK_LOG);
            }

            colony.restoreBounds(new VillageBounds(corner.getX(), corner.getY() - 2, corner.getZ(), corner.getX() + 7,
                    corner.getY() + 12, corner.getZ() + 7));
            SweepPersistence.restore(new ColonyRoads(colony.id(), colony.center(), java.util.stream.IntStream.of(1, 5)
                    .mapToObj(z -> context.getAbsolutePos(new BlockPos(3, 1, z)))
                    .map(at -> ColonyRoads.column(at.getX(), at.getZ())).toList()));
            world.setTimeOfDay(Math.floorDiv(clock, 24_000L) * 24_000L + 3_000L);

            Worker lumberjack = null;

            if (withLumberjack) {
                lumberjack = fixture.emptyHandedWorker(context, ProfessionType.LUMBERJACK, new BlockPos(1, 2, 1));
                world.setBlockState(chest, Blocks.CHEST.getDefaultState());
                VillageColonyMod.STORAGES.register(WorkerStorage.of(lumberjack.villagerId(),
                        MinecraftTypeAdapter.toColonyPos(chest)));
            }

            body.run(world, colony, lumberjack);
        } finally {
            world.setTimeOfDay(clock);
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            LotFelling.HOLDS.remove(colony.id());
            if (withLumberjack) {
                world.removeBlock(chest, false);
            }
            fixture.cleanUp();
            for (BlockPos at : BlockPos.iterate(0, 1, 0, 7, 7, 7)) {
                context.setBlockState(at.toImmutable(), Blocks.AIR);
            }
        }
    }

    /** Regra 684: com o teto de troncos cheio, o lenhador deixa em pé a árvore que não atrapalha obra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_orders_ceiling", tickLimit = 5)
    public void theFullCeilingOfLogsStopsTheAxe(TestContext context) {
        scene(context, true, (world, colony, lumberjack) -> {
            BlockPos tree = context.getAbsolutePos(TREE);

            context.assertTrue(TreeOrders.treeFor(world, colony, tree).isPresent(), "a cena não tem árvore a limpar");
            ItemCeilingTestHooks.stop(colony.id(), net.minecraft.item.Items.OAK_LOG);
            try {
                LumberjackWork.run(world, colony);

                context.assertTrue(VillageColonyMod.TASKS.assignedTo(lumberjack.villagerId()).isEmpty(),
                        "Regra 684: com 640 troncos guardados, o lenhador recebeu ordem de derrubar mais");
                context.assertTrue(TreeOrders.treeFor(world, colony, tree).isEmpty(),
                        "Regra 684: a ordem ainda escolhe árvore da espécie que está no teto");
                context.assertTrue(open(context, colony).isEmpty() && LotFelling.treeFor(world, colony.id(), tree).isPresent(),
                        "Regra 684: a árvore do lote da obra continua saindo, com teto ou sem");
            } finally {
                ItemCeilingTestHooks.clear(colony.id());
            }
        });
        context.complete();
    }

    /** Regra 684: o pedido de madeira também respeita o teto da espécie. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "tree_orders_ceiling", tickLimit = 5)
    public void theWoodOrderSkipsTheSpeciesAtTheCeiling(TestContext context) {
        scene(context, true, (world, colony, lumberjack) -> {
            BlockPos tree = context.getAbsolutePos(TREE);

            context.assertTrue(TreeOrders.fits(world, colony.id(), tree), "a tora de carvalho devia caber");
            ItemCeilingTestHooks.stop(colony.id(), net.minecraft.item.Items.OAK_LOG);
            try {
                context.assertFalse(TreeOrders.fits(world, colony.id(), tree), "Regra 684: a tora no teto ainda é derrubada");
            } finally {
                ItemCeilingTestHooks.clear(colony.id());
            }
        });
        context.complete();
    }
}
