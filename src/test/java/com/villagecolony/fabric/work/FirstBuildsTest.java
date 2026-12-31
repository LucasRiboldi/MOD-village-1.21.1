package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 374 (notas do jogo da 0.4.145, J2 🅲: "as duas primeiras construções de qualquer vila é um curral grande e uma
 * fazenda grande do mod" e "acrescentar a regra de construir fazenda a cada 10 construções"): o curral grande vem
 * primeiro, a plantação grande depois, e a cada 20 moradores a vila deve mais um de cada (Regra 833).
 */
class FirstBuildsTest {

    @Test
    @DisplayName("Regras 374 e 833: curral grande primeiro, plantação grande depois, e uma plantação a cada 20 moradores")
    void thePenComesFirstThenTheFarmThenOneFarmEveryTwentyPeople() {
        assertEquals(UrgentPlans.First.PEN, UrgentPlans.firstBuild(false, 0, 0, false));
        assertEquals(UrgentPlans.First.FARM, UrgentPlans.firstBuild(true, 0, 1, false));
        assertEquals(UrgentPlans.First.NONE, UrgentPlans.firstBuild(true, 1, 20, false));
        assertEquals(UrgentPlans.First.FARM, UrgentPlans.firstBuild(true, 1, 21, false));
        assertEquals(UrgentPlans.First.NONE, UrgentPlans.firstBuild(true, 2, 40, false));
        assertEquals(UrgentPlans.First.FARM, UrgentPlans.firstBuild(true, 2, 41, false));
    }

    /**
     * Emenda de 26-11 (K2 🅱️ do jogo da 0.4.148: a plantação devida passava pela frente do adiamento da Regra 373 e as obras
     * pararam de novo): com a plantação adiada, a vila não a deve agora; e a plantação grande nasce em qualquer lote, sem
     * o alcance do fazendeiro.
     */
    @Test
    @DisplayName("Regra 374: a plantação devida respeita o adiamento, e a grande não pede o alcance do fazendeiro")
    void theOwedFarmWaitsWhilePostponedAndTheLargeFarmGoesAnywhere() {
        assertEquals(UrgentPlans.First.NONE, UrgentPlans.firstBuild(true, 0, 1, true));
        assertEquals(UrgentPlans.First.PEN, UrgentPlans.firstBuild(false, 0, 1, true));
        assertEquals(false, LotSeeking.needsTheFarmersReach(LargeFarmPlans.MODEL));
        assertEquals(true, LotSeeking.needsTheFarmersReach(
                com.villagecolony.core.type.ResourceId.vanilla("village/plains/houses/plains_small_farm_1")));
    }

    @Test
    @DisplayName("Regra 833: um curral grande a cada 20 moradores, qualquer que seja o número de obras")
    void oneLargePenForEveryTwentyPeople() {
        UUID colony = UUID.randomUUID();
        ColonyPos at = new ColonyPos(0, 64, 0);
        ResourceId house = ResourceId.vanilla("village/plains/houses/plains_small_house_1");
        List<Building> buildings = new ArrayList<>();
        for (int finished = 0; finished < 45; finished++) {
            buildings.add(new Building(UUID.randomUUID(), colony, house, at, at));
        }
        assertTrue(PenPlans.owesLargePen(buildings, 0));

        buildings.add(new Building(UUID.randomUUID(), colony, PenPlans.MODEL, at, at));
        assertFalse(PenPlans.owesLargePen(buildings, 20));
        assertTrue(PenPlans.owesLargePen(buildings, 21));

        buildings.add(new Building(UUID.randomUUID(), colony, PenPlans.MODEL, at, at));
        assertFalse(PenPlans.owesLargePen(buildings, 40));
        assertTrue(PenPlans.owesLargePen(buildings, 41));
    }

    @Test
    @DisplayName("Regra 832: só nasce com cama sobrando para todos, e no máximo dois por dia")
    void aChildNeedsASpareBedAndThereAreTwoADay() {
        assertTrue(ChildBeds.mayBeBorn(9, 10, 0));
        assertFalse(ChildBeds.mayBeBorn(10, 10, 0));
        assertTrue(ChildBeds.mayBeBorn(9, 20, 1));
        assertFalse(ChildBeds.mayBeBorn(9, 20, 2));
    }

    @Test
    void anotherLargePenMustBeFarFromEveryPenAndNearAHouse() {
        var lot = new PenPlans.Bounds(101, 0, 110, 9);
        var first = new PenPlans.Bounds(-8, 0, 0, 9);
        var second = new PenPlans.Bounds(210, 0, 220, 9);
        var nearbyHouse = new PenPlans.Bounds(120, 0, 125, 9);
        var distantHouse = new PenPlans.Bounds(121, 0, 125, 9);
        assertTrue(PenPlans.validLot(lot, List.of(first), List.of(nearbyHouse)));
        assertFalse(PenPlans.validLot(lot, List.of(first, second), List.of(nearbyHouse)));
        assertFalse(PenPlans.validLot(lot, List.of(first), List.of(distantHouse)));
        assertFalse(PenPlans.validLot(lot, List.of(first), List.of()));
    }
}
