package com.villagecolony.core.coordination;

import com.villagecolony.core.type.ServerMemory;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.LongSupplier;

/**
 * O trabalho grande do servidor, em pedaços — Regra 739, ADR-103. Ler o plano de alturas da vila, as plantas do estilo ou a foto
 * do terreno custa mais que um tique inteiro, e feito de uma vez trava o jogo. Quem tem um trabalho assim o entrega aqui
 * ({@link #add}), e cada tique faz pedaços dele, na ordem de chegada, até gastar {@value #BUDGET} nanossegundos.
 */
public final class TickSlices {

    /** Quanto de cada tique os pedaços usam, todos juntos, em nanossegundos: um tique tem 50 milhões. */
    public static final long BUDGET = 8_000_000L;

    /** Um trabalho em pedaços: cada chamada faz um deles e diz se era o último. */
    @FunctionalInterface
    public interface Work {
        boolean advance();
    }

    private record Open(String name, Work work) {
    }

    private static final Deque<Open> OPEN = new ArrayDeque<>();

    static {
        ServerMemory.register(TickSlices.class, TickSlices::clearAll);
    }

    private TickSlices() {
    }

    /** Põe o trabalho no fim da fila; o custo de cada pedaço é cobrado a este nome (Regra 740). */
    public static void add(String name, Work work) {
        OPEN.addLast(new Open(name, work));
    }

    /** Os pedaços de um tique: um ao menos, e outros enquanto couberem em {@code budget} nanossegundos deste relógio. */
    public static void tick(LongSupplier clock, long budget) {
        long began = clock.getAsLong();

        while (!OPEN.isEmpty()) {
            // Fora da fila enquanto roda: o pedaço que falha não volta a rodar.
            Open open = OPEN.removeFirst();
            boolean[] last = {false};

            WorkCost.run(open.name(), () -> last[0] = open.work().advance());

            if (!last[0]) {
                OPEN.addFirst(open);
            }
            if (clock.getAsLong() - began >= budget) {
                return;
            }
        }
    }

    public static void clearAll() {
        OPEN.clear();
    }
}
