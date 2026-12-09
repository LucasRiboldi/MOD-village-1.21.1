package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.data.save.LegacyRoadGraphSeed;
import com.villagecolony.data.save.RoadGraphStore;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.fabric.integration.RoadIndexSeed;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Set;

/**
 * O grafo de um modo só — ADR-065 etapa 4. A releitura não para por uma rua conhecida num pedaço do mapa não carregado, e
 * o mundo que vem do grafo antigo não perde as ruas que a colônia já calçou.
 */
public class SingleRoadGraphGameTest implements FabricGameTest {

    private static final int SIZE = 40;

    /** Uma rua lembrada a 4.000 blocos, num pedaço do mapa que ninguém carrega, não segura a montagem do grafo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "single_graph_unloaded", tickLimit = 20)
    public void aRoadInAnUnloadedChunkDoesNotFreezeTheGraph(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 96, 1)).add(2_900_000, 0, 2_900_000);
        Scenario scenario = Scenario.open(world, origin);

        try {
            BlockPos far = origin.add(4_000, 0, 4_000);

            context.assertFalse(world.isChunkLoaded(far.getX() >> 4, far.getZ() >> 4),
                    "o pedaço da rua distante já estava carregado: o teste não prova nada");
            RoadIndexSeed.seed(scenario.colony.id(), scenario.colony.center(), java.util.List.of(
                    ColonyRoads.column(origin.getX() + 20, origin.getZ() + 21), ColonyRoads.column(far.getX(), far.getZ())));
            RoadGraphRefresh.publish(world, scenario.colony, scenario.paths);

            context.assertTrue(scenario.store.graph(scenario.colony.id()).isPresent(),
                    "ADR-065 etapa 4: uma rua num pedaço não carregado impediu a montagem do grafo");
        } finally {
            scenario.close(world, origin);
        }

        context.complete();
    }

    /**
     * O mundo com o grafo antigo, sem ligações planejadas guardadas: na primeira leitura, as ruas que a colônia calçou
     * deixam de ser sobra que a limpeza devolve ao solo (ADR-065 §10). A troca vale uma vez só.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "single_graph_old_world", tickLimit = 20)
    public void anOldWorldKeepsTheRoadsTheColonyPaved(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 96, 1)).add(2_950_000, 0, 2_950_000);
        Scenario scenario = Scenario.open(world, origin);

        try {
            ColonyPos a = MinecraftTypeAdapter.toColonyPos(origin.add(5, 0, 5));
            ColonyPos b = MinecraftTypeAdapter.toColonyPos(origin.add(6, 0, 5));
            ColonyPos c = MinecraftTypeAdapter.toColonyPos(origin.add(7, 0, 5));
            BlockPos old = origin.add(6, 0, 5);
            BlockPos later = origin.add(8, 0, 5);

            LegacyRoadGraphSeed.put(scenario.store, scenario.colony.id(), RoadGraph.from(Set.of(a, b, c), a, Set.of(c)));
            scenario.store.markLaid(scenario.colony.id(), old.getX(), old.getZ());
            RoadGraphRefresh.publish(world, scenario.colony, scenario.paths);

            context.assertFalse(scenario.store.laidByAColony(old.getX(), old.getZ()),
                    "ADR-065 §10: a rua calçada no grafo antigo seguiu como sobra que a limpeza apaga");

            scenario.store.markLaid(scenario.colony.id(), later.getX(), later.getZ());
            RoadGraphRefresh.publish(world, scenario.colony, scenario.paths);

            context.assertTrue(scenario.store.laidByAColony(later.getX(), later.getZ()),
                    "ADR-065 §10: a troca do mundo antigo se repetiu e esqueceu uma rua calçada depois dela");
        } finally {
            scenario.close(world, origin);
        }

        context.complete();
    }

    /** Uma plataforma de grama com a colônia no meio e uma boca de mina ao sul, a entrada que a malha liga. */
    private record Scenario(ColonyFixture fixture, Colony colony, RoadGraphStore store, Set<ColonyPos> paths) {

        static Scenario open(ServerWorld world, BlockPos origin) {
            chunks(world, origin, true);

            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
                world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), 18);
            }

            ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(20, 1, 20));
            Set<ColonyPos> paths = new HashSet<>();
            BlockPos mouth = origin.add(20, 1, 34);

            paths.add(MinecraftTypeAdapter.toColonyPos(origin.add(20, 0, 21)));
            world.setBlockState(origin.add(20, 0, 21), Blocks.DIRT_PATH.getDefaultState(), 18);
            com.villagecolony.VillageColonyMod.MINES.open(fixture.colony().id(),
                    com.villagecolony.core.construction.model.MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth),
                            com.villagecolony.core.type.Side.SOUTH));
            com.villagecolony.fabric.integration.MineMouth.furnish(world, mouth, net.minecraft.util.math.Direction.SOUTH,
                    false);

            return new Scenario(fixture, fixture.colony(), ColonySavedData.get(world.getServer()).roadGraphs(), paths);
        }

        void close(ServerWorld world, BlockPos origin) {
            com.villagecolony.VillageColonyMod.MINES.removeOfColony(colony.id());
            RoadIndexSeed.clear(colony.id());
            RoadGraphBuilds.clearAll();
            fixture.cleanUp();

            for (BlockPos at : BlockPos.iterate(origin.add(0, -12, 0), origin.add(SIZE, 9, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            chunks(world, origin, false);
        }
    }

    private static void chunks(ServerWorld world, BlockPos origin, boolean forced) {
        for (int x = origin.getX() >> 4; x <= (origin.getX() + SIZE) >> 4; x++) {
            for (int z = origin.getZ() >> 4; z <= (origin.getZ() + SIZE) >> 4; z++) {
                world.setChunkForced(x, z, forced);
            }
        }
    }
}
