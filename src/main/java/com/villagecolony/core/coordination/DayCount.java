package com.villagecolony.core.coordination;

/**
 * O dia da colônia — Regra 724 (ADR-102). É o dia do jogo, mais um por vez que a hora volta: o comando de hora leva o
 * relógio de volta à manhã, e para a vila essa manhã é a do dia seguinte. A conta nunca diminui.
 */
public final class DayCount {

    private static final long UNSEEN = Long.MIN_VALUE;

    private long added;
    private long last = UNSEEN;

    /** @param added os dias somados até aqui, guardados com o mundo */
    public DayCount(long added) {
        this.added = added;
    }

    /** Lê a hora acumulada do mundo; verdadeiro quando ela voltou e o dia virou por isso. */
    public boolean observe(long timeOfDay) {
        boolean back = last != UNSEEN && timeOfDay < last;

        if (back) {
            added = dayOf(last) + 1 - Math.floorDiv(timeOfDay, (long) WorkClock.DAY);
        }

        last = timeOfDay;

        return back;
    }

    /** A hora acumulada da colônia: a hora do dia é a do mundo, e o dia é o da conta. */
    public long timeOf(long timeOfDay) {
        return timeOfDay + added * WorkClock.DAY;
    }

    public long dayOf(long timeOfDay) {
        return Math.floorDiv(timeOf(timeOfDay), (long) WorkClock.DAY);
    }

    /** Os dias que a conta somou aos do jogo. */
    public long added() {
        return added;
    }
}
