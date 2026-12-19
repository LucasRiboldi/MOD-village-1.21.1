package com.villagecolony.core.construction.model;

import java.util.Arrays;

/**
 * O limite do corte de terreno — Regra 556 (autor 2026-12-19, jogo da 0.4.273: "fazendo muito buracos no chão da vila e
 * criando crateras, isso não pode acontecer"). Nenhum nivelamento tira chão abaixo da altura do terreno em volta. Puro,
 * sem Minecraft.
 *
 * <ul>
 *   <li><b>O terreno em volta</b> é a mediana das colunas de chão a até {@value #RADIUS} blocos.</li>
 *   <li><b>O terreno baixo de verdade</b>, largo o bastante para ser a própria mediana, continua a puxar encosta de
 *   degraus de 1: o paredão ainda vira rampa. O fundo de ravina, de gruta ou de poça, estreito, vale pela altura em
 *   volta dele e não puxa nada.</li>
 *   <li><b>O acesso às estruturas</b> corta em degraus de 1 a partir da entrada delas.</li>
 *   <li><b>O corte recusado</b> para no limite; a coluna a 1 bloco dele fica como está, para o chão plano não descer aos
 *   poucos, dia após dia.</li>
 * </ul>
 *
 * <p>O aterro não muda.
 */
public final class CutLimit {

    /** Até onde se olha o terreno em volta da coluna, em blocos. */
    public static final int RADIUS = 12;

    /** A coluna sem acesso de estrutura. */
    public static final int NONE = GradeSpread.FAR;

    private CutLimit() {
    }

    /**
     * Levanta, em {@code target}, o corte que passa do limite.
     *
     * @param natural a altura de hoje de cada coluna
     * @param target a altura que o nivelamento quer; mudada no lugar
     * @param ground se a coluna é chão; a que não é fica de fora e não conta para a altura em volta
     * @param access até onde o acesso às estruturas deixa cortar, ou {@link #NONE}
     */
    public static void apply(int[][] natural, int[][] target, boolean[][] ground, int[][] access) {
        int[][] around = around(natural, ground);
        int[][] low = lowLand(natural, ground, around);

        for (int x = 0; x < natural.length; x++) {
            for (int z = 0; z < natural[0].length; z++) {
                if (!ground[x][z] || target[x][z] >= natural[x][z]) {
                    continue;
                }

                int floor = Math.min(Math.min(natural[x][z], access[x][z]), Math.min(around[x][z], low[x][z]));

                if (target[x][z] < floor) {
                    target[x][z] = natural[x][z] - floor > 1 ? floor : natural[x][z];
                }
            }
        }
    }

    /** O acesso às estruturas, em degraus de 1 a partir de {@code seeds}, contornando o que fica fora do plano. */
    public static int[][] access(int[][] seeds, GradePlan.Kind[][] kinds) {
        return GradeSpread.spread(seeds, kinds, 1);
    }

    /** Uma grade sem acesso nenhum. */
    public static int[][] noAccess(int width, int depth) {
        int[][] none = new int[width][depth];

        for (int[] row : none) {
            Arrays.fill(row, NONE);
        }

        return none;
    }

    /** A encosta de degraus de 1 que sobe do terreno baixo de verdade: o buraco estreito entra na altura em volta dele. */
    private static int[][] lowLand(int[][] natural, boolean[][] ground, int[][] around) {
        int[][] seeds = noAccess(natural.length, natural[0].length);
        GradePlan.Kind[][] kinds = new GradePlan.Kind[natural.length][natural[0].length];

        for (int x = 0; x < natural.length; x++) {
            for (int z = 0; z < natural[0].length; z++) {
                kinds[x][z] = ground[x][z] ? GradePlan.Kind.FREE : GradePlan.Kind.OUT;

                if (ground[x][z]) {
                    seeds[x][z] = Math.max(natural[x][z], around[x][z]);
                }
            }
        }

        return GradeSpread.spread(seeds, kinds, 1);
    }

    /** A mediana do chão na janela de cada coluna, com um histograma que desliza em z. */
    private static int[][] around(int[][] natural, boolean[][] ground) {
        int width = natural.length;
        int depth = natural[0].length;
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (ground[x][z]) {
                    low = Math.min(low, natural[x][z]);
                    high = Math.max(high, natural[x][z]);
                }
            }
        }

        int[][] around = noAccess(width, depth);

        if (low > high) {
            return around;
        }

        int[] count = new int[high - low + 1];

        for (int x = 0; x < width; x++) {
            Arrays.fill(count, 0);
            int total = 0;

            for (int z = -RADIUS; z < depth; z++) {
                total += column(natural, ground, x, z + RADIUS, 1, low, count);
                total += column(natural, ground, x, z - RADIUS - 1, -1, low, count);

                if (z >= 0 && total > 0) {
                    around[x][z] = low + middle(count, total);
                }
            }
        }

        return around;
    }

    /** Põe ({@code sign = 1}) ou tira a fatia {@code z} da janela de {@code x} do histograma; devolve quanto o total mudou. */
    private static int column(int[][] natural, boolean[][] ground, int x, int z, int sign, int low, int[] count) {
        if (z < 0 || z >= natural[0].length) {
            return 0;
        }

        int changed = 0;

        for (int nx = Math.max(0, x - RADIUS); nx <= Math.min(natural.length - 1, x + RADIUS); nx++) {
            if (ground[nx][z]) {
                count[natural[nx][z] - low] += sign;
                changed += sign;
            }
        }

        return changed;
    }

    /** A posição da mediana no histograma; com número par de colunas, a de cima. */
    private static int middle(int[] count, int total) {
        int seen = 0;

        for (int at = 0; at < count.length; at++) {
            seen += count[at];

            if (seen > total / 2) {
                return at;
            }
        }

        return count.length - 1;
    }
}
