package com.villagecolony.fabric.work;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A janela do chão entre as vezes de calçar — Regras 441 e 514. */
@DisplayName("A janela do chão do Zelador")
class KeeperShiftTest {

    private static final UUID COLONY = UUID.randomUUID();

    @AfterEach
    void clear() {
        KeeperShift.clearAll();
    }

    @Test
    @DisplayName("trocar caminho não gasta as colunas do nivelamento, e acaba antes delas")
    void trimmingLeavesTheLevelling() {
        KeeperShift.open(COLONY, true);

        for (int done = 1; done <= KeeperShift.TRIMS_PER_SHIFT; done++) {
            assertTrue(KeeperShift.mayTrim(COLONY), "a troca acabou cedo: " + done);
            assertTrue(KeeperShift.mayTrimAnother(COLONY) == (done < KeeperShift.TRIMS_PER_SHIFT), "a seguinte, depois de " + done);
            KeeperShift.trimmed(COLONY);
        }

        assertFalse(KeeperShift.mayTrim(COLONY), "Regra 514: a troca passou do tanto da janela");
        assertTrue(KeeperShift.isGroundTurn(COLONY), "Regra 441: a janela fechou sem nivelar");

        for (int done = 1; done <= KeeperShift.COLUMNS_PER_SHIFT; done++) {
            assertTrue(KeeperShift.isGroundTurn(COLONY), "a janela fechou na coluna " + done);
            KeeperShift.worked(COLONY);
        }

        assertFalse(KeeperShift.isGroundTurn(COLONY), "Regra 441: a calçada não recebeu a vez de volta");
        assertTrue(KeeperShift.mayTrim(COLONY), "sem janela aberta, ele troca à vontade");
    }

    @Test
    @DisplayName("sem caminho a trocar, a janela é só do nivelamento")
    void aWindowWithNothingToTrim() {
        KeeperShift.open(COLONY, false);

        assertFalse(KeeperShift.mayTrim(COLONY));
        assertTrue(KeeperShift.isGroundTurn(COLONY));
    }

    @Test
    @DisplayName("com mais do mesmo ao lado e nada do outro, ele fica no serviço, até o limite de vezes seguidas")
    void heStaysWithWhatIsBesideHim() {
        for (int turn = 1; turn < KeeperShift.LONGEST; turn++) {
            assertTrue(KeeperShift.stays(COLONY, true, () -> false), "Regra 741: ele saiu na vez " + turn);
        }

        assertFalse(KeeperShift.stays(COLONY, true, () -> false), "Regra 441: o outro serviço nunca recebeu a vez");
        assertFalse(KeeperShift.stays(COLONY, true, () -> true), "o outro serviço também está ao lado");
        assertFalse(KeeperShift.stays(COLONY, false, () -> false), "não há mais nada ao lado");
    }

    @Test
    @DisplayName("a janela do chão continua com outra coluna ao lado dele e nenhum passo da rua")
    void theWindowGoesOnBesideHim() {
        KeeperShift.open(COLONY, false);

        for (int done = 1; done < KeeperShift.COLUMNS_PER_SHIFT; done++) {
            KeeperShift.worked(COLONY, true, () -> false);
        }

        KeeperShift.worked(COLONY, true, () -> false);
        assertTrue(KeeperShift.isGroundTurn(COLONY), "Regra 741: a janela fechou com coluna ao lado dele");

        for (int done = 1; done <= KeeperShift.COLUMNS_PER_SHIFT; done++) {
            KeeperShift.worked(COLONY, true, () -> true);
        }

        assertFalse(KeeperShift.isGroundTurn(COLONY), "Regra 441: a rua ao lado não recebeu a vez");
    }
}
