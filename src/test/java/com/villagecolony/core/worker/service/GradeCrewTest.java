package com.villagecolony.core.worker.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ADR-063 §3: o atraso parado abre a segunda vaga de Zelador. */
class GradeCrewTest {

    @AfterEach
    void forget() {
        GradeCrew.clearAll();
    }

    @Test
    void onlyAStallOfThreeDaysCounts() {
        assertFalse(GradeCrew.stalled(List.of(500, 510, 505)), "três dias não bastam para comparar com três atrás");
        assertFalse(GradeCrew.stalled(List.of(500, 480, 470, 490)), "o atraso caiu desde três dias atrás");
        assertTrue(GradeCrew.stalled(List.of(500, 510, 505, 520)), "o atraso não caiu em três dias");
        assertFalse(GradeCrew.stalled(List.of(0, 0, 0, 0)), "sem nada a mexer não há atraso");
    }

    @Test
    void aStalledVillageGetsASecondKeeperAndLosesItWhenTheGroundIsDone() {
        UUID colony = UUID.randomUUID();

        assertEquals(1, GradeCrew.keepers(colony));
        for (int pending : new int[] {900, 950, 940, 960}) {
            GradeCrew.endOfDay(colony, pending);
        }
        assertEquals(2, GradeCrew.keepers(colony), "o atraso parado não abriu a segunda vaga");
        GradeCrew.endOfDay(colony, 0);
        assertEquals(1, GradeCrew.keepers(colony), "com o chão pronto, a segunda vaga ficou");
        assertEquals(1, GradeCrew.keepers(null));
    }

    /** Regra 451: com mais de 20 construções prontas, a vila tem dois Zeladores, mesmo com o chão em dia. */
    @Test
    void aLargeVillageHasTwoKeepers() {
        UUID colony = UUID.randomUUID();

        GradeCrew.measure(colony, GradeCrew.LARGE_VILLAGE);
        assertEquals(1, GradeCrew.keepers(colony), "20 construções ainda não é vila grande");
        GradeCrew.measure(colony, GradeCrew.LARGE_VILLAGE + 1);
        GradeCrew.endOfDay(colony, 0);
        assertEquals(2, GradeCrew.keepers(colony), "a vila grande ficou com um Zelador");
    }

    /** Regra 768: a rua por arrumar abre a segunda e a terceira vaga, com um adulto a mais sem ofício. */
    @Test
    void aLongStreetQueueOpensMoreVacancies() {
        UUID colony = UUID.randomUUID();
        int perKeeper = GradeCrew.STREET_PER_KEEPER;

        GradeCrew.measureStreet(colony, perKeeper - 1);
        assertFalse(GradeCrew.hasVacancy(colony, 1, 9), "pouca rua por arrumar abriu a segunda vaga");
        GradeCrew.measureStreet(colony, perKeeper);
        assertTrue(GradeCrew.hasVacancy(colony, 1, 2), "Regra 768: a rua por arrumar não abriu a segunda vaga");
        assertFalse(GradeCrew.hasVacancy(colony, 2, 9), "a segunda vaga virou terceira com rua para dois");
        GradeCrew.measureStreet(colony, perKeeper * 9);
        assertTrue(GradeCrew.hasVacancy(colony, 2, 2), "Regra 768: a fila grande não abriu a terceira vaga");
        assertFalse(GradeCrew.hasVacancy(colony, GradeCrew.MAX_KEEPERS, 9), "passou do teto de Zeladores");
    }

    /** Regra 768: a vaga da fila deixa sempre um adulto sem ofício; as outras vagas de Zelador, não. */
    @Test
    void theStreetQueueLeavesOneAdultFree() {
        UUID colony = UUID.randomUUID();

        assertTrue(GradeCrew.hasVacancy(colony, 0, 1), "Regra 439: o primeiro Zelador esperou");
        GradeCrew.measureStreet(colony, GradeCrew.STREET_PER_KEEPER);
        assertFalse(GradeCrew.hasVacancy(colony, 1, 1), "Regra 768: a fila levou o último adulto sem ofício");
        GradeCrew.measure(colony, GradeCrew.LARGE_VILLAGE + 1);
        assertTrue(GradeCrew.hasVacancy(colony, 1, 1), "Regra 451: a vila grande esperou um adulto a mais");
        assertFalse(GradeCrew.hasVacancy(colony, 0, 0), "vaga sem ninguém para ocupar");
        assertFalse(GradeCrew.hasVacancy(null, 1, 5), "sem colônia há uma vaga só");
    }
}
