package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.type.ColonyPos;

import java.util.List;
import java.util.UUID;

/** Monta e apaga o índice de ruas de uma colônia para o GameTest de outro pacote, que não vê o {@link SweepState}. */
public final class RoadIndexSeed {

    private RoadIndexSeed() {
    }

    /** O índice desta colônia passa a ter só estas colunas. */
    public static void seed(UUID colonyId, ColonyPos from, List<Long> columns) {
        SweepState.ROADS.put(colonyId, new ColonyRoads(colonyId, from, List.copyOf(columns)));
    }

    /** Some o índice desta colônia. */
    public static void clear(UUID colonyId) {
        SweepState.ROADS.remove(colonyId);
    }
}
