package com.villagecolony.fabric.work;

import java.util.List;
import java.util.function.Predicate;

/**
 * Qual coluna da fila do plano de alturas o Zelador pega — Regras 391, 441, 525 e 597. Só lê a fila: quem a tira da fila e
 * guarda o alvo é o {@link GradeWork}. Cada item da fila é {x, z, alvo, prioridade, linha}.
 */
final class GradePick {

    /** Até onde ele termina o que há em volta antes de atravessar a vila (Regra 546). */
    static final int NEIGHBOURHOOD = 12;

    private GradePick() {
    }

    /**
     * A coluna ao alcance da mão — Regra 525: entre as que ficam a até {@code reach} blocos na horizontal e que ele pode
     * pegar, a de prioridade mais alta da fila (o menor número), e entre essas a mais perto. -1 sem nenhuma, e também quando
     * um anel de dentro ainda tem coluna que ele pode pegar (Regra 597).
     */
    static int atHand(List<int[]> queue, int start, int x, int z, int reach, Predicate<int[]> takeable) {
        int best = -1;
        int bestRank = Integer.MAX_VALUE;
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

        return best >= 0 && waitsForInnerRing(queue, start, bestRank, takeable) ? -1 : best;
    }

    /** Se a fila, que está em ordem, tem coluna que ele pode pegar num anel antes do de {@code order}. */
    private static boolean waitsForInnerRing(List<int[]> queue, int start, int order, Predicate<int[]> takeable) {
        int ring = GradeOrder.ringOf(order);

        for (int i = start; i < queue.size() && GradeOrder.ringOf(queue.get(i)[3]) < ring; i++) {
            if (takeable.test(queue.get(i))) {
                return true;
            }
        }

        return false;
    }

    /**
     * A coluna mais perto de (x, z), sendo {@code start} a primeira da fila que ele pode pegar: o anel dela é o aberto, e
     * nenhuma de fora dele sai (Regra 597). Depois da frente de porta vem a coluna da linha do grafo que espera a calçada
     * (Regra 441); depois, o que houver a até {@value #NEIGHBOURHOOD} blocos dele, pela ordem do plano, para ele terminar a
     * volta antes de atravessar o anel (Regra 546); senão, a mais perto entre todas as da fila com a prioridade da primeira
     * (ADR-063 §3, Regras 391 e 525).
     */
    static int nearest(List<int[]> queue, int start, int x, int z, Predicate<int[]> waitsForPaving, Predicate<int[]> takeable) {
        int rank = queue.get(start)[3];

        if (rank > GradeOrder.FRONT) {
            int ring = GradeOrder.ringOf(rank);
            int paving = closest(queue, start, x, z,
                    item -> GradeOrder.ringOf(item[3]) == ring && waitsForPaving.test(item) && takeable.test(item));

            if (paving >= 0) {
                return paving;
            }

            int around = atHand(queue, start, x, z, NEIGHBOURHOOD, takeable);

            if (around >= 0) {
                return around;
            }
        }

        return Math.max(start, closest(queue, start, x, z, item -> item[3] == rank && takeable.test(item)));
    }

    /** A mais perto de (x, z) entre as que servem; -1 sem nenhuma. */
    private static int closest(List<int[]> queue, int start, int x, int z, Predicate<int[]> fits) {
        int best = -1;
        long bestDistance = Long.MAX_VALUE;

        for (int i = start; i < queue.size(); i++) {
            long distance = squared(queue.get(i), x, z);

            if (distance < bestDistance && fits.test(queue.get(i))) {
                best = i;
                bestDistance = distance;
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

    /** O alvo do Zelador para a coluna escolhida: {x, z, alvo, tiques, linha, menor distância, parado}. */
    static int[] take(int[] item) {
        return new int[] {item[0], item[1], item[2], 0, GradeColumns.onLine(item) ? 1 : 0, Integer.MAX_VALUE, 0};
    }

    private static long squared(int[] item, int x, int z) {
        long dx = (long) item[0] - x;
        long dz = (long) item[1] - z;
        return dx * dx + dz * dz;
    }
}
