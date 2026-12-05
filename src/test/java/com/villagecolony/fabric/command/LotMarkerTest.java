package com.villagecolony.fabric.command;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.LotJournal;
import com.villagecolony.fabric.integration.LotRefusals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 408 (ADR-067): o sinalizador dá a cada motivo de recusa uma cor própria com nome na legenda, liga só para quem
 * pediu e mostra só as tentativas mais novas.
 */
class LotMarkerTest {

    @Test
    @DisplayName("Regra 408: cada motivo de recusa e o aceito têm cor própria, com nome na legenda")
    void everyOutcomeHasItsOwnColorAndLegend() {
        Set<String> colors = new HashSet<>();
        List<String> outcomes = new ArrayList<>();
        for (LotRefusals.Reason reason : LotRefusals.Reason.values()) {
            outcomes.add(reason.name());
        }
        outcomes.add(LotJournal.ACCEPTED);

        for (String outcome : outcomes) {
            assertTrue(LotMarker.COLORS.containsKey(outcome), "Regra 408: " + outcome + " sem cor");
            assertNotNull(LotMarker.COLOR_NAMES.get(outcome), "Regra 408: " + outcome + " sem nome na legenda");
            assertTrue(LotCommand.LEGEND.contains(outcome), "Regra 408: " + outcome + " fora da legenda do chat");
            colors.add(LotMarker.colorOf(outcome).toString());
        }

        assertEquals(outcomes.size(), colors.size(), "Regra 408: dois desfechos com a mesma cor");
    }

    @Test
    @DisplayName("Regra 408: o sinalizador liga só para quem pediu")
    void theMarkerIsPerPlayer() {
        UUID one = UUID.randomUUID();
        UUID other = UUID.randomUUID();

        assertTrue(LotMarker.set(one, true));
        assertFalse(LotMarker.isOn(other), "Regra 408: o sinalizador ligou para outro jogador");
        assertFalse(LotMarker.set(one, false), "o sinalizador não desligou");
    }

    @Test
    void repeatedRefusalsShareOneMarkerAndOldAttemptsExpire() {
        UUID colony = UUID.randomUUID();
        ColonyPos size = new ColonyPos(7, 9, 7);
        LotJournal.Search search = LotJournal.Search.VILLAGE_RINGS;
        var old = new LotJournal.Attempt(2, colony, search, 0, 0, 0, 0, size, "OCCUPIED", 8, 70, 0, "", "");
        var repeat = new LotJournal.Attempt(500, colony, search, 0, 0, 0, 0, size, "ROAD", 9, 70, 0, "", "");
        var latest = new LotJournal.Attempt(501, colony, search, 0, 0, 0, 0, size, "OCCUPIED", 9, 70, 0, "", "");

        assertEquals(List.of(latest), LotMarker.shown(List.of(old, repeat, latest), 501));
        assertTrue(LotMarker.shown(List.of(old, repeat, latest), 1000).isEmpty());
    }

    @Test
    @DisplayName("Regra 408: só as tentativas mais novas aparecem, e a última é a mais nova")
    void onlyTheNewestAttemptsAreShown() {
        List<LotJournal.Attempt> recent = new ArrayList<>();
        for (int index = 0; index < LotMarker.SHOWN + 20; index++) {
            recent.add(new LotJournal.Attempt(index, UUID.randomUUID(), LotJournal.Search.VILLAGE_RINGS, 0, 0, index,
                    0, new ColonyPos(7, 9, 7), "OCCUPIED", index, 70, 0, "minecraft:stone", ""));
        }

        List<LotJournal.Attempt> shown = LotMarker.shown(recent, LotMarker.SHOWN + 19);
        assertEquals(LotMarker.SHOWN, shown.size(), "Regra 408: apareceram tentativas demais");
        assertEquals(LotMarker.SHOWN + 19, shown.getLast().tick(), "a última mostrada não é a mais nova");
    }
}
