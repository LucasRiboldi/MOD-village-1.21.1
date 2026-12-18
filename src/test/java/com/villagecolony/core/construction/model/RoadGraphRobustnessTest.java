package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** O grafo sem ponto único de falha no centro, com fila que anda e A* que guarda a direção (Regras 516 a 518). */
class RoadGraphRobustnessTest {

    private static long column(int x, int z) {
        return ColonyRoads.column(x, z);
    }

    /** Chão em toda coluna do mapa, na altura dada; o resto sem chão. */
    private static PathTerrain terrain(Map<Long, Integer> ground, Set<Long> blocked) {
        return new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                Integer y = ground.get(column(x, z));

                return y == null ? OptionalInt.empty() : OptionalInt.of(y);
            }

            @Override
            public boolean blocked(int x, int z) {
                return blocked.contains(column(x, z));
            }
        };
    }

    /**
     * Regra 516: o telhado de 3x3 do poço fica em cima do sino, 6 blocos acima do chão, e é a coluna com chão mais perto
     * dele. Dali nenhuma rua sai; a rua nasce no chão grande em volta, que o aldeão alcança a pé.
     */
    @Test
    void theStreetDoesNotStartOnAnIslandNextToTheCenter() {
        ColonyPos bell = new ColonyPos(0, 66, 0);
        Map<Long, Integer> ground = new HashMap<>();

        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                boolean roof = Math.abs(x) <= 1 && Math.abs(z) <= 1;
                boolean rim = Math.max(Math.abs(x), Math.abs(z)) == 2;

                if (!rim) {
                    ground.put(column(x, z), roof ? 70 : 64);
                }
            }
        }
        ground.remove(column(0, 0)); // a coluna do sino não tem chão

        ColonyPos hub = NeighborhoodRoads.hubOf(bell, Map.of(), terrain(ground, Set.of()));

        assertEquals(64, hub.y(), "a rua nasceu no telhado em " + hub);
        assertEquals(3, Math.max(Math.abs(hub.x()), Math.abs(hub.z())), "o chão mais perto fora do telhado: " + hub);
    }

    /** Regra 516: sem ilha, o centro com chão continua o mesmo de antes. */
    @Test
    void anOpenSquareKeepsTheNearestHub() {
        Map<Long, Integer> ground = new HashMap<>();

        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                ground.put(column(x, z), 64);
            }
        }
        ground.remove(column(0, 0));

        ColonyPos hub = NeighborhoodRoads.hubOf(new ColonyPos(0, 65, 0), Map.of(), terrain(ground, Set.of()));

        assertEquals(new ColonyPos(-1, 64, 0), hub);
    }

    /** Regra 517: a montagem que deixou fila dobra a vez da seguinte, até o teto; sem fila, volta ao normal. */
    @Test
    void theRouteBudgetGrowsWhileLinksWait() {
        NeighborhoodRoutes routes = new NeighborhoodRoutes();

        routes.planBudget();
        assertEquals(NeighborhoodRoads.ROUTES_PER_BUILD, routes.budget());

        routes.queued = 5;
        routes.planBudget();
        assertEquals(NeighborhoodRoads.ROUTES_PER_BUILD * 2, routes.budget());

        routes.queued = 5;
        routes.planBudget();
        assertEquals(NeighborhoodRoutes.MAX_ROUTES_PER_BUILD, routes.budget());

        routes.queued = 5;
        routes.planBudget();
        assertEquals(NeighborhoodRoutes.MAX_ROUTES_PER_BUILD, routes.budget(), "o teto segura");

        routes.queued = 0;
        routes.planBudget();
        assertEquals(NeighborhoodRoads.ROUTES_PER_BUILD, routes.budget());
    }

    /** Regra 517: a vez acaba no orçamento; cada montagem começa a contar de novo. */
    @Test
    void theBudgetIsSpentOneRouteAtATime() {
        NeighborhoodRoutes routes = new NeighborhoodRoutes();

        routes.planBudget();
        routes.startAttempt(7);

        for (int i = 0; i < NeighborhoodRoads.ROUTES_PER_BUILD; i++) {
            assertTrue(routes.takeRoute());
        }
        assertEquals(false, routes.takeRoute());
        assertEquals(NeighborhoodRoads.ROUTES_PER_BUILD, routes.routed());

        routes.startAttempt(7);
        assertTrue(routes.takeRoute());
    }

    /**
     * Regra 518: a curva custa conforme a direção de chegada, então a direção faz parte do estado. A chegada pela trilha
     * do norte (5,9) é mais barata que a reta com lomba (6), mas obriga a virar duas vezes; só guardando a direção a busca
     * fica com a reta, de custo 8 contra 9,9.
     */
    @Test
    void theRouterKeepsTheHeadingInTheState() {
        Map<Long, Integer> ground = new HashMap<>();
        Map<Long, Integer> physical = new HashMap<>();

        for (int x = 0; x <= 4; x++) {
            for (int z = -1; z <= 0; z++) {
                ground.put(column(x, z), 64);
            }
        }
        ground.put(column(1, 0), 65); // a lomba da reta
        for (int x = 0; x <= 2; x++) {
            physical.put(column(x, -1), 64); // a trilha do norte, que já existe
        }

        Optional<List<ColonyPos>> path = StreetRouter.route(new ColonyPos(0, 64, 0), new ColonyPos(4, 64, 0), physical,
                terrain(ground, Set.of(column(3, -1), column(4, -1))), Map.of(), new StreetRouter.Box(0, -1, 4, 0),
                new String[1]);

        assertEquals(Optional.of(List.of(new ColonyPos(0, 64, 0), new ColonyPos(1, 65, 0), new ColonyPos(2, 64, 0),
                new ColonyPos(3, 64, 0), new ColonyPos(4, 64, 0))), path);
    }

    /**
     * Regra 520: a chegada por outra direção que custa uma curva a mais que a melhor não abre nada. Numa busca que
     * fecha sem achar o fim, num campo plano de 41 por 41, cada coluna se lê poucas vezes, e não uma vez por direção.
     */
    @Test
    void theDirectionalSearchReadsEachColumnFewTimes() {
        int[] reads = {0};
        PathTerrain terrain = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                reads[0]++;
                return OptionalInt.of(64);
            }

            @Override
            public boolean blocked(int x, int z) {
                return Math.max(Math.abs(x - 15), Math.abs(z - 15)) == 1;
            }
        };
        String[] why = {""};

        Optional<List<ColonyPos>> path = StreetRouter.route(new ColonyPos(-15, 64, -15), new ColonyPos(15, 64, 15),
                Map.of(), terrain, Map.of(), new StreetRouter.Box(-20, -20, 20, 20), why, false, true);

        assertTrue(path.isEmpty(), "o fim cercado não tem caminho");
        assertTrue(reads[0] <= 2 * 4 * 41 * 41, "Regra 520: a busca leu " + reads[0] + " vezes, mais que duas por vizinho");
    }
}
