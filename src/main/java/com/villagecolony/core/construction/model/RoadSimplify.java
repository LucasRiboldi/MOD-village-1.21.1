package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A rede simples, como as ruas de uma cidade — Regra 522. Quatro passos sobre as colunas da rede, antes de virarem nós
 * ({@link RoadLinesGraph}):
 * <ol>
 *   <li>a entrada no fim de um ramal liga à linha a até {@value #THIN} blocos dela quando isso encurta o ramal em pelo
 *   menos {@value #SAVING} blocos, e o ramal velho sai: a porta vizinha deixa de correr em paralelo a outro ramal. Mais
 *   longe que isso, o ramal segue descendo reto ao braço (Regra 389);</li>
 *   <li>o trecho que sai de um cruzamento e corre a até {@value #THIN} blocos de outra linha passa a sair dela, por uma
 *   reta, quando isso encurta o trecho em pelo menos {@value #SAVING} blocos: a forquilha de duas ruas lado a lado vira
 *   uma rua só;</li>
 *   <li>de dois trechos que ligam os mesmos pontos sem passar um pelo outro, sai o mais longo quando o outro não é mais
 *   que {@value #THIN} blocos de cada lado mais curto: é uma rua paralela colada, e não uma quadra;</li>
 *   <li>o quadrado cheio de 2 por 2 colunas perde uma coluna, a que não faz falta para ligar as vizinhas.</li>
 * </ol>
 * A entrada, a ponta do braço e o centro nunca saem. A mudança que soltaria uma parte da rede é desfeita.
 */
final class RoadSimplify {

    /** A distância máxima, de cada lado, entre dois trechos que contam como a mesma rua. */
    static final int THIN = 4;

    /** Quanto o ramal novo tem de encurtar o velho para valer a troca. */
    static final int SAVING = 2;

    /** O ramal mais curto que este passo nem olha. */
    static final int MIN_SPUR = 3;

    /** Quantas mudanças uma montagem faz no máximo, para o custo ficar limitado. */
    static final int MAX_CHANGES = 64;

    private static final int[][] SIDES = CityStreets.SIDES;

    private RoadSimplify() {
    }

    /** Aplica os quatro passos a {@code columns} e devolve quantas mudanças fez. */
    static int apply(Map<Long, Integer> columns, Set<Long> keep, long hub, Map<Long, Integer> physical, PathTerrain terrain) {
        Set<Long> fixed = new HashSet<>(keep);

        fixed.add(hub);

        int changes = 0;

        changes += shortenSpurs(columns, fixed, hub, physical, terrain);
        changes += thinLoops(columns, fixed);
        changes += reroot(columns, fixed, physical, terrain);
        changes += fillSquares(columns, fixed);

        return changes;
    }

    /**
     * Passo 1: o ramal de entrada que acha linha mais perto do que o próprio caminho liga nela. A entrada mais longe do
     * centro vai primeiro: ela liga na mais perto, e não o contrário.
     */
    static int shortenSpurs(Map<Long, Integer> columns, Set<Long> fixed, long hub, Map<Long, Integer> physical,
                            PathTerrain terrain) {
        int changes = 0;
        List<Long> doors = new ArrayList<>(fixed);

        doors.sort(Comparator.comparingInt((Long door) -> -manhattan(door, hub)).thenComparing(Comparator.naturalOrder()));

        for (long door : doors) {
            if (changes >= MAX_CHANGES || !columns.containsKey(door) || neighbours(columns, door).size() != 1) {
                continue;
            }

            List<Long> spur = chainFrom(columns, fixed, door);

            if (spur.size() < MIN_SPUR) {
                continue;
            }

            Set<Long> own = new HashSet<>(spur);
            Optional<Long> target = nearest(columns, own, door);

            if (target.isEmpty() || manhattan(door, target.get()) > THIN || manhattan(door, target.get()) + SAVING > spur.size()) {
                continue;
            }

            Map<Long, Integer> rest = new HashMap<>(columns);

            own.forEach(rest::remove);

            ColonyPos from = at(columns, door);
            ColonyPos to = at(columns, target.get());
            Optional<List<ColonyPos>> path = StreetRouter.route(from, to, physical, terrain, rest,
                    StreetRouter.Box.around(from, to, 1), new String[] {""});

            if (path.isEmpty() || path.get().size() - 1 + SAVING > spur.size()) {
                continue;
            }

            List<Long> removed = spur.stream().filter(column -> column != door).toList();

            if (swap(columns, removed, path.get(), done -> true)) {
                changes++;
            }
        }

        return changes;
    }

    /** Passo 2: o trecho que corre colado a outra linha sai dela por uma reta. */
    static int reroot(Map<Long, Integer> columns, Set<Long> fixed, Map<Long, Integer> physical, PathTerrain terrain) {
        int changes = 0;
        boolean again = true;

        while (again && changes < MAX_CHANGES) {
            again = false;

            for (List<Long> chain : chains(columns, fixed)) {
                if (reroot(columns, chain, physical, terrain) || reroot(columns, chain.reversed(), physical, terrain)) {
                    changes++;
                    again = true;
                    break;
                }
            }
        }

        return changes;
    }

    /**
     * O trecho {@code way}, lido a partir do cruzamento onde ele nasce: a coluna mais longe dele que alcança outra linha
     * por uma reta de até {@value #THIN} blocos fica, e o começo do trecho até ela sai.
     */
    private static boolean reroot(Map<Long, Integer> columns, List<Long> way, Map<Long, Integer> physical, PathTerrain terrain) {
        if (neighbours(columns, way.getFirst()).size() < 2) {
            return false;
        }

        for (int i = way.size() - 1; i > SAVING; i--) {
            Set<Long> prefix = new HashSet<>(way.subList(1, i));
            Set<Long> after = new HashSet<>(way.subList(i, way.size()));

            for (int[] side : SIDES) {
                Optional<Long> target = straightHit(columns, way.get(i), side, prefix, after);

                if (target.isEmpty() || manhattan(way.get(i), target.get()) + SAVING > i) {
                    continue;
                }

                Map<Long, Integer> rest = new HashMap<>(columns);

                prefix.forEach(rest::remove);

                ColonyPos from = at(columns, way.get(i));
                ColonyPos to = at(columns, target.get());
                Optional<List<ColonyPos>> path = StreetRouter.route(from, to, physical, terrain, rest,
                        StreetRouter.Box.around(from, to, 0), new String[] {""});

                // A volta entre as duas pontas do trecho não pode ficar mais longa: a rua reta nunca dá lugar à torta.
                if (path.isPresent() && swap(columns, List.copyOf(prefix), path.get(),
                        done -> detour(done, way.getFirst(), way.getLast(), Set.of()) <= way.size() - 1)) {
                    return true;
                }
            }
        }

        return false;
    }

    /** A primeira coluna da rede numa reta de até {@value #THIN} blocos, fora do trecho; vazio se a reta bate nele. */
    private static Optional<Long> straightHit(Map<Long, Integer> columns, long from, int[] side, Set<Long> prefix, Set<Long> after) {
        int x = ColonyRoads.xOf(from);
        int z = ColonyRoads.zOf(from);

        for (int k = 1; k <= THIN; k++) {
            long at = ColonyRoads.column(x + side[0] * k, z + side[1] * k);

            if (prefix.contains(at) || after.contains(at)) {
                return Optional.empty();
            }
            if (columns.containsKey(at)) {
                return k == 1 ? Optional.empty() : Optional.of(at);
            }
        }

        return Optional.empty();
    }

    /** Troca {@code removed} por {@code path}; desfaz e diz não se a troca soltaria uma parte da rede ou falhasse em {@code check}. */
    private static boolean swap(Map<Long, Integer> columns, List<Long> removed, List<ColonyPos> path,
                                java.util.function.Predicate<Map<Long, Integer>> check) {
        int parts = RoadLines.components(columns).size();
        Map<Long, Integer> before = new HashMap<>();

        removed.forEach(column -> before.put(column, columns.remove(column)));

        List<Long> added = new ArrayList<>();

        for (ColonyPos step : path) {
            long column = ColonyRoads.column(step.x(), step.z());

            if (!columns.containsKey(column)) {
                columns.put(column, step.y());
                added.add(column);
            }
        }

        if (RoadLines.components(columns).size() <= parts && check.test(columns)) {
            return true;
        }

        added.forEach(columns::remove);
        columns.putAll(before);
        return false;
    }

    /** Passo 3: o trecho entre dois pontos de parada que tem outro caminho quase tão curto sai. */
    static int thinLoops(Map<Long, Integer> columns, Set<Long> fixed) {
        int changes = 0;

        while (changes < MAX_CHANGES) {
            List<Long> worst = List.of();
            int worstTurns = -1;

            for (List<Long> chain : chains(columns, fixed)) {
                List<Long> inside = chain.subList(1, chain.size() - 1);
                int around = detour(columns, chain.getFirst(), chain.getLast(), new HashSet<>(inside));

                if (around < 0 || around > chain.size() - 1 + 2 * THIN) {
                    continue;
                }

                int turns = turns(chain);

                if (chain.size() > worst.size() || (chain.size() == worst.size() && turns > worstTurns)) {
                    worst = chain;
                    worstTurns = turns;
                }
            }

            if (worst.isEmpty()) {
                return changes;
            }

            worst.subList(1, worst.size() - 1).forEach(columns::remove);
            changes++;
        }

        return changes;
    }

    /** Passo 4: no quadrado cheio de 2 por 2, sai a coluna livre cujas vizinhas continuam ligadas sem ela. */
    static int fillSquares(Map<Long, Integer> columns, Set<Long> fixed) {
        int changes = 0;
        List<Long> order = new ArrayList<>(columns.keySet());

        order.sort(Comparator.naturalOrder());

        for (long column : order) {
            if (changes >= MAX_CHANGES || !columns.containsKey(column) || fixed.contains(column) || !inFullSquare(columns, column)) {
                continue;
            }

            List<Long> next = neighbours(columns, column);
            Map<Long, Integer> without = new HashMap<>(columns);

            without.remove(column);

            if (next.stream().allMatch(other -> detour(without, next.getFirst(), other, Set.of()) >= 0)) {
                columns.remove(column);
                changes++;
            }
        }

        return changes;
    }

    /**
     * Os trechos da rede: de um ponto de parada (cruzamento, ponta, entrada, centro) ao próximo, pelas colunas de grau 2.
     * Cada trecho vem uma vez, com pelo menos uma coluna no meio.
     */
    static List<List<Long>> chains(Map<Long, Integer> columns, Set<Long> fixed) {
        List<List<Long>> chains = new ArrayList<>();
        Set<Long> used = new HashSet<>();
        List<Long> stops = columns.keySet().stream().filter(column -> isStop(columns, fixed, column)).sorted().toList();

        for (long stop : stops) {
            for (long first : neighbours(columns, stop)) {
                if (isStop(columns, fixed, first) || used.contains(first)) {
                    continue;
                }

                List<Long> chain = new ArrayList<>(List.of(stop));
                long previous = stop;
                long here = first;

                while (!isStop(columns, fixed, here)) {
                    chain.add(here);
                    used.add(here);

                    long back = previous;
                    Optional<Long> ahead = neighbours(columns, here).stream().filter(column -> column != back).findFirst();

                    if (ahead.isEmpty()) {
                        break;
                    }

                    previous = here;
                    here = ahead.get();
                }

                if (isStop(columns, fixed, here) && here != stop) {
                    chain.add(here);
                    chains.add(chain);
                }
            }
        }

        return chains;
    }

    /** O ramal da entrada: dela até o primeiro ponto de parada, sem ele. */
    private static List<Long> chainFrom(Map<Long, Integer> columns, Set<Long> fixed, long door) {
        List<Long> chain = new ArrayList<>(List.of(door));
        long previous = door;
        long here = neighbours(columns, door).getFirst();

        while (!isStop(columns, fixed, here)) {
            chain.add(here);

            long back = previous;
            Optional<Long> ahead = neighbours(columns, here).stream().filter(column -> column != back).findFirst();

            if (ahead.isEmpty()) {
                return List.of();
            }

            previous = here;
            here = ahead.get();
        }

        return chain;
    }

    private static boolean isStop(Map<Long, Integer> columns, Set<Long> fixed, long column) {
        return fixed.contains(column) || neighbours(columns, column).size() != 2;
    }

    /** O passo mais curto entre {@code from} e {@code to} sem pisar em {@code avoid}; -1 sem caminho. */
    static int detour(Map<Long, Integer> columns, long from, long to, Set<Long> avoid) {
        Map<Long, Integer> seen = new HashMap<>(Map.of(from, 0));
        ArrayDeque<Long> pending = new ArrayDeque<>(List.of(from));

        while (!pending.isEmpty()) {
            long here = pending.poll();
            int steps = seen.getOrDefault(here, 0);

            if (here == to) {
                return steps;
            }

            for (long next : neighbours(columns, here)) {
                if (avoid.contains(next) || seen.containsKey(next)) {
                    continue;
                }

                seen.put(next, steps + 1);
                pending.add(next);
            }
        }

        return -1;
    }

    /** As vizinhas de lado, com degrau de no máximo um bloco, na ordem leste, oeste, sul, norte. */
    static List<Long> neighbours(Map<Long, Integer> columns, long column) {
        List<Long> next = new ArrayList<>(4);
        int x = ColonyRoads.xOf(column);
        int z = ColonyRoads.zOf(column);
        int y = columns.getOrDefault(column, 0);

        for (int[] side : SIDES) {
            long other = ColonyRoads.column(x + side[0], z + side[1]);
            Integer height = columns.get(other);

            if (height != null && Math.abs(height - y) <= 1) {
                next.add(other);
            }
        }

        return next;
    }

    private static boolean inFullSquare(Map<Long, Integer> columns, long column) {
        int x = ColonyRoads.xOf(column);
        int z = ColonyRoads.zOf(column);

        for (int dx : new int[] {-1, 1}) {
            for (int dz : new int[] {-1, 1}) {
                if (columns.containsKey(ColonyRoads.column(x + dx, z)) && columns.containsKey(ColonyRoads.column(x, z + dz))
                        && columns.containsKey(ColonyRoads.column(x + dx, z + dz))) {
                    return true;
                }
            }
        }

        return false;
    }

    private static Optional<Long> nearest(Map<Long, Integer> columns, Set<Long> own, long door) {
        return columns.keySet().stream().filter(column -> !own.contains(column))
                .min(Comparator.comparingInt((Long column) -> manhattan(door, column)).thenComparing(Comparator.naturalOrder()));
    }

    private static int turns(List<Long> chain) {
        int turns = 0;

        for (int i = 2; i < chain.size(); i++) {
            int ax = ColonyRoads.xOf(chain.get(i - 1)) - ColonyRoads.xOf(chain.get(i - 2));
            int bx = ColonyRoads.xOf(chain.get(i)) - ColonyRoads.xOf(chain.get(i - 1));

            turns += ax != bx ? 1 : 0;
        }

        return turns;
    }

    private static int manhattan(long a, long b) {
        return Math.abs(ColonyRoads.xOf(a) - ColonyRoads.xOf(b)) + Math.abs(ColonyRoads.zOf(a) - ColonyRoads.zOf(b));
    }

    private static ColonyPos at(Map<Long, Integer> columns, long column) {
        return new ColonyPos(ColonyRoads.xOf(column), columns.getOrDefault(column, 0), ColonyRoads.zOf(column));
    }
}
