package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * O que já se leu de cada coluna da fila do nivelamento, partilhado pelo Zelador e por quem ajuda (Regra 778): se ela pode ser
 * nivelada agora. A resposta dura até {@value #KEEP} tiques, cada coluna com o fim dela, para a fila não ser relida de uma vez.
 * A coluna que mudou e as oito em volta são esquecidas na hora. Quem fica com a coluna a confere de novo antes de mexer
 * ({@link GradeWork#walk}).
 */
final class GradeReadings {

    /** Por quanto tempo uma leitura serve, no máximo, em tiques. */
    static final int KEEP = 200;

    private record Reading(int target, int line, boolean doable, long at, long until) {
    }

    private static final Map<UUID, Map<Long, Reading>> READ = new HashMap<>();

    static {
        ServerMemory.register(GradeReadings.class, GradeReadings::clearAll);
    }

    private GradeReadings() {
    }

    /** Se a coluna pode ser nivelada agora, pela leitura guardada ou por esta. */
    static boolean doable(UUID colonyId, long now, int[] item, BooleanSupplier read) {
        Map<Long, Reading> known = READ.computeIfAbsent(colonyId, ignored -> new HashMap<>());
        long column = GradeNotes.column(item[0], item[1]);
        Reading last = known.get(column);

        if (last != null && last.target == item[2] && last.line == item[4] && now >= last.at && now < last.until) {
            return last.doable;
        }

        boolean answer = read.getAsBoolean();

        known.put(column, new Reading(item[2], item[4], answer, now, now + KEEP / 2 + spread(item[0], item[1])));

        return answer;
    }

    /** De 1 a metade de {@link #KEEP}, espalhado pelas colunas vizinhas. */
    private static int spread(int x, int z) {
        return 1 + Math.floorMod(x * 31 + z * 17, KEEP / 2);
    }

    /** A coluna mudou de altura: ela e as oito em volta são lidas de novo. */
    static void changed(int x, int z) {
        for (Map<Long, Reading> known : READ.values()) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    known.remove(GradeNotes.column(x + dx, z + dz));
                }
            }
        }
    }

    /** O plano da colônia é outro. */
    static void forget(UUID colonyId) {
        READ.remove(colonyId);
    }

    static void clearAll() {
        READ.clear();
    }
}
