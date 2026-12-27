package com.villagecolony.core.worker.service;

import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A contratação olha primeiro a profissão de que a obra depende — decisão
 * do autor, 2026-09-30. Ver {@link ProfessionDemand}.
 */
class ProfessionDemandTest {

    private static final UUID COLONY = UUID.randomUUID();

    @BeforeEach
    @AfterEach
    void forget() {
        ProfessionDemand.clearAll();
        HiringLog.clearAll();
    }

    private static Worker hired(ProfessionType profession) {
        return Worker.restore(UUID.randomUUID(), COLONY, profession);
    }

    /** Fundação completa, dezesseis adultos: há vaga para segundo mineiro e fazendeiro. */
    private static List<Worker> colonyWith(Worker candidate) {
        List<Worker> colony = new ArrayList<>(
                ProfessionAssigner.FOUNDATION_ORDER.stream()
                        .map(ProfessionDemandTest::hired).toList());
        colony.add(hired(ProfessionType.GROUNDSKEEPER)); // a vaga do Zelador já está ocupada (Regra 330)
        colony.add(candidate);
        return colony;
    }

    @Test
    void withoutDemandTheFixedOrderDecides() {
        Worker candidate = Worker.register(UUID.randomUUID(), COLONY);

        assertEquals(Optional.of(ProfessionType.MINER),
                ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16));
    }

    @Test
    void aTradeInSurplusGetsNoNewVacancy() {
        Worker candidate = Worker.register(UUID.randomUUID(), COLONY);
        ProfessionDemand.setSurplus(COLONY, List.of(ProfessionType.MINER));

        Optional<ProfessionType> vacancy = ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16);

        ProfessionDemand.setSurplus(COLONY, List.of());
        org.junit.jupiter.api.Assertions.assertTrue(vacancy.isPresent() && vacancy.get() != ProfessionType.MINER, "Regra 233: o mineiro que sobra ganhou vaga: " + vacancy);
    }

    /** Regra 491 (autor, jogo da 0.4.244): "todo arco de mina deve receber um aldeão da profissão mineiro". */
    @Test
    void everyMineArchGetsItsMinerEvenWithStoneToSpare() {
        Worker candidate = Worker.register(UUID.randomUUID(), COLONY);
        ProfessionDemand.setSurplus(COLONY, List.of(ProfessionType.MINER));
        ProfessionDemand.set(COLONY, List.of(ProfessionType.CARPENTER));
        ProfessionDemand.setFloor(COLONY, ProfessionType.MINER, 2);

        assertEquals(Optional.of(ProfessionType.MINER),
                ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16),
                "Regra 491: o segundo arco ficou sem mineiro");

        ProfessionDemand.setFloor(COLONY, ProfessionType.MINER, 1);
        assertEquals(Optional.of(ProfessionType.CARPENTER),
                ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16),
                "Regra 491: com um mineiro por arco, a obra volta a decidir");
    }

    /** Regra 626: a vaga a mais de quem vive de pedido só abre quando a fila pede mais um. */
    @Test
    void anExtraVacancyOpensOnlyWithAQueue() {
        Worker candidate = Worker.register(UUID.randomUUID(), COLONY);
        ProfessionDemand.set(COLONY, List.of(ProfessionType.MINER, ProfessionType.CARPENTER));
        ProfessionDemand.setQueue(COLONY, java.util.Set.of());

        assertEquals(Optional.of(ProfessionType.FARMER),
                ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16),
                "Regra 626: sem fila, o segundo mineiro ou carpinteiro ganhou vaga");

        ProfessionDemand.setQueue(COLONY, java.util.Set.of(ProfessionType.CARPENTER));
        assertEquals(Optional.of(ProfessionType.CARPENTER),
                ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16),
                "Regra 626: com fila, o segundo carpinteiro não ganhou vaga");

        ProfessionDemand.setQueue(COLONY, java.util.Set.of());
        ProfessionDemand.setFloor(COLONY, ProfessionType.MINER, 2);
        assertEquals(Optional.of(ProfessionType.MINER),
                ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16),
                "Regra 491: o mineiro do segundo arco não espera fila");
    }

    @Test
    void theFlockCapsTheShepherds() {
        Worker candidate = Worker.register(UUID.randomUUID(), COLONY);
        ProfessionDemand.set(COLONY, List.of(ProfessionType.SHEPHERD));
        ProfessionDemand.setCap(COLONY, ProfessionType.SHEPHERD, ProfessionDemand.shepherdsFor(31));

        Optional<ProfessionType> few = ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16);

        ProfessionDemand.setCap(COLONY, ProfessionType.SHEPHERD, ProfessionDemand.shepherdsFor(32));

        org.junit.jupiter.api.Assertions.assertTrue(few.isPresent() && few.get() != ProfessionType.SHEPHERD,
                "Regra 235: 31 animais deram um segundo pastor: " + few);
        assertEquals(Optional.of(ProfessionType.SHEPHERD), ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16),
                "Regra 235: 32 animais não deram o segundo pastor");
        assertEquals(1, ProfessionDemand.shepherdsFor(0), "Regra 235: a vila sem rebanho perdeu o pastor titular");
    }

    @Test
    void theProfessionTheWorkDependsOnComesFirst() {
        Worker candidate = Worker.register(UUID.randomUUID(), COLONY);
        ProfessionDemand.set(COLONY, List.of(ProfessionType.CARPENTER));

        assertEquals(Optional.of(ProfessionType.CARPENTER),
                ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16));
    }

    @Test
    void theLargestShortageIsServedFirst() {
        Worker candidate = Worker.register(UUID.randomUUID(), COLONY);
        ProfessionDemand.set(COLONY, List.of(ProfessionType.SMELTER, ProfessionType.CARPENTER));

        assertEquals(Optional.of(ProfessionType.SMELTER),
                ProfessionAssigner.vacancyFor(candidate, colonyWith(candidate), 16));
    }

    /**
     * Regra 298: com todas na meta, o adulto que sobra fica sem ofício, mesmo com a obra esperando um — a Regra 134
     * saiu. Só a madeira ainda leva quem está sem ofício ao machado (Regra 189).
     */
    @Test
    void theSpareAdultStaysWithoutATradeWhenEveryQuotaIsFull() {
        Worker candidate = Worker.register(UUID.randomUUID(), COLONY);
        List<Worker> colony = colonyWith(candidate);
        colony.add(hired(ProfessionType.FARMER));
        ProfessionDemand.set(COLONY, List.of(ProfessionType.CARPENTER));

        assertEquals(Optional.empty(),
                ProfessionAssigner.vacancyFor(candidate, colony, 8));

        ProfessionDemand.set(COLONY, List.of(ProfessionType.LUMBERJACK));

        assertEquals(Optional.of(ProfessionType.LUMBERJACK),
                ProfessionAssigner.vacancyFor(candidate, colony, 8));
    }

    /** Uma cabeça acima da cota é o teto: a demanda não leva todas as vagas. */
    @Test
    void demandStopsOneAboveTheQuota() {
        Worker candidate = Worker.register(UUID.randomUUID(), COLONY);
        List<Worker> colony = colonyWith(candidate);
        colony.add(hired(ProfessionType.CARPENTER));
        ProfessionDemand.set(COLONY, List.of(ProfessionType.CARPENTER));

        assertEquals(Optional.of(ProfessionType.MINER),
                ProfessionAssigner.vacancyFor(candidate, colony, 16));
    }
}
