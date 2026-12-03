package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 387 (autor 26-11, J4 🅱️ do jogo da 0.4.145 e K7 🅱️ do jogo da 0.4.148: "o lenhador pede uma casa na borda da
 * vila quando a árvore fica a mais de 30 blocos"): com a árvore dele a mais de {@link LumberjackHomePlans#FAR} blocos
 * da cama, a vila deve uma casa no ponto da borda mais perto dessa árvore, se não houver casa a até
 * {@link LumberjackHomePlans#RADIUS} blocos dali.
 */
class LumberjackHomeTest {

    private static final UUID COLONY = UUID.randomUUID();

    private static final ResourceId HOUSE = ResourceId.vanilla("village/plains/houses/plains_small_house_1");

    private static final VillageBounds BOX = new VillageBounds(0, 60, 0, 100, 80, 100);

    private static Building house(int x, int z) {
        return new Building(UUID.randomUUID(), COLONY, HOUSE, new ColonyPos(x, 64, z), new ColonyPos(x + 6, 70, z + 6),
                true);
    }

    @Test
    @DisplayName("Regra 387: a borda mais perto da árvore, fora ou dentro da caixa")
    void theEdgeFacesTheTree() {
        assertEquals(new ColonyPos(100, 64, 40), LumberjackHomePlans.edgeToward(BOX, 64, 150, 40),
                "a árvore a leste da caixa deu outra borda");
        assertEquals(new ColonyPos(0, 64, 0), LumberjackHomePlans.edgeToward(BOX, 64, -20, -30),
                "a árvore no canto de fora deu outro ponto");
        assertEquals(new ColonyPos(50, 64, 100), LumberjackHomePlans.edgeToward(BOX, 64, 50, 92),
                "a árvore dentro da caixa, perto do lado sul, não deu esse lado");
    }

    @Test
    @DisplayName("Regra 387: árvore longe da cama e borda sem casa pedem a casa do lenhador")
    void aFarTreeOwesTheLumberjacksHouse() {
        Optional<ColonyPos> edge = Optional.of(new ColonyPos(100, 64, 40));

        assertFalse(LumberjackHomePlans.isOwed(Optional.empty(), List.of()), "sem árvore longe, a casa foi pedida");
        assertTrue(LumberjackHomePlans.isOwed(edge, List.of(house(10, 10))),
                "Regra 387: a casa a 84 blocos da borda contou como a casa do lenhador");
        assertFalse(LumberjackHomePlans.isOwed(edge, List.of(house(85, 35))),
                "a casa a 9 blocos da borda não bastou");
    }

    @Test
    @DisplayName("Regra 387: só a árvore a mais de 30 blocos da cama conta")
    void onlyATreeFarFromTheBedCounts() {
        assertFalse(LumberjackHomePlans.isFar(new ColonyPos(0, 64, 0), new ColonyPos(30, 70, 0)),
                "a árvore a 30 blocos contou como longe");
        assertTrue(LumberjackHomePlans.isFar(new ColonyPos(0, 64, 0), new ColonyPos(25, 70, 25)),
                "Regra 387: a árvore a 35 blocos não contou como longe");
    }

    @Test
    @DisplayName("Regra 387: a linha VC_LUMBER_HOME diz árvore, distância, borda e desfecho, e só sai quando muda")
    void theLineSaysWhyAndIsWrittenOnlyWhenItChanges() {
        java.util.UUID colony = java.util.UUID.randomUUID();
        String searching = LumberjackHomePlans.line(new ColonyPos(150, 70, 40), 42,
                Optional.of(new ColonyPos(100, 64, 40)), "SEARCHING");

        assertEquals("tree=150, 70, 40 bed_distance=42 edge=100, 64, 40 outcome=SEARCHING", searching);
        assertTrue(LumberjackHomePlans.isNew(colony, searching), "a primeira linha não saiu");
        assertFalse(LumberjackHomePlans.isNew(colony, searching), "Regra 387: a mesma linha saiu de novo");
        assertTrue(LumberjackHomePlans.isNew(colony, searching.replace("SEARCHING", "NO_LOT")),
                "Regra 387: o desfecho mudou e a linha não saiu");
    }
}
