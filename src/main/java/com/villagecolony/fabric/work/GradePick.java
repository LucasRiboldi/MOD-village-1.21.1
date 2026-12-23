package com.villagecolony.fabric.work;

import java.util.List;
import java.util.function.Predicate;

/**
 * Qual coluna da fila do plano de alturas o Zelador pega — Regras 391, 441 e 525. Só lê a fila: quem a tira da fila e
 * guarda o alvo é o {@link GradeWork}. Cada item da fila é {x, z, alvo, prioridade, linha}.
 */
final class GradePick {

    /** Até onde ele termina o que há em volta antes de atravessar a vila (Regra 546). */
    static final int NEIGHBOURHOOD = 12;

    private GradePick() {
    }

    /**
     * A coluna ao alcance da mão — Regra 525: entre as que ficam a até {@code reach} blocos na horizontal e que ele pode
     * pegar, a de prioridade mais alta da fila (o menor número), e entre essas a mais perto. -1 sem nenhuma. A margem
     * distante só entra quando a fila, ordenada, já chegou nela (Regra 593).
     */
    static int atHand(List<int[]> queue, int start, int x, int z, int reach, Predicate<int[]> takeable) {
        int best = -1;
        // A primeira da fila é a de menor ordem: se nem ela é da margem, a margem espera.
        int bestRank = start < queue.size() && queue.get(start)[3] < GradeOrder.FAR ? GradeOrder.FAR - 1 : Integer.MAX_VALUE;
        long bestDistance = Long.MAX_VALUE;

        for (int i = start; i < queue.size(); i++) {
            int[] item = queue.get(i);
            long distance = squared(item, x, z);

            if (distance > (long) reach * reach || item[3] > bestRank || (item[3] == bestRank && distance >= bestDistance)
                    || !takeable.test(item)) {
                continue;
            }

            best = i;
            bestRank = item[3];
            bestDistance = distance;
        }

        return best;
    }

    /**
     * A coluna mais perto de (x, z), sendo {@code start} uma que ele pode pegar. Depois da frente de porta vem a coluna da
     * linha do grafo que espera a calçada, em toda a fila (Regra 441); depois, o que houver a até
     * {@value #NEIGHBOURHOOD} blocos dele, pela ordem do plano, para ele terminar a volta antes de atravessar a vila (Regra
     * 546); senão, a mais perto entre todas as da fila com a prioridade da primeira (ADR-063 §3, Regras 391 e 525).
     */
    static int nearest(List<int[]> queue, int start, int x, int z, Predicate<int[]> waitsForPaving, Predicate<int[]> takeable) {
        int rank = queue.get(start)[3];
        int best = start;
        long bestDistance = Long.MAX_VALUE;

        if (rank > 0) {
            for (int i = start; i < queue.size(); i++) {
                int[] item = queue.get(i);
                long distance = squared(item, x, z);

                if (distance < bestDistance && waitsForPaving.test(item) && takeable.test(item)) {
                    best = i;
                    bestDistance = distance;
                }
            }
        }

        if (bestDistance == Long.MAX_VALUE && rank > 0) {
            int around = atHand(queue, start, x, z, NEIGHBOURHOOD, takeable);

            if (around >= 0) {
                return around;
            }
        }

        if (bestDistance == Long.MAX_VALUE) {
            for (int i = start; i < queue.size(); i++) {
                int[] item = queue.get(i);
                long distance = squared(item, x, z);

                if (item[3] == rank && distance < bestDistance && takeable.test(item)) {
                    best = i;
                    bestDistance = distance;
                }
            }
        }

        return best;
    }

    /**
     * Se o Zelador em (x, z) está há {@code after} tiques sem chegar mais perto da coluna do alvo — Regra 525: a coluna do
     * outro lado da água não vale um minuto de caminhada. Guarda no alvo a menor distância e o tempo parado, somando
     * {@code every} a cada passada.
     */
    static boolean stalled(int[] target, int x, int z, int every, int after) {
        int distance = (int) Math.min(Integer.MAX_VALUE, squared(target, x, z));

        if (distance < target[5]) {
            target[5] = distance;
            target[6] = 0;
        } else {
            target[6] += every;
        }

        return target[6] >= after;
    }

    private static long squared(int[] item, int x, int z) {
        long dx = (long) item[0] - x;
        long dz = (long) item[1] - z;
        return dx * dx + dz * dz;
    }
}
