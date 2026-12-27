package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.type.Side;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Os lotes do mapa que o mundo recusou há pouco, e até onde vai a rodada de conferência — Regra 772. Conferir um lote
 * lê a pegada inteira; o recusado fica de fora por {@value #KEPT_FOR} tiques, e a busca segue para o próximo do mapa.
 * Guardado só na memória: o mundo pode mudar, e a recusa vence.
 */
final class RefusedLots {

    static {
        ServerMemory.register(RefusedLots.class, RefusedLots::clearAll);
    }

    /** Quanto tempo o lote recusado fica de fora: um minuto. */
    static final int KEPT_FOR = 1_200;

    /** Um lote como a busca o conferiu: o canto, o lado da porta, os tamanhos tentados e se era o de longe da rua. */
    record Lot(int originX, int originZ, Side door, List<ColonyPos> sizes, boolean far) {
    }

    private static final Map<UUID, Map<Lot, Long>> REFUSED = new HashMap<>();

    /** Quantos lotes a rodada em curso de cada colônia já conferiu; ausente sem rodada parada no meio. */
    private static final Map<UUID, Integer> CHECKED = new HashMap<>();

    private RefusedLots() {
    }

    static void clearAll() {
        REFUSED.clear();
        CHECKED.clear();
    }

    static void forget(UUID colonyId) {
        REFUSED.remove(colonyId);
        CHECKED.remove(colonyId);
    }

    /** O prazo da passagem venceu depois de {@code checked} lotes: a rodada continua na passagem seguinte. */
    static void pause(UUID colonyId, int checked) {
        CHECKED.merge(colonyId, checked, Integer::sum);
    }

    /** A rodada acabou: a próxima busca começa outra. */
    static void endRound(UUID colonyId) {
        CHECKED.remove(colonyId);
    }

    /** Se a rodada desta colônia parou no meio: ninguém sabe ainda se há lote no mapa. */
    static boolean isPaused(UUID colonyId) {
        return CHECKED.containsKey(colonyId);
    }

    static int checkedInRound(UUID colonyId) {
        return CHECKED.getOrDefault(colonyId, 0);
    }

    static void refuse(UUID colonyId, Lot lot, long now) {
        REFUSED.computeIfAbsent(colonyId, id -> new HashMap<>()).put(lot, now + KEPT_FOR);
    }

    /** Os lotes ainda de fora nesta colônia; os vencidos saem aqui. */
    static Set<Lot> of(UUID colonyId, long now) {
        Map<Lot, Long> refused = REFUSED.get(colonyId);

        if (refused == null) {
            return Set.of();
        }

        refused.values().removeIf(until -> until <= now);

        return Set.copyOf(refused.keySet());
    }
}
