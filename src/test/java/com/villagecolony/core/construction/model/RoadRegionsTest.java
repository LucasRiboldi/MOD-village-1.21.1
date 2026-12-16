package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 319 (ADR-057, modo 2): quadrados de 16 × 16 com impressão digital; só o sujo se refaz, o limpo entra fixo. */
class RoadRegionsTest {

    private static final int Y = 64;

    private static final PathTerrain FLAT = new PathTerrain() {
        @Override
        public OptionalInt groundY(int x, int z, int nearY) {
            return OptionalInt.of(Y);
        }

        @Override
        public boolean blocked(int x, int z) {
            return false;
        }
    };

    private static ColonyPos at(int x, int z) {
        return new ColonyPos(x, Y, z);
    }

    /** Uma rua de x 0 a 40 em z 8: passa por três quadrados (0, 1 e 2 em x). */
    private static Set<ColonyPos> street() {
        Set<ColonyPos> cells = new HashSet<>();

        for (int x = 0; x <= 40; x++) {
            cells.add(at(x, 8));
        }

        return cells;
    }

    @Test
    void theFingerprintDoesNotDependOnOrderAndOnlyTheChangedSquareIsDirty() {
        Set<ColonyPos> street = street();
        Map<Long, Integer> before = RoadRegions.fingerprints(street, Set.of(), Set.of(), FLAT);
        Map<Long, Integer> again = RoadRegions.fingerprints(List.copyOf(street).reversed(), Set.of(), Set.of(), FLAT);
        Set<ColonyPos> bumped = new HashSet<>(street);

        bumped.add(at(35, 9));

        Map<Long, Integer> now = RoadRegions.fingerprints(bumped, Set.of(), Set.of(), FLAT);

        assertEquals(before, again);
        assertEquals(Set.of(RoadRegions.regionOf(35, 9)), RoadRegions.dirty(before, now, Set.of()));
    }

    @Test
    void aChangedGroundHeightMakesTheSquareDirty() {
        Set<ColonyPos> street = street();
        PathTerrain levelled = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return OptionalInt.of(x == 3 ? Y - 1 : Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };

        Map<Long, Integer> before = RoadRegions.fingerprints(street, Set.of(), Set.of(), FLAT);
        Map<Long, Integer> now = RoadRegions.fingerprints(street, Set.of(), Set.of(), levelled);

        assertEquals(Set.of(RoadRegions.regionOf(3, 8)), RoadRegions.dirty(before, now, Set.of()));
    }

    @Test
    void aMarkedSquareIsDirtyEvenWithTheSameFingerprint() {
        Map<Long, Integer> prints = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);
        long marked = RoadRegions.regionOf(20, 8);

        assertEquals(Set.of(marked), RoadRegions.dirty(prints, prints, Set.of(marked)));
    }

    @Test
    void aSquareIsRebuiltOnlyWhenItStaysChangedForTwoReads() {
        RoadRegions.Memory memory = new RoadRegions.Memory();
        long square = RoadRegions.regionOf(35, 8);
        Map<Long, Integer> first = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);
        Set<ColonyPos> bumped = new HashSet<>(street());

        bumped.add(at(35, 9));

        Map<Long, Integer> changed = RoadRegions.fingerprints(bumped, Set.of(), Set.of(), FLAT);

        assertEquals(first.keySet(), RoadRegions.confirm(memory, first, Set.of(), true), "a primeira montagem refaz tudo");
        assertTrue(RoadRegions.confirm(memory, changed, Set.of(), false).isEmpty(), "Regra 319: mudou uma vez e já refez");
        assertEquals(Set.of(square), RoadRegions.confirm(memory, changed, Set.of(), false),
                "Regra 319: mudou em duas releituras seguidas e não refez");
        assertTrue(RoadRegions.confirm(memory, changed, Set.of(), false).isEmpty(), "Regra 319: refez o que já estava aceito");
    }

    @Test
    void aChangeThatGoesBackBeforeTheSecondReadIsNotRebuilt() {
        RoadRegions.Memory memory = new RoadRegions.Memory();
        Map<Long, Integer> first = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);
        Set<ColonyPos> bumped = new HashSet<>(street());

        bumped.add(at(35, 9));
        RoadRegions.confirm(memory, first, Set.of(), true);
        RoadRegions.confirm(memory, RoadRegions.fingerprints(bumped, Set.of(), Set.of(), FLAT), Set.of(), false);

        assertTrue(RoadRegions.confirm(memory, first, Set.of(), false).isEmpty(), "Regra 319: a mudança passageira refez o quadrado");
    }

    @Test
    void aMarkedSquareIsRebuiltOnTheNextRead() {
        RoadRegions.Memory memory = new RoadRegions.Memory();
        Map<Long, Integer> prints = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);
        long marked = RoadRegions.regionOf(20, 8);

        RoadRegions.confirm(memory, prints, Set.of(), true);

        assertTrue(RoadRegions.confirm(memory, prints, Set.of(marked), false).isEmpty());
        assertEquals(Set.of(marked), RoadRegions.confirm(memory, prints, Set.of(), false),
                "Regra 319: o bloco marcado não refez o quadrado na releitura seguinte");
    }

    @Test
    void theAcceptedSquareStaysAcceptedAfterTheRebuild() {
        RoadRegions.Memory memory = new RoadRegions.Memory();
        Map<Long, Integer> first = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);
        Set<ColonyPos> bumped = new HashSet<>(street());

        bumped.add(at(35, 9));

        Map<Long, Integer> changed = RoadRegions.fingerprints(bumped, Set.of(), Set.of(), FLAT);

        RoadRegions.confirm(memory, first, Set.of(), true);
        RoadRegions.confirm(memory, changed, Set.of(), false);
        RoadRegions.confirm(memory, changed, Set.of(), false);

        assertTrue(RoadRegions.confirm(memory, changed, Set.of(), false).isEmpty());
        assertTrue(RoadRegions.confirm(memory, changed, Set.of(), false).isEmpty(),
                "Regra 319: o quadrado refeito não ficou com a impressão aceita");
        assertTrue(RoadRegions.confirm(memory, first, Set.of(), false).isEmpty(),
                "Regra 319: o quadrado refeito voltou e refez na primeira releitura");
    }

    @Test
    void aChangeThatWentAwayDoesNotCountTowardsTheNextOne() {
        RoadRegions.Memory memory = new RoadRegions.Memory();
        Map<Long, Integer> first = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);
        Set<ColonyPos> bumped = new HashSet<>(street());

        bumped.add(at(35, 9));

        Map<Long, Integer> changed = RoadRegions.fingerprints(bumped, Set.of(), Set.of(), FLAT);

        RoadRegions.confirm(memory, first, Set.of(), true);
        RoadRegions.confirm(memory, changed, Set.of(), false);
        RoadRegions.confirm(memory, first, Set.of(), false);

        assertTrue(RoadRegions.confirm(memory, changed, Set.of(), false).isEmpty(),
                "Regra 319: a mudança que sumiu contou como primeira releitura da seguinte");
    }

    @Test
    void aMarkedSquareIsRebuiltOnceEvenWhenMarkedTwice() {
        RoadRegions.Memory memory = new RoadRegions.Memory();
        Map<Long, Integer> prints = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);
        long marked = RoadRegions.regionOf(20, 8);

        RoadRegions.confirm(memory, prints, Set.of(), true);
        RoadRegions.confirm(memory, prints, Set.of(marked), false);

        assertEquals(Set.of(marked), RoadRegions.confirm(memory, prints, Set.of(marked), false));
        assertTrue(RoadRegions.confirm(memory, prints, Set.of(), false).isEmpty(),
                "Regra 319: o bloco marcado refez o quadrado mais de uma vez");
        assertTrue(RoadRegions.confirm(memory, prints, Set.of(), false).isEmpty());
    }

    @Test
    void theFirstBuildForgetsWhatWasPending() {
        RoadRegions.Memory memory = new RoadRegions.Memory();
        Set<ColonyPos> wide = new HashSet<>(street());

        wide.add(at(80, 8));

        Map<Long, Integer> old = RoadRegions.fingerprints(wide, Set.of(), Set.of(), FLAT);
        Map<Long, Integer> first = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);
        Set<ColonyPos> bumped = new HashSet<>(street());

        bumped.add(at(35, 9));

        Map<Long, Integer> changed = RoadRegions.fingerprints(bumped, Set.of(), Set.of(), FLAT);

        RoadRegions.confirm(memory, old, Set.of(), true);
        RoadRegions.confirm(memory, changed, Set.of(RoadRegions.regionOf(20, 8)), false);
        RoadRegions.confirm(memory, first, Set.of(), true);

        assertTrue(RoadRegions.confirm(memory, changed, Set.of(), false).isEmpty(),
                "Regra 319: a montagem inteira não esqueceu a releitura pendente");
        assertTrue(RoadRegions.confirm(memory, first, Set.of(), false).isEmpty(),
                "Regra 319: a montagem inteira não esqueceu o quadrado que sumiu");
        assertTrue(RoadRegions.confirm(memory, first, Set.of(), false).isEmpty());
    }

    @Test
    void aSquareThatLostEverythingIsDirty() {
        Map<Long, Integer> before = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);

        assertEquals(before.keySet(), RoadRegions.dirty(before, Map.of(), Set.of()));
    }

    @Test
    void thePlannedAndTheEntrancesAreInTheFingerprint() {
        Map<Long, Integer> bare = RoadRegions.fingerprints(street(), Set.of(), Set.of(), FLAT);

        assertEquals(Set.of(RoadRegions.regionOf(3, 3)),
                RoadRegions.dirty(bare, RoadRegions.fingerprints(street(), Set.of(at(3, 3)), Set.of(), FLAT), Set.of()));
        assertEquals(Set.of(RoadRegions.regionOf(3, 3)),
                RoadRegions.dirty(bare, RoadRegions.fingerprints(street(), Set.of(), Set.of(at(3, 3)), FLAT), Set.of()));
    }

    private static Set<ColonyPos> clean(Set<ColonyPos> columns, Set<Long> dirty) {
        Set<ColonyPos> kept = new HashSet<>();

        columns.stream().filter(c -> !dirty.contains(RoadRegions.regionOf(c.x(), c.z()))).forEach(kept::add);

        return kept;
    }

    @Test
    void aSquareIsASixteenBlockChunkAlsoBelowZero() {
        assertEquals(ColonyRoads.column(0, 0), RoadRegions.regionOf(15, 15));
        assertEquals(ColonyRoads.column(1, -1), RoadRegions.regionOf(16, -1));
        assertEquals(ColonyRoads.column(-1, -2), RoadRegions.regionOf(-16, -17));
    }

    /** A busca vê todo quadrado que a caixa toca e nenhum além do vizinho dela (Regra 388). */
    @Test
    void theSearchSeesEveryDirtySquareItTouches() {
        StreetRouter.Box box = new StreetRouter.Box(-20, 5, 40, 37);

        for (int x = -20; x <= 40; x++) {
            for (int z = 5; z <= 37; z++) {
                assertTrue(RoadRegions.intersectsSearch(Set.of(RoadRegions.regionOf(x, z)), box), x + "," + z);
            }
        }
        for (int[] far : new int[][] {{-33, 10}, {64, 10}, {0, -1}, {0, 64}, {-33, -1}}) {
            assertFalse(RoadRegions.intersectsSearch(Set.of(RoadRegions.regionOf(far[0], far[1])), box), far[0] + "," + far[1]);
        }
        assertFalse(RoadRegions.intersectsSearch(Set.of(), box));
    }

    /** A impressão separa o que é caminho, planejado e entrada, e a coluna sem chão da coluna com chão. */
    @Test
    void theFingerprintTellsWhatIsThereApart() {
        Set<ColonyPos> one = Set.of(at(3, 5));
        PathTerrain water = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return OptionalInt.empty();
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };
        Set<Map<Long, Integer>> prints = new HashSet<>();

        prints.add(RoadRegions.fingerprints(one, Set.of(), Set.of(), FLAT));
        prints.add(RoadRegions.fingerprints(Set.of(), one, Set.of(), FLAT));
        prints.add(RoadRegions.fingerprints(Set.of(), Set.of(), one, FLAT));
        prints.add(RoadRegions.fingerprints(one, Set.of(), Set.of(), water));
        prints.add(RoadRegions.fingerprints(Set.of(at(5, 3)), Set.of(), Set.of(), FLAT));
        prints.add(RoadRegions.fingerprints(Set.of(new ColonyPos(3, Y + 1, 5)), Set.of(), Set.of(), FLAT));
        assertEquals(6, prints.size(), "duas vilas diferentes com a mesma impressão");
    }
}
