package com.villagecolony.core.worker.service;

import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 396: oito adultos aptos dão os oito ofícios, e a falta sem candidato aparece no log quando muda. */
class HiringGapsTest {

    @Test
    void nineAbleAdultsGetEveryTradeOfTheFirstBatch() {
        WorkerService workers = new WorkerService();
        UUID colony = UUID.randomUUID();
        Set<UUID> able = new HashSet<>();

        // Oito ofícios e o Zelador da primeira leva (Regra 439).
        for (int i = 0; i <= ProfessionAssigner.GROWTH_ORDER.size(); i++) {
            UUID id = UUID.randomUUID();
            workers.register(id, colony);
            able.add(id);
        }

        ProfessionAssigner.assignMissing(workers, colony, able, able.size(), id -> true);

        assertEquals(List.of(), HiringGaps.missing(workers.ofColony(colony), ProfessionAssigner.GROWTH_ORDER),
                "o primeiro lote ficou sem algum ofício");
    }

    @Test
    void missingTradesFollowTheOrder() {
        UUID colony = UUID.randomUUID();
        List<Worker> workers = List.of(
                Worker.restore(UUID.randomUUID(), colony, ProfessionType.MINER),
                Worker.restore(UUID.randomUUID(), colony, ProfessionType.SHEPHERD));

        assertEquals(List.of(ProfessionType.LUMBERJACK, ProfessionType.MASON, ProfessionType.SMELTER,
                        ProfessionType.CARPENTER, ProfessionType.FARMER, ProfessionType.BUILDER),
                HiringGaps.missing(workers, ProfessionAssigner.GROWTH_ORDER));
    }

    @Test
    void theLineComesOnlyWhenTheGapChanges() {
        UUID colony = UUID.randomUUID();

        assertFalse(HiringGaps.changed(colony, List.of()), "sem falta e sem histórico não há o que dizer");
        assertTrue(HiringGaps.changed(colony, List.of(ProfessionType.FARMER)), "a falta nova não saiu");
        assertFalse(HiringGaps.changed(colony, List.of(ProfessionType.FARMER)), "a mesma falta saiu de novo");
        assertTrue(HiringGaps.changed(colony, List.of()), "a falta resolvida não saiu");
    }

    /** Regra 401: a contratação diz quem ganhou ofício e qual, e não só quantos. */
    @Test
    void theHiredAreThoseWhoGotATradeSinceTheSnapshot() {
        UUID colony = UUID.randomUUID();
        UUID miner = UUID.randomUUID();
        UUID nobody = UUID.randomUUID();
        UUID farmer = UUID.randomUUID();
        Map<UUID, Optional<ProfessionType>> before = HiringGaps.snapshot(List.of(
                Worker.restore(miner, colony, ProfessionType.MINER), Worker.restore(nobody, colony, null),
                Worker.restore(farmer, colony, null)));
        List<Worker> after = List.of(Worker.restore(miner, colony, ProfessionType.MINER), Worker.restore(nobody, colony, null),
                Worker.restore(farmer, colony, ProfessionType.FARMER));

        assertEquals(Map.of(farmer, ProfessionType.FARMER), HiringGaps.hired(before, after));
    }
}
