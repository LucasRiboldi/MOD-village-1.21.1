package com.villagecolony.core.construction.model;

/**
 * O vale longe das casas fica como é — Regras 598 e 685. A mais de {@value GradeSides#REACH} blocos de toda estrutura, a
 * coluna que o plano aterraria mais de um bloco não recebe aterro nenhum, e o aterro em volta desce até ela em degraus de 1. O buraco pequeno (Regra 323) ainda é tapado.
 * Só tira aterro: nenhum corte aumenta, e o paredão que já existe na beira do vale continua lá. Puro, sem Minecraft.
 */
public final class GradeValleys {

    /** O aterro que a coluna longe das casas ainda recebe, em blocos. */
    public static final int MOST_FILL = 1;

    private GradeValleys() {
    }

    /**
     * O alvo sem o aterro dos vales.
     *
     * @param target o alvo já em rampa; não muda
     * @param near se a coluna está perto de uma estrutura
     * @param small se a coluna é de buraco ou calombo pequeno
     */
    public static int[][] leave(int[][] target, int[][] natural, GradePlan.Kind[][] kinds, boolean[][] near,
                                boolean[][] small) {
        int width = target.length;
        int depth = target[0].length;
        int[][] floor = CutLimit.noAccess(width, depth);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (kinds[x][z] != GradePlan.Kind.OUT && !near[x][z] && !small[x][z]
                        && target[x][z] - natural[x][z] > MOST_FILL) {
                    floor[x][z] = natural[x][z];
                }
            }
        }

        int[][] ceiling = GradeSpread.spread(floor, kinds, 1);
        int[][] left = new int[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                left[x][z] = Math.max(Math.min(target[x][z], ceiling[x][z]), Math.min(target[x][z], natural[x][z]));
            }
        }

        return left;
    }
}
