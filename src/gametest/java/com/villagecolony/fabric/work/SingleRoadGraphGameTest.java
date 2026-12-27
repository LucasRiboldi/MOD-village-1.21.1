package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.data.save.LegacyRoadGraphSeed;
import com.villagecolony.data.save.RoadGraphStore;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.fabric.integration.ColonyPathing;
import com.villagecolony.fabric.integration.RoadIndexSeed;
import com.villagecolony.fabric.integration.RoadNetwork;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * O grafo de um modo só — ADR-065 etapa 4. A releitura não para por uma rua conhecida num pedaço do mapa não carregado, e
 * o mundo que vem do grafo antigo não perde as ruas que a colônia já calçou.
 */
public class SingleRoadGraphGameTest implements FabricGameTest {

    private static final int SIZE = 50;

    /** Regra 482: o piso existente vira ramal, e um vão ou água sob o tabuleiro corta a ligação. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "single_graph_marker", tickLimit = 120)
    public void aMarkerConnectsADryElevatedDeckAndDropsAnUnsafeLink(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 96, 1)).add(2_970_000, 0, 2_970_000);
        Scenario scenario = Scenario.open(world, origin);

        BlockPos road = origin.add(20, 0, 21);
        BlockPos end = road.add(8, 3, 0);
        BlockPos gap = road.add(5, 3, 0);

        try {
            scenario.colony.restoreBounds(new VillageBounds(origin.getX(), origin.getY(), origin.getZ(),
                    origin.getX() + SIZE, origin.getY() + 5, origin.getZ() + SIZE));
            for (int i = 1; i <= 8; i++) {
                world.setBlockState(road.add(i, Math.min(3, i - 1), 0), Blocks.OAK_PLANKS.getDefaultState(), 18);
            }

            RoadRegionEvents.takeRescanRequest(scenario.colony.id());
            world.setBlockState(end.up(), ModContent.ROAD_MARKER.getDefaultState(), 18);
            context.assertTrue(RoadRegionEvents.takeRescanRequest(scenario.colony.id()), "a colocação não pediu releitura");
            RoadGraphRefresh.scanNow(world, scenario.colony);

            ColonyPos entrance = MinecraftTypeAdapter.toColonyPos(end);
            ColonyPos span = MinecraftTypeAdapter.toColonyPos(gap);
            RoadGraph graph = scenario.store.graph(scenario.colony.id()).orElseThrow();
            context.assertTrue(graph.nodes().stream().anyMatch(node -> node.position().equals(entrance)
                            && node.roles().contains(RoadGraph.Role.ENTRANCE)), "o marcador não criou um nó de entrada");
            context.assertTrue(graph.edges().stream().anyMatch(edge -> edge.columns().contains(entrance)
                            && edge.columns().contains(span)), "a malha não ligou a entrada pelo tabuleiro");
            context.assertTrue(scenario.store.plannedGraph(scenario.colony.id()).orElseThrow().nodes().stream()
                    .noneMatch(node -> node.position().equals(entrance)), "a entrada manual foi guardada no plano de calçamento");

            world.setBlockState(gap, Blocks.AIR.getDefaultState(), 18);
            RoadGraphRefresh.scanNow(world, scenario.colony);
            context.assertTrue(scenario.store.graph(scenario.colony.id()).orElseThrow().edges().stream()
                    .noneMatch(edge -> edge.columns().contains(entrance)), "o ramal ficou ativo com um vão no piso");

            world.setBlockState(gap, Blocks.OAK_PLANKS.getDefaultState(), 18);
            RoadGraphRefresh.scanNow(world, scenario.colony);
            context.assertTrue(scenario.store.graph(scenario.colony.id()).orElseThrow().edges().stream()
                    .anyMatch(edge -> edge.columns().contains(entrance)), "o piso reparado não recuperou a ligação");

            world.setBlockState(gap.down(2), Blocks.WATER.getDefaultState(), 18);
            RoadGraphRefresh.scanNow(world, scenario.colony);
            context.assertTrue(scenario.store.graph(scenario.colony.id()).orElseThrow().edges().stream()
                    .noneMatch(edge -> edge.columns().contains(entrance)), "o ramal atravessou a água sob o tabuleiro");
            world.setBlockState(gap.down(2), Blocks.AIR.getDefaultState(), 18);

            world.setBlockState(end.up(), Blocks.AIR.getDefaultState(), 18);
            RoadGraphRefresh.scanNow(world, scenario.colony);
            context.assertTrue(scenario.store.graph(scenario.colony.id()).orElseThrow().nodes().stream()
                    .noneMatch(node -> node.position().equals(entrance)), "retirar o marcador não retirou sua entrada");
            world.setBlockState(end.up(), ModContent.ROAD_MARKER.getDefaultState(), 18);
            RoadGraphRefresh.scanNow(world, scenario.colony);
        } catch (RuntimeException | AssertionError failure) {
            scenario.close(world, origin);
            throw failure;
        }

        var villager = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, road.up());
        context.waitAndRun(5, () -> {
            var path = villager.getNavigation().findPathTo(end.up(), 0);
            context.assertTrue(path != null && path.reachesTarget(), "a navegação não achou a entrada marcada");
            villager.getBrain().remember(MemoryModuleType.WALK_TARGET, new WalkTarget(end.up(), 1.0f, 0));
            villager.getNavigation().startMovingAlong(path, 1.0);
        });
        // A chegada fica anotada: depois dela o cérebro Vanilla pode escolher outro passeio.
        boolean[] arrived = new boolean[1];
        context.runAtEveryTick(() -> arrived[0] |= villager.getBlockPos().isWithinDistance(end.up(), 1.0));
        context.waitAndRun(95, () -> {
            try {
                context.assertTrue(arrived[0],
                        "o aldeão não atravessou o tabuleiro até o marcador: " + villager.getBlockPos()
                                + ", alvo=" + end.up() + ", idade=" + villager.age);
            } finally {
                villager.discard();
                scenario.close(world, origin);
            }
            context.complete();
        });
    }

    /** Regra 482: o trecho longo do aldeão segue a altura do tabuleiro publicado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "single_graph_marker_route", tickLimit = 20)
    public void aColonyVillagerRoutesOverTheMarkedDeck(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 96, 1)).add(2_980_000, 0, 2_980_000);
        Scenario scenario = Scenario.open(world, origin);
        BlockPos road = origin.add(20, 0, 21);
        BlockPos end = road.add(28, 3, 0);
        var villager = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, end.add(0, -2, 3));
        villager.setOnGround(true);
        VillageColonyMod.WORKERS.register(villager.getUuid(), scenario.colony.id());

        try {
            scenario.colony.restoreBounds(new VillageBounds(origin.getX(), origin.getY(), origin.getZ(),
                    origin.getX() + SIZE, origin.getY() + 5, origin.getZ() + SIZE));
            for (int i = 1; i <= 28; i++) {
                world.setBlockState(road.add(i, Math.min(3, i - 1), 0), Blocks.OAK_PLANKS.getDefaultState(), 18);
            }
            for (int i = 1; i <= 2; i++) {
                world.setBlockState(end.add(0, -i, i), Blocks.OAK_PLANKS.getDefaultState(), 18);
            }
            ColonyPos hub = MinecraftTypeAdapter.toColonyPos(road.north(2));
            ColonyPos join = MinecraftTypeAdapter.toColonyPos(road);
            Optional<RoadGraph> base = Optional.of(RoadGraph.from(
                    Set.of(hub, MinecraftTypeAdapter.toColonyPos(road.north()), join), hub, Set.of(join)));
            world.setBlockState(end.up(), ModContent.ROAD_MARKER.getDefaultState(), 18);
            Set<ColonyPos> linked = RoadMarkers.publish(world, scenario.colony, scenario.store, base, Set.of(),
                    Set.of(end.up()), true);
            context.assertTrue(linked.contains(MinecraftTypeAdapter.toColonyPos(end)), "o grafo não publicou o tabuleiro");
            var directPath = villager.getNavigation().findPathTo(end.up(), 0);
            context.assertTrue(directPath != null && directPath.reachesTarget(), "o aldeão não consegue chegar ao marcador");

            BlockPos leg = ColonyPathing.legToward(villager, road.up());
            context.assertTrue(leg.equals(end.up()), "o trecho longo mirou " + leg + " em vez de " + end.up());
            context.assertTrue(ColonyPathing.forWalker(world, villager, end.getX(), end.getY() + 1, end.getZ(),
                    PathNodeType.WALKABLE) == PathNodeType.WALKABLE, "o tabuleiro publicado recebeu o custo de gramado");
            context.assertTrue(ColonyPathing.forWalker(world, villager, end.getX(), road.getY() + 1, end.getZ(),
                    PathNodeType.WALKABLE) == ColonyPathing.OFF_STREET, "o gramado abaixo virou rua");

            world.setBlockState(end.up(), Blocks.AIR.getDefaultState(), 18);
            RoadMarkers.publish(world, scenario.colony, scenario.store, base, Set.of(), Set.of(), false);
            context.assertTrue(ColonyPathing.forWalker(world, villager, end.getX(), end.getY() + 1, end.getZ(),
                    PathNodeType.WALKABLE) == ColonyPathing.OFF_STREET, "o tabuleiro sem marcador continuou na rede");
        } finally {
            VillageColonyMod.WORKERS.remove(villager.getUuid());
            villager.discard();
            RoadNetwork.publish(scenario.colony.id(), scenario.colony.center(), List.of());
            scenario.close(world, origin);
        }

        context.complete();
    }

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

    /**
     * Regra 772: acabada a varredura, o grafo é montado e publicado em pedaços, vários tiques adiante; até o último vale o
     * de antes, e o pedido de releitura que chega no meio não se perde.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "single_graph_slices", tickLimit = 20)
    public void theGraphIsPublishedInSlices(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 96, 1)).add(2_880_000, 0, 2_880_000);
        Scenario scenario = Scenario.open(world, origin);
        java.util.UUID id = scenario.colony.id();
        long now = world.getTime();

        try {
            scenario.colony.restoreBounds(new VillageBounds(origin.getX(), origin.getY(), origin.getZ(),
                    origin.getX() + SIZE, origin.getY() + 5, origin.getZ() + SIZE));
            for (long at = now - com.villagecolony.core.colony.model.Colony.SETTLE_TICKS; at <= now; at += 20) {
                scenario.colony.attend(at);
            }
            RoadGraphRefresh.requestNow(id);

            for (int tick = 0; tick < 40 && !RoadGraphRefresh.isPublishing(id); tick++) {
                RoadGraphRefresh.step(world, scenario.colony, now);
            }

            context.assertTrue(RoadGraphRefresh.isPublishing(id), "a varredura não abriu a publicação em pedaços");

            int slices = 0;

            while (RoadGraphRefresh.isPublishing(id) && slices < 400) {
                context.assertTrue(slices > 3 || scenario.store.plannedGraph(id).isEmpty(),
                        "Regra 772: o grafo saiu no pedaço " + slices + ", antes de a montagem acabar");
                com.villagecolony.core.coordination.TickSlices.tick(System::nanoTime, 0);
                slices++;

                if (slices == 2) {
                    RoadGraphRefresh.requestNow(id);
                }
            }

            RoadGraph sliced = scenario.store.plannedGraph(id).orElseThrow();

            context.assertTrue(slices >= 6, "Regra 772: a publicação inteira coube em " + slices + " pedaços");

            // O pedido do meio da publicação: a releitura seguinte começa já, sem esperar 30 segundos.
            for (int tick = 0; tick < 40 && !RoadGraphRefresh.isPublishing(id); tick++) {
                RoadGraphRefresh.step(world, scenario.colony, now);
            }

            context.assertTrue(RoadGraphRefresh.isPublishing(id), "Regra 772: o pedido feito durante a publicação se perdeu");

            RoadGraphRefresh.scanNow(world, scenario.colony);
            context.assertTrue(scenario.store.plannedGraph(id).orElseThrow().equals(sliced),
                    "Regra 772: o grafo em pedaços mudou na releitura do mesmo chão");
        } finally {
            com.villagecolony.core.coordination.TickSlices.clearAll();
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
            RoadGraphBuilds.forget(colony.id());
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
