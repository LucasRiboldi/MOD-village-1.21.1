package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regra 389 (ADR-065, emenda de 27-11, M1 🅲 do jogo da 0.4.151: "deixar todos em linhas retas, a menor quantidade de
 * linhas, nunca uma linha próxima da outra ... como as ruas de uma cidade"): quatro braços retos nos eixos, e cada entrada
 * liga em reta à linha mais perto; nunca duas linhas lado a lado.
 */
class CityStreetsTest {

    private static final int Y = 64;

    private static final int[] WIDE = {-500, -500, 500, 500};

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

    private static Set<ColonyPos> columnsOf(RoadLines.Result result) {
        return RoadRegions.columnsOf(result.graph().orElseThrow());
    }

    private static RoadLines.Result build(Set<ColonyPos> fronts, NeighborhoodRoutes routes, boolean[] grow, long today) {
        return NeighborhoodRoads.build(Set.of(), at(0, 0), fronts, FLAT, routes, Set.of(), WIDE, today, grow);
    }

    private static boolean[] none() {
        return new boolean[4];
    }

    /** Duas linhas lado a lado sempre fecham um quadrado 2 × 2 de colunas da rede. */
    private static boolean hasTwoLinesSideBySide(Set<ColonyPos> columns) {
        Set<Long> all = new HashSet<>();

        columns.forEach(at -> all.add(ColonyRoads.column(at.x(), at.z())));

        for (ColonyPos at : columns) {
            if (all.contains(ColonyRoads.column(at.x() + 1, at.z())) && all.contains(ColonyRoads.column(at.x(), at.z() + 1))
                    && all.contains(ColonyRoads.column(at.x() + 1, at.z() + 1))) {
                return true;
            }
        }

        return false;
    }

    /** A casa do lenhador do jogo da 0.4.248: a linha mais perto fica do outro lado do rio, e o caminho seco dá a volta. */
    @Test
    @DisplayName("Regra 508: a entrada atrás do rio se liga pela volta seca")
    void theDoorBehindTheRiverGoesAroundIt() {
        PathTerrain river = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return z == 20 && x > -30 && x < 400 ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };
        ColonyPos door = at(10, 40);
        RoadLines.Result result = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(30, 0), door), river,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, none());

        assertTrue(result.loose().isEmpty(), "Regra 508: a entrada ficou solta: " + result.loose());
        assertTrue(columnsOf(result).stream().noneMatch(at -> at.z() == 20 && at.x() > -30), "a rua atravessou a água");
    }

    @Test
    @DisplayName("Regra 389: casas vizinhas não abrem linhas lado a lado")
    void neighbouringHousesNeverGetTwoLinesSideBySide() {
        Set<ColonyPos> fronts = Set.of(at(20, 6), at(23, 6), at(26, 5), at(30, 7), at(12, -9), at(14, -10));
        Set<ColonyPos> columns = columnsOf(build(fronts, new NeighborhoodRoutes(), none(), 0));

        assertTrue(columns.containsAll(fronts), "entrada fora do grafo: " + columns);
        assertFalse(hasTwoLinesSideBySide(columns), "Regra 389: duas linhas lado a lado: " + columns);
    }

    @Test
    @DisplayName("Regra 389: o braço leste é reto no eixo, e o ramal da casa cai em reta sobre ele")
    void theArmIsStraightAndTheSpurDropsOnIt() {
        Set<ColonyPos> columns = columnsOf(build(Set.of(at(30, 0), at(18, 7)), new NeighborhoodRoutes(), none(), 0));

        for (int x = 0; x <= 30; x++) {
            assertTrue(columns.contains(at(x, 0)), "Regra 389: o braço leste saiu do eixo em x=" + x + ": " + columns);
        }

        for (int z = 0; z <= 7; z++) {
            assertTrue(columns.contains(at(18, z)), "Regra 389: o ramal não caiu em reta sobre o braço, em z=" + z);
        }
    }

    @Test
    @DisplayName("Regra 389: a malha tem poucas linhas, menos que a vizinhança relativa")
    void theGridUsesFewLines() {
        Set<ColonyPos> fronts = new HashSet<>(List.of(at(20, 0), at(-20, 0), at(0, 20), at(0, -20), at(15, 12), at(-14, 11),
                at(13, -16), at(-12, -15)));
        RoadLines.Result result = build(fronts, new NeighborhoodRoutes(), none(), 0);

        assertTrue(result.loose().isEmpty(), "entrada solta: " + result.loose());
        // Um trecho por entrada, um por braço, um depois da entrada na ponta de cada braço (Regra 442) e dois da paralela.
        assertTrue(result.graph().orElseThrow().edges().size() <= fronts.size() + 4 + 4 + 2,
                "Regra 389: linhas demais: " + result.graph().orElseThrow().edges().size());
    }

    @Test
    @DisplayName("Regras 389 e 442: o braço cresce 16 blocos a mais no dia da volta sem lote, uma vez por dia")
    void theArmGrowsWhenNoLotWasFound() {
        NeighborhoodRoutes routes = new NeighborhoodRoutes();
        boolean[] east = {true, false, false, false};

        Set<ColonyPos> first = columnsOf(build(Set.of(at(20, 0)), routes, none(), 0));

        assertTrue(first.contains(at(21, 0)) && !first.contains(at(22, 0)), "Regra 442: o passo do dia não é 1: " + first);

        Set<ColonyPos> next = columnsOf(build(Set.of(at(20, 0)), routes, east, 1));

        assertTrue(next.contains(at(38, 0)), "Regra 389: o braço leste não cresceu 16 blocos com a volta sem lote");
        assertFalse(next.contains(at(39, 0)), "Regra 389: o braço cresceu demais");
        assertEquals(at(38, 0), routes.tipEdges().get(0), "a ponta guardada do braço leste não é a de 38");
        assertFalse(columnsOf(build(Set.of(at(20, 0)), routes, east, 1)).contains(at(39, 0)),
                "Regra 389: o braço cresceu duas vezes no mesmo dia");
    }

    @Test
    @DisplayName("Regra 442: a ponta de cada lado da vila anda um bloco por dia, sempre, uma vez por dia")
    void theTipOfEverySideGrowsOneBlockADay() {
        NeighborhoodRoutes routes = new NeighborhoodRoutes();

        Set<ColonyPos> first = columnsOf(build(Set.of(at(20, 0)), routes, none(), 0));

        assertTrue(first.containsAll(Set.of(at(21, 0), at(-1, 0), at(0, 1), at(0, -1))),
                "Regra 442: um lado ficou sem ponta no primeiro dia: " + first);

        assertFalse(columnsOf(build(Set.of(at(20, 0)), routes, none(), 0)).contains(at(22, 0)),
                "Regra 442: a ponta andou duas vezes no mesmo dia");

        Set<ColonyPos> next = columnsOf(build(Set.of(at(20, 0)), routes, none(), 1));

        assertTrue(next.containsAll(Set.of(at(22, 0), at(-2, 0), at(0, 2), at(0, -2))),
                "Regra 442: a ponta não andou no dia seguinte: " + next);
    }

    @Test
    @DisplayName("Regra 444: a ponta de cada lado fica na borda da área da vila, e não no fim curto perto do centro")
    void theTipOfEverySideStandsAtTheEdgeOfTheVillage() {
        int[] edge = {-30, -25, 40, 35};
        RoadGraph graph = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(20, 0)), FLAT, new NeighborhoodRoutes(),
                Set.of(), WIDE, 0, none(), edge).graph().orElseThrow();
        Set<ColonyPos> tips = new java.util.HashSet<>();

        graph.nodes().stream().filter(node -> node.roles().contains(RoadGraph.Role.ENDPOINT))
                .forEach(node -> tips.add(at(node.position().x(), node.position().z())));

        assertEquals(Set.of(at(41, 0), at(-31, 0), at(0, 36), at(0, -26)), tips,
                "Regra 444: as pontas azuis não estão uma por lado, na borda da vila mais o passo do dia");
    }

    @Test
    void findsOuterTipsWhenTheNorthAndEastAxisEndsAreBlocked() {
        int[] edge = {-8, -8, 8, 8};
        PathTerrain terrain = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return blocked(x, z) ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return (x == 9 && z == 0) || (x == 0 && z == -9);
            }
        };
        RoadGraph graph = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(3, 0)), terrain,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, none(), edge).graph().orElseThrow();
        Set<ColonyPos> tips = new HashSet<>();
        graph.nodes().stream().filter(node -> node.roles().contains(RoadGraph.Role.ENDPOINT))
                .forEach(node -> tips.add(node.position()));

        assertEquals(4, tips.size(), "um lado ficou sem ponta: " + tips);
        assertTrue(tips.stream().anyMatch(tip -> tip.x() == 9 && Math.abs(tip.z()) <= 2));
        assertTrue(tips.stream().anyMatch(tip -> tip.z() == -9 && Math.abs(tip.x()) <= 2));
        assertTrue(tips.containsAll(Set.of(at(-9, 0), at(0, 9))));
        assertFalse(RoadRegions.columnsOf(graph).stream()
                .anyMatch(pos -> terrain.blocked(pos.x(), pos.z())));
    }

    @Test
    @DisplayName("Regra 442: a casa longe da rua principal ganha a rua paralela a 24 blocos, e não um ramal comprido")
    void aFarHouseGetsTheParallelStreet() {
        Set<ColonyPos> columns = columnsOf(build(Set.of(at(40, 26)), new NeighborhoodRoutes(), none(), 0));

        for (int x = 0; x <= 40; x++) {
            assertTrue(columns.contains(at(x, 24)), "Regra 442: a rua paralela z=24 falta em x=" + x + ": " + columns);
        }

        for (int z = 0; z <= 24; z++) {
            assertTrue(columns.contains(at(0, z)), "Regra 442: a rua principal não chega ao cruzamento, em z=" + z);
        }

        assertTrue(columns.containsAll(Set.of(at(40, 25), at(40, 26))), "o ramal da casa não cai na rua paralela");
        assertFalse(columns.contains(at(40, 10)), "Regra 442: o ramal comprido até a rua principal continua: " + columns);
    }

    @Test
    @DisplayName("Regra 442: a porta liga à rua mais perto, a paralela, e não à principal")
    void theDoorLinksToTheNearestStreet() {
        Set<ColonyPos> columns = columnsOf(build(Set.of(at(5, 23), at(40, 26)), new NeighborhoodRoutes(), none(), 0));

        assertTrue(columns.containsAll(Set.of(at(0, 24), at(5, 24))), "Regra 442: a rua paralela não chegou à porta: " + columns);
        assertFalse(columns.contains(at(3, 23)), "Regra 442: a porta ligou à rua principal, mais longe: " + columns);
    }

    @Test
    @DisplayName("Regra 389: o braço não cresce além do limite da vila")
    void theArmStopsAtTheLimit() {
        Set<ColonyPos> columns = columnsOf(NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(20, 0)), FLAT,
                new NeighborhoodRoutes(), Set.of(), new int[] {-500, -500, 30, 500}, 0, new boolean[] {true, false, false, false}));

        assertTrue(columns.contains(at(30, 0)), "Regra 389: o braço parou antes do limite: " + columns);
        assertFalse(columns.contains(at(31, 0)), "Regra 389: o braço passou do limite");
    }

    @Test
    @DisplayName("Regra 389: o desvio da água e a rua que já existe não abrem linha ao lado do braço")
    void aDetourNeverRunsBesideTheArm() {
        Set<Long> water = new HashSet<>();

        for (int x = 17; x <= 23; x++) {
            water.add(ColonyRoads.column(x, 3));
        }

        PathTerrain wet = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return water.contains(ColonyRoads.column(x, z)) ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };
        Set<ColonyPos> street = new HashSet<>();

        for (int x = 8; x <= 34; x++) {
            street.add(at(x, 1));
        }

        RoadLines.Result result = NeighborhoodRoads.build(street, at(0, 0), Set.of(at(40, 0), at(20, 6)), wet,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, none());
        Set<ColonyPos> columns = columnsOf(result);

        assertTrue(result.loose().isEmpty(), "entrada solta: " + result.loose());
        assertFalse(hasTwoLinesSideBySide(columns), "Regra 389: o desvio correu ao lado da linha: " + columns);
    }

    @Test
    @DisplayName("Regra 223: a porta recuada dentro da caixa da casa sai pela frente até a rua")
    void aDoorDeepInItsBoxLinksOutOfIt() {
        PathTerrain house = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return insideABuilding(x, z);
            }

            @Override
            public boolean insideABuilding(int x, int z) {
                return x >= -4 && x <= 4 && z >= 6 && z <= 14;
            }
        };

        RoadLines.Result result = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(0, 10)), house,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, none());

        assertTrue(result.loose().isEmpty(), "Regra 223: a porta ficou solta: " + result.loose());
        assertTrue(columnsOf(result).contains(at(0, 6)), "Regra 223: a linha não saiu pela frente: " + columnsOf(result));
        assertFalse(columnsOf(result).contains(at(5, 10)) || columnsOf(result).contains(at(-5, 10)),
                "a linha deu a volta pela casa: " + columnsOf(result));
    }

    @Test
    @DisplayName("Regras 177 e 264: o braço que encurta não termina na água")
    void aShortenedArmNeverEndsOnWater() {
        PathTerrain lake = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return z >= 6 && z <= 8 ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };

        RoadLines.Result result = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(0, 22)), lake,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, none());
        Set<ColonyPos> columns = result.graph().map(RoadRegions::columnsOf).orElse(Set.of());

        assertTrue(columns.stream().noneMatch(at -> at.z() >= 6 && at.z() <= 8), "a linha terminou na água: " + columns);
    }

    @Test
    @DisplayName("Regra 265: a linha do grafo planejado não atravessa a construção do meio do caminho")
    void theLineGoesAroundABuilding() {
        PathTerrain house = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return insideABuilding(x, z);
            }

            @Override
            public boolean insideABuilding(int x, int z) {
                return x >= 2 && x <= 4 && z >= 10 && z <= 14;
            }
        };

        RoadLines.Result result = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(6, 12)), house,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, none());
        Set<ColonyPos> columns = columnsOf(result);

        assertTrue(result.loose().isEmpty(), "a entrada ficou solta: " + result.loose());
        assertTrue(columns.stream().noneMatch(at -> house.insideABuilding(at.x(), at.z())),
                "Regra 265: a linha atravessou a construção: " + columns);
    }

    @Test
    @DisplayName("Regra 436: com o centro no sino, sem chão e cercado pela peça do encontro, a rua nasce ao lado dele")
    void theHubMovesOffTheBell() {
        PathTerrain square = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return x == 0 && z == 0 ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return Math.abs(x) <= 2 && Math.abs(z) <= 2 && (x != 0 || z != 0);
            }
        };

        RoadLines.Result result = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(20, 0), at(0, -18)), square,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, none());

        assertTrue(result.graph().isPresent(), "Regra 436: a vila ficou sem grafo: " + result.loose());
        assertTrue(result.loose().isEmpty(), "Regra 436: entrada solta: " + result.loose());
    }

    @Test
    void theVillageSquareIsWalkedButNotPaved() {
        PathTerrain square = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }

            @Override
            public boolean takesPaving(int x, int z) {
                return Math.abs(x) > 3 || Math.abs(z) > 3;
            }
        };

        RoadLines.Result result = NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(20, 0)), square,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, none());

        assertTrue(result.graph().isPresent(), "Regra 437: a vila ficou sem grafo: " + result.loose());
        assertTrue(columnsOf(result).contains(at(2, 0)), "Regra 437: a linha não atravessou a praça");
        assertTrue(result.toPave().stream().noneMatch(step -> Math.abs(step.x()) <= 3 && Math.abs(step.z()) <= 3),
                "Regra 437: a praça original entrou no calçamento");
        assertFalse(result.toPave().isEmpty(), "o resto da linha devia ser calçado: o teste não mede nada");
    }

    /** O deserto do jogo da 0.4.306: a encosta desce 1 bloco a cada 3, e a ponta fica fora da janela de altura do centro. */
    private static final PathTerrain HILLSIDE = new PathTerrain() {
        @Override
        public OptionalInt groundY(int x, int z, int nearY) {
            int ground = Y - Math.max(0, x) / 3 + Math.max(0, -x) / 3;

            return ground > nearY + 3 || ground < nearY - 6 ? OptionalInt.empty() : OptionalInt.of(ground);
        }

        @Override
        public boolean blocked(int x, int z) {
            return false;
        }
    };

    @Test
    @DisplayName("Regra 664: o braço desce e sobe a encosta até a ponta pedida")
    void theArmFollowsTheHillsideToItsEnd() {
        int[] edge = {-60, -60, 60, 60};
        Set<ColonyPos> columns = columnsOf(NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(0, 12)), HILLSIDE,
                new NeighborhoodRoutes(), Set.of(), WIDE, 0, none(), edge, java.util.Optional.empty(), Set.of()));

        assertTrue(columns.contains(new ColonyPos(60, Y - 20, 0)), "Regra 664: o braço leste não desceu a encosta: " + columns);
        assertTrue(columns.contains(new ColonyPos(-60, Y + 20, 0)), "Regra 664: o braço oeste não subiu a encosta: " + columns);
    }

    @Test
    @DisplayName("Regra 664: o lado sem rua fica anotado com o motivo")
    void theSideWithoutAStreetSaysWhy() {
        PathTerrain lake = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return x > 0 ? OptionalInt.empty() : OptionalInt.of(Y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };
        NeighborhoodRoutes routes = new NeighborhoodRoutes();

        NeighborhoodRoads.build(Set.of(), at(0, 0), Set.of(at(0, 12)), lake, routes, Set.of(), WIDE, 0, none(),
                new int[] {-40, -40, 40, 40}, java.util.Optional.empty(), Set.of());

        assertEquals(Set.of(0), routes.closedSides().keySet(), "Regra 664: só o lado do lago fica sem rua");
    }
}
