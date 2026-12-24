package com.villagecolony.core.construction.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * As portas que não têm caminho a pé até a rua, e o chão que as liga — Regra 617. Anda-se em degraus de até 1 bloco, nos quatro
 * lados. A coluna da ligação vem antes de todas na fila do Zelador, com o que ela precisa ao lado para descer ou subir sem
 * criar degrau de 2 (Regra 600).
 */
public final class DoorAccess {

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** O que a leitura achou: as portas sem caminho no chão de hoje e as colunas que as ligam à rua. */
    public static final class Reading {
        private final List<int[]> closed = new ArrayList<>();
        private final boolean[][] first;

        private Reading(int width, int depth) {
            first = new boolean[width][depth];
        }

        /** A frente de cada porta sem caminho, {x, z}. */
        public List<int[]> closed() {
            return closed;
        }

        /** Se a coluna liga uma dessas portas à rua, na altura do plano. */
        public boolean isFirst(int x, int z) {
            return first[x][z];
        }
    }

    private final int[][] today;
    private final int[][] target;
    private final boolean[][] walked;
    private final boolean[][] planned;

    /**
     * O chão em que as portas são lidas.
     *
     * @param today a altura de hoje
     * @param target a altura do plano
     * @param walked se dá para andar em cima da coluna
     * @param planned se o plano mexe na coluna: a de fora fica na altura de hoje
     */
    public DoorAccess(int[][] today, int[][] target, boolean[][] walked, boolean[][] planned) {
        this.today = today;
        this.target = target;
        this.walked = walked;
        this.planned = planned;
    }

    /**
     * As portas sem caminho até a rua e o que as liga a ela.
     *
     * @param streets as colunas de rua: sem nenhuma não há aonde chegar, e nenhuma porta conta
     * @param doors as frentes de porta
     */
    public Reading read(boolean[][] streets, boolean[][] doors) {
        return read(streets, doors, new boolean[today.length][today[0].length]);
    }

    /** O mesmo, com as frentes fundas demais para subir à porta: elas contam como sem caminho (Regra 652). */
    public Reading read(boolean[][] streets, boolean[][] doors, boolean[][] sunk) {
        boolean[][] reached = new boolean[today.length][today[0].length];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        Reading reading = new Reading(today.length, today[0].length);

        for (int x = 0; x < today.length; x++) {
            for (int z = 0; z < today[0].length; z++) {
                if (streets[x][z] && walked[x][z]) {
                    reached[x][z] = true;
                    open.add(new int[] {x, z});
                }
            }
        }

        if (open.isEmpty()) {
            return reading;
        }

        while (!open.isEmpty()) {
            int[] at = open.remove();

            for (int[] next : beside(at)) {
                if (!reached[next[0]][next[1]] && Math.abs(today[next[0]][next[1]] - today[at[0]][at[1]]) <= 1) {
                    reached[next[0]][next[1]] = true;
                    open.add(next);
                }
            }
        }

        for (int x = 0; x < today.length; x++) {
            for (int z = 0; z < today[0].length; z++) {
                if (doors[x][z] && walked[x][z] && (!reached[x][z] || sunk[x][z])) {
                    reading.closed.add(new int[] {x, z});
                    way(new int[] {x, z}, reached).forEach(cell -> widen(cell, reading.first));
                }
            }
        }

        return reading;
    }

    /** A ligação mais curta, no chão do plano, da porta até uma coluna já alcançada que o plano não mexe; vazia sem nenhuma. */
    private List<int[]> way(int[] door, boolean[][] reached) {
        int depth = today[0].length;
        int[] from = new int[today.length * depth];
        ArrayDeque<int[]> open = new ArrayDeque<>(List.of(door));

        Arrays.fill(from, -1);
        from[door[0] * depth + door[1]] = door[0] * depth + door[1];

        while (!open.isEmpty()) {
            int[] at = open.remove();

            if (reached[at[0]][at[1]] && after(at) == today[at[0]][at[1]]) {
                List<int[]> way = new ArrayList<>();

                for (int cell = at[0] * depth + at[1]; ; cell = from[cell]) {
                    way.add(new int[] {cell / depth, cell % depth});

                    if (from[cell] == cell) {
                        return way;
                    }
                }
            }

            for (int[] next : beside(at)) {
                int cell = next[0] * depth + next[1];

                if (from[cell] < 0 && Math.abs(after(next) - after(at)) <= 1) {
                    from[cell] = at[0] * depth + at[1];
                    open.add(next);
                }
            }
        }

        return new ArrayList<>();
    }

    /** A coluna da ligação e as do lado: a que muda {@code n} blocos precisa de {@code n - 1} colunas em volta mudando também. */
    private void widen(int[] cell, boolean[][] first) {
        int reach = Math.max(0, Math.abs(after(cell) - today[cell[0]][cell[1]]) - 1);

        for (int x = Math.max(0, cell[0] - reach); x <= Math.min(today.length - 1, cell[0] + reach); x++) {
            for (int z = Math.max(0, cell[1] - reach); z <= Math.min(today[0].length - 1, cell[1] + reach); z++) {
                first[x][z] |= Math.abs(x - cell[0]) + Math.abs(z - cell[1]) <= reach && planned[x][z];
            }
        }
    }

    private int after(int[] at) {
        return planned[at[0]][at[1]] ? target[at[0]][at[1]] : today[at[0]][at[1]];
    }

    private List<int[]> beside(int[] at) {
        List<int[]> beside = new ArrayList<>(SIDES.length);

        for (int[] side : SIDES) {
            int x = at[0] + side[0];
            int z = at[1] + side[1];

            if (x >= 0 && z >= 0 && x < today.length && z < today[0].length && walked[x][z]) {
                beside.add(new int[] {x, z});
            }
        }

        return beside;
    }
}
