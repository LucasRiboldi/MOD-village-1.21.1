package com.villagecolony.fabric.overlay;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.LevelledSides;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.construction.model.RoadSettling;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.data.save.LevelledSidesSavedData;
import com.villagecolony.fabric.integration.RoadIndex;
import com.villagecolony.fabric.integration.SiteSurroundings;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.fabric.work.RoadGraphRefresh;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * O sinalizador dos caminhos, só para o desenvolvimento do mod — autor, 2026-11-04: mostra ao operador que pediu o que
 * a vila guarda como caminho, a {@value #RANGE} blocos dele: arestas do grafo das ruas ({@code RoadGraph}), os nós
 * com o papel de cada um, e as colunas do índice de ruas fora do grafo.
 *
 * <p>Cores, as do desenho do autor: linha amarela, nó rosa, entrada branca; nó central vermelho, ponta azul, e cinza
 * só para o índice de ruas de quem ainda não tem grafo. Tudo sai na altura do chão que existe agora (Regra 634). A aresta já travada (Regras 225 e 306) sai verde, coluna a
 * coluna (Regra 234). Ligado por {@code /vc mae mostrar ligar}; não persiste.
 */
public final class RoadMapSync {

    static {
        ServerMemory.register(RoadMapSync.class, RoadMapSync::clearAll);
    }

    private static final int EVERY_TICKS = 40;

    /** A cor da aresta do grafo planejado no overlay das ruas, em RGB: amarelo (ADR-065, Regra 523). */
    static final int PLANNED_EDGE = 0xFFFF00;

    /** Até onde em volta do jogador o desenho vai. */
    static final int RANGE = 192;

    /** O teto de pontos e marcadores de um pacote. */
    static final int MAX_POINTS = 8_000;

    /** Quantos blocos acima ou abaixo do plano se procura o chão de verdade para desenhar (Regra 634). */
    static final int GROUND_REACH = 8;

    static final int LINE = 0xFFFF00;

    /** O trecho da linha que já travou (Regras 225 e 234). */
    static final int FIXED = 0x30FF60;
    static final int INDEX = 0x888888;
    static final int HUB = 0xFF3030;
    static final int ENTRANCE = 0xFFFFFF;
    /** O cruzamento do grafo: amarelo-ouro, para se ver sobre a aresta amarela (Regra 523). */
    static final int JUNCTION = 0xFFC000;
    static final int OTHER = 0x80C0FF;

    /** A cor do lado nivelado hoje, ontem e anteontem (Regra 691). */
    private static final int[] LEVELLED = {0xFF2020, 0xFF8C00, 0xFFFFFF};

    private static final Map<UUID, RoadMapPayload> WATCHERS = new HashMap<>();

    private static final RoadMapPayload NOTHING = new RoadMapPayload(List.of(), List.of(), List.of());

    private RoadMapSync() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!WATCHERS.isEmpty() && server.getTicks() % EVERY_TICKS == 0) {
                tick(server);
            }
        });
    }

    /** Se o desenho do grafo da vila está ligado para este jogador. */
    public static boolean isWatching(UUID player) {
        return WATCHERS.containsKey(player);
    }

    /** Liga ou desliga o desenho para este jogador; desligar apaga o que está na tela. */
    public static void set(ServerPlayerEntity player, boolean on) {
        if (on) {
            WATCHERS.putIfAbsent(player.getUuid(), NOTHING);
        } else {
            WATCHERS.remove(player.getUuid());

            if (ServerPlayNetworking.canSend(player, RoadMapPayload.ID)) {
                ServerPlayNetworking.send(player, NOTHING);
            }
        }
    }

    private static void tick(MinecraftServer server) {
        WATCHERS.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);

        for (Map.Entry<UUID, RoadMapPayload> watcher : WATCHERS.entrySet()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(watcher.getKey());

            if (player == null || !ServerPlayNetworking.canSend(player, RoadMapPayload.ID)) {
                continue;
            }

            RoadMapPayload map = mapAround(player.getServerWorld(), player.getBlockPos());

            if (!map.equals(watcher.getValue())) {
                watcher.setValue(map);
                ServerPlayNetworking.send(player, map);
            }
        }
    }

    /** O desenho em volta deste ponto. */
    static RoadMapPayload mapAround(ServerWorld world, BlockPos center) {
        return mapAround(world, center, RoadGraphRefresh.dayOf(world));
    }

    /** O desenho em volta deste ponto, com a trava contada até {@code today}. */
    static RoadMapPayload mapAround(ServerWorld world, BlockPos center, long today) {
        List<RoadMapPayload.Line> lines = new ArrayList<>();
        List<RoadMapPayload.Marker> markers = new ArrayList<>();
        int[] budget = {MAX_POINTS};

        for (Colony colony : VillageColonyMod.COLONIES.all()) {
            Set<Long> inGraph = new HashSet<>();
            var store = ColonySavedData.get(world.getServer()).roadGraphs();
            var graph = store.graph(colony.id());

            if (graph.isPresent()) {
                Set<Long> fixed = RoadSettling.fixed(store.settled(colony.id()), today, graph);

                addGraph(world, graph.get(), fixed, center, lines, markers, inGraph, budget, PLANNED_EDGE);
            } else {
                RoadIndex.roadsOf(colony.id())
                        .ifPresent(roads -> addIndex(world, roads, center, markers, inGraph, budget));
            }
        }

        return new RoadMapPayload(lines, markers, squares(world, center, today, budget));
    }

    /**
     * Os quadrados dos lados nivelados — Regra 691: a faixa colada na construção, vermelha no dia em que o lado ficou pronto,
     * laranja no segundo dia e branca no terceiro. Depois disso o lado é avaliado de novo, e o quadrado some.
     */
    private static List<RoadMapPayload.Marker> squares(ServerWorld world, BlockPos center, long today, int[] budget) {
        List<RoadMapPayload.Marker> squares = new ArrayList<>();
        LevelledSides levelled = LevelledSidesSavedData.get(world.getServer()).sides();
        Map<UUID, Map<LevelledSides.Side, Long>> finished = levelled.all();

        for (Colony colony : VillageColonyMod.COLONIES.all()) {
            for (LevelledSides.Side side : finished.getOrDefault(colony.id(), Map.of()).keySet()) {
                int age = levelled.age(colony.id(), side, today);

                for (int[] at : age < 0 ? List.<int[]>of() : side.strip()) {
                    if (near(center, at[0], at[1]) && budget[0] > 0) {
                        squares.add(new RoadMapPayload.Marker(LEVELLED[age], drawnAt(world, new ColonyPos(at[0], side.level(), at[1]))));
                        budget[0]--;
                    }
                }
            }
        }

        return squares;
    }

    /**
     * A altura em que esta coluna do grafo é desenhada — Regra 634: a do chão que existe agora. O plano manda na altura
     * do caminho, mas o Zelador chega nela aos poucos, e até lá a linha ficaria dentro do bloco ou no ar.
     */
    private static long drawnAt(ServerWorld world, ColonyPos at) {
        BlockPos.Mutable here = new BlockPos.Mutable(at.x(), at.y(), at.z());

        if (!world.isChunkLoaded(at.x() >> 4, at.z() >> 4)) {
            return here.asLong();
        }

        int y = at.y();

        while (y < at.y() + GROUND_REACH && isGround(world, here.setY(y + 1))) {
            y++;
        }

        if (y == at.y()) {
            while (y > at.y() - GROUND_REACH && world.getBlockState(here.setY(y)).getCollisionShape(world, here).isEmpty()) {
                y--;
            }

            if (y == at.y() - GROUND_REACH) {
                y = at.y(); // sem chão ao alcance (vão, água funda): fica a altura do plano
            }
        }

        return here.setY(y).asLong();
    }

    private static boolean isGround(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return SiteSurroundings.isNaturalOrOre(state) || VillageRoad.isPathBlock(state);
    }

    private static void addGraph(ServerWorld world, RoadGraph graph, Set<Long> fixed, BlockPos center,
                                 List<RoadMapPayload.Line> lines, List<RoadMapPayload.Marker> markers,
                                 Set<Long> inGraph, int[] budget, int line) {
        for (RoadGraph.Edge edge : graph.edges()) {
            List<Long> points = new ArrayList<>();
            List<Boolean> held = new ArrayList<>();

            for (ColonyPos at : edge.columns()) {
                long column = ColonyRoads.column(at.x(), at.z());

                inGraph.add(column);

                if (near(center, at.x(), at.z()) && budget[0] > 0) {
                    points.add(drawnAt(world, at));
                    held.add(fixed.contains(column));
                    budget[0]--;
                }
            }

            addRuns(points, held, lines, line);
        }

        for (RoadGraph.Node node : graph.nodes()) {
            ColonyPos at = node.position();

            inGraph.add(ColonyRoads.column(at.x(), at.z()));

            if (near(center, at.x(), at.z()) && budget[0] > 0) {
                markers.add(new RoadMapPayload.Marker(colorOf(node), drawnAt(world, at)));
                budget[0]--;
            }
        }
    }

    /**
     * Parte a aresta em trechos de uma cor: o passo entre duas colunas travadas é verde, os outros são amarelos. Trechos
     * vizinhos dividem a coluna da troca, e a linha segue inteira na tela (Regra 234).
     */
    static void addRuns(List<Long> points, List<Boolean> held, List<RoadMapPayload.Line> lines) {
        addRuns(points, held, lines, LINE);
    }

    /** O mesmo, com a cor da aresta do grafo (ADR-057, Regra 523). */
    static void addRuns(List<Long> points, List<Boolean> held, List<RoadMapPayload.Line> lines, int line) {
        if (points.size() < 2) {
            return;
        }

        List<Long> run = new ArrayList<>(List.of(points.getFirst()));
        int color = colorOfStep(held, 1, line);

        for (int i = 1; i < points.size(); i++) {
            int step = colorOfStep(held, i, line);

            if (step != color) {
                lines.add(new RoadMapPayload.Line(color, run));
                run = new ArrayList<>(List.of(points.get(i - 1)));
                color = step;
            }

            run.add(points.get(i));
        }

        lines.add(new RoadMapPayload.Line(color, run));
    }

    private static int colorOfStep(List<Boolean> held, int to, int line) {
        return held.get(to - 1) && held.get(to) ? FIXED : line;
    }

    private static void addIndex(ServerWorld world, ColonyRoads roads, BlockPos center,
                                 List<RoadMapPayload.Marker> markers, Set<Long> inGraph, int[] budget) {
        for (long column : roads.columns()) {
            int x = ColonyRoads.xOf(column);
            int z = ColonyRoads.zOf(column);

            if (!inGraph.contains(column) && near(center, x, z) && budget[0] > 0
                    && world.isChunkLoaded(x >> 4, z >> 4)) {
                int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;

                markers.add(new RoadMapPayload.Marker(INDEX, BlockPos.asLong(x, y, z)));
                budget[0]--;
            }
        }
    }

    static int colorOf(RoadGraph.Node node) {
        if (node.roles().contains(RoadGraph.Role.HUB)) {
            return HUB;
        }

        if (node.roles().contains(RoadGraph.Role.ENTRANCE)) {
            return ENTRANCE;
        }

        // Azul é só a ponta da vila (Regra 206).
        return node.roles().contains(RoadGraph.Role.ENDPOINT) ? OTHER : JUNCTION;
    }

    private static boolean near(BlockPos center, int x, int z) {
        return Math.abs(x - center.getX()) <= RANGE && Math.abs(z - center.getZ()) <= RANGE;
    }

    private static void clearAll() {
        WATCHERS.clear();
    }
}
