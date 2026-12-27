package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.NeighborhoodRoutes;
import com.villagecolony.core.construction.model.NeighborhoodRoutes.Trace;
import com.villagecolony.core.construction.model.RoadAssembly;
import com.villagecolony.core.construction.model.MineHomeWay;
import com.villagecolony.core.construction.model.PathTerrain;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.construction.model.RoadLines;
import com.villagecolony.core.construction.model.RoadRegions;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import com.villagecolony.fabric.integration.SnapshotHistory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A montagem do grafo planejado, o único modo (ADR-065 etapa 4). Entrega um {@link RoadLines.Result}; quem usa o grafo
 * (calçamento, sobra, lote, pontas, poste) lê só ele.
 */
final class RoadGraphBuilds {

    static {
        ServerMemory.register(RoadGraphBuilds.class, RoadGraphBuilds::clearAll);
    }

    /** A impressão aceita de cada quadrado e o que mudou na releitura anterior, por colônia (Regra 319). */
    private static final Map<UUID, RoadRegions.Memory> PRINTS = new HashMap<>();

    /** As ligações traçadas, por colônia. */
    private static final Map<UUID, NeighborhoodRoutes> ROUTES = new HashMap<>();

    /** A conta de releituras iguais de cada aresta, por colônia (Regra 322). */
    private static final Map<UUID, com.villagecolony.core.construction.model.RoadStability.Memory> STABILITY = new HashMap<>();

    /** Quantas ligações esperaram a vez na última montagem, por colônia. */
    private static final Map<UUID, Integer> LAST_QUEUED = new HashMap<>();

    /** Onde a rua nasceu fora da ilha do centro na última montagem, por colônia (Regra 516). */
    private static final Map<UUID, Optional<ColonyPos>> LAST_HUB = new HashMap<>();

    /** Os lados do centro sem rua na última montagem, por colônia, com o motivo (Regra 664). */
    private static final Map<UUID, Map<Integer, String>> LAST_CLOSED = new HashMap<>();

    private static final List<String> SIDE_NAMES = List.of("east", "west", "south", "north");

    /** Quantos quadrados a última montagem refez, por colônia; -1 antes da primeira. */
    private static final Map<UUID, Integer> LAST_DIRTY = new HashMap<>();

    private RoadGraphBuilds() {
    }

    /** O que a releitura leu. */
    record Input(UUID colonyId, Set<ColonyPos> cells, Set<ColonyPos> planned, ColonyPos center, Set<ColonyPos> fronts,
                 Set<ColonyPos> farmRings, PathTerrain terrain, int turn, Set<ColonyPos> fixed,
                 Set<ColonyPos> retired, Optional<RoadGraph> previous, java.util.List<Integer> limit, long today,
                 Set<ColonyPos> far, com.villagecolony.data.save.RoadGraphStore store, java.util.List<Integer> edge,
                 Optional<MineHomeWay.Ends> mineHome) {
    }

    /**
     * O grafo planejado, o único (ADR-065 etapa 4): malha de cidade entre o centro e as entradas, cada ligação por A*; a
     * ligação feita é refeita quando um quadrado sujo a cruza (Regra 320). A falha espera o chão que a barrou ou o próximo
     * dia (Regra 575). A montagem anda por {@link Build#advance}, uma ligação por pedaço (Regra 772).
     */
    static Build open(Input in) {
        return new Build(in);
    }

    /** A montagem inteira de uma vez, para os testes. */
    static RoadLines.Result build(Input in) {
        Build build = open(in);

        while (!build.advance()) {
            // um pedaço por volta
        }

        return build.result();
    }

    /** A montagem em curso de uma colônia, com o custo dela. */
    static final class Build {

        private final Input in;
        private final NeighborhoodRoutes routes;
        private final RoadAssembly assembly;
        private long micros;
        private long worst;
        private int slices;

        private Build(Input in) {
            long began = System.nanoTime();
            Set<Long> dirty = dirty(in);

            this.in = in;
            // As ligações vêm do save na primeira montagem depois de abrir o mundo, e voltam para ele (Regra 388, ADR-065 §8).
            this.routes = ROUTES.computeIfAbsent(in.colonyId(), ignored -> in.store().routes(in.colonyId()));
            this.assembly = new RoadAssembly(in.cells(), in.center(), in.fronts(), in.terrain(), routes, dirty,
                    in.limit().stream().mapToInt(Integer::intValue).toArray(), in.today(),
                    com.villagecolony.fabric.integration.StreetGrowth.take(in.colonyId()),
                    in.edge().isEmpty() ? null : in.edge().stream().mapToInt(Integer::intValue).toArray(),
                    in.mineHome(), in.far());
            charge(began);
        }

        /** Mais um pedaço, com uma ligação traçada no máximo; verdadeiro quando o grafo está pronto. */
        boolean advance() {
            long began = System.nanoTime();
            boolean ready = assembly.advance(1);

            charge(began);

            if (ready) {
                close();
            }

            return ready;
        }

        RoadLines.Result result() {
            return assembly.result();
        }

        private void charge(long began) {
            long spent = (System.nanoTime() - began) / 1_000L;

            micros += spent;
            worst = Math.max(worst, spent);
            slices++;
        }

        private void close() {
            in.store().keepRoutes(in.colonyId(), routes);
            LAST_QUEUED.put(in.colonyId(), routes.queued());
            // O custo de cada montagem, fora do ciclo que o VC_COST mede (ADR-035 §5); worst_us é o pedaço mais caro.
            SnapshotHistory.info(in.colonyId(), "VC_COST_ROADS version=1 colony={} build_us={} routed={} budget={} queued={} links={} slices={} worst_us={}",
                    in.colonyId().toString().substring(0, 8), micros, routes.routed(), routes.budget(), routes.queued(),
                    routes.size(), slices, worst);
            logTraces(in.colonyId(), routes);
            logMovedHub(in.colonyId(), routes.movedHub());
            logClosedSides(in.colonyId(), routes.closedSides());
        }
    }

    /** Quais ligações a montagem traçou de novo, e as que mais se repetem desde que o mundo abriu — Regra 571. */
    private static void logTraces(UUID colonyId, NeighborhoodRoutes routes) {
        if (routes.routed() == 0) {
            return;
        }

        String worst = routes.mostTraced(3).stream().map(entry -> end(entry.getKey().get(0)) + ">" + end(entry.getKey().get(1))
                + "=" + entry.getValue()).collect(java.util.stream.Collectors.joining(";"));

        SnapshotHistory.info(colonyId, "VC_ROAD_TRACES version=1 colony={} new={} same={} changed={} failed={} most={} rule=571",
                colonyId.toString().substring(0, 8), routes.outcome(Trace.NEW), routes.outcome(Trace.SAME),
                routes.outcome(Trace.CHANGED), routes.outcome(Trace.FAILED), worst.isEmpty() ? "-" : worst);
    }

    private static String end(long column) {
        return com.villagecolony.core.construction.model.ColonyRoads.xOf(column) + ","
                + com.villagecolony.core.construction.model.ColonyRoads.zOf(column);
    }

    /** Diz no log quando a rua passa a nascer fora da ilha do centro, ou volta a ele (Regra 516); só na troca. */
    private static void logMovedHub(UUID colonyId, Optional<ColonyPos> moved) {
        if (moved.equals(LAST_HUB.getOrDefault(colonyId, Optional.empty()))) {
            return;
        }
        LAST_HUB.put(colonyId, moved);
        SnapshotHistory.info(colonyId, "VC_ROAD_HUB_MOVED colony={} hub={} rule=516", colonyId.toString().substring(0, 8),
                moved.map(at -> at.x() + "," + at.y() + "," + at.z()).orElse("center"));
    }

    /** Diz no log qual lado do centro ficou sem rua, e por quê (Regra 664); só quando muda. */
    private static void logClosedSides(UUID colonyId, Map<Integer, String> closed) {
        Map<Integer, String> now = Map.copyOf(closed);

        if (now.equals(java.util.Objects.requireNonNullElse(LAST_CLOSED.put(colonyId, now), Map.of()))) {
            return;
        }

        String sides = closed.entrySet().stream().map(side -> SIDE_NAMES.get(side.getKey()) + "=" + side.getValue())
                .collect(java.util.stream.Collectors.joining(";"));
        SnapshotHistory.info(colonyId, "VC_ROAD_SIDES version=1 colony={} closed={} rule=664",
                colonyId.toString().substring(0, 8), sides.isEmpty() ? "-" : sides);
    }

    /** A área da vila (Regra 413), onde fica a ponta de cada lado (Regra 444); vazia sem área medida. */
    static List<Integer> villageEdge(Colony colony) {
        return colony.bounds().map(box -> List.of(box.minX(), box.minZ(), box.maxX(), box.maxZ())).orElse(List.of());
    }

    /** Até onde a ponta do modo 3 anda: a caixa da colônia mais 128 blocos de cada lado (Regras 229 e 320). */
    static List<Integer> growthLimit(Colony colony) {
        return colony.bounds().map(box -> List.of(box.minX() - 128, box.minZ() - 128, box.maxX() + 128, box.maxZ() + 128))
                .orElse(List.of(0, 0, -1, -1));
    }

    /** Quantas ligações esperaram a vez na última montagem; a fila não é porta solta (Regra 388). */
    static int lastQueued(UUID colonyId) {
        return LAST_QUEUED.getOrDefault(colonyId, 0);
    }

    /**
     * Os quadrados a refazer nesta montagem: mudados em duas releituras seguidas, ou marcados por bloco na anterior
     * (Regra 319). Na primeira leitura da colônia desde que o mundo abriu, todos; sem grafo ainda, só a primeira, para a
     * fila de ligações andar (Regra 388).
     */
    private static Set<Long> dirty(Input in) {
        boolean first = !PRINTS.containsKey(in.colonyId());
        RoadRegions.Memory memory = PRINTS.computeIfAbsent(in.colonyId(), ignored -> new RoadRegions.Memory());
        Map<Long, Integer> prints = RoadRegions.fingerprints(in.cells(), in.planned(), in.fronts(), in.terrain());
        Set<Long> dirty = RoadRegions.confirm(memory, prints, RoadRegionEvents.drain(in.colonyId()), first);

        LAST_DIRTY.put(in.colonyId(), dirty.size());

        return dirty;
    }

    /** Quantos quadrados a última montagem desta colônia achou sujos; -1 antes da primeira. */
    static int lastDirty(UUID colonyId) {
        return LAST_DIRTY.getOrDefault(colonyId, -1);
    }

    /**
     * Só o que é da aresta estável vai para quem calça (Regra 322): a aresta igual em
     * {@link com.villagecolony.core.construction.model.RoadStability#READS} releituras seguidas.
     */
    static java.util.List<com.villagecolony.core.construction.model.PathStep> stableSteps(UUID colonyId,
            Optional<RoadGraph> graph, java.util.List<com.villagecolony.core.construction.model.PathStep> toPave) {
        if (graph.isEmpty()) {
            return java.util.List.of();
        }

        NeighborhoodRoutes routes = ROUTES.get(colonyId);

        if (routes != null) {
            return lockedSteps(routes, toPave);
        }

        Set<Long> stable = com.villagecolony.core.construction.model.RoadStability.stableColumns(STABILITY.computeIfAbsent(
                colonyId, ignored -> new com.villagecolony.core.construction.model.RoadStability.Memory()), graph.get());

        return toPave.stream()
                .filter(step -> stable.contains(com.villagecolony.core.construction.model.ColonyRoads.column(step.x(), step.z())))
                .toList();
    }

    /**
     * Só a ligação travada ou já calçada vai para quem calça — Regra 390 (ADR-065 etapa 2, L2 do jogo da 0.4.150:
     * "só calça caminhos que já estão travados definitivamente").
     */
    static java.util.List<com.villagecolony.core.construction.model.PathStep> lockedSteps(
            NeighborhoodRoutes routes,
            java.util.List<com.villagecolony.core.construction.model.PathStep> toPave) {
        Set<Long> locked = new java.util.HashSet<>();

        routes.links().values().stream()
                .filter(link -> link.state() == com.villagecolony.core.construction.model.RoadEdgeState.LOCKED
                        || link.state() == com.villagecolony.core.construction.model.RoadEdgeState.PAVED)
                .forEach(link -> link.columns().forEach(at -> locked.add(
                        com.villagecolony.core.construction.model.ColonyRoads.column(at.x(), at.z()))));

        return toPave.stream()
                .filter(step -> locked.contains(com.villagecolony.core.construction.model.ColonyRoads.column(step.x(), step.z())))
                .toList();
    }

    static void clearAll() {
        STABILITY.clear();
        PRINTS.clear();
        LAST_DIRTY.clear();
        LAST_QUEUED.clear();
        LAST_HUB.clear();
        LAST_CLOSED.clear();
        ROUTES.clear();
    }

    static void forget(UUID colony) {
        STABILITY.remove(colony);
        PRINTS.remove(colony);
        LAST_DIRTY.remove(colony);
        LAST_QUEUED.remove(colony);
        LAST_CLOSED.remove(colony);
        ROUTES.remove(colony);
    }
}
