package com.villagecolony.core.construction.model;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * A altura que o plano de alturas persegue em cada coluna livre — Regras 526 e 527 (autor 2026-12-18, opção B do
 * nivelamento: "que o terreno fique o mais plano possível com desníveis mínimos" e "espaços de blocos entre estruturas
 * de mesmo nível são retirados para que o acesso seja reto"). Puro, sem Minecraft. O envelope das âncoras e o degrau de
 * no máximo 1 continuam com o {@link GradePlan}: aqui só muda a altura para onde o corte leva a coluna.
 *
 * <ol>
 *   <li><b>Patamar local (Regra 526):</b> a média do chão num quadrado de até {@value #RADIUS} colunas para cada lado,
 *   centrado na coluna, que não passa da borda nem do que fica fora do plano; arredondada, e só quando fica a até
 *   {@value #TOLERANCE} blocos do chão. Repete {@value #ROUNDS} vezes. A média simétrica de uma rampa reta é a própria
 *   altura, então a encosta fica; o calombo e a cova largos, que passam do tamanho do calombo pequenos, somem.</li>
 *   <li><b>Corredor (Regra 527):</b> a coluna de corredor entre estruturas da mesma altura vira âncora
 *   ({@link GradeCorridors}) e fica fora da média.</li>
 * </ol>
 */
final class GradeLevels {

    /** Quantas colunas para cada lado a média alcança. */
    static final int RADIUS = 4;

    /** Quanto a média pode tirar a coluna do chão dela, em blocos. */
    static final int TOLERANCE = 2;

    /** Quantas vezes a média é refeita: o calombo largo encolhe a cada vez. */
    static final int ROUNDS = 3;

    /** Sem altura preferida. */
    static final int NONE = Integer.MIN_VALUE;

    private GradeLevels() {
    }

    /** A altura perseguida por coluna: {@code base} nas que o plano não molda, o patamar local nas livres e no caminho (Regra 543). */
    static int[][] wanted(int[][] base, GradePlan.Kind[][] kinds) {
        int width = base.length;
        int depth = base[0].length;
        int[][] radius = radii(kinds);
        int[][] level = copy(base);

        for (int round = 0; round < ROUNDS; round++) {
            long[][] sums = sums(level);
            int[][] next = copy(level);

            for (int x = 0; x < width; x++) {
                for (int z = 0; z < depth; z++) {
                    int r = radius[x][z];

                    if ((kinds[x][z] != GradePlan.Kind.FREE && kinds[x][z] != GradePlan.Kind.PATH) || r < 1) {
                        continue;
                    }

                    long count = (long) (2 * r + 1) * (2 * r + 1);
                    long sum = window(sums, x - r, z - r, x + r, z + r);
                    int mean = (int) Math.floorDiv(2 * sum + count, 2 * count);

                    next[x][z] = Math.abs(mean - base[x][z]) <= TOLERANCE ? mean : base[x][z];
                }
            }

            level = next;
        }

        return level;
    }

    /**
     * O lado do quadrado simétrico de cada coluna: até {@value #RADIUS}, sem passar da borda e sem chegar a coluna fora do
     * plano (distância de Chebyshev a ela, por busca em largura de todas de uma vez).
     */
    private static int[][] radii(GradePlan.Kind[][] kinds) {
        int width = kinds.length;
        int depth = kinds[0].length;
        int[][] distance = new int[width][depth];
        Deque<int[]> open = new ArrayDeque<>();

        for (int x = 0; x < width; x++) {
            Arrays.fill(distance[x], RADIUS + 1);

            for (int z = 0; z < depth; z++) {
                if (kinds[x][z] == GradePlan.Kind.OUT) {
                    distance[x][z] = 0;
                    open.add(new int[] {x, z});
                }
            }
        }

        while (!open.isEmpty()) {
            int[] at = open.poll();
            int next = distance[at[0]][at[1]] + 1;

            if (next > RADIUS) {
                continue;
            }

            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int x = at[0] + dx;
                    int z = at[1] + dz;

                    if (x >= 0 && z >= 0 && x < width && z < depth && distance[x][z] > next) {
                        distance[x][z] = next;
                        open.add(new int[] {x, z});
                    }
                }
            }
        }

        int[][] radius = new int[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                int border = Math.min(Math.min(x, z), Math.min(width - 1 - x, depth - 1 - z));
                radius[x][z] = Math.min(RADIUS, Math.min(border, distance[x][z] - 1));
            }
        }

        return radius;
    }

    /** A tabela de somas acumuladas: {@code sums[x + 1][z + 1]} é a soma do retângulo de (0, 0) a (x, z). */
    private static long[][] sums(int[][] heights) {
        long[][] sums = new long[heights.length + 1][heights[0].length + 1];

        for (int x = 0; x < heights.length; x++) {
            for (int z = 0; z < heights[0].length; z++) {
                sums[x + 1][z + 1] = heights[x][z] + sums[x][z + 1] + sums[x + 1][z] - sums[x][z];
            }
        }

        return sums;
    }

    private static long window(long[][] sums, int minX, int minZ, int maxX, int maxZ) {
        return sums[maxX + 1][maxZ + 1] - sums[minX][maxZ + 1] - sums[maxX + 1][minZ] + sums[minX][minZ];
    }

    private static int[][] copy(int[][] grid) {
        int[][] copy = new int[grid.length][];

        for (int x = 0; x < grid.length; x++) {
            copy[x] = grid[x].clone();
        }

        return copy;
    }
}
