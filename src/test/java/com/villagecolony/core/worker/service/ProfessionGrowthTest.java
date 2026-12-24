package com.villagecolony.core.worker.service;

import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfessionGrowthTest {

    private static final UUID COLONY = UUID.randomUUID();

    private WorkerService workers;

    @BeforeEach
    void setUp() {
        workers = new WorkerService();
    }

    @Test
    void eightAdultsReceiveFoundationThenTheFirstGrowthRole() {
        addWorkers(8);

        assertEquals(8, assign(8));
        java.util.List<ProfessionType> assigned = assignedInOrder();
        // Com oito adultos o pastor espera: o oitavo é o Zelador da primeira leva (Regra 439).
        java.util.List<ProfessionType> foundation = ProfessionAssigner.FOUNDATION_ORDER.stream()
                .filter(type -> type != ProfessionType.SHEPHERD).toList();
        assertEquals(foundation, assigned.subList(0, foundation.size()));
        assertEquals(ProfessionType.FARMER, assigned.get(foundation.size()));
        assertEquals(ProfessionType.GROUNDSKEEPER, assigned.get(foundation.size() + 1));
    }

    /**
     * O carpinteiro é titular da fundação desde 2026-09-30; o agricultor
     * continua vaga real de crescimento.
     */
    @Test
    void theCarpenterIsFoundationAndTheFarmerRemainsGrowth() {
        addWorkers(13);

        assign(13);

        assertTrue(ProfessionAssigner.PRODUCER_ORDER.contains(ProfessionType.CARPENTER));
        assertTrue(ProfessionAssigner.PRODUCER_ORDER.contains(ProfessionType.FARMER));
        assertTrue(ProfessionAssigner.FOUNDATION_ORDER.contains(ProfessionType.CARPENTER));
        assertFalse(ProfessionAssigner.FOUNDATION_ORDER.contains(ProfessionType.FARMER));
        assertTrue(count(ProfessionType.CARPENTER) >= 1,
                "o carpinteiro foi removido do crescimento");
        assertTrue(count(ProfessionType.FARMER) >= 1,
                "o agricultor foi removido do crescimento");
    }

    @Test
    void populationFifteenKeepsTheFoundationAndSixteenAddsTheSecondMiner() {
        addWorkers(16);

        assign(15);
        assertEquals(9, employedCount()); // as oito da primeira leva e o Zelador (Regra 330)

        assertEquals(1, assign(16));
        assertEquals(2, count(ProfessionType.MINER));
        assertEquals(1, count(ProfessionType.LUMBERJACK));
    }

    /** Regra 273: mesmo com a política antiga salva no mundo (sem teto), a vila não contrata o segundo construtor. */
    @Test
    void aSavedPolicyWithoutLimitStillHiresOneBuilder() {
        java.util.EnumMap<ProfessionType, com.villagecolony.core.worker.model.ProfessionPolicy> old =
                new java.util.EnumMap<>(ProfessionType.class);

        for (ProfessionType type : ProfessionType.values()) {
            old.put(type, com.villagecolony.core.worker.model.ProfessionPolicy.defaults());
        }

        com.villagecolony.core.worker.model.ProfessionPolicySet saved = new com.villagecolony.core.worker.model.ProfessionPolicySet(
                old, com.villagecolony.core.worker.model.ProfessionPolicySet.defaults().hiringOrder());

        assertTrue(HiringQuota.atMaximum(ProfessionType.BUILDER, java.util.Map.of(ProfessionType.BUILDER, 1), saved, 39),
                "Regra 273: com a política antiga, o segundo construtor ainda cabia");
    }

    @Test
    void adultTwentyThreeSkipsTheBuilderAndAddsAThirdMiner() {
        addWorkers(23);

        assign(22);
        assertEquals(16, employedCount()); // com o Zelador (Regra 330)
        assertEquals(1, count(ProfessionType.BUILDER));

        // Uma obra aberta por vila, um construtor (Regra 273): a vaga vai ao próximo da fila.
        assertEquals(1, assign(23));
        assertEquals(1, count(ProfessionType.BUILDER));
        assertEquals(3, count(ProfessionType.MINER));
    }

    @Test
    void populationThirtyHasOneBuilderAndAdultThirtyOneAddsThirdLumberjack() {
        addWorkers(31);

        assign(30);
        assertEquals(17, employedCount()); // com o Zelador (Regra 330)
        assertEquals(2, count(ProfessionType.SHEPHERD));
        assertEquals(1, count(ProfessionType.BUILDER));
        assertEquals(3, count(ProfessionType.MINER));

        assertEquals(1, assign(31));
        assertEquals(3, count(ProfessionType.LUMBERJACK));
    }

    /** Regra 620: a partir de 40 moradores a vila contrata o segundo construtor, e nunca o terceiro. */
    @Test
    void fortyAdultsHaveASecondBuilder() {
        addWorkers(90);

        assign(39);
        assertEquals(1, count(ProfessionType.BUILDER), "Regra 620: com 39 adultos basta um construtor");

        assign(40);
        assertEquals(2, count(ProfessionType.BUILDER), "Regra 620: com 40 adultos cabe o segundo construtor");

        assign(90);
        assertEquals(2, count(ProfessionType.BUILDER), "Regra 620: a obra é uma só, e o terceiro não teria o que fazer");
    }

    @Test
    void adultThirtyTwoAddsThirdMason() {
        addWorkers(32);

        assign(30);
        assign(31);
        assign(32);

        assertEquals(3, count(ProfessionType.LUMBERJACK));
        assertEquals(3, count(ProfessionType.MASON));
    }

    @Test
    void existingProfessionIsNeverRemovedWhenPopulationFalls() {
        addWorkers(31);
        assign(31);

        assertTrue(VacancyEnforcer.enforceVacancies(workers, COLONY).isEmpty());
        assertEquals(3, count(ProfessionType.MINER));
    }

    @Test
    void existingShepherdCountsTowardTheShepherdQuota() {
        Worker shepherd = workers.register(UUID.randomUUID(), COLONY);
        shepherd.assign(ProfessionType.SHEPHERD);
        addWorkers(15);

        assertEquals(8, assign(15)); // as outras sete e o Zelador (Regra 330)
        assertEquals(1, count(ProfessionType.SHEPHERD));
    }

    private void addWorkers(int count) {
        for (int i = 0; i < count; i++) {
            workers.register(UUID.randomUUID(), COLONY);
        }
    }

    private int assign(int adults) {
        Set<UUID> employable = new HashSet<>();
        for (Worker worker : workers.ofColony(COLONY)) {
            employable.add(worker.villagerId());
        }
        return ProfessionAssigner.assignMissing(workers, COLONY, employable, adults);
    }

    private int count(ProfessionType type) {
        return (int) workers.ofColony(COLONY).stream()
                .filter(worker -> worker.profession().filter(type::equals).isPresent())
                .count();
    }

    private int employedCount() {
        return (int) workers.ofColony(COLONY).stream().filter(Worker::hasProfession).count();
    }

    private java.util.List<ProfessionType> assignedInOrder() {
        return workers.ofColony(COLONY).stream()
                .map(worker -> worker.profession().orElseThrow())
                .toList();
    }
}
