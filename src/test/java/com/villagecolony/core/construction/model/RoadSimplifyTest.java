package com.villagecolony.core.construction.model;

import org.junit.jupiter.api.Test;

import com.villagecolony.core.type.ColonyPos;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regra 522 (autor, 18-12): a rede como as ruas de uma cidade, sem nós colados nem paralelas a poucos blocos. */
class RoadSimplifyTest {

    private static final PathTerrain FLAT = new PathTerrain() {
        @Override
        public OptionalInt groundY(int x, int z, int nearY) {
            return OptionalInt.of(64);
        }

        @Override
        public boolean blocked(int x, int z) {
            return false;
        }
    };

    private static long c(int x, int z) {
        return ColonyRoads.column(x, z);
    }

    private static void line(Map<Long, Integer> columns, int x0, int z0, int x1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                columns.put(c(x, z), 64);
            }
        }
    }

    /** A imagem da taiga: duas portas vizinhas, cada uma com o seu ramal em paralelo a 2 blocos até a mesma rua. */
    @Test
    void theNeighbourDoorJoinsTheNearestSpurInsteadOfRunningBesideIt() {
        Map<Long, Integer> columns = new HashMap<>();

        line(columns, -10, 0, 10, 0);
        line(columns, 0, 1, 0, 6);
        line(columns, 2, 1, 2, 6);

        Set<Long> keep = new HashSet<>(Set.of(c(0, 6), c(2, 6), c(-10, 0), c(10, 0)));

        RoadSimplify.apply(columns, keep, c(-10, 0), Map.of(), FLAT);

        for (int z = 1; z <= 5; z++) {
            assertFalse(columns.containsKey(c(2, z)), "Regra 522: o ramal paralelo seguiu em 2," + z);
        }

        assertTrue(columns.containsKey(c(1, 6)) && columns.containsKey(c(2, 6)), "Regra 522: a porta vizinha não ligou ao ramal ao lado");
        assertEquals(1, RoadLines.components(columns).size(), "a rede se partiu");
    }

    /** A rua que sai da linha, corre a 3 blocos dela e volta: é a mesma rua, e sai. */
    @Test
    void aStreetRunningThreeBlocksBesideAnotherLeaves() {
        Map<Long, Integer> columns = new HashMap<>();

        line(columns, 0, 0, 20, 0);
        line(columns, 5, 1, 5, 3);
        line(columns, 5, 3, 15, 3);
        line(columns, 15, 1, 15, 3);

        RoadSimplify.apply(columns, new HashSet<>(Set.of(c(0, 0), c(20, 0))), c(0, 0), Map.of(), FLAT);

        assertFalse(columns.containsKey(c(10, 3)), "Regra 522: a rua paralela a 3 blocos ficou");
        for (int x = 0; x <= 20; x++) {
            assertTrue(columns.containsKey(c(x, 0)), "Regra 522: a rua reta perdeu a coluna " + x);
        }
    }

    /** A forquilha do centro da taiga: duas ruas saem do mesmo cruzamento e descem lado a lado, a 3 blocos. */
    @Test
    void aForkOfTwoStreetsSideBySideBecomesOneStreet() {
        Map<Long, Integer> columns = new HashMap<>();

        line(columns, -6, 0, 3, 0);
        line(columns, 0, 1, 0, 12);
        line(columns, 3, 1, 3, 4);
        line(columns, 4, 4, 14, 4);

        RoadSimplify.apply(columns, new HashSet<>(Set.of(c(-6, 0), c(0, 12), c(14, 4))), c(-6, 0), Map.of(), FLAT);

        for (int z = 1; z <= 3; z++) {
            assertFalse(columns.containsKey(c(3, z)), "Regra 522: a segunda rua seguiu colada em 3," + z);
        }

        assertTrue(columns.containsKey(c(1, 4)) && columns.containsKey(c(2, 4)), "Regra 522: a rua do leste não sai da outra");
        assertEquals(1, RoadLines.components(columns).size(), "a rede se partiu");
    }

    /**
     * A rede de verdade do jogo da 0.4.252 na taiga: o canto da imagem do autor tinha 7 nós num quadrado de 13 blocos e
     * passa a ter no máximo 2; nenhum par de cruzamentos fica a até {@value RoadSimplify#THIN} blocos, e a rede segue
     * inteira.
     */
    @Test
    void theTaigaNetworkOfThePlaytestLosesItsGluedNodes() throws IOException {
        Map<Long, Integer> columns = new HashMap<>();
        Map<Long, Integer> fronts = new HashMap<>();
        ColonyPos hub = new ColonyPos(0, 0, 0);

        try (BufferedReader in = new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                getClass().getResourceAsStream("/roads/taiga-0252.txt")), StandardCharsets.UTF_8))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                String[] part = line.split(" ");

                if (line.startsWith("#")) {
                    continue;
                }
                if (part[0].equals("hub")) {
                    hub = new ColonyPos(Integer.parseInt(part[1]), Integer.parseInt(part[2]), Integer.parseInt(part[3]));
                } else if (part[0].equals("door")) {
                    fronts.put(c(Integer.parseInt(part[1]), Integer.parseInt(part[3])), Integer.parseInt(part[2]));
                } else {
                    columns.put(c(Integer.parseInt(part[0]), Integer.parseInt(part[2])), Integer.parseInt(part[1]));
                }
            }
        }

        assertEquals(7, nodesIn(RoadLinesGraph.of(new HashMap<>(columns), fronts, hub, fronts.keySet())), "o dado mudou");

        Set<Long> keep = new HashSet<>(fronts.keySet());
        // Duas entradas do jogo já estavam soltas, sem aresta: só as que estão na rede precisam continuar nela.
        List<Long> linked = fronts.keySet().stream().filter(columns::containsKey).toList();
        long center = c(hub.x(), hub.z());
        PathTerrain ground = new PathTerrain() {
            @Override
            public OptionalInt groundY(int x, int z, int nearY) {
                return OptionalInt.of(columns.getOrDefault(c(x, z), nearY));
            }

            @Override
            public boolean blocked(int x, int z) {
                return false;
            }
        };

        RoadSimplify.apply(columns, keep, center, Map.of(), ground);
        NeighborhoodRoads.withoutLooseEnds(columns, keep, center);

        RoadGraph after = RoadLinesGraph.of(columns, fronts, hub, fronts.keySet());
        List<ColonyPos> crossings = after.nodes().stream().filter(node -> node.roles().equals(Set.of(RoadGraph.Role.JUNCTION)))
                .map(RoadGraph.Node::position).toList();

        assertTrue(nodesIn(after) <= 2, "Regra 522: o canto da imagem ficou com " + nodesIn(after) + " nós");
        for (ColonyPos a : crossings) {
            for (ColonyPos b : crossings) {
                assertTrue(a.equals(b) || Math.abs(a.x() - b.x()) + Math.abs(a.z() - b.z()) > RoadSimplify.THIN,
                        "Regra 522: cruzamentos colados em " + a + " e " + b);
            }
        }
        assertEquals(1, RoadLines.components(columns).size(), "a rede se partiu");
        for (long door : linked) {
            assertTrue(columns.containsKey(door), "a entrada saiu da rede");
        }
    }

    /** Os nós no canto da imagem do autor: 13 por 13 blocos em volta de -2597,141. */
    private static long nodesIn(RoadGraph graph) {
        return graph.nodes().stream().filter(node -> Math.abs(node.position().x() + 2597) <= 6
                && Math.abs(node.position().z() - 141) <= 6).count();
    }

    /** A quadra de 24 blocos é um circuito de verdade, e fica inteira. */
    @Test
    void aCityBlockStaysAsACircuit() {
        Map<Long, Integer> columns = new HashMap<>();

        line(columns, 0, 0, 24, 0);
        line(columns, 0, 24, 24, 24);
        line(columns, 0, 0, 0, 24);
        line(columns, 24, 0, 24, 24);

        int before = columns.size();

        RoadSimplify.apply(columns, new HashSet<>(Set.of(c(0, 0))), c(0, 0), Map.of(), FLAT);

        assertEquals(before, columns.size(), "Regra 522: a quadra perdeu colunas");
    }

    /** O quadrado cheio de 2 por 2 vira um canto: três cruzamentos colados viram um. */
    @Test
    void aFullTwoByTwoSquareLosesOneColumn() {
        Map<Long, Integer> columns = new HashMap<>();

        line(columns, -5, 0, 0, 0);
        line(columns, 1, 1, 6, 1);
        columns.put(c(1, 0), 64);
        columns.put(c(0, 1), 64);

        RoadSimplify.apply(columns, new HashSet<>(Set.of(c(-5, 0), c(6, 1))), c(-5, 0), Map.of(), FLAT);

        int square = 0;

        for (long column : new long[] {c(0, 0), c(1, 0), c(0, 1), c(1, 1)}) {
            square += columns.containsKey(column) ? 1 : 0;
        }

        assertEquals(3, square, "Regra 522: o quadrado cheio ficou com " + square + " colunas");
        assertEquals(1, RoadLines.components(columns).size(), "a rede se partiu");
    }
}
