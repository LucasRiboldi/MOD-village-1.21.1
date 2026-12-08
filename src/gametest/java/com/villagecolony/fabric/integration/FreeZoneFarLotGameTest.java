package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Regra 420 (ADR-072): com a beira da rua tomada por construções, a busca não para; ela aceita o lote livre cuja
 * frente da porta chega à rua andando até {@value FreeZoneSearch#FAR_STEPS} passos pelo chão, e o diário grava a
 * passada longe ({@code FREE_MAP_FAR}).
 */
public class FreeZoneFarLotGameTest implements FabricGameTest {

    /** Metade do lado da caixa da vila de teste. */
    private static final int HALF = 20;

    /** Chão de grama em volta do centro, além da caixa. */
    private static final int REACH = 24;

    /** O ar acima do chão: a folga de volume da busca (25) e um pouco. */
    private static final int AIR = 28;

    /** Metade do comprimento da rua: as construções passam das pontas, e a ponta não vira beira livre. */
    private static final int ROAD_HALF = 8;

    /** Uma casa de 5 por 5. */
    private static final ColonyPos HOUSE = new ColonyPos(5, 4, 5);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "free_zone_far", tickLimit = 60)
    public void aTakenRoadsideStillOpensAFreeLotThatReachesTheStreetOnFoot(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_250_000, 0, 3_900_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        grassland(world, anchor);
        colony.restoreBounds(new VillageBounds(anchor.getX() - HALF, anchor.getY() - 10, anchor.getZ() - HALF,
                anchor.getX() + HALF, anchor.getY() + 20, anchor.getZ() + HALF));

        // Uma rua curta de leste a oeste pelo centro.
        List<Long> graph = new ArrayList<>();
        for (int d = -ROAD_HALF; d <= ROAD_HALF; d++) {
            world.setBlockState(anchor.add(d, -1, 0), Blocks.DIRT_PATH.getDefaultState());
            graph.add(ColonyRoads.column(anchor.getX() + d, anchor.getZ()));
        }
        RoadNetwork.publish(colony.id(), colony.center(), graph);

        // Quatro construções tomam as duas beiras; com a folga, só sobra um corredor de 1 bloco em x = 0
        // e as faixas livres além delas (z de -20 a -15 e de 15 a 20).
        house(colony.id(), anchor, -HALF, -11, -4, -4);
        house(colony.id(), anchor, 4, -11, HALF, -4);
        house(colony.id(), anchor, -HALF, 4, -4, 11);
        house(colony.id(), anchor, 4, 4, HALF, 11);

        try {
            FreeZoneMap.scanNow(world, colony).orElseThrow();

            int journalBefore = LotJournal.recent(colony.id()).size();
            Optional<BuildSiteScanner.Site> site = BuildSiteScanner.findForFootprints(world, colony.id(),
                    colony.center(), HALF, BuildSiteScanner.footprintsForAnyRoadSide(List.of(HOUSE)));
            List<LotJournal.Attempt> attempts = LotJournal.recent(colony.id());
            attempts = attempts.subList(Math.min(journalBefore, attempts.size()), attempts.size());

            context.assertTrue(site.isPresent(), "Regra 420: com a beira tomada, nenhum lote saiu; o diário diz "
                    + attempts);
            context.assertTrue(!attempts.isEmpty() && attempts.getLast().accepted()
                            && attempts.getLast().search() == LotJournal.Search.FREE_MAP_FAR,
                    "Regra 420: o lote devia sair da passada longe do mapa, e o diário diz " + attempts);

            BuildSiteScanner.Site chosen = site.get();
            int minX = chosen.origin().x() - anchor.getX();
            int maxX = minX + chosen.size().x() - 1;
            int minZ = chosen.origin().z() - anchor.getZ();
            int maxZ = minZ + chosen.size().z() - 1;
            int fromRoad = Math.max(0, Math.max(minX - ROAD_HALF, -ROAD_HALF - maxX)) + Math.max(0, Math.max(minZ, -maxZ));
            context.assertTrue(fromRoad > FreeZoneSearch.MAX_SETBACK,
                    "Regra 420: o lote " + chosen + " devia ficar longe da beira tomada, além das construções");
        } finally {
            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            SweepState.NETWORK.remove(colony.id());
            BuildSiteScanner.clear(colony.id());
            ColonyFixture.create().owning(colony).cleanUp();
        }

        context.complete();
    }

    /** Registra uma construção da colônia de altura 4 entre as colunas dadas, relativas ao centro. */
    private static void house(UUID colonyId, BlockPos anchor, int minX, int minZ, int maxX, int maxZ) {
        VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colonyId,
                ResourceId.vanilla("free_zone_far_house"),
                MinecraftTypeAdapter.toColonyPos(anchor.add(minX, 0, minZ)),
                MinecraftTypeAdapter.toColonyPos(anchor.add(maxX, 4, maxZ))));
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
}
