package com.villagecolony.core.construction.model;

import java.util.Arrays;

/**
 * A fila dos lotes de uma procura, da menor nota para a maior; no empate sai primeiro o de menor número. Montá-la custa uma
 * passada, e cada saída, poucas trocas: a procura mede só os lotes que tira daqui (Regra 772).
 */
final class ScoreQueue {

    private double[] scores = new double[256];
    private int[] values = new int[256];
    private int size;
    private boolean ordered;

    /** Põe mais um; todos entram antes da primeira saída. */
    void add(double score, int value) {
        if (ordered) {
            throw new IllegalStateException("the queue is already being read");
        }
        if (size == values.length) {
            scores = Arrays.copyOf(scores, size * 2);
            values = Arrays.copyOf(values, size * 2);
        }

        scores[size] = score;
        values[size++] = value;
    }

    /** O de menor nota entre os que restam, ou -1. */
    int poll() {
        if (!ordered) {
            for (int at = size / 2 - 1; at >= 0; at--) {
                sink(at);
            }
            ordered = true;
        }
        if (size == 0) {
            return -1;
        }

        int first = values[0];

        size--;
        scores[0] = scores[size];
        values[0] = values[size];
        sink(0);

        return first;
    }

    private void sink(int from) {
        int at = from;

        for (int child = 2 * at + 1; child < size; child = 2 * at + 1) {
            if (child + 1 < size && isBefore(child + 1, child)) {
                child++;
            }
            if (!isBefore(child, at)) {
                return;
            }

            double score = scores[at];
            int value = values[at];

            scores[at] = scores[child];
            values[at] = values[child];
            scores[child] = score;
            values[child] = value;
            at = child;
        }
    }

    private boolean isBefore(int one, int other) {
        return scores[one] < scores[other] || (scores[one] == scores[other] && values[one] < values[other]);
    }
}
