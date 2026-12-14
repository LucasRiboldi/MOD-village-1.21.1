package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

/**
 * As regiões do grafo planejado — Regra 319: quadrados de {@value #SIZE} × {@value #SIZE} com impressão digital do que vem
 * de fora do grafo (caminho, planejado, entradas e chão). O quadrado sujo, com impressão diferente da última aceita em duas
 * releituras seguidas ou marcado por bloco mudado, refaz as ligações que o cruzam (Regra 320). Puro: o chão vem por
 * {@link PathTerrain}.
 */
public final class RoadRegions {

    /** O lado do quadrado, em blocos: um chunk. */
    public static final int SIZE = 16;

    private RoadRegions() {
    }

    /** O quadrado desta coluna, empacotado. */
    public static long regionOf(int x, int z) {
        return ColonyRoads.column(Math.floorDiv(x, SIZE), Math.floorDiv(z, SIZE));
    }

    /** Se algum quadrado sujo cai na caixa de busca de uma ligação (Regra 388). */
    static boolean intersectsSearch(Set<Long> dirty, StreetRouter.Box box) {
        if (dirty.isEmpty()) {
            return false;
        }

        for (int x = box.minX(); x <= box.maxX() + SIZE - 1; x += SIZE) {
            for (int z = box.minZ(); z <= box.maxZ() + SIZE - 1; z += SIZE) {
                if (dirty.contains(regionOf(x, z))) {
                    return true;
                }
            }
        }

        return false;
    }

    /** O que um quadrado precisa lembrar entre releituras: a impressão aceita e o que mudou na releitura anterior. */
    public static final class Memory {

        private final Map<Long, Integer> accepted = new HashMap<>();

        private final Set<Long> pending = new HashSet<>();

        private final Set<Long> pendingMarked = new HashSet<>();
    }

    /**
     * A impressão digital de cada quadrado que tem alguma coisa: os blocos de caminho, o planejado, as entradas e a altura
     * do chão nessas colunas. O grafo não entra: ele muda porque foi refeito, e entrar faria o quadrado se sujar sozinho.
     */
    public static Map<Long, Integer> fingerprints(Collection<ColonyPos> cells, Collection<ColonyPos> planned,
                                                  Collection<ColonyPos> fronts, PathTerrain terrain) {
        Map<Long, Integer> prints = new HashMap<>();

        mix(prints, cells, 1, terrain);
        mix(prints, planned, 2, terrain);
        mix(prints, fronts, 3, terrain);

        return prints;
    }

    /**
     * Os quadrados a refazer agora. Mudou em relação à impressão aceita nesta releitura e na anterior, ou um bloco foi
     * marcado na anterior: refaz, e a impressão de agora vira a aceita. Mudou só agora: espera a próxima. Voltou ao que era:
     * esquece. Na primeira montagem, tudo.
     */
    public static Set<Long> confirm(Memory memory, Map<Long, Integer> now, Set<Long> marked, boolean firstBuild) {
        if (firstBuild) {
            memory.accepted.clear();
            memory.accepted.putAll(now);
            memory.pending.clear();
            memory.pendingMarked.clear();

            return Set.copyOf(now.keySet());
        }

        Set<Long> changed = new HashSet<>(dirty(memory.accepted, now, Set.of()));
        Set<Long> rebuild = new HashSet<>(memory.pendingMarked);

        changed.stream().filter(memory.pending::contains).forEach(rebuild::add);

        for (long region : rebuild) {
            Integer print = now.get(region);

            if (print == null) {
                memory.accepted.remove(region);
            } else {
                memory.accepted.put(region, print);
            }
        }

        memory.pending.clear();
        changed.stream().filter(region -> !rebuild.contains(region)).forEach(memory.pending::add);
        memory.pendingMarked.clear();
        marked.stream().filter(region -> !rebuild.contains(region)).forEach(memory.pendingMarked::add);

        return rebuild;
    }

    private static void mix(Map<Long, Integer> prints, Collection<ColonyPos> cells, int kind, PathTerrain terrain) {
        for (ColonyPos at : cells) {
            OptionalInt ground = terrain.groundY(at.x(), at.z(), at.y());
            int part = 31 * (31 * (31 * at.x() + at.z()) + at.y()) + kind * 7 + (ground.isPresent() ? ground.getAsInt() : -9999) * 13;

            // Soma: a ordem das colunas não muda a impressão.
            prints.merge(regionOf(at.x(), at.z()), part * 0x9E3779B1, Integer::sum);
        }
    }

    /** Os quadrados sujos: impressão nova, sumida ou diferente, mais os que um bloco mudado marcou. */
    public static Set<Long> dirty(Map<Long, Integer> before, Map<Long, Integer> now, Set<Long> marked) {
        Set<Long> dirty = new HashSet<>(marked);

        now.forEach((region, print) -> {
            if (!print.equals(before.get(region))) {
                dirty.add(region);
            }
        });
        before.keySet().stream().filter(region -> !now.containsKey(region)).forEach(dirty::add);

        return dirty;
    }

    /** Todas as colunas do grafo, para a impressão digital. */
    public static Set<ColonyPos> columnsOf(RoadGraph graph) {
        Set<ColonyPos> columns = new HashSet<>();

        graph.nodes().forEach(node -> columns.add(node.position()));
        graph.edges().forEach(edge -> columns.addAll(edge.columns()));

        return columns;
    }

}
