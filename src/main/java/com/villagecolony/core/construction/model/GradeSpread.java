package com.villagecolony.core.construction.model;

import java.util.Arrays;

/**
 * O espalhamento de alturas por passos dentro do plano de alturas — ADR-063 §1: o envelope das âncoras e o relevo de
 * degrau 1 em volta da partida. Puro, sem Minecraft; a coluna fora do plano não entra nem dá passagem.
 */
final class GradeSpread {

    /** Sem altura: longe o bastante de qualquer chão. */
    static final int FAR = 1 << 24;

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private GradeSpread() {
    }

    /** A altura das âncoras, e {@code empty} no resto. */
    static int[][] seed(GradePlan.Kind[][] kinds, int[][] anchors, int empty) {
        int[][] seed = new int[kinds.length][kinds[0].length];

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                seed[x][z] = kinds[x][z] == GradePlan.Kind.ANCHOR ? anchors[x][z] : empty;
            }
        }

        return seed;
    }

    /**
     * Espalha {@code seed} pelos passos dentro do plano: com {@code step = 1}, o menor de {@code seed + passos} (o maior
     * relevo de degrau 1 abaixo da semente); com {@code step = -1}, o maior de {@code seed − passos}. A onda contorna o que
     * fica fora. As fontes entram em ordem de altura, e a coluna alcançada entra no fim da fila: como o passo é sempre 1, a
     * fila já sai em ordem, e cada coluna passa por ela uma vez só (Regra 739).
     */
    static int[][] spread(int[][] seed, GradePlan.Kind[][] kinds, int step) {
        int depth = kinds[0].length;
        int[][] value = new int[kinds.length][];

        for (int x = 0; x < kinds.length; x++) {
            value[x] = seed[x].clone();
        }

        long[] sources = sources(seed, kinds, step);
        int[] reached = new int[kinds.length * depth];
        int source = 0;
        int first = 0;
        int end = 0;

        while (source < sources.length || first < end) {
            boolean seeded = first == end || (source < sources.length
                    && sources[source] >> 32 <= (long) step * value[reached[first] / depth][reached[first] % depth]);
            int cell = seeded ? (int) sources[source++] : reached[first++];
            int atX = cell / depth;
            int atZ = cell % depth;

            // A fonte que outra já venceu não espalha mais a altura antiga.
            if (seeded && value[atX][atZ] != seed[atX][atZ]) {
                continue;
            }

            int next = value[atX][atZ] + step;

            for (int[] side : SIDES) {
                int x = atX + side[0];
                int z = atZ + side[1];

                if (wins(next, x, z, value, kinds, step)) {
                    value[x][z] = next;
                    reached[end++] = x * depth + z;
                }
            }
        }

        return value;
    }

    /** As sementes que mudam alguma vizinha, em ordem de altura: a altura nos 32 bits de cima, a coluna nos de baixo. */
    private static long[] sources(int[][] seed, GradePlan.Kind[][] kinds, int step) {
        int depth = kinds[0].length;
        long[] sources = new long[kinds.length * depth];
        int count = 0;

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < depth; z++) {
                if (kinds[x][z] == GradePlan.Kind.OUT || Math.abs(seed[x][z]) >= FAR) {
                    continue;
                }

                int next = seed[x][z] + step;

                if (wins(next, x + 1, z, seed, kinds, step) || wins(next, x - 1, z, seed, kinds, step)
                        || wins(next, x, z + 1, seed, kinds, step) || wins(next, x, z - 1, seed, kinds, step)) {
                    sources[count++] = (((long) step * seed[x][z]) << 32) | (x * depth + z);
                }
            }
        }

        long[] ordered = Arrays.copyOf(sources, count);

        Arrays.sort(ordered);

        return ordered;
    }

    /** Se a altura {@code next} é melhor que a que a coluna já tem. */
    private static boolean wins(int next, int x, int z, int[][] value, GradePlan.Kind[][] kinds, int step) {
        return x >= 0 && z >= 0 && x < kinds.length && z < kinds[0].length && kinds[x][z] != GradePlan.Kind.OUT
                && (step > 0 ? next < value[x][z] : next > value[x][z]);
    }

    /** Quantas colunas do plano ficam sem altura que caiba entre as âncoras: o envelope de cima abaixo do de baixo. */
    static int conflicts(GradePlan.Kind[][] kinds, int[][] low, int[][] high) {
        int count = 0;

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                count += kinds[x][z] != GradePlan.Kind.OUT && low[x][z] > high[x][z] ? 1 : 0;
            }
        }

        return count;
    }
}
