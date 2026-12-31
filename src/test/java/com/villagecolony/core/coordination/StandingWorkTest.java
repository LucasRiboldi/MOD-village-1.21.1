package com.villagecolony.core.coordination;

import com.villagecolony.core.resource.model.ResourceTally;
import com.villagecolony.core.type.ResourceType;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Toda profissão trabalha sem depender da obra — decisão do autor,
 * 2026-09-26: "todas profissões têm que trabalhar independente do pedido da
 * obra; eles só dão prioridade ao bloco solicitado pela obra".
 */
class StandingWorkTest {

    private static final ResourceTally OWNED = ResourceTally.of(Map.of(
            ResourceType.WHITE_WOOL, 58, ResourceType.WHEAT, 9));

    /** Regra 822: sem cama pedida, o pastor tosquia até a reserva de lã, e o que cabe no baú não a aumenta. */
    @Test
    void theShepherdStopsShearingAtTheWoolReserve() {
        Map<ResourceType, Integer> goals = StandingWork.widen(
                Map.of(ResourceType.OAK_LOG, 100), OWNED, new StandingWork.Rooms(64, 0));
        Map<ResourceType, Integer> full = StandingWork.widen(
                Map.of(), ResourceTally.of(Map.of(ResourceType.WHITE_WOOL, 195)), new StandingWork.Rooms(64, 0));

        assertEquals(StandingWork.WOOL_RESERVE, goals.get(ResourceType.WHITE_WOOL));
        assertEquals(StandingWork.WOOL_RESERVE, full.get(ResourceType.WHITE_WOOL), "Regra 822: 195 lãs e o pedido subiu junto");
        assertEquals(100, goals.get(ResourceType.OAK_LOG), "as outras metas ficam como estavam");
    }

    /** O baú com pouco lugar limita o pedido. */
    @Test
    void theWoolOrderNeverPassesTheRoomLeft() {
        Map<ResourceType, Integer> goals = StandingWork.widen(
                Map.of(), ResourceTally.of(Map.of(ResourceType.WHITE_WOOL, 10)), new StandingWork.Rooms(5, 0));

        assertEquals(15, goals.get(ResourceType.WHITE_WOOL));
    }

    /** O pedido da obra continua valendo quando é maior. */
    @Test
    void aBiggerWorkRequestStillWins() {
        Map<ResourceType, Integer> goals = StandingWork.widen(
                Map.of(ResourceType.WHITE_WOOL, 500, ResourceType.WHEAT, 64), OWNED,
                new StandingWork.Rooms(10, 10));

        assertEquals(500, goals.get(ResourceType.WHITE_WOOL));
        assertEquals(64, goals.get(ResourceType.WHEAT), "piso da despensa maior que guardado + espaço");
    }

    /** O fazendeiro colhe enquanto couber no baú dele, além do piso da despensa. */
    @Test
    void theFarmerKeepsHarvestingWhileItsChestHasRoom() {
        Map<ResourceType, Integer> goals = StandingWork.widen(
                Map.of(ResourceType.WHEAT, 64), OWNED, new StandingWork.Rooms(0, 200));

        assertEquals(9 + 200, goals.get(ResourceType.WHEAT));
    }

    /** Sem baú (espaço zero), nada muda: a meta não cresce para quem não tem onde guardar. */
    @Test
    void noRoomChangesNothing() {
        Map<ResourceType, Integer> before = Map.of(ResourceType.WHEAT, 64);

        Map<ResourceType, Integer> goals = StandingWork.widen(before, OWNED, new StandingWork.Rooms(0, 0));

        assertEquals(64, goals.get(ResourceType.WHEAT));
        assertFalse(goals.containsKey(ResourceType.WHITE_WOOL));
    }

    /** O fundidor guarda areia sem pedido (regra do autor, 2026-10-11); a obra maior continua mandando. */
    @Test
    void theSmelterKeepsASandReserve() {
        Map<ResourceType, Integer> idle = StandingWork.widen(Map.of(), OWNED, new StandingWork.Rooms(0, 0));
        Map<ResourceType, Integer> forWork = StandingWork.widen(
                Map.of(ResourceType.SAND, 40), OWNED, new StandingWork.Rooms(0, 0));

        assertEquals(StandingWork.SAND_RESERVE, idle.get(ResourceType.SAND));
        assertEquals(40, forWork.get(ResourceType.SAND));
    }
}
