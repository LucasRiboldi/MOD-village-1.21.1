package com.villagecolony.core.construction.model;

import java.util.PriorityQueue;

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
     * relevo de degrau 1 abaixo da semente); com {@code step = -1}, o maior de {@code seed − passos}. Dijkstra de passo
     * unitário, que contorna o que fica fora.
     */
    static int[][] spread(int[][] seed, GradePlan.Kind[][] kinds, int step) {
        int width = kinds.length;
        int depth = kinds[0].length;
        int[][] value = new int[width][depth];
        PriorityQueue<int[]> open = new PriorityQueue<>((a, b) -> step > 0 ? Integer.compare(a[2], b[2])
                : Integer.compare(b[2], a[2]));

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                value[x][z] = seed[x][z];

                if (kinds[x][z] != GradePlan.Kind.OUT && Math.abs(seed[x][z]) < FAR) {
                    open.add(new int[] {x, z, seed[x][z]});
                }
            }
        }

        while (!open.isEmpty()) {
            int[] cell = open.poll();

            if (cell[2] != value[cell[0]][cell[1]]) {
                continue;
            }

            for (int[] side : SIDES) {
                int x = cell[0] + side[0];
                int z = cell[1] + side[1];

                if (x < 0 || z < 0 || x >= width || z >= depth || kinds[x][z] == GradePlan.Kind.OUT) {
                    continue;
                }

                int next = cell[2] + step;

                if (step > 0 ? next < value[x][z] : next > value[x][z]) {
                    value[x][z] = next;
                    open.add(new int[] {x, z, next});
                }
            }
        }

        return value;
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
