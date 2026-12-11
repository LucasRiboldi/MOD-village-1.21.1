package com.villagecolony.core.coordination;

/**
 * A folga do mineiro — Regra 435, ADR-077: um dia em {@value #EVERY}, escalonado. O mineiro de posição {@code index}
 * na colônia (0, 1, 2…) folga quando {@code (dia + index) mod 7} é o último do ciclo: o primeiro no sexto dia, o
 * segundo no quinto, e assim por diante, nunca dois no mesmo dia enquanto forem até sete.
 */
public final class DayOff {

    /** De quantos em quantos dias há folga. */
    public static final int EVERY = 7;

    private DayOff() {
    }

    /** Se o mineiro de posição {@code index} está de folga nesta hora do mundo. */
    public static boolean isDayOff(long timeOfDay, int index) {
        long day = Math.floorDiv(timeOfDay, WorkClock.DAY);
        return Math.floorMod(day + index, EVERY) == EVERY - 1;
    }
}
