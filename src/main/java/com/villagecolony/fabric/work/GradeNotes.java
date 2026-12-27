package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * O que os Zeladores anotam sobre as colunas do plano: a que foi largada, até o dia seguinte mesmo se outra obra provocar nova
 * leitura, e a da linha do grafo que espera o nivelamento para ser calçada (Regra 441).
 */
final class GradeNotes {

    private record Refusals(long day, Set<Long> columns) {
    }

    private static final Map<UUID, Refusals> GAVE_UP = new HashMap<>();

    private static final Map<UUID, Set<Long>> LINE = new HashMap<>();

    static {
        ServerMemory.register(GradeNotes.class, GradeNotes::clearAll);
    }

    private GradeNotes() {
    }

    static long column(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    static void giveUp(UUID colonyId, long day, int x, int z) {
        GAVE_UP.compute(colonyId, (id, refusals) -> {
            Refusals current = refusals != null && refusals.day() == day ? refusals : new Refusals(day, new HashSet<>());
            current.columns().add(column(x, z));
            return current;
        });
    }

    static Set<Long> refusalsOn(UUID colonyId, long day) {
        Refusals refusals = GAVE_UP.get(colonyId);
        return refusals != null && refusals.day() == day ? refusals.columns() : Set.of();
    }

    static void awaitPaving(UUID colonyId, int x, int z) {
        LINE.computeIfAbsent(colonyId, ignored -> new HashSet<>()).add(column(x, z));
    }

    static boolean awaitsPaving(UUID colonyId, int x, int z) {
        return LINE.getOrDefault(colonyId, Set.of()).contains(column(x, z));
    }

    static void lineDone(UUID colonyId, int x, int z) {
        LINE.getOrDefault(colonyId, new HashSet<>()).remove(column(x, z));
    }

    static void forget(UUID colonyId) {
        LINE.remove(colonyId);
        GAVE_UP.remove(colonyId);
    }

    static void clearAll() {
        LINE.clear();
        GAVE_UP.clear();
    }
}
