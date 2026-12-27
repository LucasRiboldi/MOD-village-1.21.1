package com.villagecolony.core.construction.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * As bordas retas do terreno — Regra 599 (autor 2026-12-23: o nivelamento em quadras). O mundo é dividido em quadrados de
 * {@value #SIDE}×{@value #SIDE}; o que tem duas alturas seguidas no plano fica inteiro numa delas — a do patamar da casa mais
 * perto (Regra 592) ou, sem ele, a mais comum das duas —, e a borda entre dois patamares passa a seguir a grade. O quadrado que criaria degrau de 2 com o vizinho fica como estava. Puro.
 *
 * <p>Só para quando nenhum quadrado muda mais: ler de novo o plano já endireitado devolve as mesmas alturas (Regra 588).
 */
public final class GradeSquares {

    /** O lado do quadrado, em blocos. */
    public static final int SIDE = 4;

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private GradeSquares() {
    }

    /**
     * O alvo com as bordas retas.
     *
     * @param target o alvo em rampa; não muda
     * @param low a menor altura que cada coluna aceita; a que não muda tem {@code low} e {@code high} no próprio alvo
     * @param high a maior altura que cada coluna aceita
     * @param terrace a altura do patamar de cada coluna de vão, ou {@link GradeTerraces#NONE}
     * @param atX o {@code x} do mundo da coluna 0: a grade não anda com a caixa da vila
     * @param atZ o {@code z} do mundo da coluna 0
     */
    public static int[][] straighten(int[][] target, GradePlan.Kind[][] kinds, int[][] low, int[][] high, int[][] terrace, int atX,
                                     int atZ) {
        int[][] straight = new int[target.length][];
        Map<Long, List<int[]>> squares = new LinkedHashMap<>();

        for (int x = 0; x < target.length; x++) {
            straight[x] = target[x].clone();

            for (int z = 0; z < target[0].length; z++) {
                if (kinds[x][z] != GradePlan.Kind.OUT) {
                    squares.computeIfAbsent(((long) Math.floorDiv(x + atX, SIDE) << 32)
                            ^ (Math.floorDiv(z + atZ, SIDE) & 0xFFFFFFFFL), ignored -> new ArrayList<>()).add(new int[] {x, z});
                }
            }
        }

        boolean changed = true;

        while (changed) {
            changed = false;

            for (List<int[]> square : squares.values()) {
                changed |= flatten(straight, kinds, low, high, terrace, square);
            }
        }

        return straight;
    }

    /** Põe o quadrado numa altura só, se ele tem duas alturas seguidas e isso não cria degrau de 2. */
    private static boolean flatten(int[][] height, GradePlan.Kind[][] kinds, int[][] low, int[][] high, int[][] terrace,
                                   List<int[]> square) {
        TreeMap<Integer, Integer> count = new TreeMap<>();

        square.forEach(cell -> count.merge(height[cell[0]][cell[1]], 1, Integer::sum));

        if (count.size() != 2 || count.lastKey() - count.firstKey() != 1) {
            return false;
        }

        long up = square.stream().filter(cell -> terrace[cell[0]][cell[1]] == count.lastKey()).count();
        long down = square.stream().filter(cell -> terrace[cell[0]][cell[1]] == count.firstKey()).count();

        // Sem patamar que decida, a mais comum; no empate, a de baixo.
        int level = up > down || (up == down && count.lastEntry().getValue() > count.firstEntry().getValue())
                ? count.lastKey() : count.firstKey();
        List<int[]> moved = square.stream().filter(cell -> height[cell[0]][cell[1]] != level
                && level >= low[cell[0]][cell[1]] && level <= high[cell[0]][cell[1]]).toList();
        int before = level == count.firstKey() ? level + 1 : level - 1;

        moved.forEach(cell -> height[cell[0]][cell[1]] = level);

        if (moved.stream().anyMatch(cell -> opensAStep(height, kinds, cell, before))) {
            moved.forEach(cell -> height[cell[0]][cell[1]] = before);
            return false;
        }

        return !moved.isEmpty();
    }

    private static boolean opensAStep(int[][] height, GradePlan.Kind[][] kinds, int[] cell, int before) {
        for (int[] side : SIDES) {
            int x = cell[0] + side[0];
            int z = cell[1] + side[1];

            if (x >= 0 && z >= 0 && x < height.length && z < height[0].length && kinds[x][z] != GradePlan.Kind.OUT) {
                int gap = Math.abs(height[x][z] - height[cell[0]][cell[1]]);

                if (gap > 1 && gap > Math.abs(height[x][z] - before)) {
                    return true;
                }
            }
        }

        return false;
    }
}
