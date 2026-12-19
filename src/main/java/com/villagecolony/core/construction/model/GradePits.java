package com.villagecolony.core.construction.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A cova fechada do terreno — Regra 545 (autor 18-12, jogo da 0.4.268: "buraco ao lado da casa, que desce e sobe, deve
 * ser preenchido"): o grupo de até {@value #MAX_AREA} colunas de onde só se sai subindo. O nível que a enche é o da
 * saída mais baixa, como água que enche até transbordar. O grupo com uma coluna que o plano não molda (estrutura, boca da
 * mina, água, frente de porta) não é cova. Puro, sem Minecraft.
 */
public final class GradePits {

    /** A maior cova, em colunas. */
    public static final int MAX_AREA = 64;

    /** A coluna que não é de cova. */
    public static final int NONE = Integer.MIN_VALUE;

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private GradePits() {
    }

    /** O nível que enche a cova de cada coluna, ou {@link #NONE} na que não é de cova. */
    public static int[][] levels(int[][] height, boolean[][] mouldable) {
        int width = height.length;
        int depth = height[0].length;
        int[][] flooded = flood(height);
        int[][] levels = new int[width][depth];
        boolean[][] seen = new boolean[width][depth];

        for (int[] row : levels) {
            Arrays.fill(row, NONE);
        }

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (seen[x][z] || flooded[x][z] <= height[x][z]) {
                    continue;
                }

                List<int[]> group = groupFrom(x, z, height, flooded, seen);

                if (group.size() <= MAX_AREA && group.stream().allMatch(at -> mouldable[at[0]][at[1]])) {
                    group.forEach(at -> levels[at[0]][at[1]] = flooded[at[0]][at[1]]);
                }
            }
        }

        return levels;
    }

    private static List<int[]> groupFrom(int x, int z, int[][] height, int[][] flooded, boolean[][] seen) {
        List<int[]> group = new ArrayList<>();
        ArrayDeque<int[]> open = new ArrayDeque<>();

        seen[x][z] = true;
        open.add(new int[] {x, z});

        while (!open.isEmpty()) {
            int[] at = open.poll();
            group.add(at);

            for (int[] side : SIDES) {
                int nx = at[0] + side[0];
                int nz = at[1] + side[1];

                if (nx >= 0 && nz >= 0 && nx < height.length && nz < height[0].length && !seen[nx][nz]
                        && flooded[nx][nz] > height[nx][nz]) {
                    seen[nx][nz] = true;
                    open.add(new int[] {nx, nz});
                }
            }
        }

        return group;
    }

    /**
     * O terreno cheio de água até transbordar: da borda para dentro, sempre pela coluna mais baixa, com uma fila por
     * altura. A altura das colunas visitadas nunca diminui.
     */
    private static int[][] flood(int[][] height) {
        int width = height.length;
        int depth = height[0].length;
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;

        for (int[] row : height) {
            for (int y : row) {
                low = Math.min(low, y);
                high = Math.max(high, y);
            }
        }

        int[] first = new int[high - low + 1];
        int[] next = new int[width * depth];
        int[][] flooded = new int[width][depth];
        boolean[][] seen = new boolean[width][depth];

        Arrays.fill(first, -1);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (x == 0 || z == 0 || x == width - 1 || z == depth - 1) {
                    push(x, z, depth, height[x][z], low, first, next, flooded, seen);
                }
            }
        }

        for (int level = 0; level < first.length; level++) {
            while (first[level] >= 0) {
                int cell = first[level];
                int x = cell / depth;
                int z = cell % depth;

                first[level] = next[cell];

                for (int[] side : SIDES) {
                    int nx = x + side[0];
                    int nz = z + side[1];

                    if (nx >= 0 && nz >= 0 && nx < width && nz < depth && !seen[nx][nz]) {
                        push(nx, nz, depth, Math.max(height[nx][nz], low + level), low, first, next, flooded, seen);
                    }
                }
            }
        }

        return flooded;
    }

    private static void push(int x, int z, int depth, int y, int low, int[] first, int[] next, int[][] flooded,
                             boolean[][] seen) {
        int cell = x * depth + z;

        seen[x][z] = true;
        flooded[x][z] = y;
        next[cell] = first[y - low];
        first[y - low] = cell;
    }
}
