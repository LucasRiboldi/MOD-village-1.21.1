package com.villagecolony.core.construction.model;

/**
 * O fecho em rampa do plano de alturas — Regras 586, 587 e 589 (autor 2026-12-22, jogo da 0.4.294: "que todo terreno da vila
 * seja acessível ao máximo por blocos de 1 de altura"). Roda depois do limite de corte ({@link CutLimit}, Regra 556) e
 * devolve o degrau de no máximo 1 que ele quebra, sem cortar mais fundo. Puro, sem Minecraft.
 *
 * <ol>
 *   <li><b>O corte travado vira rampa (Regra 586):</b> o chão ao lado da coluna que ficou alta sobe, um bloco por passo,
 *   até encontrá-la.</li>
 *   <li><b>A faixa das estruturas cede no conflito (Regra 587):</b> onde duas estruturas estão mais longe em altura do que
 *   em passos, a faixa em volta de cada uma vai ao meio do caminho entre as duas, e a diferença vira rampa. É só a proposta:
 *   {@link GradeSides} devolve a base inteira a cada uma (Regra 686).</li>
 *   <li><b>O que não cede:</b> a frente de porta e a faixa do curral ({@code firm}) ficam na altura delas; o chão em volta
 *   se ajusta a elas.</li>
 * </ol>
 *
 * <p>As contas de baixo e de cima mudam no máximo 1 por passo, e o meio entre as duas também: por isso o degrau final só
 * passa de 1 ao lado de {@code firm} em conflito com {@code firm} e do que o nivelamento não pode mexer ({@code held}).
 */
public final class GradeRamps {

    private static final int FAR = GradeSpread.FAR;

    private GradeRamps() {
    }

    /**
     * O chão ao lado de cada tronco sobe até um bloco abaixo da base dele (Regra 589): o corte em volta não deixa a árvore
     * em cima de uma coluna de terra.
     *
     * @param target o alvo; mudado no lugar
     * @param trunks a altura do chão debaixo de cada tronco, ou {@link CutLimit#NONE}
     */
    public static void aroundTrees(int[][] target, GradePlan.Kind[][] kinds, int[][] trunks) {
        for (int x = 0; x < target.length; x++) {
            for (int z = 0; z < target[0].length; z++) {
                if (trunks[x][z] == CutLimit.NONE) {
                    continue;
                }

                for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = x + side[0];
                    int nz = z + side[1];

                    if (nx >= 0 && nz >= 0 && nx < target.length && nz < target[0].length
                            && kinds[nx][nz] != GradePlan.Kind.OUT) {
                        target[nx][nz] = Math.max(target[nx][nz], trunks[x][z] - 1);
                    }
                }
            }
        }
    }

    /** Uma grade sem altura nenhuma, para montar {@code soft} e {@code firm}. */
    public static int[][] none(int width, int depth) {
        return CutLimit.noAccess(width, depth);
    }

    /**
     * O alvo com as rampas fechadas.
     *
     * @param limited o alvo depois do limite de corte; não muda
     * @param kinds o papel de cada coluna; a de fora fica como está e não dá passagem
     * @param soft a altura da faixa das estruturas e do corredor reto, que cede no conflito, ou {@link CutLimit#NONE}
     * @param firm a altura da frente de porta e da faixa do curral, que não cede, ou {@link CutLimit#NONE}
     * @param held se a coluna não pode ser mexida: ela fica como está
     */
    public static int[][] close(int[][] limited, GradePlan.Kind[][] kinds, int[][] soft, int[][] firm, boolean[][] held) {
        int width = limited.length;
        int depth = limited[0].length;
        int[][] ramp = GradeSpread.spread(limited, kinds, -1);

        between(ramp, kinds, soft);
        between(ramp, kinds, firm);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (kinds[x][z] == GradePlan.Kind.OUT || held[x][z]) {
                    ramp[x][z] = limited[x][z];
                } else if (firm[x][z] != CutLimit.NONE) {
                    ramp[x][z] = firm[x][z];
                }
            }
        }

        return ramp;
    }

    /** Traz {@code ramp} para entre o que as alturas pedem de baixo e de cima; onde as duas se cruzam, para o meio. */
    static void between(int[][] ramp, GradePlan.Kind[][] kinds, int[][] seeds) {
        int width = ramp.length;
        int depth = ramp[0].length;
        int[][] below = new int[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                below[x][z] = seeds[x][z] == CutLimit.NONE ? -FAR : seeds[x][z];
            }
        }

        int[][] low = GradeSpread.spread(below, kinds, -1);
        int[][] high = GradeSpread.spread(seeds, kinds, 1);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                int middle = Math.floorDiv(low[x][z] + high[x][z], 2);

                ramp[x][z] = Math.max(Math.min(low[x][z], middle), Math.min(Math.max(high[x][z], middle), ramp[x][z]));
            }
        }
    }
}
