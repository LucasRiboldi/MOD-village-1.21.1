package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.GradePlan;
import com.villagecolony.core.construction.model.GradeSteps;

import java.util.Arrays;

/**
 * O chão do jogador no plano de alturas — Regra 603, emenda da Regra 334: a coluna que ele mexeu fica como está, menos onde
 * há um degrau de 2 ou 3 que impede a passagem. Essa entra no plano e muda só até dar passagem.
 */
final class GradePlayerColumns {

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private GradePlayerColumns() {
    }

    /**
     * Devolve ao plano a coluna do jogador que impede a passagem.
     *
     * @param marked o papel que cada coluna do jogador teria; nulo nas outras
     * @param walked se dá para andar na coluna
     * @param kinds o papel de cada coluna; mudado no lugar
     * @return as colunas do jogador que o nivelamento pode mexer
     */
    static boolean[][] open(GradePlan.Kind[][] marked, boolean[][] walked, int[][] natural, GradePlan.Kind[][] kinds) {
        boolean[][] opened = new boolean[kinds.length][kinds[0].length];

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                opened[x][z] = marked[x][z] != null && GradeSteps.blocks(natural[x][z], sides(natural, walked, x, z));
            }
        }
        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                kinds[x][z] = opened[x][z] ? marked[x][z] : kinds[x][z];
            }
        }

        return opened;
    }

    /** Cada coluna do jogador só muda até dar passagem às vizinhas; {@code target} é mudado no lugar. */
    static void least(int[][] target, int[][] natural, GradePlan.Kind[][] kinds, boolean[][] opened) {
        boolean[][] planned = new boolean[kinds.length][kinds[0].length];

        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                planned[x][z] = kinds[x][z] != GradePlan.Kind.OUT;
            }
        }
        for (int x = 0; x < kinds.length; x++) {
            for (int z = 0; z < kinds[0].length; z++) {
                if (opened[x][z]) {
                    target[x][z] = GradeSteps.least(natural[x][z], target[x][z], sides(target, planned, x, z));
                }
            }
        }
    }

    private static int[] sides(int[][] height, boolean[][] counts, int x, int z) {
        return Arrays.stream(SIDES).filter(side -> x + side[0] >= 0 && z + side[1] >= 0 && x + side[0] < height.length
                && z + side[1] < height[0].length && counts[x + side[0]][z + side[1]])
                .mapToInt(side -> height[x + side[0]][z + side[1]]).toArray();
    }
}
