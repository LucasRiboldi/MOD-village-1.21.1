package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;
import java.util.Set;

/**
 * O contrato do grafo planejado sob terrenos aleatórios — ADR-065, § Consequências, itens 1 e 2. O jqwik gera relevo de
 * degrau suave, água e construções, e as entradas em chão livre; o grafo montado tem de:
 *
 * <ol>
 *   <li>ligar toda entrada ao centro, ou deixá-la solta com o motivo, ou na fila (fila não é falha);</li>
 *   <li>não pôr coluna na água nem dentro de construção;</li>
 *   <li>não ter degrau maior que 1 bloco nem salto entre colunas de uma aresta;</li>
 *   <li>ser uma peça só, presa ao centro, tirando a entrada ainda sem ligação (Regra 214).</li>
 * </ol>
 */
class RoadGraphContractProperties {

    private static final int[] WIDE = {-500, -500, 500, 500};

    /** Um terreno: altura por coluna (sem chave = água) e as colunas de construção. */
    record Land(Map<Long, Integer> ground, Set<Long> blocked, ColonyPos center, Set<ColonyPos> fronts) {

        PathTerrain terrain() {
            return new PathTerrain() {
                @Override
                public OptionalInt groundY(int x, int z, int nearY) {
                    Integer y = ground.get(ColonyRoads.column(x, z));

                    return y == null ? OptionalInt.empty() : OptionalInt.of(y);
                }

                @Override
                public boolean blocked(int x, int z) {
                    return blocked.contains(ColonyRoads.column(x, z));
                }
            };
        }
    }

    /** Relevo de degrau 0 ou 1 entre vizinhos, lagos e casas retangulares, e de 1 a 6 entradas em chão livre. */
    static Land land(long seed, int half) {
        Random random = new Random(seed);
        Map<Long, Integer> ground = new HashMap<>();
        Set<Long> blocked = new HashSet<>();
        int[][] height = new int[2 * half + 1][2 * half + 1];

        for (int i = 0; i <= 2 * half; i++) {
            for (int j = 0; j <= 2 * half; j++) {
                int base = i == 0 && j == 0 ? 64 : i == 0 ? height[i][j - 1] : j == 0 ? height[i - 1][j]
                        : random.nextBoolean() ? height[i - 1][j] : height[i][j - 1];
                int next = base + (random.nextInt(6) == 0 ? (random.nextBoolean() ? 1 : -1) : 0);

                height[i][j] = Math.max(58, Math.min(72, next));
                ground.put(ColonyRoads.column(i - half, j - half), height[i][j]);
            }
        }

        for (int lake = random.nextInt(4); lake > 0; lake--) {
            int cx = random.nextInt(2 * half) - half;
            int cz = random.nextInt(2 * half) - half;
            int r = 1 + random.nextInt(4);

            for (int x = cx - r; x <= cx + r; x++) {
                for (int z = cz - r; z <= cz + r; z++) {
                    ground.remove(ColonyRoads.column(x, z));
                }
            }
        }

        for (int house = random.nextInt(5); house > 0; house--) {
            int x0 = random.nextInt(2 * half) - half;
            int z0 = random.nextInt(2 * half) - half;

            for (int x = x0; x < x0 + 3 + random.nextInt(4); x++) {
                for (int z = z0; z < z0 + 3 + random.nextInt(4); z++) {
                    blocked.add(ColonyRoads.column(x, z));
                }
            }
        }

        Set<ColonyPos> fronts = new HashSet<>();

        for (int tries = 0, want = 1 + random.nextInt(6); tries < 200 && fronts.size() < want; tries++) {
            int x = random.nextInt(2 * half) - half;
            int z = random.nextInt(2 * half) - half;
            long column = ColonyRoads.column(x, z);
            Integer y = ground.get(column);

            if (y != null && !blocked.contains(column) && Math.abs(x) + Math.abs(z) > 2) {
                fronts.add(new ColonyPos(x, y, z));
            }
        }

        return new Land(ground, blocked, new ColonyPos(0, 66, 0), fronts);
    }

    @Property(tries = 300)
    void everyGraphKeepsTheContract(@ForAll long seed, @ForAll @IntRange(min = 8, max = 24) int half) {
        Land land = land(seed, half);
        PathTerrain terrain = land.terrain();
        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        RoadLines.Result result = NeighborhoodRoads.build(Set.of(), land.center(), land.fronts(), terrain, routes, Set.of(),
                WIDE, 0);
        Set<Long> columns = new HashSet<>();

        result.graph().ifPresent(graph -> {
            ColonyPos hub = graph.nodes().stream().filter(node -> node.roles().contains(RoadGraph.Role.HUB)).findFirst()
                    .orElseThrow(() -> new AssertionError("grafo sem centro")).position();

            Set<ColonyPos> piece = pieceOf(graph, hub);

            for (RoadGraph.Edge edge : graph.edges()) {
                List<ColonyPos> line = edge.columns();
                boolean onThePiece = piece.contains(edge.from());

                for (int i = 0; i < line.size(); i++) {
                    ColonyPos at = line.get(i);
                    long column = ColonyRoads.column(at.x(), at.z());

                    if (onThePiece) {
                        columns.add(column);
                    }
                    if (!land.ground().containsKey(column) || land.blocked().contains(column)) {
                        throw new AssertionError("coluna na água ou em construção: " + at + " em " + line);
                    }
                    if (i > 0) {
                        ColonyPos before = line.get(i - 1);

                        if (Math.abs(at.x() - before.x()) + Math.abs(at.z() - before.z()) != 1) {
                            throw new AssertionError("salto entre colunas: " + before + " e " + at);
                        }
                        if (Math.abs(at.y() - before.y()) > 1) {
                            throw new AssertionError("degrau maior que 1: " + before + " e " + at);
                        }
                    }
                }
            }

            for (RoadGraph.Node node : graph.nodes()) {
                if (!piece.contains(node.position()) && !node.roles().contains(RoadGraph.Role.ENTRANCE)) {
                    throw new AssertionError("nó fora da peça do centro: " + node + " de " + graph.nodes().size());
                }
            }
        });

        List<ColonyPos> unlisted = new ArrayList<>();

        for (ColonyPos front : land.fronts()) {
            boolean linked = columns.contains(ColonyRoads.column(front.x(), front.z()));
            boolean loose = result.loose().stream()
                    .anyMatch(why -> why.startsWith("door@" + front.x() + "," + front.y() + "," + front.z() + ":")
                            && why.length() > why.lastIndexOf(':') + 1);

            if (!linked && !loose) {
                unlisted.add(front);
            }
        }

        net.jqwik.api.statistics.Statistics.label("grafo").collect(result.graph().isPresent() ? "montado" : "vazio");
        net.jqwik.api.statistics.Statistics.label("entradas").collect(land.fronts().size() - unlisted.size()
                - result.loose().size() == land.fronts().size() ? "todas ligadas" : "alguma solta ou na fila");

        if (unlisted.size() > routes.queued()) {
            throw new AssertionError("entrada sem ligação, sem motivo e fora da fila: " + unlisted + " loose="
                    + result.loose() + " queued=" + routes.queued());
        }
    }

    /**
     * Os nós presos ao centro pelas arestas. Fora dela só fica entrada ainda sem ligação (Regra 214), com motivo ou na fila,
     * conferida à parte: entradas soltas encostadas uma na outra se ligam entre si e não contam como ligadas.
     */
    private static Set<ColonyPos> pieceOf(RoadGraph graph, ColonyPos hub) {
        Map<ColonyPos, List<ColonyPos>> next = new HashMap<>();

        for (RoadGraph.Edge edge : graph.edges()) {
            next.computeIfAbsent(edge.from(), ignored -> new ArrayList<>()).add(edge.to());
            next.computeIfAbsent(edge.to(), ignored -> new ArrayList<>()).add(edge.from());
        }

        Set<ColonyPos> seen = new HashSet<>(Set.of(hub));
        ArrayDeque<ColonyPos> pending = new ArrayDeque<>(seen);

        while (!pending.isEmpty()) {
            for (ColonyPos at : next.getOrDefault(pending.poll(), List.of())) {
                if (seen.add(at)) {
                    pending.add(at);
                }
            }
        }

        return seen;
    }
}
