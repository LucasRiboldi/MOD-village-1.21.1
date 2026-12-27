package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.type.ColonyPos;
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
import java.util.UUID;

/**
 * Regra 772: o lote que o mundo recusou não é conferido de novo no segundo seguinte. A busca segue para os próximos do
 * mapa, e com prazo ela para no meio e continua na passagem seguinte.
 */
public class FreeZoneRefusalsGameTest implements FabricGameTest {

    /** Metade do lado da caixa da vila de teste. */
    private static final int HALF = 20;

    /** Chão de grama em volta do centro, além da caixa. */
    private static final int REACH = 24;

    /** O ar acima do chão: a folga de volume da busca (25) e um pouco. */
    private static final int AIR = 28;

    /** A altura do teto: acima da janela em que o mapa procura o chão, dentro da folga de volume. */
    private static final int ROOF = 20;

    /** Uma casa de 5 por 5. */
    private static final ColonyPos HOUSE = new ColonyPos(5, 4, 5);

    /** Os lotes recusados saem da conferência seguinte, e a busca chega aos que vinham depois deles. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "free_zone_refusals", tickLimit = 60)
    public void aRefusedLotIsNotCheckedAgainRightAway(TestContext context) {
        village(context, 1_310_000, (world, colony) -> {
            search(world, colony, 60_000);
            int first = refused(world, colony);
            search(world, colony, 60_000);
            search(world, colony, 60_000);
            int all = refused(world, colony);

            context.assertTrue(first > 3, "o cenário só deu " + first + " lotes recusados: "
                    + LotJournal.recent(colony.id()));
            context.assertTrue(all > first, "Regra 772: a busca seguinte conferiu de novo os mesmos " + first + " lotes");
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "free_zone_refusals", tickLimit = 60)
    public void theSearchStopsAtTheDeadlineOfThePass(TestContext context) {
        village(context, 1_320_000, (world, colony) -> {
            search(world, colony, 0);
            int first = refused(world, colony);
            boolean stillLooking = SweepState.stillLookingForALot(colony.id());
            search(world, colony, 0);

            context.assertTrue(first == 1, "Regra 772: com o prazo vencido, a passagem conferiu " + first + " lotes");
            context.assertTrue(stillLooking, "Regra 772: a busca parou no meio e a vila entendeu que não há lote");
            context.assertTrue(refused(world, colony) == 2, "Regra 772: a passagem seguinte não continuou do ponto certo: "
                    + refused(world, colony));
        });
    }

    /** Uma passagem de até {@code millis}, como a do ciclo; nenhum lote do cenário serve. */
    private static void search(ServerWorld world, Colony colony, long millis) {
        SweepDeadline.within(millis, () -> BuildSiteScanner.findForFootprints(world, colony.id(), colony.center(), HALF,
                BuildSiteScanner.footprintsForAnyRoadSide(List.of(HOUSE))));
    }

    private static int refused(ServerWorld world, Colony colony) {
        return RefusedLots.of(colony.id(), world.getTime()).size();
    }

    private interface Scene {
        void play(ServerWorld world, Colony colony);
    }

    /** Uma vila com uma rua pelo centro sob um teto de vidro: nenhum lote serve. */
    private static void village(TestContext context, int far, Scene scene) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(far, 0, 3_950_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        grassland(world, anchor);
        colony.restoreBounds(new VillageBounds(anchor.getX() - HALF, anchor.getY() - 10, anchor.getZ() - HALF,
                anchor.getX() + HALF, anchor.getY() + 20, anchor.getZ() + HALF));
        List<Long> graph = new ArrayList<>();

        for (int d = -HALF; d <= HALF; d++) {
            world.setBlockState(anchor.add(d, -1, 0), Blocks.DIRT_PATH.getDefaultState());
            graph.add(ColonyRoads.column(anchor.getX() + d, anchor.getZ()));
        }

        RoadNetwork.publish(colony.id(), colony.center(), graph);

        try {
            // Um teto de vidro alto: o mapa lê o chão livre, e o mundo recusa o volume do lote.
            for (int dx = -REACH; dx <= REACH; dx++) {
                for (int dz = -REACH; dz <= REACH; dz++) {
                    world.setBlockState(anchor.add(dx, ROOF, dz), Blocks.GLASS.getDefaultState());
                }
            }

            FreeZoneMap.scanNow(world, colony).orElseThrow();
            scene.play(world, colony);
        } finally {
            SweepState.NETWORK.remove(colony.id());
            BuildSiteScanner.clear(colony.id());
            ColonyFixture.create().owning(colony).cleanUp();
        }

        context.complete();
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
