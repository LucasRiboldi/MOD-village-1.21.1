package com.villagecolony.core.construction.model;

import java.util.List;

/**
 * O corredor reto entre estruturas da mesma altura — Regra 527 (autor 2026-12-18, opção B do nivelamento: "espaços de
 * blocos entre estruturas de mesmo nível são retirados para que o acesso seja reto entre as estruturas"). Puro, sem
 * Minecraft.
 *
 * <p>Duas estruturas com a entrada na mesma altura, frente a frente a até {@value #MAX_GAP} colunas uma da outra, abrem
 * o corredor: as colunas livres entre as duas pegadas, na faixa em que elas se encaram, viram âncora nessa altura enquanto
 * o plano é feito, e a encosta ao lado desce até elas em degraus de 1. A altura fica dentro do envelope das outras
 * âncoras; se os corredores abrem conflito novo entre âncoras, nenhum vale. Onde dois corredores de alturas diferentes se
 * cruzam, nenhum vale.
 */
public final class GradeCorridors {

    /** O maior vão entre as pegadas, em colunas, que ainda é corredor. */
    static final int MAX_GAP = 16;

    /** Uma estrutura no plano: a pegada, nas coordenadas do plano, e a altura da entrada. */
    public record Room(int minX, int minZ, int maxX, int maxZ, int level) {
    }

    private GradeCorridors() {
    }

    /** Dá ao plano a altura preferida de cada coluna de corredor. */
    public static void mark(GradePlan plan, int width, int depth, List<Room> rooms) {
        int[][] level = new int[width][depth];
        boolean[][] clash = new boolean[width][depth];

        for (int[] row : level) {
            java.util.Arrays.fill(row, GradeLevels.NONE);
        }

        for (int i = 0; i < rooms.size(); i++) {
            for (int j = i + 1; j < rooms.size(); j++) {
                Room a = rooms.get(i);
                Room b = rooms.get(j);

                if (a.level() == b.level()) {
                    between(a, b, level, clash);
                }
            }
        }

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (level[x][z] != GradeLevels.NONE && !clash[x][z]) {
                    plan.prefer(x, z, level[x][z]);
                }
            }
        }
    }

    /**
     * Ancora as colunas livres de corredor do plano na altura delas, presa ao envelope das outras âncoras. Devolve as
     * colunas ancoradas, para o plano soltá-las depois; vazia, sem corredor ou quando ele abre conflito novo.
     */
    static List<int[]> anchor(GradePlan.Kind[][] kinds, int[][] anchors, int[][] preferred) {
        List<int[]> corridor = new java.util.ArrayList<>();

        if (java.util.Arrays.stream(preferred).flatMapToInt(java.util.Arrays::stream).allMatch(y -> y == GradeLevels.NONE)) {
            return corridor;
        }

        int[][] low = GradeSpread.spread(GradeSpread.seed(kinds, anchors, -GradeSpread.FAR), kinds, -1);
        int[][] high = GradeSpread.spread(GradeSpread.seed(kinds, anchors, GradeSpread.FAR), kinds, 1);

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                if (kinds[x][z] == GradePlan.Kind.FREE && preferred[x][z] != GradeLevels.NONE && low[x][z] <= high[x][z]) {
                    corridor.add(new int[] {x, z, anchors[x][z]});
                    anchors[x][z] = Math.max(low[x][z], Math.min(high[x][z], preferred[x][z]));
                }
            }
        }

        corridor.forEach(cell -> kinds[cell[0]][cell[1]] = GradePlan.Kind.ANCHOR);

        if (!corridor.isEmpty() && GradeSpread.conflicts(kinds,
                GradeSpread.spread(GradeSpread.seed(kinds, anchors, -GradeSpread.FAR), kinds, -1),
                GradeSpread.spread(GradeSpread.seed(kinds, anchors, GradeSpread.FAR), kinds, 1))
                > GradeSpread.conflicts(kinds, low, high)) {
            for (int[] cell : corridor) {
                kinds[cell[0]][cell[1]] = GradePlan.Kind.FREE;
                anchors[cell[0]][cell[1]] = cell[2];
            }
            return List.of();
        }

        return corridor;
    }

    /** O retângulo entre as duas pegadas, quando elas se encaram num eixo e o vão cabe. */
    private static void between(Room a, Room b, int[][] level, boolean[][] clash) {
        int fromX = Math.max(a.minX(), b.minX());
        int toX = Math.min(a.maxX(), b.maxX());
        int fromZ = Math.max(a.minZ(), b.minZ());
        int toZ = Math.min(a.maxZ(), b.maxZ());

        if (fromX <= toX) {
            int gapFrom = Math.min(a.maxZ(), b.maxZ()) + 1;
            int gapTo = Math.max(a.minZ(), b.minZ()) - 1;

            if (gapFrom <= gapTo && gapTo - gapFrom + 1 <= MAX_GAP) {
                fill(fromX, gapFrom, toX, gapTo, a.level(), level, clash);
            }
        } else if (fromZ <= toZ) {
            int gapFrom = Math.min(a.maxX(), b.maxX()) + 1;
            int gapTo = Math.max(a.minX(), b.minX()) - 1;

            if (gapFrom <= gapTo && gapTo - gapFrom + 1 <= MAX_GAP) {
                fill(gapFrom, fromZ, gapTo, toZ, a.level(), level, clash);
            }
        }
    }

    private static void fill(int minX, int minZ, int maxX, int maxZ, int y, int[][] level, boolean[][] clash) {
        for (int x = Math.max(0, minX); x <= Math.min(level.length - 1, maxX); x++) {
            for (int z = Math.max(0, minZ); z <= Math.min(level[0].length - 1, maxZ); z++) {
                if (level[x][z] != GradeLevels.NONE && level[x][z] != y) {
                    clash[x][z] = true;
                }
                level[x][z] = y;
            }
        }
    }
}
