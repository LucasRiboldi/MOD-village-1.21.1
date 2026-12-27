package com.villagecolony.core.worker.service;

import com.villagecolony.core.type.ServerMemory;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Quantos Zeladores a vila tem — ADR-063 §3: a vila abre uma segunda vaga de Zelador quando as colunas que o plano de alturas
 * ainda tem a mexer não caem em {@value #STALL_DAYS} dias. Emenda o item 2 da ADR-059 (uma vaga por vila). O nivelamento não
 * tem cota do dia (Regra 726). A vila com mais de
 * {@value #LARGE_VILLAGE} construções prontas tem as duas vagas sempre (Regra 451), e a rua por arrumar abre até a terceira
 * para quem está sem ofício (Regra 768, ADR-107).
 */
public final class GradeCrew {

    /** Quantos dias sem o atraso cair abrem a segunda vaga. */
    public static final int STALL_DAYS = 3;

    /** Os Zeladores da vila grande ou com o atraso parado. */
    static final int TWO_KEEPERS = 2;

    /** O máximo de Zeladores numa vila (Regra 768). */
    public static final int MAX_KEEPERS = 3;

    /** Quantas colunas de rua por arrumar pedem mais um Zelador (Regra 768). */
    public static final int STREET_PER_KEEPER = 150;

    /** Mais construções prontas que isto fazem a vila grande: dois Zeladores (Regra 451). */
    public static final int LARGE_VILLAGE = 20;

    private static final Map<UUID, List<Integer>> HISTORY = new HashMap<>();
    private static final Map<UUID, Integer> SLOTS = new HashMap<>();
    private static final Map<UUID, Integer> BUILT = new HashMap<>();
    private static final Map<UUID, Integer> STREET = new HashMap<>();

    static {
        ServerMemory.register(GradeCrew.class, GradeCrew::clearAll);
    }

    private GradeCrew() {
    }

    /** Se o atraso não caiu nos últimos {@value #STALL_DAYS} dias: o de hoje não é menor que o de três dias atrás. */
    public static boolean stalled(List<Integer> pendingByDay) {
        int size = pendingByDay.size();

        if (size <= STALL_DAYS) {
            return false;
        }

        int today = pendingByDay.get(size - 1);

        return today > 0 && today >= pendingByDay.get(size - 1 - STALL_DAYS);
    }

    /** O fim do dia desta colônia, com as colunas pendentes: decide a vaga do segundo Zelador. */
    public static synchronized int endOfDay(UUID colonyId, int pending) {
        List<Integer> history = HISTORY.computeIfAbsent(colonyId, ignored -> new ArrayList<>());

        history.add(pending);

        if (history.size() > STALL_DAYS + 1) {
            history.removeFirst();
        }

        int slots = pending == 0 ? 1 : stalled(history) ? TWO_KEEPERS : keepers(colonyId);

        SLOTS.put(colonyId, slots);

        return slots;
    }

    /** Quantas construções prontas a colônia tem agora, medido antes de cada contratação (Regra 451). */
    public static synchronized void measure(UUID colonyId, int finishedBuildings) {
        BUILT.put(colonyId, finishedBuildings);
    }

    /**
     * Quantas vagas de Zelador a colônia tem sem contar a rua por arrumar: duas na vila grande (Regra 451) ou com o atraso
     * parado (Regra 357); sem colônia ou sem medida, uma (Regra 330).
     */
    public static synchronized int keepers(@Nullable UUID colonyId) {
        if (colonyId == null) {
            return 1;
        }
        return BUILT.getOrDefault(colonyId, 0) > LARGE_VILLAGE ? TWO_KEEPERS : SLOTS.getOrDefault(colonyId, 1);
    }

    /** Quantas colunas de rua a colônia ainda tem a calçar ou a devolver ao solo (Regra 768). */
    public static synchronized void measureStreet(UUID colonyId, int columns) {
        STREET.put(colonyId, columns);
    }

    /**
     * Se há vaga de Zelador para mais um além dos {@code current}. A rua por arrumar abre uma vaga a mais a cada
     * {@value #STREET_PER_KEEPER} colunas, até {@value #MAX_KEEPERS} Zeladores, e só com dois adultos sem ofício: um fica
     * livre para a vaga que a obra pedir (Regra 768). As outras vagas pedem um.
     */
    public static synchronized boolean hasVacancy(@Nullable UUID colonyId, int current, int idleAdults) {
        if (idleAdults > 0 && current < keepers(colonyId)) {
            return true;
        }

        return colonyId != null && idleAdults > 1
                && current < Math.min(MAX_KEEPERS, 1 + STREET.getOrDefault(colonyId, 0) / STREET_PER_KEEPER);
    }

    static synchronized void clearAll() {
        HISTORY.clear();
        SLOTS.clear();
        BUILT.clear();
        STREET.clear();
    }
}
