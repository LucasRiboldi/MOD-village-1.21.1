package com.villagecolony.core.worker.service;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SequencedSet;
import java.util.Set;
import java.util.UUID;

/**
 * As profissões de que a obra depende agora, por colônia — decisão do
 * autor, 2026-09-30.
 *
 * <p><i>"Focar primeiro na profissão que está dependente na demanda,
 * depois olha para a lista."</i> Até aqui a contratação só contava cabeças
 * ({@link ProfessionAssigner#mostNeeded}) e seguia a ordem fixa: uma vila
 * travada por tábua podia contratar um pastor, porque o pastor estava em
 * menor número.
 *
 * <p>Quem escreve é o ciclo da colônia, que é onde a falta da obra é
 * medida; quem lê é {@link ProfessionAssigner#vacancyFor}. A ordem é a de
 * urgência: a maior falta primeiro.
 */
public final class ProfessionDemand {

    static {
        ServerMemory.register(ProfessionDemand.class, ProfessionDemand::clearAll);
    }

    private static final Map<UUID, List<ProfessionType>> DEMAND = new HashMap<>();

    /** O ofício que já sobra: não ganha vaga nova enquanto sobrar (Regra 233). */
    private static final Map<UUID, List<ProfessionType>> SURPLUS = new HashMap<>();

    /** O teto de cabeças de um ofício pelo que a vila tem para ele: o pastor pelo rebanho (Regra 235). */
    private static final Map<UUID, Map<ProfessionType, Integer>> CAPS = new HashMap<>();

    /** O mínimo de cabeças que a vila pede de um ofício: um mineiro por arco de mina (Regra 491). */
    private static final Map<UUID, Map<ProfessionType, Integer>> FLOORS = new HashMap<>();

    /** Os ofícios com todos ocupados e pedido em aberto, medidos antes da contratação (Regra 626). */
    private static final Map<UUID, Set<ProfessionType>> QUEUES = new HashMap<>();

    /** Quem vive de pedido: a vaga a mais só abre com fila. Comida, rebanho, chão e obra têm conta própria. */
    public static final Set<ProfessionType> BY_QUEUE = Set.of(ProfessionType.CARPENTER, ProfessionType.MASON,
            ProfessionType.SMELTER, ProfessionType.LUMBERJACK, ProfessionType.MINER);

    /** Quantos animais da vila cada pastor pede (Regra 235, autor 2026-11-11). */
    public static final int ANIMALS_PER_SHEPHERD = 16;

    private ProfessionDemand() {
    }

    /** Quantos pastores o rebanho sustenta: 1 a cada {@value #ANIMALS_PER_SHEPHERD} animais, e nunca menos de 1 (Regra 235). */
    public static int shepherdsFor(int animals) {
        return Math.max(1, Math.max(0, animals) / ANIMALS_PER_SHEPHERD);
    }

    /** Grava o teto deste ofício nesta colônia. */
    public static synchronized void setCap(UUID colonyId, ProfessionType type, int maximum) {
        CAPS.computeIfAbsent(colonyId, ignored -> new java.util.EnumMap<>(ProfessionType.class)).put(type, maximum);
    }

    /** Se o ofício já tem as cabeças que a vila sustenta: não ganha vaga nova (Regra 235). */
    public static synchronized boolean atCap(@org.jspecify.annotations.Nullable UUID colonyId, ProfessionType type, int heads) {
        Integer maximum = colonyId == null ? null : CAPS.getOrDefault(colonyId, Map.of()).get(type);

        return maximum != null && heads >= maximum;
    }

    /** Grava o mínimo deste ofício nesta colônia. */
    public static synchronized void setFloor(UUID colonyId, ProfessionType type, int minimum) {
        FLOORS.computeIfAbsent(colonyId, ignored -> new java.util.EnumMap<>(ProfessionType.class)).put(type, minimum);
    }

    /** O primeiro ofício desta colônia com menos cabeças que o mínimo, se houver (Regra 491). */
    static synchronized java.util.Optional<ProfessionType> belowFloor(UUID colonyId, Map<ProfessionType, Integer> heads) {
        return FLOORS.getOrDefault(colonyId, Map.of()).entrySet().stream()
                .filter(floor -> heads.getOrDefault(floor.getKey(), 0) < floor.getValue())
                .map(Map.Entry::getKey).findFirst();
    }

    /** Os ofícios que sobram nesta colônia: a pedra passou do teto, e o mineiro não ganha vaga nova. */
    public static synchronized void setSurplus(UUID colonyId, List<ProfessionType> trades) {
        if (trades.isEmpty()) {
            SURPLUS.remove(colonyId);
        } else {
            SURPLUS.put(colonyId, List.copyOf(trades));
        }
    }

    public static synchronized List<ProfessionType> surplusOf(@org.jspecify.annotations.Nullable UUID colonyId) {
        return colonyId == null ? List.of() : SURPLUS.getOrDefault(colonyId, List.of());
    }

    /** Grava os ofícios com fila: todos ocupados e ainda pedido em aberto (Regra 626). */
    public static synchronized void setQueue(UUID colonyId, Set<ProfessionType> trades) {
        QUEUES.put(colonyId, Set.copyOf(trades));
    }

    /** Se a vaga a mais deste ofício ainda espera fila: o primeiro de cada ofício nunca espera (Regra 626). */
    static synchronized boolean awaitsQueue(@org.jspecify.annotations.Nullable UUID colonyId, ProfessionType type, int heads) {
        Set<ProfessionType> queued = colonyId == null ? null : QUEUES.get(colonyId);

        return queued != null && heads > 0 && BY_QUEUE.contains(type) && !queued.contains(type);
    }

    /** Substitui o que esta colônia pede, na ordem de urgência. */
    public static synchronized void set(UUID colonyId, List<ProfessionType> urgentFirst) {
        Objects.requireNonNull(colonyId, "colonyId");
        SequencedSet<ProfessionType> distinct = new LinkedHashSet<>(urgentFirst);

        if (distinct.isEmpty()) {
            DEMAND.remove(colonyId);
        } else {
            DEMAND.put(colonyId, List.copyOf(distinct));
        }
    }

    /** O que esta colônia pede agora; vazio quando nada falta à obra. */
    public static synchronized List<ProfessionType> of(UUID colonyId) {
        return colonyId == null ? List.of() : DEMAND.getOrDefault(colonyId, List.of());
    }

    public static synchronized void clearAll() {
        DEMAND.clear();
        SURPLUS.clear();
        CAPS.clear();
        FLOORS.clear();
        QUEUES.clear();
    }
}
