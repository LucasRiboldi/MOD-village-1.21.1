package com.villagecolony.core.construction.model;

/**
 * O perfil liso da rua do grafo — Regra 443 (ADR-065, escolha C do autor no jogo da 0.4.199). Ao longo da linha, o trecho
 * plano de até {@value #MAX_BUMP} colunas mais alto que as duas vizinhas desce um bloco, e o mais baixo sobe um, até não
 * sobrar calombo nem buraco curto. A subida contínua e o morro mais comprido que isso ficam. A coluna presa (frente de
 * porta, faixa de estrutura) não muda, e o trecho que a contém também não. Puro.
 */
public final class LineProfile {

    /** O calombo ou buraco mais comprido que some, em colunas. */
    public static final int MAX_BUMP = 6;

    /** O teto de passadas: cada uma mexe no máximo um bloco por trecho. */
    private static final int MAX_PASSES = 32;

    private LineProfile() {
    }

    /**
     * O perfil liso da linha.
     *
     * @param heights a altura de cada coluna, na ordem da linha
     * @param fixed   as colunas que não mudam
     * @return as alturas novas, numa cópia
     */
    public static int[] smooth(int[] heights, boolean[] fixed) {
        int[] profile = heights.clone();

        for (int pass = 0; pass < MAX_PASSES && step(profile, fixed); pass++) {
            // Cada passada tira um bloco de cada calombo e põe um em cada buraco.
        }

        return profile;
    }

    private static boolean step(int[] profile, boolean[] fixed) {
        boolean changed = false;
        int start = 0;

        while (start < profile.length) {
            int end = start;

            while (end + 1 < profile.length && profile[end + 1] == profile[start]) {
                end++;
            }

            if (start > 0 && end + 1 < profile.length && end - start + 1 <= MAX_BUMP && !anyFixed(fixed, start, end)) {
                int before = profile[start - 1];
                int after = profile[end + 1];
                int level = profile[start];
                int move = before < level && after < level ? -1 : before > level && after > level ? 1 : 0;

                if (move != 0) {
                    for (int i = start; i <= end; i++) {
                        profile[i] += move;
                    }

                    changed = true;
                }
            }

            start = end + 1;
        }

        return changed;
    }

    private static boolean anyFixed(boolean[] fixed, int start, int end) {
        for (int i = start; i <= end; i++) {
            if (fixed[i]) {
                return true;
            }
        }

        return false;
    }
}
