package com.villagecolony.core.construction.model;

/**
 * Os degraus durante o nivelamento — Regras 600 e 603. Nivelar não cria degrau maior que o do plano, nem por um momento: a
 * coluna só anda até onde a vizinha andável ainda fica a um bloco dela, ou ao degrau que o plano pede entre as duas (Regra
 * 687), e a área sobe ou desce em camadas. Puro, sem Minecraft.
 *
 * <p>Um plano de degraus de 1 sempre termina assim: entre as colunas a cortar, a mais alta nunca tem vizinha mais alta que
 * ela ainda por cortar; no aterro, o mesmo com a mais baixa.
 */
public final class GradeSteps {

    /** O maior degrau no chão do jogador que o mod desfaz; o mais fundo é poço ou obra dele e fica (Regra 603). */
    public static final int DEEPEST_IN_THE_WAY = 3;

    private GradeSteps() {
    }

    /**
     * Até onde a coluna vai agora, de {@code top} rumo a {@code target}.
     *
     * @param sides a altura de hoje de cada vizinha em que se anda
     * @param most o maior degrau que ela pode abrir: 1, ou o que o plano pede na frente de porta
     * @return a altura a que ela chega; {@code top} quando ela espera as vizinhas
     */
    public static int reach(int top, int target, int[] sides, int most) {
        int step = Integer.signum(target - top);
        int at = top;

        while (at != target && allows(at, at + step, sides, most)) {
            at += step;
        }

        return at;
    }

    private static boolean allows(int from, int to, int[] sides, int most) {
        for (int side : sides) {
            int gap = Math.abs(side - to);

            if (gap > most && gap > Math.abs(side - from)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Quanto o chão do jogador muda: a altura mais perto de {@code from}, rumo a {@code target}, em que se passa dele para
     * todas as vizinhas ({@code sides}, na altura-alvo delas); sem nenhuma, o próprio alvo.
     */
    public static int least(int from, int target, int[] sides) {
        int step = Integer.signum(target - from);

        for (int at = from; at != target; at += step) {
            if (walks(at, sides)) {
                return at;
            }
        }

        return target;
    }

    private static boolean walks(int at, int[] sides) {
        for (int side : sides) {
            if (Math.abs(side - at) > 1) {
                return false;
            }
        }

        return true;
    }

    /** Se o chão do jogador em {@code top} impede a passagem: degrau de 2 ou 3 com uma vizinha, e nenhum mais fundo. */
    public static boolean blocks(int top, int[] sides) {
        int deepest = 0;

        for (int side : sides) {
            deepest = Math.max(deepest, Math.abs(side - top));
        }

        return deepest > 1 && deepest <= DEEPEST_IN_THE_WAY;
    }
}
