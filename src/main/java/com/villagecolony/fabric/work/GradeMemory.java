package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.KeptGrade;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.util.math.BlockBox;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O último plano que o Zelador recebeu, por colônia — Regra 588. A leitura seguinte ({@link GradeSurvey}) conserva o alvo
 * das colunas que não mudaram de papel e o nível das estruturas sem porta, que sai da mediana do chão em volta delas.
 * Vive só na memória: ao abrir o mundo, a primeira leitura planeja de novo.
 */
final class GradeMemory {

    /** O alvo guardado e o nível de cada estrutura. */
    record Kept(KeptGrade grade, Map<BlockBox, Integer> levels) {
    }

    private static final Map<UUID, Kept> KEPT = new HashMap<>();

    static {
        ServerMemory.register(GradeMemory.class, KEPT::clear);
    }

    private GradeMemory() {
    }

    static void keep(UUID colonyId, GradeSurvey.Survey survey) {
        KEPT.put(colonyId, survey.kept());
    }

    static @org.jspecify.annotations.Nullable Kept of(UUID colonyId) {
        return KEPT.get(colonyId);
    }

    static void forget(UUID colonyId) {
        KEPT.remove(colonyId);
    }
}
