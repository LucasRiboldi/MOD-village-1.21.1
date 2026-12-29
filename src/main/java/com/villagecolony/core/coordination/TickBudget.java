package com.villagecolony.core.coordination;

import com.villagecolony.core.type.ServerMemory;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Quanto de cada tique os ofícios usam, todos juntos — Regra 777, ADR-108. Gasto o tempo do tique, o trabalho que ainda não
 * começou espera o seguinte; ninguém espera mais de {@value #LONGEST_WAIT} tiques. O trabalho começado vai até o fim: quem tem
 * trabalho maior que um tique o divide em pedaços ({@link TickSlices}).
 */
public final class TickBudget {

    /** O tempo de um tique para os ofícios, em nanossegundos: um tique tem 50 milhões. */
    public static final long LIMIT = 15_000_000L;

    /** Tiques que um trabalho espera a vez, no máximo: dois segundos. */
    public static final int LONGEST_WAIT = 40;

    private static final Map<String, Long> WAITING = new HashMap<>();

    private static long limit = LIMIT;
    private static long tick = Long.MIN_VALUE;
    private static long spent;

    static {
        ServerMemory.register(TickBudget.class, TickBudget::clearAll);
    }

    private TickBudget() {
    }

    /** Se este trabalho começa neste tique; quem não começa fica na espera. */
    public static boolean mayStart(long now, String work) {
        open(now);

        if (spent >= limit) {
            long since = WAITING.computeIfAbsent(work, ignored -> now);

            if (now - since < LONGEST_WAIT) {
                return false;
            }
        }

        WAITING.remove(work);

        return true;
    }

    /** Soma o tempo gasto a este tique. */
    public static void spend(long now, long nanos) {
        open(now);
        spent += nanos;
    }

    /**
     * Roda o trabalho se ele começa neste tique e cobra o tempo dele por este relógio.
     *
     * @return se rodou
     */
    public static boolean run(long now, String work, LongSupplier clock, Runnable body) {
        if (!mayStart(now, work)) {
            return false;
        }

        long began = clock.getAsLong();

        try {
            body.run();
        } finally {
            spend(now, clock.getAsLong() - began);
        }

        return true;
    }

    private static void open(long now) {
        if (now < tick) {
            WAITING.clear(); // o relógio do mundo voltou: a espera contada nele não vale
        }
        if (now != tick) {
            tick = now;
            spent = 0;
        }
    }

    /** Outro limite, para o teste e para a bateria, em que muitas vilas dividem o servidor. */
    public static void limitTo(long nanos) {
        limit = nanos;
    }

    public static void restoreLimit() {
        limit = LIMIT;
    }

    public static void clearAll() {
        WAITING.clear();
        tick = Long.MIN_VALUE;
        spent = 0;
    }
}
