package com.villagecolony.core.construction.model;

import java.util.Arrays;
import java.util.List;

/**
 * De que construção é cada coluna em volta delas — Regras 685 e 765, ADR-106. A coluna é da construção mais perto; à mesma distância,
 * da mais baixa. Em volta da vila isso vale até {@link GradeSides#REACH} blocos. Entre duas construções vale o vão inteiro, de até
 * {@value #GAP} blocos: o chão reto de uma vai até o da seguinte. Puro, sem Minecraft.
 */
final class GradeOwners {

    /** O maior vão entre duas construções que o plano deixa reto, em blocos. */
    static final int GAP = 48;

    /** A coluna sem dona. */
    static final int NOBODY = -1;

    private final int[][] owner;
    private final int[][] away;
    private final boolean[][] gap;

    private GradeOwners(int[][] owner, int[][] away, boolean[][] gap) {
        this.owner = owner;
        this.away = away;
        this.gap = gap;
    }

    static GradeOwners of(int width, int depth, List<GradeCorridors.Room> rooms) {
        int[][] owner = new int[width][depth];
        int[][] away = CutLimit.noAccess(width, depth);
        int[][] second = CutLimit.noAccess(width, depth);

        for (int[] row : owner) {
            Arrays.fill(row, NOBODY);
        }

        for (int i = 0; i < rooms.size(); i++) {
            GradeCorridors.Room room = rooms.get(i);

            for (int x = Math.max(0, room.minX() - GAP); x <= Math.min(width - 1, room.maxX() + GAP); x++) {
                for (int z = Math.max(0, room.minZ() - GAP); z <= Math.min(depth - 1, room.maxZ() + GAP); z++) {
                    int distance = GradeTerraces.distance(room, x, z);

                    second[x][z] = Math.min(second[x][z], Math.max(distance, away[x][z]));

                    if (distance < away[x][z] || (distance == away[x][z] && room.level() < rooms.get(owner[x][z]).level())) {
                        away[x][z] = distance;
                        owner[x][z] = i;
                    }
                }
            }
        }

        boolean[][] gap = new boolean[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                // As duas distâncias contam a própria coluna: o vão de 48 soma 49.
                gap[x][z] = second[x][z] != CutLimit.NONE && away[x][z] + second[x][z] <= GAP + 1;

                if (!gap[x][z] && away[x][z] > GradeSides.REACH) {
                    away[x][z] = CutLimit.NONE;
                    owner[x][z] = NOBODY;
                }
            }
        }

        return new GradeOwners(owner, away, gap);
    }

    /** O número da construção dona, ou {@link #NOBODY}. */
    int[][] owner() {
        return owner;
    }

    /** A distância até a dona, 0 dentro dela, ou {@link CutLimit#NONE}. */
    int[][] away() {
        return away;
    }

    /** Se a coluna está no vão entre duas construções. */
    boolean[][] gap() {
        return gap;
    }
}
