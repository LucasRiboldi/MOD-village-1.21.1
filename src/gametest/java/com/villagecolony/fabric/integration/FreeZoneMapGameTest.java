package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.FreeGround;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Regra 415 (autor 04-12: "se o quadrado possui na sua borda ou interno uma linha do grafo, ali já se sabe que não pode
 * construir, se já tem uma estrutura ali também não pode"): a busca de lotes passa primeiro pelo mapa de zonas livres,
 * e nenhum lote que ela testa cobre linha do grafo ou entra na folga de uma construção.
 */
public class FreeZoneMapGameTest implements FabricGameTest {

    /** Metade do lado da caixa da vila de teste. */
    private static final int HALF = 20;

    /** Chão de grama em volta do centro, além da caixa. */
    private static final int REACH = 24;

    /** O ar acima do chão: a folga de volume da busca (25) e um pouco. */
    private static final int AIR = 28;

    /** Uma casa de 5 por 5. */
    private static final ColonyPos HOUSE = new ColonyPos(5, 4, 5);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "free_zone_map", tickLimit = 60)
    public void theLotSearchTestsOnlyFreeZonesAndOpensOneFacingAStreet(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 0, 3_900_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        grassland(world, anchor);
        colony.restoreBounds(new VillageBounds(anchor.getX() - HALF, anchor.getY() - 10, anchor.getZ() - HALF,
                anchor.getX() + HALF, anchor.getY() + 20, anchor.getZ() + HALF));

        // Duas linhas do grafo em cruz, pelo centro, e uma casa da colônia num dos quadrantes.
        List<Long> graph = new ArrayList<>();
        for (int d = -HALF; d <= HALF; d++) {
            world.setBlockState(anchor.add(d, -1, 0), Blocks.DIRT_PATH.getDefaultState());
            world.setBlockState(anchor.add(0, -1, d), Blocks.DIRT_PATH.getDefaultState());
            graph.add(ColonyRoads.column(anchor.getX() + d, anchor.getZ()));
            if (d != 0) {
                graph.add(ColonyRoads.column(anchor.getX(), anchor.getZ() + d));
            }
        }
        RoadNetwork.publish(colony.id(), colony.center(), graph);
        Set<Long> graphColumns = new HashSet<>(graph);
        Building house = new Building(UUID.randomUUID(), colony.id(), ResourceId.vanilla("free_zone_house"),
                MinecraftTypeAdapter.toColonyPos(anchor.add(3, 0, -9)),
                MinecraftTypeAdapter.toColonyPos(anchor.add(8, 4, -4)));
        VillageColonyMod.BUILDINGS.register(house);

        try {
            Optional<FreeGround> map = FreeZoneMap.scanNow(world, colony);
            context.assertTrue(map.isPresent(), "Regra 415: o mapa de zonas livres não ficou pronto");
            context.assertTrue(map.get().flagAt(anchor.getX() + 5, anchor.getZ()) != FreeGround.FREE,
                    "Regra 415: a linha do grafo ficou livre no mapa");
            context.assertTrue(!map.get().isFree(anchor.getX() + 1, anchor.getZ() - 12, 5, 5),
                    "Regra 415: a folga da casa ficou livre no mapa");

            int journalBefore = LotJournal.recent(colony.id()).size();
            Optional<BuildSiteScanner.Site> site = BuildSiteScanner.findForFootprints(world, colony.id(),
                    colony.center(), HALF, BuildSiteScanner.footprintsForAnyRoadSide(List.of(HOUSE)));

            context.assertTrue(site.isPresent(), "Regra 415: nenhum lote nas zonas livres em volta da cruz");
            List<LotJournal.Attempt> attempts = LotJournal.recent(colony.id());
            attempts = attempts.subList(Math.min(journalBefore, attempts.size()), attempts.size());
            context.assertTrue(!attempts.isEmpty() && attempts.getLast().accepted()
                            && attempts.getLast().search() == LotJournal.Search.FREE_MAP,
                    "Regra 415: o lote devia sair do mapa de zonas livres, e o diário diz " + attempts);

            for (LotJournal.Attempt attempt : attempts) {
                context.assertTrue(!touchesGraph(attempt, graphColumns),
                        "Regra 415: a busca testou um lote em cima do grafo: " + attempt);
                context.assertTrue(!nearHouse(attempt, house),
                        "Regra 415: a busca testou um lote na folga da casa: " + attempt);
            }

            BuildSiteScanner.Site chosen = site.get();
            int doorX = chosen.origin().x() + chosen.size().x() / 2;
            int doorZ = chosen.origin().z() + chosen.size().z() / 2;
            boolean faces = false;
            for (int step = 1; step <= FreeZoneSearch.MAX_SETBACK + 3; step++) {
                int x = doorX + chosen.doorSide().getOffsetX() * step;
                int z = doorZ + chosen.doorSide().getOffsetZ() * step;
                faces |= graphColumns.contains(ColonyRoads.column(x, z));
            }
            context.assertTrue(faces, "Regra 415: a porta do lote " + chosen + " não dá para a rua");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            SweepState.NETWORK.remove(colony.id());
            BuildSiteScanner.clear(colony.id());
            ColonyFixture.create().owning(colony).cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "free_zone_map", tickLimit = 60)
    public void refreshesAnEditedColumnAndARelocatedRoad(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(BlockPos.ORIGIN).add(1_150_000, 0, 3_900_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        BlockPos firstRoad = anchor.add(-2, -1, 0);
        BlockPos secondRoad = anchor.add(2, -1, 0);
        BlockPos edited = anchor.add(0, -1, 1);
        grassland(world, anchor);
        colony.restoreBounds(new VillageBounds(anchor.getX() - 3, anchor.getY() - 2, anchor.getZ() - 3,
                anchor.getX() + 3, anchor.getY() + 2, anchor.getZ() + 3));

        try {
            RoadNetwork.publish(colony.id(), colony.center(), List.of(roadColumn(firstRoad)));
            FreeZoneMap.scanNow(world, colony).orElseThrow();
            RoadNetwork.publish(colony.id(), colony.center(), List.of(roadColumn(secondRoad)));
            FreeGround moved = FreeZoneMap.scanNow(world, colony).orElseThrow();
            context.assertTrue((moved.flagAt(secondRoad.getX(), secondRoad.getZ()) & FreeGround.GRAPH) != 0
                            && (moved.flagAt(firstRoad.getX(), firstRoad.getZ()) & FreeGround.GRAPH) == 0,
                    "O mapa precisa mover a marca mesmo quando a quantidade de ruas é igual");

            PathProposals.add(colony.id(), edited);
            FreeGround withProposal = FreeZoneMap.scanNow(world, colony).orElseThrow();
            context.assertTrue((withProposal.flagAt(edited.getX(), edited.getZ()) & FreeGround.ROAD) != 0,
                    "O pedido de caminho precisa reservar a coluna");
            PathProposals.drain(colony.id());
            FreeGround withoutProposal = FreeZoneMap.scanNow(world, colony).orElseThrow();
            context.assertTrue(withoutProposal.flagAt(edited.getX(), edited.getZ()) == FreeGround.FREE,
                    "A reserva retirada precisa devolver a coluna ao mapa");

            var previous = world.getBlockState(edited);
            world.setBlockState(edited, Blocks.WATER.getDefaultState());
            EditLedger.player(world, edited, previous, world.getBlockState(edited));
            FreeGround refreshed = FreeZoneMap.scanNow(world, colony).orElseThrow();
            context.assertTrue((refreshed.flagAt(edited.getX(), edited.getZ()) & FreeGround.WATER) != 0,
                    "O mapa precisa atualizar a coluna que recebeu água");
            context.assertTrue(FreeZoneMap.progress(colony.id()).orElseThrow().lastColumns()
                            .equals(List.of(edited.withY(anchor.getY()))),
                    "A atualização precisa reler só a coluna editada");

            colony.restoreBounds(new VillageBounds(anchor.getX() - 3, anchor.getY() - 2, anchor.getZ() - 3,
                    anchor.getX() + 4, anchor.getY() + 2, anchor.getZ() + 3));
            FreeGround expanded = FreeZoneMap.scanNow(world, colony).orElseThrow();
            context.assertTrue(expanded.width() == 8 && (expanded.flagAt(edited.getX(), edited.getZ())
                            & FreeGround.WATER) != 0 && FreeZoneMap.progress(colony.id()).orElseThrow().lastColumns()
                            .stream().allMatch(at -> at.getX() == anchor.getX() + 4),
                    "A caixa maior precisa conservar o mapa e reler só a faixa nova");
        } finally {
            SweepState.NETWORK.remove(colony.id());
            BuildSiteScanner.clear(colony.id());
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "free_zone_map", tickLimit = 60)
    public void refreshesTreeGrowthAndCutLocallyWithoutALedgerEntry(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(BlockPos.ORIGIN).add(1_200_000, 0, 3_900_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        grassland(world, anchor);
        colony.restoreBounds(new VillageBounds(anchor.getX() - 5, anchor.getY() - 2, anchor.getZ() - 5,
                anchor.getX() + 5, anchor.getY() + 5, anchor.getZ() + 5));

        try {
            FreeZoneMap.scanNow(world, colony).orElseThrow();
            for (int y = 0; y < 4; y++) {
                world.setBlockState(anchor.up(y), Blocks.OAK_LOG.getDefaultState());
            }
            world.setBlockState(anchor.up(4), Blocks.OAK_LEAVES.getDefaultState());
            FreeGround grown = FreeZoneMap.scanNow(world, colony).orElseThrow();
            context.assertTrue(grown.flagAt(anchor.getX(), anchor.getZ()) == FreeGround.REMOVABLE_TREE
                            && grown.isFree(anchor.getX(), anchor.getZ(), 1, 1),
                    "O carvalho natural deve aparecer como removível e permitir o lote");
            context.assertTrue(FreeZoneMap.progress(colony.id()).orElseThrow().lastColumns().size() == 5,
                    "O crescimento deve reler apenas a coluna da árvore e as quatro vizinhas");

            world.setBlockState(anchor.up(4), Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));
            FreeGround protectedTree = FreeZoneMap.scanNow(world, colony).orElseThrow();
            context.assertTrue(protectedTree.flagAt(anchor.getX(), anchor.getZ()) == FreeGround.PROTECTED_TREE
                            && !protectedTree.isFree(anchor.getX(), anchor.getZ(), 1, 1),
                    "A folha persistente deve proteger a coluna e bloquear o lote");

            for (int y = 0; y <= 4; y++) {
                world.setBlockState(anchor.up(y), Blocks.AIR.getDefaultState());
            }
            FreeGround cut = FreeZoneMap.scanNow(world, colony).orElseThrow();
            context.assertTrue(cut.flagAt(anchor.getX(), anchor.getZ()) == FreeGround.FREE
                            && FreeZoneMap.progress(colony.id()).orElseThrow().lastColumns().size() == 5,
                    "O corte deve devolver a coluna e reler apenas a mesma vizinhança");
        } finally {
            BuildSiteScanner.clear(colony.id());
        }

        context.complete();
    }

    private static long roadColumn(BlockPos at) {
        return ColonyRoads.column(at.getX(), at.getZ());
    }

    private static boolean touchesGraph(LotJournal.Attempt attempt, Set<Long> graph) {
        for (int x = attempt.lotX(); x < attempt.lotX() + attempt.size().x(); x++) {
            for (int z = attempt.lotZ(); z < attempt.lotZ() + attempt.size().z(); z++) {
                if (graph.contains(ColonyRoads.column(x, z))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean nearHouse(LotJournal.Attempt attempt, Building house) {
        int gap = LotSpacing.GAP;
        return attempt.lotX() - gap <= house.max().x() && attempt.lotX() + attempt.size().x() - 1 + gap >= house.min().x()
                && attempt.lotZ() - gap <= house.max().z()
                && attempt.lotZ() + attempt.size().z() - 1 + gap >= house.min().z();
    }

    private static void grassland(ServerWorld world, BlockPos anchor) {
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                world.setBlockState(anchor.add(dx, -3, dz), Blocks.STONE.getDefaultState());
                world.setBlockState(anchor.add(dx, -2, dz), Blocks.DIRT.getDefaultState());
                world.setBlockState(anchor.add(dx, -1, dz), Blocks.GRASS_BLOCK.getDefaultState());

                for (int dy = 0; dy <= AIR; dy++) {
                    world.setBlockState(anchor.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    /**
     * Regra 562 (autor, jogo da 0.4.276: "não deve nascer construção na área da estrutura o arco da mina"; o templo foi
     * planejado em cima da boca): a folga da boca da mina não é lote, no mapa de zonas livres nem na busca pela beira da rua.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "free_zone_map", tickLimit = 60)
    public void theMineArchIsNotAFreeZone(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_300, 0, 3_900_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        grassland(world, anchor);
        colony.restoreBounds(new VillageBounds(anchor.getX() - HALF, anchor.getY() - 10, anchor.getZ() - HALF,
                anchor.getX() + HALF, anchor.getY() + 20, anchor.getZ() + HALF));
        BlockPos mouth = anchor.add(-8, 0, -8);
        BlockPos beside = mouth.add(2, 0, 1);

        try {
            context.assertTrue(FreeZoneMap.scanNow(world, colony)
                            .filter(map -> map.isFree(beside.getX(), beside.getZ(), 5, 5)).isPresent(),
                    "o cenário não é livre antes da mina");
            context.assertFalse(LotSpacing.tooClose(colony.id(), beside.getX(), beside.getZ(), HOUSE),
                    "o cenário é recusado antes da mina");

            VillageColonyMod.MINES.open(colony.id(), com.villagecolony.core.construction.model.MineShaft.from(
                    MinecraftTypeAdapter.toColonyPos(mouth), com.villagecolony.core.type.Side.SOUTH));
            MineMouths.remember(colony.id(), mouth, net.minecraft.util.math.Direction.SOUTH);

            context.assertTrue(LotSpacing.tooClose(colony.id(), beside.getX(), beside.getZ(), HOUSE),
                    "Regra 562: a busca pela beira da rua aceitou um lote no arco da mina");
            context.assertFalse(LotSpacing.tooClose(colony.id(), anchor.getX() + 8, anchor.getZ() + 8, HOUSE),
                    "Regra 562: o lote longe da mina foi recusado");
            Optional<FreeGround> map = FreeZoneMap.scanNow(world, colony);
            context.assertTrue(map.isPresent() && !map.get().isFree(beside.getX(), beside.getZ(), 5, 5),
                    "Regra 562: o arco da mina ficou livre no mapa");
            context.assertTrue(map.get().isFree(anchor.getX() + 8, anchor.getZ() + 8, 5, 5),
                    "Regra 562: o chão longe da mina deixou de ser livre");
        } finally {
            VillageColonyMod.MINES.removeOfColony(colony.id());
            MineMouths.forget(colony.id());
            SweepState.NETWORK.remove(colony.id());
            BuildSiteScanner.clear(colony.id());
            ColonyFixture.create().owning(colony).cleanUp();
        }

        context.complete();
    }
}
