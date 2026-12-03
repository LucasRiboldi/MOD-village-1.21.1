package com.villagecolony.core.colony.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 393 (ADR-066): o centro da vila fica no lugar do sino e não muda mais — nem pela primeira medida, nem pela
 * sonda, nem por outro sino.
 */
class ColonyBellCenterTest {

    private static final ColonyPos BELL = new ColonyPos(1361, 71, 251);

    private static final VillageBounds BOX = new VillageBounds(1354, 65, 177, 1450, 90, 345);

    private final Colony colony = Colony.create(UUID.randomUUID(), new ColonyPos(1398, 70, 243));

    @Test
    void anchoringMovesTheCenterToTheBellOnce() {
        assertTrue(colony.anchorAtBell(BELL));

        assertEquals(BELL, colony.center());
        assertTrue(colony.isBellCenter());
        assertFalse(colony.anchorAtBell(new ColonyPos(1369, 71, 251)), "um segundo sino moveu o centro fixo");
        assertEquals(BELL, colony.center());
    }

    @Test
    void theFirstMeasureNoLongerMovesABellCenterToTheMiddleOfTheBox() {
        colony.anchorAtBell(BELL);

        assertTrue(colony.measure(BOX));

        assertEquals(BELL, colony.center(), "a primeira medida levou o centro do sino para o meio da caixa");
    }

    @Test
    void theProbeNeverMovesABellCenter() {
        colony.anchorAtBell(BELL);

        assertFalse(colony.observe(new ColonyPos(1370, 70, 260), 14, true, BELL));
        assertEquals(BELL, colony.center());
    }

    @Test
    void aColonyWithoutBellKeepsTheOldFirstMeasure() {
        colony.measure(BOX);

        assertFalse(colony.isBellCenter());
        assertEquals(new ColonyPos(BOX.centered().centerX(), 70, BOX.centered().centerZ()), colony.center());
    }

    @Test
    void restoringTheMarkDoesNotMoveTheCenter() {
        colony.restoreBellCenter(true);

        assertFalse(colony.anchorAtBell(BELL), "a colônia gravada como fixa aceitou outro centro");
        assertEquals(new ColonyPos(1398, 70, 243), colony.center());
    }
}
