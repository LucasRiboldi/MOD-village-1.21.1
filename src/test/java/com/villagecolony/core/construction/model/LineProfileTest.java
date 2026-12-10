package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * Regra 443: a rua do grafo fica lisa — o calombo e o buraco curtos ao longo da linha somem, a subida longa fica.
 */
class LineProfileTest {

    private static int[] smooth(int[] heights, boolean... fixed) {
        return LineProfile.smooth(heights, fixed.length == 0 ? new boolean[heights.length] : fixed);
    }

    @Test
    @DisplayName("Regra 443: o calombo de 4 blocos entre duas pontas mais baixas desce ao nível delas")
    void aShortBumpIsLevelled() {
        assertArrayEquals(new int[] {82, 82, 82, 82, 82, 82, 82}, smooth(new int[] {82, 82, 83, 83, 83, 83, 82}));
    }

    @Test
    @DisplayName("Regra 443: o buraco de 1 bloco sobe ao nível das vizinhas")
    void aShortDipIsFilled() {
        assertArrayEquals(new int[] {70, 70, 70, 70}, smooth(new int[] {70, 69, 70, 70}));
    }

    @Test
    @DisplayName("Regra 443: o calombo de 2 de altura desce aos poucos até o nível das pontas")
    void aTallBumpComesDownStepByStep() {
        assertArrayEquals(new int[] {60, 60, 60, 60, 60}, smooth(new int[] {60, 61, 62, 61, 60}));
    }

    @Test
    @DisplayName("Regra 443: a subida contínua fica como está")
    void aSlopeStays() {
        int[] slope = {60, 61, 62, 63, 64, 65};

        assertArrayEquals(slope, smooth(slope));
    }

    @Test
    @DisplayName("Regra 443: o morro mais comprido que o limite fica")
    void aLongHillStays() {
        int[] hill = new int[LineProfile.MAX_BUMP + 3];

        java.util.Arrays.fill(hill, 1, hill.length - 1, 71);
        hill[0] = 70;
        hill[hill.length - 1] = 70;

        assertArrayEquals(hill, smooth(hill.clone()));
    }

    @Test
    @DisplayName("Regra 443: a coluna presa (frente de porta) não muda, e o calombo encostado nela fica")
    void aFixedColumnHoldsItsHeight() {
        assertArrayEquals(new int[] {82, 83, 82}, smooth(new int[] {82, 83, 82}, false, true, false));
    }
}
