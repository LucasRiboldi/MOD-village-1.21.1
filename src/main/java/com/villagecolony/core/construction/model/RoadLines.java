package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

/**
 * O resultado do grafo planejado e as contas de coluna que ele usa — ADR-065. O grafo em si sai de
 * {@link NeighborhoodRoads}; aqui ficam o {@link Result}, as partes ligadas, o grau de uma coluna e o que falta calçar.
 */
public final class RoadLines {

    /** Até onde a parte com a entrada da mina e a casa do mineiro vai buscar a linha (Regra 386). */
    static final int MAX_FAR_LINK = 128;

    /** O maior ramal reto de uma porta até a linha. */
    static final int MAX_STUB = 16;

    /**
     * O resultado.
     *
     * @param graph o grafo, vazio quando não há caminho
     * @param toPave as colunas do grafo e da faixa fechada que ainda não são caminho, em ordem de andar
     * @param isolated componentes que ficaram fora do grafo
     * @param surplus os blocos de caminho colados à linha que não são a linha: a rua é de um bloco (Regra 186)
     * @param loose cada parte que não se ligou à linha, com a porta sozinha também: "door" ou "part:N" e a coluna
     *              mais perto do centro (jogo da 0.4.84, diagnóstico das entradas fora do grafo)
     */
    public record Result(Optional<RoadGraph> graph, List<PathStep> toPave, int isolated, List<ColonyPos> surplus,
                         List<String> loose) {
        public Result(Optional<RoadGraph> graph, List<PathStep> toPave, int isolated, List<ColonyPos> surplus) {
            this(graph, toPave, isolated, surplus, List.of());
        }
    }

    private RoadLines() {
    }

    static int cardinalDegree(Map<Long, Integer> columns, int x, int z) {
        int degree = 0;

        for (Side side : Side.values()) {
            degree += columns.containsKey(ColonyRoads.column(x + side.offsetX(), z + side.offsetZ())) ? 1 : 0;
        }

        return degree;
    }

    /** As partes ligadas: passo de lado, com degrau de no máximo um bloco. */
    static List<Set<Long>> components(Map<Long, Integer> columns) {
        List<Set<Long>> parts = new ArrayList<>();
        Set<Long> seen = new HashSet<>();

        for (long start : columns.keySet()) {
            if (seen.contains(start)) {
                continue;
            }

            Set<Long> part = new HashSet<>();
            Deque<Long> open = new ArrayDeque<>();

            part.add(start);
            open.add(start);

            while (!open.isEmpty()) {
                long at = open.poll();

                for (Side side : Side.values()) {
                    long next = ColonyRoads.column(ColonyRoads.xOf(at) + side.offsetX(), ColonyRoads.zOf(at) + side.offsetZ());
                    Integer y = columns.get(next);

                    if (y != null && !part.contains(next) && Math.abs(y - columns.getOrDefault(at, y)) <= 1) {
                        part.add(next);
                        open.add(next);
                    }
                }
            }

            seen.addAll(part);
            parts.add(part);
        }

        return parts;
    }

    private static int manhattan(long a, long b) {
        return Math.abs(ColonyRoads.xOf(a) - ColonyRoads.xOf(b)) + Math.abs(ColonyRoads.zOf(a) - ColonyRoads.zOf(b));
    }

    /** O que falta calçar: a faixa fechada e as colunas do grafo, numa ordem de andar coluna a coluna. */
    static List<PathStep> toPave(Map<Long, Integer> columns, Map<Long, Integer> mask,
                                         Map<Long, Integer> physical, PathTerrain terrain) {
        Map<Long, Integer> missing = new HashMap<>(mask);

        missing.putAll(columns);
        missing.keySet().removeAll(physical.keySet());
        // O chão original da vila que o calçador recusa é só passagem (Regra 437).
        missing.keySet().removeIf(column -> !terrain.takesPaving(ColonyRoads.xOf(column), ColonyRoads.zOf(column)));

        List<PathStep> ordered = new ArrayList<>();
        List<Long> left = new ArrayList<>(missing.keySet());

        left.sort(null);

        long at = left.isEmpty() ? 0 : left.getFirst();

        while (!left.isEmpty()) {
            long here = at;
            long next = left.stream().min(Comparator.comparingInt((Long other) -> manhattan(here, other))).orElseThrow();

            left.remove(next);
            ordered.add(new PathStep(ColonyRoads.xOf(next), missing.getOrDefault(next, 0), ColonyRoads.zOf(next), Side.NORTH, 0, 0));
            at = next;
        }

        return ordered;
    }

    /** O chão desta coluna: o do caminho que já existe, ou o do terreno. */
    static OptionalInt groundOf(Map<Long, Integer> mask, PathTerrain terrain, int x, int z, int nearY) {
        Integer known = mask.get(ColonyRoads.column(x, z));

        if (known != null) {
            return OptionalInt.of(known);
        }

        return terrain.blocked(x, z) ? OptionalInt.empty() : terrain.groundY(x, z, nearY);
    }
}
