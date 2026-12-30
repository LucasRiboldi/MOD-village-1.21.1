package com.villagecolony.fabric.work;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * A fila do plano de alturas de uma colônia, na ordem do {@link GradeOrder}. A coluna que espera as vizinhas (Regra 600)
 * continua na fila; só sai a que chegou ao alvo e, do começo da fila, a que o terreno recusa hoje.
 */
final class GradeQueue {

    private final UUID colonyId;
    private final List<int[]> items;
    private int next;

    GradeQueue(UUID colonyId, List<int[]> items) {
        this.colonyId = colonyId;
        this.items = items;
    }

    UUID colonyId() {
        return colonyId;
    }

    List<int[]> items() {
        return items;
    }

    /** Onde a fila começa. */
    int next() {
        return next;
    }

    int left() {
        return items.size() - next;
    }

    /** Pula, no começo da fila, o que não tem mais o que fazer hoje. */
    void skip(Predicate<int[]> over) {
        while (next < items.size() && over.test(items.get(next))) {
            next++;
        }
    }

    /** A posição da primeira que serve, ou -1. */
    int first(Predicate<int[]> fits) {
        for (int i = next; i < items.size(); i++) {
            if (fits.test(items.get(i))) {
                return i;
            }
        }

        return -1;
    }

    /** Tira da fila a coluna que chegou ao alvo. */
    void finish(int x, int z) {
        int at = first(item -> item[0] == x && item[1] == z);

        if (at >= 0) {
            items.remove(at);
        }
    }

    /** Nada mais a fazer até a próxima leitura do plano. */
    void close() {
        next = items.size();
    }
}
