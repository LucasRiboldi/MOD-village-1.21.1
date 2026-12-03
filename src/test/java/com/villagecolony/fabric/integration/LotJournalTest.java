package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 407 (ADR-067): cada lote testado vira uma linha do diário com a busca, o ponto de partida, o canto, o tamanho, o
 * desfecho, a coluna que decidiu, o bloco dela e o detalhe; o mesmo lote com o mesmo desfecho sai uma vez por dia.
 */
class LotJournalTest {

    private static final UUID COLONY = UUID.fromString("1c3218f1-dd80-4e43-b2ee-e54ad50a02a7");

    private static LotJournal.Attempt refused(String outcome) {
        return new LotJournal.Attempt(9680, COLONY, LotJournal.Search.VILLAGE_ROADS, -189, 695, -221, 612,
                new ColonyPos(7, 9, 9), outcome, -219, 74, 611, "minecraft:grass_block", "offset 3 from street y=71");
    }

    @Test
    @DisplayName("Regra 407: a linha diz busca, partida, lote, tamanho, desfecho, coluna, bloco e detalhe")
    void theLineSaysWhereWhatAndWhy() {
        assertEquals("{\"t\":9680,\"colony\":\"1c3218f1\",\"search\":\"VILLAGE_ROADS\",\"from\":[-189,695]"
                        + ",\"lot\":[-221,612],\"size\":[7,9,9],\"outcome\":\"OFF_ROAD_LEVEL\",\"at\":[-219,74,611]"
                        + ",\"block\":\"minecraft:grass_block\",\"detail\":\"offset 3 from street y=71\"}",
                LotJournal.line(refused("OFF_ROAD_LEVEL")));
    }

    @Test
    @DisplayName("Regra 407: o mesmo lote com o mesmo desfecho sai uma vez por dia; outro desfecho ou outro dia sai")
    void theSameLotIsWrittenOncePerDay() {
        LotJournal.clearAll();

        assertTrue(LotJournal.isNew(3, refused("OFF_ROAD_LEVEL")), "a primeira tentativa não saiu");
        assertFalse(LotJournal.isNew(3, refused("OFF_ROAD_LEVEL")), "Regra 407: o mesmo lote saiu duas vezes no dia");
        assertTrue(LotJournal.isNew(3, refused("OCCUPIED")), "Regra 407: o desfecho mudou e a linha não saiu");
        assertTrue(LotJournal.isNew(4, refused("OFF_ROAD_LEVEL")), "Regra 407: no dia seguinte a linha não saiu");
    }

    @Test
    @DisplayName("Regra 408: só as últimas tentativas de cada colônia ficam para o sinalizador")
    void onlyTheRecentAttemptsStay() {
        LotJournal.clearAll();

        for (int index = 0; index < LotJournal.RECENT + 10; index++) {
            LotJournal.remember(refused("NO_GROUND"));
        }

        assertEquals(LotJournal.RECENT, LotJournal.recent(COLONY).size(), "Regra 408: a memória do sinalizador cresceu");
        assertTrue(LotJournal.recent(UUID.randomUUID()).isEmpty(), "outra colônia herdou as tentativas");
    }
}
