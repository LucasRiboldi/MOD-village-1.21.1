package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O revezamento do Zelador entre a calçada e o chão — Regra 441 (com a Regra 358, que põe os dois no mesmo dia): ao fim de
 * cada vez de calçar, se o plano de alturas tem coluna pendente, ele nivela até {@value #COLUMNS_PER_SHIFT} colunas antes
 * de receber outra vez. A janela acaba antes quando não há mais o que fazer no chão (fila vazia, orçamento do dia gasto ou
 * coluna desistida).
 */
final class KeeperShift {

    /** Quantas colunas do chão o Zelador faz entre duas vezes de calçar. */
    static final int COLUMNS_PER_SHIFT = 4;

    /** Colônia → quantas colunas do chão ainda cabem na janela aberta. */
    private static final Map<UUID, Integer> OWED = new HashMap<>();

    static {
        ServerMemory.register(KeeperShift.class, KeeperShift::clearAll);
    }

    private KeeperShift() {
    }

    /** A vez de calçar acabou: abre a janela do chão se o plano de alturas tem o que fazer. */
    static void pavingTurnEnded(net.minecraft.server.world.ServerWorld world, UUID colonyId) {
        if (GradeWork.hasPending(world, colonyId)) {
            OWED.put(colonyId, COLUMNS_PER_SHIFT);
        }
    }

    /** Se a janela do chão está aberta: o calçamento não dá a vez ao Zelador. */
    static boolean isGroundTurn(UUID colonyId) {
        return OWED.getOrDefault(colonyId, 0) > 0;
    }

    /** O Zelador fez uma coluna do chão. */
    static void worked(UUID colonyId) {
        OWED.computeIfPresent(colonyId, (ignored, left) -> left > 1 ? left - 1 : null);
    }

    /** Não há mais o que fazer no chão agora: a vez volta à calçada. */
    static void nothingLeft(UUID colonyId) {
        OWED.remove(colonyId);
    }

    static void clearAll() {
        OWED.clear();
    }
}
