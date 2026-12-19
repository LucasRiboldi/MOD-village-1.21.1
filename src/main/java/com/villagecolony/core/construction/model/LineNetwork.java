package com.villagecolony.core.construction.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * O perfil liso da malha de ruas do grafo — Regras 443 e 492 (autor, jogo da 0.4.244: "linhas de grafos que sobem e descem
 * de volta ao mesmo nível, por uma distância de até 4 blocos, esses blocos devem ser removidos"). O trecho plano de até
 * {@value #MAX_BUMP} colunas mais alto que todas as vizinhas dele na malha desce um bloco, e o mais baixo que todas sobe
 * um, até não sobrar calombo nem buraco curto, também em cima de nó e cruzamento. A subida contínua, o morro mais comprido
 * e a ponta da rua ficam. A coluna presa (frente de porta) não muda, e o trecho que a contém também não. Puro.
 */
public final class LineNetwork {

    /** O calombo ou buraco mais comprido que some, em colunas. */
    public static final int MAX_BUMP = 12;

    /** O teto de passadas: cada uma mexe no máximo um bloco por trecho. */
    private static final int MAX_PASSES = 32;

    private final Map<Long, Integer> heights = new HashMap<>();
    private final Map<Long, Set<Long>> sides = new HashMap<>();
    private final Set<Long> fixed = new HashSet<>();

    /** Põe uma coluna da linha, com a altura de hoje; a repetida, de outra ligação, fica com a primeira altura. */
    public void column(long column, int height, boolean held) {
        heights.putIfAbsent(column, height);

        if (held) {
            fixed.add(column);
        }
    }

    /** As duas colunas são vizinhas na linha. */
    public void join(long one, long other) {
        sides.computeIfAbsent(one, ignored -> new HashSet<>()).add(other);
        sides.computeIfAbsent(other, ignored -> new HashSet<>()).add(one);
    }

    /** As alturas lisas, por coluna. */
    public Map<Long, Integer> smooth() {
        for (int pass = 0; pass < MAX_PASSES && step(); pass++) {
            // Cada passada tira um bloco de cada calombo e põe um em cada buraco.
        }

        return Map.copyOf(heights);
    }

    private boolean step() {
        boolean changed = false;
        Set<Long> seen = new HashSet<>();

        for (long start : heights.keySet().stream().sorted().toList()) {
            if (seen.contains(start)) {
                continue;
            }

            List<Long> flat = flatFrom(start, seen);

            if (flat.size() > MAX_BUMP || flat.stream().anyMatch(fixed::contains)) {
                continue;
            }

            int move = move(flat);

            if (move != 0) {
                flat.forEach(column -> heights.merge(column, move, Integer::sum));
                changed = true;
            }
        }

        return changed;
    }

    /** O trecho plano que contém esta coluna. */
    private List<Long> flatFrom(long start, Set<Long> seen) {
        List<Long> flat = new ArrayList<>();
        ArrayDeque<Long> queue = new ArrayDeque<>(List.of(start));

        seen.add(start);

        while (!queue.isEmpty()) {
            long column = queue.remove();

            flat.add(column);

            for (long side : sides.getOrDefault(column, Set.of())) {
                if (heights.getOrDefault(side, Integer.MIN_VALUE).equals(heights.get(column)) && seen.add(side)) {
                    queue.add(side);
                }
            }
        }

        return flat;
    }

    /** -1 no calombo, 1 no buraco, 0 no resto: a ponta da rua tem uma vizinha só e fica. */
    private int move(List<Long> flat) {
        int level = heights.getOrDefault(flat.getFirst(), 0);
        Set<Long> around = new HashSet<>();

        flat.forEach(column -> around.addAll(sides.getOrDefault(column, Set.of())));
        flat.forEach(around::remove);

        if (around.size() < 2) {
            return 0;
        }

        List<Integer> levels = around.stream().map(side -> heights.getOrDefault(side, level)).toList();

        return levels.stream().allMatch(height -> height < level) ? -1
                : levels.stream().allMatch(height -> height > level) ? 1 : 0;
    }
}
