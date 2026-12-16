package com.villagecolony.core.construction.service;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A mina principal e a do acampamento: no máximo duas por colônia, cada uma com a identidade dela (ADR-007 §8). */
class TwoMinesTest {

    private final MineRegistry registry = new MineRegistry();
    private final UUID colony = UUID.randomUUID();

    private static MineShaft shaft(int x) {
        return MineShaft.from(new ColonyPos(x, 64, 0), Side.EAST);
    }

    private static Mine.Camp camp(int x) {
        return new Mine.Camp(UUID.randomUUID(), new ColonyPos(x, 64, 50), Side.SOUTH);
    }

    @Test
    void theCampOpensTheSecondMineAndNoThird() {
        assertEquals(Optional.empty(), registry.openCamp(colony, camp(0)), "sem mina principal não há acampamento");

        Mine main = registry.open(colony, shaft(0));
        Mine.Camp place = camp(80);
        Mine second = registry.openCamp(colony, place).orElseThrow();

        assertEquals(place.buildingId(), second.id());
        assertEquals(Optional.of(place), second.camp());
        assertEquals(place.mouth(), second.entry());
        assertEquals(List.of(main, second), registry.inColony(colony));
        assertEquals(Optional.empty(), registry.openCamp(colony, camp(160)));
        assertEquals(2, registry.count());
    }

    @Test
    void aMineIsFoundByItsOwnId() {
        Mine main = registry.open(colony, shaft(0));
        Mine second = registry.openCamp(colony, camp(80)).orElseThrow();

        assertSame(main, registry.byId(main.id()).orElseThrow());
        assertSame(second, registry.byId(second.id()).orElseThrow());
        assertTrue(registry.byId(UUID.randomUUID()).isEmpty());
        assertEquals(List.of(main, second), List.copyOf(registry.all()));
    }

    @Test
    void anotherFrontKeepsTheIdentityThePlaceAndTheArch() {
        Mine main = registry.open(colony, shaft(0));
        Mine second = registry.openCamp(colony, camp(80)).orElseThrow();
        second.archIsUp();

        Mine moved = registry.replace(second, shaft(90));

        assertEquals(second.id(), moved.id());
        assertEquals(second.camp(), moved.camp());
        assertEquals(shaft(90), moved.shaft());
        assertTrue(moved.archRaised(), "o arco do acampamento já está de pé");
        assertEquals(List.of(main, moved), registry.inColony(colony));

        Mine front = registry.replace(main, shaft(7));
        assertFalse(front.archRaised());
        assertEquals(List.of(front, moved), registry.inColony(colony));
        assertThrows(IllegalArgumentException.class, () -> registry.replace(main, shaft(8)), "a mina trocada saiu do registro");
        assertThrows(IllegalArgumentException.class,
                () -> registry.replace(Mine.open(UUID.randomUUID(), shaft(0)), shaft(8)));
    }

    @Test
    void aSavedMineTakesTheSamePlaceAndNeverMakesAThird() {
        registry.open(colony, shaft(0));
        Mine second = registry.openCamp(colony, camp(80)).orElseThrow();
        Mine saved = Mine.restore(colony, second.id(), second.camp().orElseThrow(), shaft(80), new int[] {5});

        registry.restore(saved);
        assertSame(saved, registry.inColony(colony).get(1));

        registry.restore(Mine.restore(colony, UUID.randomUUID(), camp(200), shaft(200), new int[] {0}));
        assertEquals(2, registry.count());
    }

    @Test
    void aMergeFillsOnlyTheFreePlace() {
        UUID other = UUID.randomUUID();
        Mine main = registry.open(colony, shaft(0));
        Mine theirs = registry.open(other, shaft(300));
        registry.openCamp(other, camp(380));

        assertFalse(registry.absorb(colony, colony));
        assertFalse(registry.absorb(UUID.randomUUID(), colony), "a colônia sem mina não traz nada");
        assertTrue(registry.absorb(other, colony));
        assertEquals(List.of(main, theirs), registry.inColony(colony));
        assertEquals(colony, theirs.colonyId());

        UUID third = UUID.randomUUID();
        registry.open(third, shaft(600));
        assertFalse(registry.absorb(third, colony), "sem vaga, nenhuma mina foi herdada");
        assertEquals(2, registry.count());
    }

    @Test
    void clearingForgetsEveryColony() {
        registry.open(colony, shaft(0));
        registry.open(UUID.randomUUID(), shaft(300));
        registry.clear();

        assertEquals(0, registry.count());
        assertTrue(registry.all().isEmpty());
    }
}
