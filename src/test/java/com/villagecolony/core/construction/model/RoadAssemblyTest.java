package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O grafo das ruas montado em pedaços sai igual ao montado de uma vez — Regra 772. */
class RoadAssemblyTest {

    private static final int[] LIMIT = {-140, -140, 140, 140};
    private static final int[] EDGE = {-60, -60, 60, 60};
    private static final ColonyPos CENTER = new ColonyPos(0, 64, 0);

    /** Um campo com lombas de 1 bloco e muros curtos espalhados pela semente. */
    private static PathTerrain field(long seed) {
        Set<Long> walls = new HashSet<>();
        Random random = new Random(seed);

        for (int i = 0; i < 40; i++) {
            int x = random.nextInt(120) - 60;
            int z = random.nextInt(120) - 60;
            boolean alongX = random.nextBoolean();

            for (int k = 0; k < 9 && Math.max(Math.abs(x), Math.abs(z)) > 6; k++) {
                walls.add(ColonyRoads.column(x + (alongX ? k : 0), z + (alongX ? 0 : k)));
            }
        }

        return new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return OptionalInt.of(64 + (Math.floorMod(x, 24) < 12 ? 0 : 1));
            }

            @Override
            public boolean blocked(int x, int z) {
                return walls.contains(ColonyRoads.column(x, z));
            }
        };
    }

    private static Set<ColonyPos> fronts(long seed, int count, PathTerrain terrain) {
        Set<ColonyPos> fronts = new LinkedHashSet<>();
        Random random = new Random(seed * 31);

        while (fronts.size() < count) {
            int x = random.nextInt(110) - 55;
            int z = random.nextInt(110) - 55;

            if (Math.max(Math.abs(x), Math.abs(z)) > 8 && !terrain.blocked(x, z)) {
                fronts.add(new ColonyPos(x, terrain.groundY(x, z, 64).orElseThrow(), z));
            }
        }

        return fronts;
    }

    private static RoadAssembly open(Set<ColonyPos> fronts, PathTerrain terrain, NeighborhoodRoutes routes, Set<Long> dirty, long day) {
        return new RoadAssembly(Set.of(), CENTER, fronts, terrain, routes, dirty, LIMIT, day, new boolean[4], EDGE, Optional.empty(), Set.of());
    }

    /** Todos os quadrados da vila, como na primeira leitura do mundo. */
    private static Set<Long> everywhere() {
        Set<Long> all = new HashSet<>();

        for (int x = -140; x <= 140; x += 4) {
            for (int z = -140; z <= 140; z += 4) {
                all.add(RoadRegions.regionOf(x, z));
            }
        }

        return all;
    }

    @Test
    void theGraphInSlicesIsTheOneBuiltAtOnce() {
        for (long seed = 1; seed <= 6; seed++) {
            PathTerrain terrain = field(seed);
            Set<ColonyPos> fronts = fronts(seed, 22, terrain);
            NeighborhoodRoutes atOnce = new NeighborhoodRoutes();
            NeighborhoodRoutes sliced = new NeighborhoodRoutes();

            // Seis montagens: a primeira passa da vez e deixa fila, o dia vira na quarta, e a quinta refaz tudo.
            for (int build = 0; build < 6; build++) {
                Set<Long> dirty = build == 0 || build == 4 ? everywhere() : Set.of();
                long day = build < 3 ? 1 : 2;
                RoadLines.Result whole = NeighborhoodRoads.build(Set.of(), CENTER, fronts, terrain, atOnce, dirty, LIMIT, day,
                        new boolean[4], EDGE, Optional.empty(), Set.of());
                RoadAssembly assembly = open(fronts, terrain, sliced, dirty, day);
                int slices = 1;

                while (!assembly.advance(2)) {
                    slices++;
                }

                String where = "semente " + seed + ", montagem " + build;

                assertEquals(whole, assembly.result(), where);
                assertTrue(atOnce.sameAs(sliced), "as ligações guardadas mudaram: " + where);
                assertEquals(atOnce.queued(), sliced.queued(), "a fila mudou: " + where);
                assertEquals(atOnce.routed(), sliced.routed(), "a vez gasta mudou: " + where);
                assertTrue(build != 0 || slices >= NeighborhoodRoads.ROUTES_PER_BUILD / 2, slices + " pedaços em " + where);
            }
        }
    }

    /** Nenhum pedaço traça mais ligações que o combinado: é o que segura o tique. */
    @Test
    void noSliceTracesMoreLinksThanItsShare() {
        PathTerrain terrain = field(3);
        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        RoadAssembly assembly = open(fronts(3, 22, terrain), terrain, routes, everywhere(), 1);
        int before = 0;
        boolean ready = false;

        while (!ready) {
            ready = assembly.advance(2);
            assertTrue(routes.routed() - before <= 2, "um pedaço traçou " + (routes.routed() - before) + " ligações");
            before = routes.routed();
        }

        assertEquals(NeighborhoodRoads.ROUTES_PER_BUILD, routes.routed());
        assertEquals(Map.of(), Map.copyOf(routes.closedSides()));
    }
}
