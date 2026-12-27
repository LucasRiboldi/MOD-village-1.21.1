package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.KeptGrade;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.util.math.BlockBox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * O último plano que o Zelador recebeu, por colônia — Regra 588. A leitura seguinte ({@link GradeSurvey}) conserva o alvo
 * das colunas que não mudaram de papel e o nível de cada estrutura (Regras 588 e 650).
 * Vive só na memória: ao abrir o mundo, a primeira leitura planeja de novo.
 */
final class GradeMemory {

    /** O alvo guardado, o nível de cada estrutura e as entradas que o plano achou (Regra 653). */
    record Kept(KeptGrade grade, Levels levels, List<DoorFronts.Entrance> doors) {
    }

    /**
     * O nível de cada estrutura, decidido uma vez: ele não acompanha o chão em volta.
     *
     * @param grounds o da estrutura sem porta, a mediana do chão da faixa dela (Regra 588)
     * @param entries o da estrutura com porta, a entrada mais baixa dela quando ficou pronta (Regra 650)
     */
    record Levels(Map<BlockBox, Integer> grounds, Map<BlockBox, Integer> entries) {

        /** Uma cópia para a leitura seguinte, vazia na primeira. */
        static Levels after(@org.jspecify.annotations.Nullable Kept last) {
            return last == null ? new Levels(new HashMap<>(), new HashMap<>())
                    : new Levels(new HashMap<>(last.levels().grounds()), new HashMap<>(last.levels().entries()));
        }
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

    /** As entradas do último plano, ou nulo sem plano nenhum: a crônica confere as mesmas portas (Regra 653). */
    static @org.jspecify.annotations.Nullable List<DoorFronts.Entrance> doorsOf(UUID colonyId) {
        Kept kept = KEPT.get(colonyId);

        return kept == null ? null : kept.doors();
    }

    static void forget(UUID colonyId) {
        KEPT.remove(colonyId);
    }
}
