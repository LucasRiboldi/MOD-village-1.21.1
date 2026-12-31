package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BuildSiteScanner;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.fabric.integration.FreeZoneTestHooks;
import com.villagecolony.fabric.integration.SweepPersistence;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

/** A vila não fica sem obra: a roça recusada cede a vez na hora (Regra 760) e o lote seguinte é limpo antes (Regra 761). */
public class LotAheadGameTest implements FabricGameTest {

    private static final int REACH = 28;

    private static final int HALF = 22;

    /** Regra 760: a roça longe demais do fazendeiro não gasta a passagem; a casa ou a oficina abre nela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_ahead_farm", tickLimit = 60)
    public void theRefusedFarmGivesItsTurnInTheSamePass(TestContext context) {
        int reach = FarmerWork.reach();

        village(context, 0, (world, colony, center) -> {
            context.assertTrue(FarmPlans.isFarm(HousePlans.plansForNext(world, colony).getFirst().id()),
                    "o cenário precisa da vez da roça, e veio " + HousePlans.plansForNext(world, colony).getFirst().id());

            FarmerWork.shortenSearchTo(-1);
            try {
                Optional<ConstructionProject> opened = LotSeeking.seek(world, colony, 1);

                context.assertTrue(opened.isPresent(), "Regra 760: a recusa da roça deixou a vila sem obra nesta passagem");
                context.assertFalse(FarmPlans.isFarm(opened.get().blueprint().id()), "a roça abriu fora do alcance do fazendeiro");
            } finally {
                FarmerWork.shortenSearchTo(reach);
            }
        });
        context.complete();
    }

    /** Regra 761: com a obra em curso, a vila escolhe o lote seguinte e o lenhador já corta as árvores dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_ahead_trees", tickLimit = 60)
    public void theLumberjackClearsTheNextLotWhileTheWorkGoesOn(TestContext context) {
        village(context, 1, (world, colony, center) -> {
            Blueprint small = Blueprint.of(ResourceId.vanilla("test_lot_ahead"),
                    List.of(new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("cobblestone"))));
            ConstructionProject project = ConstructionProject.plan(colony.id(), small,
                    MinecraftTypeAdapter.toColonyPos(center.add(-HALF, 0, -HALF)));
            VillageColonyMod.CONSTRUCTIONS.register(project);

            FreeZoneTestHooks.readAll(world, colony);
            for (int pass = 0; pass < LotAhead.PASSES && LotFelling.treeFor(world, colony.id(), center).isEmpty(); pass++) {
                SweepCadence.passFor(world, colony);
            }

            Optional<BlockPos> tree = LotFelling.treeFor(world, colony.id(), center);

            context.assertTrue(tree.isPresent() && world.getBlockState(tree.get()).isIn(BlockTags.LOGS),
                    "Regra 761: com a obra em curso o lenhador não recebeu a árvore do lote seguinte");
            context.assertTrue(LotFelling.isOnTheLot(colony.id(), tree.get()), "a muda voltaria para o lote seguinte");
            LotFelling.Hold lot = LotAhead.of(colony.id()).orElseThrow();
            BlockPos beside = new BlockPos(lot.origin.x() + lot.size.x() - 1, lot.origin.y(), lot.origin.z());
            context.assertTrue(LotFelling.isNearTheLot(colony.id(), beside.east(5)),
                    "Regra 826: a muda a cinco blocos do lote seguinte cresceria por cima da obra");
            context.assertFalse(LotFelling.isNearTheLot(colony.id(), beside.east(6)), "a seis blocos a muda já cabe");
            context.assertFalse(LotFelling.isWaiting(world, colony.id()), "o lote seguinte não pode segurar a vila");
            context.assertTrue(VillageColonyMod.CONSTRUCTIONS.openOf(colony.id()).filter(project::equals).isPresent(),
                    "a busca adiantada mexeu na obra em curso");
            context.assertFalse(SweepCadence.passFor(world, colony), "o lote já escolhido foi procurado de novo");
        });
        context.complete();
    }

    /** Regra 807: a obra seguinte abre no lote que o lenhador limpou, e a vez dela já conta a obra em curso. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_ahead_kept", tickLimit = 60)
    public void theNextWorkOpensOnTheLotThatWasCleared(TestContext context) {
        village(context, 2, (world, colony, center) -> {
            colony.countBeds(40); // Com cama de sobra a vez não é de casa: quem a muda é a obra em curso, contada como pronta.
            Blueprint first = HousePlans.plansForNext(world, colony).getFirst();
            ConstructionProject project = ConstructionProject.plan(colony.id(), first,
                    MinecraftTypeAdapter.toColonyPos(center.add(200, 0, 200)));
            VillageColonyMod.CONSTRUCTIONS.register(project);

            List<ResourceId> next = NextTurn.after(world, colony, project).stream().map(Blueprint::id).toList();
            context.assertFalse(next.contains(first.id()), "Regra 807: a escolha adiantada repete a obra em curso, " + first.id());

            // O melhor lugar está tomado durante a obra e vaga depois: a busca nova iria para ele.
            LotFelling.Hold best = ahead(world, colony).orElseThrow(() -> new net.minecraft.test.GameTestException("o cenário: nenhum lote"));
            BlockPos corner = MinecraftTypeAdapter.toBlockPos(best.origin);
            List<BlockPos> taken = BlockPos.stream(corner, corner.add(best.size.x() - 1, 0, best.size.z() - 1))
                    .filter(at -> world.getBlockState(at).isAir()).map(BlockPos::toImmutable).toList();
            taken.forEach(at -> world.setBlockState(at, Blocks.COBBLESTONE.getDefaultState()));
            LotAhead.clearAll();

            Optional<LotFelling.Hold> kept = ahead(world, colony);
            context.assertTrue(kept.filter(lot -> !lot.origin.equals(best.origin)).isPresent(),
                    "o cenário: nenhum outro lote durante a obra de " + first.id());

            taken.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState()));
            FreeZoneTestHooks.readAll(world, colony);
            FreeZoneTestHooks.forgetRefusals();
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.register(Building.of(project, true));
            Optional<ColonyPos> anew = BuildSiteScanner.freeLot(world, colony.id(), colony.center(),
                    SiteOpening.footprintsFor(HousePlans.plansForNext(world, colony))).map(BuildSiteScanner.Site::origin);
            context.assertFalse(anew.equals(kept.map(lot -> lot.origin)), "o cenário: a busca nova daria no mesmo lote, " + anew
                    + "; o melhor era " + best.origin + " de " + best.size + ", guardado de " + kept.get().size);
            colony.countBeds(colony.observedBeds() + NextTurn.bedsOf(first));
            context.assertEquals(HousePlans.plansForNext(world, colony).stream().map(Blueprint::id).toList(), next, "Regra 807: a vez seguinte");
            Optional<ConstructionProject> opened = LotSeeking.seek(world, colony, 1);
            ColonyPos origin = opened.map(ConstructionProject::origin)
                    .or(() -> Optional.ofNullable(LotFelling.HOLDS.get(colony.id())).map(hold -> hold.origin)).orElse(null);

            context.assertTrue(origin != null && LotFelling.covers(kept.get(), MinecraftTypeAdapter.toBlockPos(origin)),
                    "Regra 807: o lenhador limpou " + kept.get().origin + " de " + kept.get().size + ", e a obra seguinte foi para " + origin);
        });
        context.complete();
    }

    /** O lote adiantado durante a obra, com o mapa de zonas livres relido. */
    private static Optional<LotFelling.Hold> ahead(ServerWorld world, Colony colony) {
        FreeZoneTestHooks.readAll(world, colony);
        for (int pass = 0; pass < LotAhead.PASSES && LotAhead.of(colony.id()).isEmpty(); pass++) {
            SweepCadence.passFor(world, colony);
        }
        return LotAhead.of(colony.id());
    }

    private interface Body {
        void run(ServerWorld world, Colony colony, BlockPos center);
    }

    /** Uma vila plana com uma rua de leste a oeste e uma casa registrada; com árvores, uma a cada quatro blocos. */
    private static void village(TestContext context, int trees, Body body) {
        ServerWorld world = context.getWorld();
        BlockPos center = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_300_000 + 4_000 * trees, 0, 3_950_000);
        long clock = world.getTimeOfDay();
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(center));
        VillageColonyMod.COLONIES.register(colony);
        ColonyFixture owned = ColonyFixture.create().owning(colony);

        for (BlockPos at : BlockPos.iterate(center.add(-REACH, -3, -REACH), center.add(REACH, 28, REACH))) {
            int dy = at.getY() - center.getY();
            world.setBlockState(at, (dy == -3 ? Blocks.STONE : dy == -2 ? Blocks.DIRT : dy == -1 ? Blocks.GRASS_BLOCK
                    : Blocks.AIR).getDefaultState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
        for (int d = -HALF; d <= HALF; d++) {
            world.setBlockState(center.add(d, -1, 0), Blocks.DIRT_PATH.getDefaultState());
        }

        colony.restoreBounds(new VillageBounds(center.getX() - HALF, center.getY() - 10, center.getZ() - HALF,
                center.getX() + HALF, center.getY() + 20, center.getZ() + HALF));
        colony.countBeds(20);
        SweepPersistence.restore(new ColonyRoads(colony.id(), colony.center(), IntStream.rangeClosed(-HALF, HALF)
                .mapToObj(d -> ColonyRoads.column(center.getX() + d, center.getZ())).toList()));

        try {
            for (int i = 0; i < 20; i++) {
                UUID id = UUID.randomUUID();
                var worker = VillageColonyMod.WORKERS.register(id, colony.id());
                if (i < 2) {
                    worker.assign(i == 0 ? ProfessionType.BUILDER : ProfessionType.FARMER);
                }
                owned.owning(id);
            }

            VillageColonyMod.BUILDINGS.register(new Building(colony.id(), colony.id(),
                    ResourceId.vanilla("village/plains/houses/plains_small_house_1"),
                    MinecraftTypeAdapter.toColonyPos(center.add(-HALF, 0, HALF - 6)),
                    MinecraftTypeAdapter.toColonyPos(center.add(-HALF + 6, 6, HALF))));
            world.setTimeOfDay(Math.floorDiv(clock, 24_000L) * 24_000L + 3_000L);

            if (trees > 0) {
                plant(world, center);
                var lumberjack = ColonyFixture.spawnAtWorld(context, net.minecraft.entity.EntityType.VILLAGER, center.up());
                VillageColonyMod.WORKERS.register(lumberjack.getUuid(), colony.id()).assign(ProfessionType.LUMBERJACK);
                owned.owning(lumberjack.getUuid());
                BlockPos chest = center.add(0, 0, REACH);
                world.setBlockState(chest, Blocks.CHEST.getDefaultState());
                VillageColonyMod.STORAGES.register(WorkerStorage.of(lumberjack.getUuid(), MinecraftTypeAdapter.toColonyPos(chest)));
            }

            body.run(world, colony, center);
        } finally {
            world.setTimeOfDay(clock);
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            LotFelling.HOLDS.remove(colony.id());
            BuildSiteScanner.clear(colony.id());
            owned.cleanUp();
        }
    }

    private static void plant(ServerWorld world, BlockPos center) {
        for (int x = -20; x <= 20; x += 4) {
            for (int z = -20; z <= 20; z += 4) {
                if (z == 0) {
                    continue;
                }
                BlockPos base = center.add(x, 0, z);
                for (BlockPos leaf : BlockPos.iterate(base.add(-1, 3, -1), base.add(1, 5, 1))) {
                    world.setBlockState(leaf.toImmutable(), Blocks.OAK_LEAVES.getDefaultState());
                }
                for (int y = 0; y < 5; y++) {
                    world.setBlockState(base.up(y), Blocks.OAK_LOG.getDefaultState());
                }
            }
        }
    }
}
