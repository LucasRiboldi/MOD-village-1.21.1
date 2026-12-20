package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * O A* das ruas do grafo planejado — Regras 320, 389, 518 e 520, ADR-065. Passo plano {@value #STEP}, degrau de 1 bloco
 * +{@value #CLIMB}, curva +{@value #TURN}; caminho que já existe ×{@value #ON_PATH}; coluna que já é da rede nesta montagem
 * ×{@value #ON_NETWORK}, para as ligações se juntarem; coluna encostada de lado numa linha da rede, sem estar nela,
 * +{@value #BESIDE}, para nunca haver duas linhas lado a lado. Água, construção e degrau de mais de 1 bloco não passam. A
 * busca fica dentro de uma caixa: o corredor do braço ou do ramal reto, ou a folga em volta dos dois pontos. Puro.
 */
final class StreetRouter {

    static final double STEP = 1.0;

    static final double CLIMB = 2.0;

    static final double ON_PATH = 0.3;

    static final double ON_NETWORK = 0.1;

    static final double BESIDE = 4.0;

    static final double TURN = 2.0;

    /** O teto de colunas abertas por ligação. */
    static final int MAX_EXPANSIONS = 8_000;

    /** A folga e o teto de colunas da busca larga, que dá a volta num rio (Regra 508). */
    static final int WIDE_MARGIN = 48;

    static final int WIDE_EXPANSIONS = 24_000;

    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private StreetRouter() {
    }

    /** A caixa da busca, nas colunas. */
    record Box(int minX, int minZ, int maxX, int maxZ) {

        /** Os dois pontos, com {@code margin} de folga em volta. */
        static Box around(ColonyPos a, ColonyPos b, int margin) {
            return new Box(Math.min(a.x(), b.x()) - margin, Math.min(a.z(), b.z()) - margin,
                    Math.max(a.x(), b.x()) + margin, Math.max(a.z(), b.z()) + margin);
        }

        boolean contains(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    /**
     * A rua de {@code from} a {@code to} dentro de {@code box}, ou vazio, com o motivo em {@code why[0]}: {@code exhausted}
     * no teto de colunas, {@code closed} sem passagem. Quem parte de dentro da caixa de uma construção e não acha saída
     * pelo caminho que já existe sai dela pelas colunas da caixa ligadas à partida (Regra 223); fora dali, a caixa continua
     * fechada.
     */
    static Optional<List<ColonyPos>> route(ColonyPos from, ColonyPos to, Map<Long, Integer> physical, PathTerrain terrain,
                                           Map<Long, Integer> network, Box box, String[] why) {
        Optional<List<ColonyPos>> found = route(from, to, physical, terrain, network, box, why, false);

        if (found.isEmpty() && terrain.insideABuilding(from.x(), from.z())) {
            found = route(from, to, physical, terrain, network, box, why, true);
        }

        return found;
    }

    /** A busca larga da entrada que nenhuma outra ligou: abre muito mais colunas, e por isso vale uma vez por dia (Regra 508). */
    static Optional<List<ColonyPos>> wide(ColonyPos from, ColonyPos to, Map<Long, Integer> physical, PathTerrain terrain,
                                          Map<Long, Integer> network, StreetDeadEnd stop) {
        return route(from, to, physical, terrain, network, Box.around(from, to, WIDE_MARGIN), stop.reason(), false,
                WIDE_EXPANSIONS, false, null, stop);
    }

    /** A mesma busca; com {@code leave}, a partida dentro da caixa de uma construção sai por ela (Regra 223). */
    static Optional<List<ColonyPos>> route(ColonyPos from, ColonyPos to, Map<Long, Integer> physical,
                                           PathTerrain terrain, Map<Long, Integer> network, Box box, String[] why,
                                           boolean leave) {
        return route(from, to, physical, terrain, network, box, why, leave, false);
    }

    /** A mesma busca; com {@code along}, a rua principal parte já andando rumo à ponta (Regra 518). */
    static Optional<List<ColonyPos>> route(ColonyPos from, ColonyPos to, Map<Long, Integer> physical,
                                           PathTerrain terrain, Map<Long, Integer> network, Box box, String[] why,
                                           boolean leave, boolean along) {
        return route(from, to, physical, terrain, network, box, why, leave, MAX_EXPANSIONS, along, null, null);
    }

    static Optional<List<ColonyPos>> inBoxes(ColonyPos from, ColonyPos to, Map<Long, Integer> physical,
                                             PathTerrain terrain, Map<Long, Integer> network, List<Box> boxes,
                                             StreetDeadEnd stop, boolean along) {
        for (Box box : boxes) {
            var found = route(from, to, physical, terrain, network, box, stop.reason(), false, MAX_EXPANSIONS, along,
                    null, stop);
            if (found.isPresent()) {
                return found;
            }
        }

        // A saída pela caixa da construção só quando nenhuma busca achou o caminho que já existe (Regra 223).
        if (terrain.insideABuilding(from.x(), from.z())) {
            for (Box box : boxes) {
                var found = route(from, to, physical, terrain, network, box, stop.reason(), true, MAX_EXPANSIONS, along,
                        null, stop);
                if (found.isPresent()) {
                    return found;
                }
            }
        }
        return Optional.empty();
    }

    /** Regra 574: da rua para a mina, somente a encosta sem passagem admite corte de piso. */
    static Optional<List<ColonyPos>> mineSteps(ColonyPos entrance, ColonyPos networkEnd, Map<Long, Integer> physical,
                                               PathTerrain terrain, Map<Long, Integer> network, Set<Long> fronts,
                                               StreetDeadEnd stop) {
        return route(networkEnd, entrance, physical, terrain, network, Box.around(networkEnd, entrance, WIDE_MARGIN),
                stop.reason(), false, WIDE_EXPANSIONS, false, fronts, stop).map(List::reversed);
    }

    /**
     * O A* sobre o par (coluna, direção de chegada) — Regra 518: a curva custa conforme a direção de chegada, então a
     * direção faz parte do estado, e a chegada mais cara com a direção certa não se perde. Com {@code along} (braço e rua
     * paralela), a partida já anda rumo à ponta: sair do eixo logo ali custa uma curva, como em qualquer ponto, e a rua
     * principal fica reta até onde der; o ramal da porta vira de graça na partida para aproveitar o caminho ao lado. O teto
     * conta colunas abertas, não estados; a entrada velha da fila (já vencida por um custo menor) sai sem abrir nada.
     */
    private static Optional<List<ColonyPos>> route(ColonyPos from, ColonyPos to, Map<Long, Integer> physical,
                                                   PathTerrain terrain, Map<Long, Integer> network, Box box, String[] why,
                                                   boolean leave, int ceiling, boolean along,
                                                   @org.jspecify.annotations.Nullable Set<Long> mineSteps,
                                                   @org.jspecify.annotations.Nullable StreetDeadEnd stop) {
        long goal = ColonyRoads.column(to.x(), to.z());
        long start = ColonyRoads.column(from.x(), from.z());
        State first = new State(start, from.y(), along ? headingTo(from, to) : -1);
        Map<State, Double> cost = new HashMap<>();
        Map<State, State> cameFrom = new HashMap<>();
        java.util.Set<State> leaving = new java.util.HashSet<>();
        PriorityQueue<Open> open = new PriorityQueue<>(Comparator.comparingDouble(Open::estimate));

        cost.put(first, 0.0);
        if (leave) {
            leaving.add(first);
        }
        open.add(new Open(estimate(from.x(), from.z(), to), 0.0, first));

        java.util.Set<Long> opened = new java.util.HashSet<>();
        // O menor custo de chegada a cada coluna, em cada altura: a chegada por outra direção que custa uma curva a mais
        // não ganha nunca, porque virar da melhor custa no máximo isso (Regra 520).
        Map<Level, Double> best = new HashMap<>();

        best.put(new Level(start, from.y()), 0.0);

        while (!open.isEmpty() && opened.size() < ceiling) {
            Open entry = open.poll();
            State here = entry.state();

            if (entry.cost() > cost.getOrDefault(here, Double.MAX_VALUE)) {
                continue;
            }

            if (here.column() == goal) {
                return Optional.of(path(cameFrom, here));
            }

            opened.add(here.column());

            int x = ColonyRoads.xOf(here.column());
            int z = ColonyRoads.zOf(here.column());
            int y = here.y();

            for (int s = 0; s < STEPS.length; s++) {
                int nx = x + STEPS[s][0];
                int nz = z + STEPS[s][1];

                if (!box.contains(nx, nz)) {
                    continue;
                }

                long column = ColonyRoads.column(nx, nz);
                OptionalInt ground = column == goal ? OptionalInt.of(to.y()) : groundOf(physical, network, terrain, nx, nz, y);
                boolean inTheBox = ground.isEmpty() && leaving.contains(here) && terrain.insideABuilding(nx, nz);

                if (inTheBox) {
                    ground = terrain.groundY(nx, nz, y);
                }

                boolean cut = mineSteps != null && ground.orElse(y) == y + 2 && column != goal
                        && !mineSteps.contains(column) && !network.containsKey(column) && !physical.containsKey(column)
                        && terrain.canCutRoadStep(nx, nz, y + 1);
                if (cut) {
                    ground = OptionalInt.of(y + 1);
                }

                if (ground.isEmpty() || Math.abs(ground.getAsInt() - y) > 1) {
                    if (stop != null) {
                        stop.rejected(nx, nz, y, to, terrain);
                    }
                    continue;
                }

                State next = new State(column, ground.getAsInt(), s);
                double total = entry.cost()
                        + step(column, nx, nz, ground.getAsInt() != y, physical, network, goal, start)
                        + (cut ? 4 * CLIMB : 0)
                        + (here.heading() >= 0 && here.heading() != s ? TURN : 0);

                Level level = new Level(column, ground.getAsInt());
                double bestHere = best.getOrDefault(level, Double.MAX_VALUE);

                if (!inTheBox && total >= bestHere + TURN) {
                    continue;
                }

                if (total < bestHere) {
                    best.put(level, total);
                }

                if (total < cost.getOrDefault(next, Double.MAX_VALUE)) {
                    cost.put(next, total);
                    cameFrom.put(next, here);

                    if (inTheBox) {
                        leaving.add(next);
                    } else {
                        leaving.remove(next);
                    }
                    open.add(new Open(total + estimate(nx, nz, to), total, next));
                }
            }
        }

        why[0] = opened.size() >= ceiling ? "exhausted" : "closed";

        return Optional.empty();
    }

    /** O custo de pisar nesta coluna. */
    static double step(long next, int x, int z, boolean climbs, Map<Long, Integer> physical,
                               Map<Long, Integer> network, long goal, long start) {
        double step = STEP + (climbs ? CLIMB : 0);

        if (network.containsKey(next)) {
            return step * ON_NETWORK;
        }

        if (physical.containsKey(next)) {
            step *= ON_PATH;
        }

        // A coluna colada à chegada ou à saída encosta na rede por força: só a que corre ao lado de uma linha paga.
        if (besideTheNetwork(x, z, network) && !touches(x, z, goal) && !touches(x, z, start)) {
            step += BESIDE;
        }

        return step;
    }

    static boolean besideTheNetwork(int x, int z, Map<Long, Integer> network) {
        for (int[] s : STEPS) {
            if (network.containsKey(ColonyRoads.column(x + s[0], z + s[1]))) {
                return true;
            }
        }

        return false;
    }

    static boolean touches(int x, int z, long column) {
        return Math.abs(ColonyRoads.xOf(column) - x) + Math.abs(ColonyRoads.zOf(column) - z) <= 1;
    }

    /** A direção do eixo mais longo de {@code from} a {@code to}: 0 leste, 1 oeste, 2 sul, 3 norte; -1 no mesmo ponto. */
    static int headingTo(ColonyPos from, ColonyPos to) {
        int dx = to.x() - from.x();
        int dz = to.z() - from.z();

        if (dx == 0 && dz == 0) {
            return -1;
        }

        return Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? 0 : 1) : (dz > 0 ? 2 : 3);
    }

    /** Um estado do A*: a coluna empacotada e a direção de chegada (Regra 518). */
    private record State(long column, int y, int heading) {
    }

    /** Uma coluna numa altura, para a poda das chegadas vencidas (Regra 520). */
    private record Level(long column, int y) {
    }

    /** Um estado na fila do A*: o custo estimado até o fim e o custo até aqui. */
    private record Open(double estimate, double cost, State state) {
    }

    static OptionalInt groundOf(Map<Long, Integer> physical, Map<Long, Integer> network, PathTerrain terrain, int x,
                                        int z, int nearY) {
        long column = ColonyRoads.column(x, z);
        Integer known = network.containsKey(column) ? network.get(column) : physical.get(column);

        if (known != null) {
            return OptionalInt.of(known);
        }

        return terrain.blocked(x, z) ? OptionalInt.empty() : terrain.groundY(x, z, nearY);
    }

    static double estimate(int x, int z, ColonyPos to) {
        return (Math.abs(to.x() - x) + Math.abs(to.z() - z)) * STEP * ON_NETWORK;
    }

    private static List<ColonyPos> path(Map<State, State> cameFrom, State end) {
        List<ColonyPos> path = new ArrayList<>();

        for (State at = end; at != null; at = cameFrom.get(at)) {
            path.add(new ColonyPos(ColonyRoads.xOf(at.column()), at.y(), ColonyRoads.zOf(at.column())));
        }

        return path.reversed();
    }
}
