package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * O modo 3 do grafo, plano primeiro — ADR-057, ADR-065. Os nós são o centro e as entradas, ligados pela malha de cidade
 * ({@link CityStreets}, Regra 389): braços retos nos eixos e ramais retos de cada entrada à linha mais perto. Cada ligação é
 * traçada por A* sobre o chão ({@link StreetRouter}): água, construção e degrau de mais de 1 bloco não passam. A ligação
 * traçada fica guardada por par de nós, com estado ({@link RoadLink}, Regra 388), e só é refeita quando um quadrado sujo
 * ({@link RoadRegions}) a cruza. Puro: o chão vem por {@link PathTerrain}.
 */
public final class NeighborhoodRoads {

    /** Quantas ligações novas ou sujas se traçam por montagem; as outras esperam a próxima, na fila. */
    public static final int ROUTES_PER_BUILD = 16;

    /** A folga da busca em volta dos dois pontos, na ligação avulsa. */
    static final int SEARCH_MARGIN = 16;

    /** Até onde do centro se procura o chão livre em que a rua nasce. */
    static final int HUB_REACH = 8;

    /** Quantas colunas a pé o chão em que a rua nasce precisa alcançar para não ser ilha (Regra 516). */
    static final int ISLAND = 32;

    /** Quantas colunas com chão, das mais perto do centro, se conferem antes de ficar com a mais perto (Regra 516). */
    static final int HUB_TRIES = 48;

    private NeighborhoodRoads() {
    }

    /** O grafo do modo 3, sem volta sem lote nesta montagem. */
    public static RoadLines.Result build(Set<ColonyPos> cells, ColonyPos center, Set<ColonyPos> fronts, PathTerrain terrain,
                                         NeighborhoodRoutes routes, Set<Long> dirty, int[] limit, long today) {
        return build(cells, center, fronts, terrain, routes, dirty, limit, today, new boolean[CityStreets.SIDES.length]);
    }

    /**
     * O grafo planejado. A ponta de cada braço anda um bloco por dia (Regra 442); {@code grow} diz, por lado (leste, oeste,
     * sul, norte), se a busca de lote fechou a volta sem lote daquele lado, e o braço cresce mais (Regra 389), sempre até
     * {@code limit} ({minX, minZ, maxX, maxZ}). A entrada que ficou na fila não é porta solta; a que falhou sai em
     * {@code loose} com o motivo.
     */
    public static RoadLines.Result build(Set<ColonyPos> cells, ColonyPos center, Set<ColonyPos> fronts, PathTerrain terrain,
                                         NeighborhoodRoutes routes, Set<Long> dirty, int[] limit, long today, boolean[] grow) {
        return build(cells, center, fronts, terrain, routes, dirty, limit, today, grow, null);
    }

    /**
     * O mesmo; com {@code edge} ({minX, minZ, maxX, maxZ} da área da vila, Regra 413), o braço de cada lado vai ao menos
     * até a borda dela, e a ponta azul fica no extremo da vila (Regra 444).
     */
    public static RoadLines.Result build(Set<ColonyPos> cells, ColonyPos center, Set<ColonyPos> fronts, PathTerrain terrain,
                                         NeighborhoodRoutes routes, Set<Long> dirty, int[] limit, long today, boolean[] grow,
                                         int @org.jspecify.annotations.Nullable [] edge) {
        return build(cells, center, fronts, terrain, routes, dirty, limit, today, grow, edge, Optional.empty());
    }

    /** O ramal casa–arco entra na mesma fila e precisa ter uma ponta na rede (Regra 386). */
    public static RoadLines.Result build(Set<ColonyPos> cells, ColonyPos center, Set<ColonyPos> fronts, PathTerrain terrain,
                                         NeighborhoodRoutes routes, Set<Long> dirty, int[] limit, long today, boolean[] grow,
                                         int @org.jspecify.annotations.Nullable [] edge, Optional<MineHomeWay.Ends> mineHome) {
        return build(cells, center, fronts, terrain, routes, dirty, limit, today, grow, edge, mineHome, Set.of());
    }

    /** Regra 574: as entradas da mina e da casa podem ganhar degraus para se ligar à malha. */
    public static RoadLines.Result build(Set<ColonyPos> cells, ColonyPos center, Set<ColonyPos> fronts, PathTerrain terrain,
                                         NeighborhoodRoutes routes, Set<Long> dirty, int[] limit, long today, boolean[] grow,
                                         int @org.jspecify.annotations.Nullable [] edge, Optional<MineHomeWay.Ends> mineHome,
                                         Set<ColonyPos> mineFronts) {
        Map<Long, Integer> physical = new HashMap<>();

        cells.forEach(at -> physical.putIfAbsent(ColonyRoads.column(at.x(), at.z()), at.y()));

        routes.relevel(physical, terrain); // Regra 494
        routes.planBudget(); // Regra 517

        ColonyPos hub = hubOf(center, physical, terrain);
        List<ColonyPos> near = groundNear(center, physical, terrain);

        routes.movedHub = near.isEmpty() || near.getFirst().equals(hub) ? null : hub; // Regra 516
        CityStreets.Grid grid = CityStreets.build(hub, fronts, physical, terrain, routes, dirty, limit, today, grow, edge,
                mineHome.filter(ends -> fronts.contains(ends.house()) && fronts.contains(ends.gate())), mineFronts);
        Map<Long, Integer> columns = grid.columns();
        Map<Long, Integer> toLay = new HashMap<>();
        Set<Long> doors = new HashSet<>();

        fronts.forEach(at -> {
            long column = ColonyRoads.column(at.x(), at.z());

            toLay.putIfAbsent(column, at.y());
            doors.add(column);
        });

        Set<Long> keep = new HashSet<>(doors);
        keep.addAll(grid.tips());
        withoutLooseEnds(columns, keep, ColonyRoads.column(hub.x(), hub.z()));

        // A rede simples: ramal pela linha mais perto, sem rua paralela colada nem quadrado cheio (Regra 522).
        if (RoadSimplify.apply(columns, keep, ColonyRoads.column(hub.x(), hub.z()), physical, terrain) > 0) {
            withoutLooseEnds(columns, keep, ColonyRoads.column(hub.x(), hub.z()));
        }

        List<String> loose = new ArrayList<>();

        for (ColonyPos front : fronts) {
            long column = ColonyRoads.column(front.x(), front.z());

            if (!columns.containsKey(column) && !grid.queued().contains(column)) {
                loose.add("door@" + front.x() + "," + front.y() + "," + front.z() + ":" + whyLoose(routes, column));
            }
        }

        if (columns.size() <= 1) {
            return new RoadLines.Result(Optional.empty(), List.of(), 0, List.of(), List.copyOf(loose));
        }

        return new RoadLines.Result(Optional.of(RoadLinesGraph.of(columns, toLay, hub, doors)),
                RoadLines.toPave(columns, toLay, physical, terrain), 0, List.of(), List.copyOf(loose));
    }

    /**
     * Regra 454 (G6 C): só a entrada e a ponta do braço que chegou à borda são fim de linha; o resto da linha que acaba
     * solto sai, da ponta até o primeiro cruzamento. O centro só sai quando é um toco de um bloco ao lado de um cruzamento.
     */
    static void withoutLooseEnds(Map<Long, Integer> columns, Set<Long> keep, long hub) {
        java.util.ArrayDeque<Long> leaves = new java.util.ArrayDeque<>(columns.keySet());

        while (!leaves.isEmpty()) {
            long column = leaves.poll();
            int x = ColonyRoads.xOf(column);
            int z = ColonyRoads.zOf(column);

            if (!columns.containsKey(column) || keep.contains(column) || RoadLines.cardinalDegree(columns, x, z) > 1) {
                continue;
            }
            if (column == hub && !nextToACrossing(columns, x, z)) {
                continue;
            }
            columns.remove(column);
            for (int[] side : CityStreets.SIDES) {
                long next = ColonyRoads.column(x + side[0], z + side[1]);

                if (columns.containsKey(next)) {
                    leaves.add(next);
                }
            }
        }
    }

    private static boolean nextToACrossing(Map<Long, Integer> columns, int x, int z) {
        for (int[] side : CityStreets.SIDES) {
            if (columns.containsKey(ColonyRoads.column(x + side[0], z + side[1]))
                    && RoadLines.cardinalDegree(columns, x + side[0], z + side[1]) >= 3) {
                return true;
            }
        }
        return false;
    }

    /**
     * Onde a rua nasce: o centro, se ele tem chão e está livre; senão a coluna livre com chão mais perto dele, até
     * {@value #HUB_REACH} blocos (Regra 436: o centro é o sino, e a coluna do sino não tem chão). Regra 516: a coluna que é
     * ilha (telhado, tampa de poço, laje) fica de fora; vale a mais perto que alcança a pé {@value #ISLAND} colunas. Sem
     * nenhuma assim entre as {@value #HUB_TRIES} mais perto, fica a mais perto, como antes.
     */
    static ColonyPos hubOf(ColonyPos center, Map<Long, Integer> physical, PathTerrain terrain) {
        List<ColonyPos> near = groundNear(center, physical, terrain);

        if (near.isEmpty()) {
            return center;
        }

        for (int i = 0; i < Math.min(HUB_TRIES, near.size()); i++) {
            if (reachesOnFoot(near.get(i), physical, terrain)) {
                return near.get(i);
            }
        }

        return near.getFirst();
    }

    /** As colunas livres com chão até {@value #HUB_REACH} blocos, anel por anel; no anel, a mais perto primeiro. */
    private static List<ColonyPos> groundNear(ColonyPos center, Map<Long, Integer> physical, PathTerrain terrain) {
        List<ColonyPos> near = new ArrayList<>();

        for (int reach = 0; reach <= HUB_REACH; reach++) {
            List<ColonyPos> ring = new ArrayList<>();

            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != reach) {
                        continue;
                    }

                    int x = center.x() + dx;
                    int z = center.z() + dz;
                    java.util.OptionalInt ground = StreetRouter.groundOf(physical, Map.of(), terrain, x, z, center.y());

                    ground.ifPresent(y -> ring.add(new ColonyPos(x, y, z)));
                }
            }

            ring.sort(java.util.Comparator.comparingInt(at -> Math.abs(at.x() - center.x()) + Math.abs(at.z() - center.z())));
            near.addAll(ring);
        }

        return near;
    }

    /** Se desta coluna se andam {@value #ISLAND} colunas, degrau de 1 bloco no máximo (Regra 516). */
    static boolean reachesOnFoot(ColonyPos from, Map<Long, Integer> physical, PathTerrain terrain) {
        Map<Long, Integer> seen = new HashMap<>();
        java.util.ArrayDeque<Long> pending = new java.util.ArrayDeque<>();
        long first = ColonyRoads.column(from.x(), from.z());

        seen.put(first, from.y());
        pending.add(first);

        while (!pending.isEmpty() && seen.size() < ISLAND) {
            long at = pending.poll();
            int y = java.util.Objects.requireNonNull(seen.get(at));

            for (int[] side : CityStreets.SIDES) {
                int x = ColonyRoads.xOf(at) + side[0];
                int z = ColonyRoads.zOf(at) + side[1];
                long next = ColonyRoads.column(x, z);
                java.util.OptionalInt ground = seen.containsKey(next) ? java.util.OptionalInt.empty()
                        : StreetRouter.groundOf(physical, Map.of(), terrain, x, z, y);

                if (ground.isPresent() && Math.abs(ground.getAsInt() - y) <= 1) {
                    seen.put(next, ground.getAsInt());
                    pending.add(next);
                }
            }
        }

        return seen.size() >= ISLAND;
    }

    /** O lado do eixo mais perto deste deslocamento do centro: 0 leste, 1 oeste, 2 sul, 3 norte; -1 no centro (Regra 389). */
    public static int sideOf(int dx, int dz) {
        return CityStreets.sideOf(dx, dz);
    }

    /** O motivo da porta solta: o da ligação dela que falhou, ou {@code no-route} sem nenhuma tentada. */
    private static String whyLoose(NeighborhoodRoutes routes, long column) {
        return routes.byPair.entrySet().stream()
                .filter(entry -> entry.getKey().contains(column) && entry.getValue().state() == RoadEdgeState.FAILED)
                .map(entry -> entry.getValue().reason()).findFirst().orElse("no-route");
    }

    /** A ligação avulsa por A*, de {@code from} a {@code to}, sem rede, ou vazio sem passagem dentro do teto. */
    static Optional<List<ColonyPos>> route(ColonyPos from, ColonyPos to, Map<Long, Integer> physical, PathTerrain terrain) {
        return StreetRouter.route(from, to, physical, terrain, Map.of(), StreetRouter.Box.around(from, to, SEARCH_MARGIN),
                new String[1]);
    }
}
