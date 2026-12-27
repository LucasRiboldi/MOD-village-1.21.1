package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Uma montagem do grafo das ruas, que anda em pedaços — Regra 772. Traçar cada ligação é uma busca, e a montagem com dezesseis
 * delas passava de um tique inteiro. Cada pedaço traça até tantas ligações, e o seguinte refaz a malha com as que já
 * ficaram prontas nesta montagem ({@link NeighborhoodRoutes#settle}) até a primeira que falta. O resultado é o mesmo da
 * montagem de uma vez ({@link NeighborhoodRoads#build}), que usa esta classe.
 */
public final class RoadAssembly {

    private final Set<ColonyPos> fronts;
    private final PathTerrain terrain;
    private final NeighborhoodRoutes routes;
    private final Set<Long> dirty;
    private final int[] limit;
    private final long today;
    private final boolean[] grow;
    private final int @Nullable [] edge;
    private final Optional<MineHomeWay.Ends> mineHome;
    private final Set<ColonyPos> mineFronts;
    private final Map<Long, Integer> physical = new HashMap<>();
    private final ColonyPos hub;

    private CityStreets.@Nullable Grid grid;
    private RoadLines.@Nullable Result result;

    /** Os mesmos dados de {@link NeighborhoodRoads#build}; a altura das ligações guardadas e a vez são acertadas já. */
    public RoadAssembly(Set<ColonyPos> cells, ColonyPos center, Set<ColonyPos> fronts, PathTerrain terrain,
                        NeighborhoodRoutes routes, Set<Long> dirty, int[] limit, long today, boolean[] grow,
                        int @Nullable [] edge, Optional<MineHomeWay.Ends> mineHome, Set<ColonyPos> mineFronts) {
        this.fronts = fronts;
        this.terrain = terrain;
        this.routes = routes;
        this.dirty = dirty;
        this.limit = limit;
        this.today = today;
        this.grow = grow;
        this.edge = edge;
        this.mineHome = mineHome.filter(ends -> fronts.contains(ends.house()) && fronts.contains(ends.gate()));
        this.mineFronts = mineFronts;

        cells.forEach(at -> physical.putIfAbsent(ColonyRoads.column(at.x(), at.z()), at.y()));

        routes.relevel(physical, terrain); // Regra 494
        routes.planBudget(); // Regra 517
        routes.startAttempt(today);

        hub = NeighborhoodRoads.hubOf(center, physical, terrain);

        List<ColonyPos> near = NeighborhoodRoads.groundNear(center, physical, terrain);

        routes.movedHub = near.isEmpty() || near.getFirst().equals(hub) ? null : hub; // Regra 516
    }

    /** Um pedaço: até {@code links} ligações traçadas ou, com a malha pronta, o grafo dela; verdadeiro quando acabou. */
    public boolean advance(int links) {
        if (result != null) {
            return true;
        }
        if (grid == null) {
            grid = CityStreets.build(hub, fronts, physical, terrain, routes, dirty, limit, today, grow, edge, mineHome, mineFronts,
                    links);
            return false;
        }

        result = close(grid);

        return true;
    }

    /** O grafo montado; só depois do último pedaço. */
    public RoadLines.Result result() {
        return java.util.Objects.requireNonNull(result, "a montagem ainda não acabou");
    }

    private RoadLines.Result close(CityStreets.Grid streets) {
        Map<Long, Integer> columns = streets.columns();
        Map<Long, Integer> toLay = new HashMap<>();
        Set<Long> doors = new HashSet<>();

        fronts.forEach(at -> {
            long column = ColonyRoads.column(at.x(), at.z());

            toLay.putIfAbsent(column, at.y());
            doors.add(column);
        });

        Set<Long> keep = new HashSet<>(doors);
        keep.addAll(streets.tips());
        NeighborhoodRoads.withoutLooseEnds(columns, keep, ColonyRoads.column(hub.x(), hub.z()));

        // A rede simples: ramal pela linha mais perto, sem rua paralela colada nem quadrado cheio (Regra 522).
        if (RoadSimplify.apply(columns, keep, ColonyRoads.column(hub.x(), hub.z()), physical, terrain) > 0) {
            NeighborhoodRoads.withoutLooseEnds(columns, keep, ColonyRoads.column(hub.x(), hub.z()));
        }

        List<String> loose = new ArrayList<>();

        for (ColonyPos front : fronts) {
            long column = ColonyRoads.column(front.x(), front.z());

            if (!columns.containsKey(column) && !streets.queued().contains(column)) {
                loose.add("door@" + front.x() + "," + front.y() + "," + front.z() + ":" + NeighborhoodRoads.whyLoose(routes, column));
            }
        }

        if (columns.size() <= 1) {
            return new RoadLines.Result(Optional.empty(), List.of(), 0, List.of(), List.copyOf(loose));
        }

        return new RoadLines.Result(Optional.of(RoadLinesGraph.of(columns, toLay, hub, doors)),
                RoadLines.toPave(columns, toLay, physical, terrain), 0, List.of(), List.copyOf(loose));
    }
}
