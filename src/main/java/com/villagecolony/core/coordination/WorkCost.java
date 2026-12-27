package com.villagecolony.core.coordination;

import com.villagecolony.core.type.ServerMemory;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Quanto custa ao servidor cada trabalho da vila — Regra 740: o ciclo de 30 s só mede as decisões, e o que os aldeões fazem a
 * cada tique ficava sem número. Cada trabalho soma aqui o tempo gasto, a vez mais cara e quantas vezes rodou; a cada
 * {@value #WINDOW} tiques sai uma linha {@code VC_COST_TICK}, do mais caro ao mais barato, e a conta recomeça.
 */
public final class WorkCost {

    /** De quantos em quantos tiques a linha sai: a mesma janela de 5 min do {@code VC_COST}. */
    public static final int WINDOW = 6_000;

    private static final long NANOS_PER_MICRO = 1_000L;

    private record Use(long total, long most, int times) {

        Use and(long nanos) {
            return new Use(total + nanos, Math.max(most, nanos), times + 1);
        }
    }

    private static final Map<String, Use> USES = new HashMap<>();

    private static long openedAt = -1;

    static {
        ServerMemory.register(WorkCost.class, WorkCost::clearAll);
    }

    private WorkCost() {
    }

    /** Roda o trabalho e cobra o tempo dele a este nome. */
    public static void run(String work, Runnable body) {
        long began = System.nanoTime();

        try {
            body.run();
        } finally {
            add(work, System.nanoTime() - began);
        }
    }

    /** O mesmo, para o trabalho que diz quanto fez. */
    public static int count(String work, java.util.function.IntSupplier body) {
        int[] done = new int[1];

        run(work, () -> done[0] = body.getAsInt());

        return done[0];
    }

    /** Soma ao trabalho o tempo dado, em nanossegundos. */
    public static void add(String work, long nanos) {
        USES.merge(work, new Use(nanos, nanos, 1), (known, ignored) -> known.and(nanos));
    }

    /** A linha da janela que acabou neste tique, com quantos aldeões trabalham; vazia no meio dela. */
    public static Optional<String> lineIfDue(long tick, int workers) {
        if (openedAt < 0 || tick < openedAt) {
            openedAt = tick;
        }

        if (tick - openedAt < WINDOW) {
            return Optional.empty();
        }

        String line = line(tick - openedAt, workers);

        USES.clear();
        openedAt = tick;

        return Optional.of(line);
    }

    /** Cada trabalho como {@code nome=total:maior:vezes}, em microssegundos. */
    static String line(long ticks, int workers) {
        StringBuilder line = new StringBuilder("VC_COST_TICK version=1 ticks=").append(ticks).append(" workers=").append(workers);

        USES.entrySet().stream()
                .sorted(Comparator.comparingLong((Map.Entry<String, Use> entry) -> -entry.getValue().total())
                        .thenComparing(Map.Entry::getKey))
                .forEach(entry -> line.append(' ').append(entry.getKey()).append('=')
                        .append(entry.getValue().total() / NANOS_PER_MICRO).append(':')
                        .append(entry.getValue().most() / NANOS_PER_MICRO).append(':').append(entry.getValue().times()));

        return line.append(" rule=740").toString();
    }

    public static void clearAll() {
        USES.clear();
        openedAt = -1;
    }
}
