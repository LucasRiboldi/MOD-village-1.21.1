package com.villagecolony.fabric.overlay;

import com.villagecolony.core.construction.model.GradeSides;
import com.villagecolony.core.construction.model.LevelledSides;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.data.save.LevelledSidesSavedData;
import com.villagecolony.gametest.ColonyFixture;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Set;

/** O sinalizador dos caminhos — Regra 176: desenha o que a vila guarda, com as cores do autor, e é só para operador. */
public class RoadMapSyncGameTest implements FabricGameTest {

    /**
     * Regra 691: vermelho no dia em que o lado ficou pronto, laranja no segundo, branco no terceiro e nada depois, e o pacote
     * chega igual ao cliente.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "road_map_squares", tickLimit = 20)
    public void theSquaresShowTheDayOfEachLevelledSide(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos floor = context.getAbsolutePos(new BlockPos(1, 2, 1));
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 2, 1));
        LevelledSides levelled = LevelledSidesSavedData.get(world.getServer()).sides();
        GradeSides.Face[] faces = GradeSides.Face.values();

        try {
            for (int age = 0; age < faces.length; age++) {
                // Uma casa de 3 por 3 no meio da arena; cada lado tem três colunas coladas, no chão de grama.
                LevelledSides.Side side = new LevelledSides.Side(floor.getX() + 2, floor.getZ() + 2, floor.getX() + 4, floor.getZ() + 4,
                        floor.getY(), faces[age]);

                side.strip().forEach(at -> {
                    world.setBlockState(new BlockPos(at[0], floor.getY(), at[1]), Blocks.GRASS_BLOCK.getDefaultState());
                    world.setBlockState(new BlockPos(at[0], floor.getY() + 1, at[1]), Blocks.AIR.getDefaultState());
                });
                levelled.finish(fixture.colony().id(), side, 20 - age);
            }

            RoadMapPayload map = RoadMapSync.mapAround(world, floor, 20);

            for (int color : new int[] {0xFF2020, 0xFF8C00, 0xFFFFFF}) {
                context.assertTrue(map.squares().stream().filter(square -> square.color() == color).count() == 3,
                        "Regra 691: faltam quadrados da cor " + Integer.toHexString(color) + " em " + map.squares());
            }

            context.assertTrue(map.squares().size() == 9, "Regra 691: o lado pronto há três dias ainda tem quadrado");
            context.assertTrue(map.squares().stream().allMatch(square -> BlockPos.fromLong(square.position()).getY() == floor.getY()),
                    "Regra 691: há quadrado fora do chão");

            RegistryByteBuf buffer = new RegistryByteBuf(Unpooled.buffer(), world.getRegistryManager());

            RoadMapPayload.CODEC.encode(buffer, map);
            context.assertTrue(RoadMapPayload.CODEC.decode(buffer).equals(map), "o desenho não chegou igual ao cliente");
        } finally {
            levelled.forget(fixture.colony().id());
            fixture.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "road_map_sync", tickLimit = 20)
    public void itDrawsWhatTheVillageKeeps(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos hub = context.getAbsolutePos(new BlockPos(1, 2, 1));
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 2, 1));
        var store = ColonySavedData.get(world.getServer()).roadGraphs();

        try {
            Set<ColonyPos> line = new HashSet<>();

            for (int x = 0; x < 6; x++) {
                line.add(new ColonyPos(hub.getX() + x, hub.getY(), hub.getZ()));
            }

            ColonyPos door = new ColonyPos(hub.getX() + 5, hub.getY(), hub.getZ());
            RoadGraph graph = RoadGraph.from(line, new ColonyPos(hub.getX(), hub.getY(), hub.getZ()), Set.of(door));

            store.update(fixture.colony().id(), graph);

            RoadMapPayload map = RoadMapSync.mapAround(world, hub);

            context.assertTrue(map.lines().stream().anyMatch(drawn -> drawn.color() == RoadMapSync.PLANNED_EDGE), "Regra 176: a linha do grafo não foi desenhada");
            context.assertTrue(map.lines().stream().noneMatch(drawn -> drawn.color() == RoadMapSync.FIXED), "Regra 234: verde sem trecho travado");

            // Três colunas do meio na linha há 10 dias, as outras há 9: a linha vai do centro à entrada (branca), e nenhum pedaço
            // dela trava nem sai verde (Regra 306).
            long today = 20;
            java.util.Map<Long, Long> since = new java.util.HashMap<>();

            for (int x = 0; x < 6; x++) {
                since.put(com.villagecolony.core.construction.model.ColonyRoads.column(hub.getX() + x, hub.getZ()),
                        x >= 1 && x <= 3 ? today - com.villagecolony.core.construction.model.RoadSettling.DAYS : today - 9);
            }

            store.settle(fixture.colony().id(), since);

            RoadMapPayload held = RoadMapSync.mapAround(world, hub, today);
            long green = held.lines().stream().filter(drawn -> drawn.color() == RoadMapSync.FIXED)
                    .mapToLong(drawn -> drawn.points().size()).sum();
            long yellow = held.lines().stream().filter(drawn -> drawn.color() == RoadMapSync.PLANNED_EDGE)
                    .mapToLong(drawn -> drawn.points().size()).sum();

            context.assertTrue(green == 0, "Regra 306: um pedaço da linha até a entrada saiu verde: " + green);
            context.assertTrue(yellow > 0, "Regra 234: a linha não saiu na cor do grafo: " + yellow);
            context.assertTrue(map.markers().stream().anyMatch(marker -> marker.color() == RoadMapSync.HUB), "Regra 176: o nó central não saiu vermelho");
            context.assertTrue(map.markers().stream().anyMatch(marker -> marker.color() == RoadMapSync.ENTRANCE), "Regra 176: a entrada não saiu branca");
            context.assertTrue(map.markers().stream().noneMatch(marker -> marker.color() == RoadMapSync.OTHER), "Regra 206: azul fora de ponta");

            ColonyPos any = new ColonyPos(0, 0, 0);

            context.assertTrue(RoadMapSync.colorOf(new RoadGraph.Node(any, Set.of(RoadGraph.Role.ENDPOINT))) == RoadMapSync.OTHER, "Regra 206: a ponta não saiu azul");
            context.assertTrue(RoadMapSync.colorOf(new RoadGraph.Node(any, Set.of(RoadGraph.Role.CYCLE_ANCHOR))) == RoadMapSync.JUNCTION, "Regra 206: nó de anel saiu azul");

            var mae = world.getServer().getCommandManager().getDispatcher().getRoot().getChild("vc").getChild("mae");
            var source = world.getServer().getCommandSource();

            context.assertFalse(mae.canUse(source.withLevel(0)), "Regra 176: jogador comum alcança o sinalizador");
            context.assertTrue(mae.canUse(source.withLevel(2)), "Regra 176: operador não alcança o sinalizador");
        } finally {
            store.update(fixture.colony().id(), RoadGraph.from(Set.of(), new ColonyPos(hub.getX(), hub.getY(), hub.getZ()), Set.of()));
            store.settle(fixture.colony().id(), java.util.Map.of());
            fixture.cleanUp();
        }

        context.complete();
    }

    /** Regra 634: a linha e o nó saem na altura do chão que existe, e não na planejada, dentro ou longe dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "road_map_sync_ground", tickLimit = 20)
    public void theDrawingFollowsTheRealGround(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos hub = context.getAbsolutePos(new BlockPos(1, 4, 1));
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(1, 4, 1));
        var store = ColonySavedData.get(world.getServer()).roadGraphs();
        ColonyPos center = new ColonyPos(hub.getX(), hub.getY(), hub.getZ());

        // Colunas 0 a 2 no plano, 3 e 4 com o chão dois blocos acima, 5 com o chão um abaixo.
        int[] ground = {0, 0, 0, 2, 2, -1};
        Set<ColonyPos> line = new HashSet<>();
        for (int x = 0; x < 6; x++) {
            line.add(new ColonyPos(hub.getX() + x, hub.getY(), hub.getZ()));
            for (int y = -2; y <= 3; y++) {
                world.setBlockState(hub.add(x, y, 0), (y <= ground[x] ? net.minecraft.block.Blocks.DIRT
                        : net.minecraft.block.Blocks.AIR).getDefaultState());
            }
        }

        try {
            store.update(fixture.colony().id(), RoadGraph.from(line, center,
                    Set.of(new ColonyPos(hub.getX() + 5, hub.getY(), hub.getZ()))));
            RoadMapPayload map = RoadMapSync.mapAround(world, hub);
            Set<Long> drawn = new HashSet<>();
            map.lines().forEach(run -> drawn.addAll(run.points()));

            for (int x = 0; x < 6; x++) {
                BlockPos at = hub.add(x, ground[x], 0);
                context.assertTrue(drawn.contains(at.asLong()), "Regra 634: a coluna " + x + " não saiu na altura do chão");
            }
            context.assertTrue(map.markers().stream().anyMatch(marker -> marker.color() == RoadMapSync.ENTRANCE
                    && marker.position() == hub.add(5, -1, 0).asLong()), "Regra 634: a entrada não saiu na altura do chão");
        } finally {
            store.update(fixture.colony().id(), RoadGraph.from(Set.of(), center, Set.of()));
            BlockPos.iterate(hub.add(0, -2, 0), hub.add(5, 3, 0))
                    .forEach(at -> world.setBlockState(at, net.minecraft.block.Blocks.AIR.getDefaultState()));
            fixture.cleanUp();
        }

        context.complete();
    }
}
