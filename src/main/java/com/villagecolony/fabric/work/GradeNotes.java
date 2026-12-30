package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.LevelledSides;
import com.villagecolony.core.type.ServerMemory;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * O que os Zeladores anotam sobre as colunas do plano: a que foi largada, até o dia seguinte mesmo se outra obra provocar nova
 * leitura, a da linha do grafo que espera o nivelamento para ser calçada (Regra 441) e a pronta, que descansa (Regra 790).
 */
final class GradeNotes {

    private record Refusals(long day, Set<Long> columns) {
    }

    /** A altura e o dia em que a coluna ficou pronta. */
    private record Settled(int height, long day) {
    }

    private static final Map<UUID, Map<Long, Settled>> SETTLED = new HashMap<>();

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

    static void settled(UUID colonyId, int x, int z, int height, long day) {
        SETTLED.computeIfAbsent(colonyId, ignored -> new HashMap<>()).put(column(x, z), new Settled(height, day));
    }

    /**
     * Se a coluna ficou pronta há menos de {@value LevelledSides#REST_DAYS} dias e está como a vila a deixou: a que outro mexeu não
     * descansa (Regra 790).
     */
    static boolean isSettled(UUID colonyId, int x, int z, int height, long today) {
        Settled settled = SETTLED.getOrDefault(colonyId, Map.of()).get(column(x, z));

        return settled != null && settled.height() == height && today >= settled.day()
                && today - settled.day() < LevelledSides.REST_DAYS;
    }

    /** Uma construção nasceu ou mudou: as colunas a até {@code reach} blocos dela voltam à conta. */
    static void wake(UUID colonyId, LevelledSides.Side built, int reach) {
        SETTLED.getOrDefault(colonyId, new HashMap<>()).keySet().removeIf(column -> {
            int x = (int) (column >> 32);
            int z = (int) (long) column;

            return x >= built.minX() - reach && x <= built.maxX() + reach && z >= built.minZ() - reach && z <= built.maxZ() + reach;
        });
    }

    static void forget(UUID colonyId) {
        SETTLED.remove(colonyId);
        LINE.remove(colonyId);
        GAVE_UP.remove(colonyId);
    }

    static void clearAll() {
        SETTLED.clear();
        LINE.clear();
        GAVE_UP.clear();
    }
}
