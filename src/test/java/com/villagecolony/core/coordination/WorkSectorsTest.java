package com.villagecolony.core.coordination;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.villagecolony.core.coordination.WorkSectors.Craft;
import org.junit.jupiter.api.Test;

import java.util.UUID;

/** Regra 611: um setor de 16 por 16 por trabalhador e atividade, e seis blocos entre dois deles. */
class WorkSectorsTest {

    private final UUID colony = UUID.randomUUID();
    private final UUID one = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Test
    void oSetorEDeUmSoPorAtividade() {
        WorkSectors.claim(colony, Craft.GRADE, one, 2, 2, 0);

        assertFalse(WorkSectors.isFree(colony, Craft.GRADE, other, 14, 14, 1), "o canto do mesmo setor tem dono");
        assertTrue(WorkSectors.isFree(colony, Craft.GRADE, one, 14, 14, 1), "o dono anda no setor dele");
        assertTrue(WorkSectors.isFree(colony, Craft.TREES, other, 2, 2, 1), "outra atividade não disputa o lugar");
        assertTrue(WorkSectors.isFree(UUID.randomUUID(), Craft.GRADE, other, 2, 2, 1), "outra vila também não");
        assertTrue(WorkSectors.isFree(colony, Craft.GRADE, other, 16, 2, 1), "o setor vizinho está livre");
        assertTrue(WorkSectors.isFree(colony, Craft.GRADE, other, -5, 2, 1), "o setor do lado negativo é outro");
    }

    @Test
    void naDivisaValemSeisBlocos() {
        WorkSectors.claim(colony, Craft.GRADE, one, 15, 8, 0);

        assertFalse(WorkSectors.isFree(colony, Craft.GRADE, other, 20, 8, 1), "a 5 blocos, do outro lado da divisa");
        assertTrue(WorkSectors.isFree(colony, Craft.GRADE, other, 21, 8, 1), "a 6 blocos cabe");
        assertFalse(WorkSectors.isApart(colony, Craft.GRADE, other, 10, 3, 1), "a distância conta nos dois eixos");
        assertTrue(WorkSectors.isApart(colony, Craft.GRADE, other, 9, 8, 1), "dois cabem no mesmo setor a 6 blocos");
    }

    @Test
    void oSetorMudaDeDono() {
        assertFalse(WorkSectors.isMine(colony, Craft.GRADE, one, 2, 2, 0), "sem reserva não há setor");
        WorkSectors.claim(colony, Craft.GRADE, one, 2, 2, 0);
        assertTrue(WorkSectors.isMine(colony, Craft.GRADE, one, 14, 14, 1));
        assertFalse(WorkSectors.isMine(colony, Craft.GRADE, one, 16, 2, 1));

        WorkSectors.claim(colony, Craft.GRADE, one, 40, 2, 10);
        assertTrue(WorkSectors.isFree(colony, Craft.GRADE, other, 2, 2, 11), "quem muda de setor solta o de antes");

        assertFalse(WorkSectors.isFree(colony, Craft.GRADE, other, 40, 2, 9 + WorkSectors.PATIENCE));
        assertTrue(WorkSectors.isFree(colony, Craft.GRADE, other, 40, 2, 10 + WorkSectors.PATIENCE), "parado, perde o setor");

        WorkSectors.claim(colony, Craft.GRADE, one, 2, 2, 0);
        WorkSectors.release(colony, Craft.GRADE, one);
        assertTrue(WorkSectors.isFree(colony, Craft.GRADE, other, 2, 2, 1), "quem larga a atividade solta o setor");
    }

    @Test
    void doisNoMesmoSetorNaoSeEncostam() {
        WorkSectors.claim(colony, Craft.GRADE, one, 2, 2, 0);
        WorkSectors.claim(colony, Craft.GRADE, other, 12, 12, 0);

        assertFalse(WorkSectors.isMine(colony, Craft.GRADE, one, 9, 9, 1), "o dono também mantém a distância");
        assertTrue(WorkSectors.isMine(colony, Craft.GRADE, one, 4, 4, 1));
    }
}
