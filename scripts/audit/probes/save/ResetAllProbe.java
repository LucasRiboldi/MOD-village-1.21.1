package com.villagecolony.audit.save;

import com.villagecolony.core.type.ServerMemory;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sonda VC-BUG-0012 — ESPERA FALHAR.
 *
 * <p>{@code ServerMemory.resetAll} roda os esquecedores em sequência sem
 * isolar falhas: se um lança, o laço aborta e os inscritos depois dele nunca
 * rodam (memória de um mundo vaza para o próximo). Registra dois esquecedores
 * com classes-chave próprias da sonda — o primeiro lança, o segundo marca uma
 * flag — e afirma que o segundo rodou.
 *
 * <p>Ao fim, substitui os dois por no-ops para não envenenar outros testes da
 * mesma JVM (ServerMemory é global e inscrever de novo substitui).
 */
class ResetAllProbe {

    private static final class First {
    }

    private static final class Second {
    }

    @Test
    void aThrowingResetterDoesNotStopTheOthers() {
        AtomicBoolean secondRan = new AtomicBoolean(false);

        ServerMemory.register(First.class, () -> {
            throw new RuntimeException("falha proposital da sonda");
        });
        ServerMemory.register(Second.class, () -> secondRan.set(true));

        try {
            try {
                ServerMemory.resetAll();
            } catch (RuntimeException expectedToday) {
                System.out.println("OBS: resetAll propagou " + expectedToday);
            }

            assertTrue(secondRan.get(),
                    "o esquecedor inscrito depois do que lançou nunca rodou");
        } finally {
            ServerMemory.register(First.class, () -> { });
            ServerMemory.register(Second.class, () -> { });
        }
    }
}
