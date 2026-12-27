package com.villagecolony.core.coordination;

import com.villagecolony.core.task.model.TaskType;

/**
 * A trava que uma tarefa precisa vencer antes de ser reservada — ADR-035 §4.
 *
 * <p>Qual tarefa tem trava é decisão pura e mora aqui; se a trava está aberta
 * depende do mundo e é respondido na borda Fabric
 * ({@code ColonyCycleRunner.canReserveTask}).
 */
public enum ReservationGate {

    /** Reserva livre. */
    NONE,

    /**
     * O raio já foi varrido inteiro sem achar o recurso; a tarefa espera o
     * descanso da varredura (F-1, {@code EmptySweeps}).
     */
    EMPTY_SWEEP,

    /** A obra só é reservada com ponto de apoio ao alcance do próximo bloco. */
    BUILD_SITE,

    /**
     * Fundir só é reservado com o cru num baú da colônia — playtest de 2026-10-08:
     * sem minério, o fundidor pegou e soltou a tarefa de lingote 191 vezes em 12 min.
     */
    SMELT_INPUT,

    /** Fabricar só é reservado com o material da receita nos baús (Regra 484). */
    CRAFT_INPUT,

    /**
     * Tosquiar só com ovelha lanuda no alcance do pastor e menos de 256 da lã pedida nos baús (Regra 621) — escolha do
     * autor, 2026-10-28 (jogo da 0.3.99: 28 tarefas de lã sem ovelha com lã, 102 lãs no baú). Também espera
     * o descanso da varredura, como {@link #EMPTY_SWEEP}.
     */
    WOOL_ON_A_SHEEP;

    public static ReservationGate of(TaskType type) {
        return switch (type) {
            case COLLECT_SURFACE_RESOURCE, COLLECT_SOIL -> EMPTY_SWEEP;
            case COLLECT_WOOL -> WOOL_ON_A_SHEEP;
            case BUILD -> BUILD_SITE;
            case SMELT_MATERIAL -> SMELT_INPUT;
            case CRAFT_WOOD_MATERIAL, CRAFT_STONE_MATERIAL, CRAFT_METAL_MATERIAL -> CRAFT_INPUT;
            default -> NONE;
        };
    }
}
