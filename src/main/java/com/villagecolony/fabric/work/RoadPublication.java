package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.construction.model.PlannedPaths;
import com.villagecolony.core.construction.model.RetiredSpurs;
import com.villagecolony.core.construction.model.RoadCells;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.construction.model.RoadLines;
import com.villagecolony.core.construction.model.RoadSettling;
import com.villagecolony.core.coordination.TickSlices;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.data.save.RoadGraphStore;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.PathProposals;
import com.villagecolony.fabric.integration.RoadGraphMigration;
import com.villagecolony.fabric.integration.RoadIndex;
import com.villagecolony.fabric.integration.RoadNetwork;
import com.villagecolony.fabric.integration.RoadPaving;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import com.villagecolony.fabric.integration.SnapshotHistory;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O que se faz com uma releitura das ruas da vila ({@link RoadGraphRefresh}), um pedaço por vez — Regra 772: junta o caminho
 * lido ao índice, lê as entradas das construções, monta o grafo uma ligação por pedaço ({@link RoadGraphBuilds.Build}) e só no
 * fim o publica e diz o que falta calçar. Até lá vale o grafo de antes.
 */
final class RoadPublication implements TickSlices.Work {

    static {
        ServerMemory.register(RoadPublication.class, RoadPublication::clearAll);
    }

    private static final Map<UUID, PlannedPaths> PLANNED = new HashMap<>();
    private static final Map<UUID, Integer> TURNS = new HashMap<>();

    private enum Part { COLUMNS, ENTRANCES, OPEN, LINKS, GRAPH, SURPLUS, DONE }

    private final ServerWorld world;
    private final Colony colony;
    private final UUID id;
    private final Set<ColonyPos> inside;
    private final Set<ColonyPos> outside;
    private final long today;
    private final Set<BlockPos> markers;
    private final RoadGraphStore store;

    private Part part = Part.COLUMNS;
    private boolean soon;

    private final Set<ColonyPos> found = new HashSet<>();
    private Optional<RoadGraph> previous = Optional.empty();
    private int capped;
    private final Set<ColonyPos> cells = new HashSet<>();
    private final Map<Long, Long> since = new HashMap<>();
    private final Set<ColonyPos> fixed = new HashSet<>();

    private int turn;
    private WorldPathTerrain terrain;
    private StructureFronts.Reading reading;
    private Set<ColonyPos> planned = Set.of();
    private RoadGraphBuilds.Build build;
    private Set<ColonyPos> marked = Set.of();

    /**
     * @param outside os blocos de caminho lidos fora da caixa; só entram os que encostam no de dentro (Regra 224)
     */
    RoadPublication(ServerWorld world, Colony colony, Set<ColonyPos> inside, Set<ColonyPos> outside, long today,
                    Set<BlockPos> markers) {
        this.world = world;
        this.colony = colony;
        this.id = colony.id();
        this.inside = inside;
        this.outside = outside;
        this.today = today;
        this.markers = markers;
        this.store = ColonySavedData.get(world.getServer()).roadGraphs();
    }

    /** Se ainda há ligação ou calçada por fazer; só depois do último pedaço. */
    boolean soon() {
        return soon;
    }

    @Override
    public boolean advance() {
        part = switch (part) {
            case COLUMNS -> columns();
            case ENTRANCES -> entrances();
            case OPEN -> open();
            case LINKS -> build.advance() ? Part.GRAPH : Part.LINKS;
            case GRAPH -> graph();
            case SURPLUS -> surplus();
            case DONE -> Part.DONE;
        };

        return part == Part.DONE;
    }

    /** O caminho achado entra no índice, e a rua conhecida que a varredura não viu entra na conta. */
    private Part columns() {
        found.addAll(inside);
        found.addAll(RoadCells.touching(inside, outside));

        Set<Long> known = new HashSet<>(RoadIndex.roadsOf(id).map(ColonyRoads::columns).orElse(List.of()));
        Set<Long> scanned = new HashSet<>();

        for (ColonyPos at : found) {
            long column = ColonyRoads.column(at.x(), at.z());

            scanned.add(column);

            // Caminho novo, do jogador: entra no índice como os outros.
            if (!known.contains(column)) {
                RoadIndex.remember(id, MinecraftTypeAdapter.toBlockPos(at));
            }
        }

        Set<ColonyPos> every = new HashSet<>(found);

        for (long column : known) {
            if (!scanned.contains(column)) {
                int x = ColonyRoads.xOf(column);
                int z = ColonyRoads.zOf(column);

                // Rua conhecida num pedaço do mapa não carregado fica de fora desta leitura, e a montagem segue: o grafo
                // é planejado, não relido do mundo (ADR-065 etapa 4), e a sobra só sai do que foi lido.
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                RoadGraphMigration.firstFloor(world, x, z).ifPresent(at -> every.add(MinecraftTypeAdapter.toColonyPos(at)));
            }
        }

        if (!store.versionSupported(id)) {
            return Part.DONE;
        }
        previous = store.plannedGraph(id);

        // Acima do teto, os mais perto do centro: o grafo segue, e o corte aparece no log (Regra 224).
        capped = Math.max(0, every.size() - RoadNetwork.MAX_COLUMNS);

        cells.addAll(RoadCells.nearest(every, colony.center(), RoadNetwork.MAX_COLUMNS));

        // O trecho fixo só vale com o caminho de pé; sumiu, a conta recomeça (Regra 225).
        Map<Long, ColonyPos> byColumn = new HashMap<>();

        cells.forEach(at -> byColumn.put(ColonyRoads.column(at.x(), at.z()), at));

        since.putAll(store.settled(id));

        // Caminho que sumiu do mundo recomeça a conta, fixo ou não; e só a aresta inteira de rosa a rosa fixa (Regra 306).
        since.keySet().removeIf(column -> !byColumn.containsKey(column));

        for (long column : RoadSettling.fixed(since, today, previous)) {
            ColonyPos at = byColumn.get(column);

            if (at != null) {
                fixed.add(at);
            }
        }

        return Part.ENTRANCES;
    }

    /** As entradas das construções e o que se pediu para calçar, com o chão de cada coluna. */
    private Part entrances() {
        Set<Long> refused = RoadRegionEvents.refusedColumns(id);
        terrain = new WorldPathTerrain(world, id, refused);
        turn = TURNS.merge(id, 1, Integer::sum);
        PlannedPaths paths = PLANNED.computeIfAbsent(id, ignored -> new PlannedPaths());

        paths.read(turn, PathProposals.drain(id), at -> false);

        planned = paths.cells();
        reading = StructureFronts.read(world, colony, terrain, cells);
        Set<ColonyPos> fronts = reading.fronts();
        terrain.floorAnywhereAt(fronts);

        planned.addAll(reading.planned());
        planned.addAll(RoadShape.rings(world, colony, terrain));
        planned.addAll(RoadShape.pendingGrowth(id, cells, refused));

        if (turn >= RoadShape.CORNER_AFTER_READS) {
            StructureFronts.farmCorners(RoadShape.farmEntrances(world, colony, terrain, cells), previous, fronts,
                    reading.retired());
        }

        return Part.OPEN;
    }

    /** Abre a montagem do grafo: o que mudou no chão, e as ligações guardadas. */
    private Part open() {
        // O mundo do grafo antigo entra no grafo planejado uma vez: o que a colônia calçou fica (ADR-065 §10, etapa 4).
        int kept = store.adoptPlannedGraph(id);

        if (kept >= 0) {
            SnapshotHistory.info(id, "VC_ROAD_GRAPH_ADOPTED colony={} keptPaved={}", id.toString().substring(0, 8), kept);
        }

        build = RoadGraphBuilds.open(new RoadGraphBuilds.Input(id, cells, planned, WalkCenter.roadSeed(world, colony),
                reading.fronts(), RoadShape.farmRings(world, colony, terrain), terrain, turn, fixed, reading.retired(),
                previous, RoadGraphBuilds.growthLimit(colony), today, reading.far(), store, RoadGraphBuilds.villageEdge(colony),
                reading.mineHome()));

        return Part.LINKS;
    }

    /** Grava e publica o grafo pronto; o que ficou no meio da fila sai de cena (Regra 453). */
    private Part graph() {
        RoadLines.Result result = build.result();
        Set<ColonyPos> fronts = reading.fronts();

        if (RoadGraphHold.holds(id, previous, result, fronts)) {
            RoadMarkers.publish(world, colony, store, previous, fronts, markers, false);
            soon = true;
            return Part.DONE; // entrada que existe não perde ligação por falta de vez (Regra 453).
        }
        result.graph().ifPresent(graph -> {
            Set<Long> line = new HashSet<>();
            graph.nodes().forEach(node -> line.add(ColonyRoads.column(node.position().x(), node.position().z())));
            graph.edges().forEach(edge -> edge.columns().forEach(at -> line.add(ColonyRoads.column(at.x(), at.z()))));

            long offLine = cells.stream().filter(at -> !line.contains(ColonyRoads.column(at.x(), at.z()))).count();
            update(colony, store, graph, result, offLine, capped, fixed.size(), today);
            store.settle(id, RoadSettling.track(since, line, today));
        });
        marked = RoadMarkers.publish(world, colony, store, result.graph().or(() -> previous),
                fronts, markers, result.graph().isPresent());
        result.graph().ifPresent(graph -> {
            RoadShape.growTips(world, colony, graph, terrain);
            RoadShape.claimTips(world, colony, graph);
        });

        if (result.graph().isEmpty()) { // Sem grafo, o motivo fica no log (ADR-065 etapa 4).
            SnapshotHistory.info(id, "VC_ROAD_GRAPH_EMPTY colony={} fronts={} queued={} loose={}", id.toString().substring(0, 8),
                    fronts.size(), RoadGraphBuilds.lastQueued(id), String.join(";", result.loose()));
        }

        return Part.SURPLUS;
    }

    /** A sobra vai para quem devolve o caminho ao solo, e o que falta calçar, para o Zelador. */
    private Part surplus() {
        RoadLines.Result result = build.result();
        Set<ColonyPos> surplus = new java.util.LinkedHashSet<>(result.surplus());

        // Degrau e assoalho em frente à porta ficam como estão: a linha só passa (Regra 223).
        Set<Long> atTheDoor = new HashSet<>();

        reading.fronts().forEach(at -> atTheDoor.add(ColonyRoads.column(at.x(), at.z())));
        reading.ways().forEach(at -> atTheDoor.add(ColonyRoads.column(at.x(), at.z())));

        // E todo caminho da vila sem o grafo por cima vira o solo do bioma (Regras 242 e 514).
        result.graph().ifPresent(graph -> {
            surplus.addAll(RetiredSpurs.of(cells, graph, reading.retired()));
            surplus.addAll(PathTrim.unmarked(PathTrim.ofTheVillage(world, inside, found), graph, atTheDoor, result.toPave()));
        });
        surplus.removeAll(marked);
        PathTrim.offer(id, List.copyOf(surplus));

        // Só a aresta estável é calçada (Regra 322); o resto espera, e a releitura segue curta enquanto houver o que calçar.
        soon = offerRepair(world, id, RoadGraphBuilds.stableSteps(id, result.graph(), result.toPave()), turn, atTheDoor)
                || !result.toPave().isEmpty() || result.isolated() > 0;

        return Part.DONE;
    }

    private static void update(Colony colony, RoadGraphStore store, RoadGraph graph,
                               RoadLines.Result result, long offLine, int capped, int fixed, long today) {
        GroundKeeper.graphRead(colony.id(), result.toPave().size(), offLine); // VC_KEEPER, Regra 330
        try {
            if (!store.plannedGraph(colony.id()).equals(Optional.of(graph))) {
                store.update(colony.id(), graph);
                // refused: as colunas que o calçador recusou (Regra 295); changes: as mudanças de hoje (Regra 317); queued: a fila (388).
                SnapshotHistory.info(colony.id(), "VC_ROAD_GRAPH colony={} nodes={} edges={} toPave={} isolated={} offLine={} capped={} fixed={} refused={} changes={} loose={} queued={} dirty={}",
                        colony.id().toString().substring(0, 8), graph.nodes().size(), graph.edges().size(),
                        result.toPave().size(), result.isolated(), offLine, capped, fixed,
                        RoadRegionEvents.refusedColumns(colony.id()).size(), RoadGraphRefresh.changedOn(colony.id(), today),
                        String.join(";", result.loose()), RoadGraphBuilds.lastQueued(colony.id()),
                        RoadGraphBuilds.lastDirty(colony.id()));
            }
        } catch (IllegalArgumentException refused) {
            // O grafo anterior continua: formato recusado não derruba o servidor nem o save.
            SnapshotHistory.warn(colony.id(), "VC_ROAD_GRAPH colony={} refused by the save format: {}",
                    colony.id().toString().substring(0, 8), refused.getMessage());
        }
    }

    private static boolean offerRepair(ServerWorld world, UUID id, List<PathStep> toPave, int read, Set<Long> atTheDoor) {
        Set<Long> refused = RoadRegionEvents.refusedColumns(id);
        List<PathStep> steps = new ArrayList<>();
        Set<ColonyPos> wanted = new HashSet<>();

        for (PathStep step : toPave) {
            long column = ColonyRoads.column(step.x(), step.z());
            BlockPos at = new BlockPos(step.x(), step.floorY(), step.z());

            if (!refused.contains(column) && !RoadPaving.isAlreadyPaved(world, at)
                    && (!atTheDoor.contains(column) || RoadPaving.takesPath(world, at))) {
                steps.add(step);
                wanted.add(new ColonyPos(step.x(), step.floorY(), step.z()));
            }
        }

        // A ligação traçada continua valendo até ser calçada: a próxima releitura liga outra parte (Regra 214).
        PlannedPaths paths = PLANNED.computeIfAbsent(id, ignored -> new PlannedPaths());

        paths.read(read, wanted, at -> refused.contains(ColonyRoads.column(at.x(), at.z()))
                || RoadPaving.isAlreadyPaved(world, MinecraftTypeAdapter.toBlockPos(at)));
        PathProposals.planned(id, paths.cells());

        if (steps.isEmpty()) {
            return false;
        }

        PathLinks.offerRepair(id, steps);

        return true;
    }

    private static void clearAll() {
        PLANNED.clear();
        TURNS.clear();
    }
}
