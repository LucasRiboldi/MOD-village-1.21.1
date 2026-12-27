package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.Side;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A busca de lote perto e longe da rua contra a conta feita coluna a coluna (Regras 415 e 420). */
class FreeGroundSearchTest {

    private static final int MIN_X = -7;
    private static final int MIN_Z = 30;
    private static final int WIDTH = 19;
    private static final int DEPTH = 14;

    private final Map<List<Integer>, Integer> heights = new HashMap<>();

    /** Um terreno ondulado e cheio de buracos, com poucas colunas de rua. */
    private FreeGround roughGround(long seed) {
        Random random = new Random(seed);
        FreeGround ground = new FreeGround(MIN_X, MIN_Z, WIDTH, DEPTH);

        for (int x = MIN_X; x < MIN_X + WIDTH; x++) {
            for (int z = MIN_Z; z < MIN_Z + DEPTH; z++) {
                int draw = random.nextInt(40);
                int flag = draw == 0 ? FreeGround.GRAPH : draw == 1 ? FreeGround.ROAD : draw < 5 ? FreeGround.WATER
                        : draw < 8 ? FreeGround.REMOVABLE_TREE : FreeGround.FREE;
                int height = 64 + (x + z) / 6 + random.nextInt(2);

                ground.column(x, z, flag, height);
                heights.put(List.of(x, z), height);
            }
        }
        ground.seal();
        return ground;
    }

    private static boolean isRoad(FreeGround ground, int x, int z) {
        return (ground.flagAt(x, z) & (FreeGround.GRAPH | FreeGround.ROAD)) != 0;
    }

    private static boolean isOpen(FreeGround ground, int x, int z) {
        int flag = ground.flagAt(x, z);

        return flag == FreeGround.FREE || flag == FreeGround.REMOVABLE_TREE;
    }

    private static int[] frontOf(Side door, int x, int z, int sizeX, int sizeZ) {
        return switch (door) {
            case EAST -> new int[] {x + sizeX, z + sizeZ / 2};
            case WEST -> new int[] {x - 1, z + sizeZ / 2};
            case SOUTH -> new int[] {x + sizeX / 2, z + sizeZ};
            case NORTH -> new int[] {x + sizeX / 2, z - 1};
        };
    }

    /** Os passos de cada coluna até as ruas dadas, relaxando até nada mudar. */
    private Map<List<Integer>, Integer> stepsFrom(FreeGround ground, List<List<Integer>> roads) {
        Map<List<Integer>, Integer> steps = new HashMap<>();
        roads.forEach(road -> steps.put(road, 0));

        for (boolean changed = true; changed; ) {
            changed = false;
            for (List<Integer> at : heights.keySet()) {
                if (!isOpen(ground, at.get(0), at.get(1))) {
                    continue;
                }
                for (Side side : Side.values()) {
                    List<Integer> next = List.of(at.get(0) + side.offsetX(), at.get(1) + side.offsetZ());
                    Integer from = steps.get(next);

                    if (from != null && Math.abs(heights.get(next) - heights.get(at)) <= 1
                            && from + 1 < steps.getOrDefault(at, Integer.MAX_VALUE)) {
                        steps.put(at, from + 1);
                        changed = true;
                    }
                }
            }
        }
        return steps;
    }

    private List<List<Integer>> roadsOf(FreeGround ground) {
        return heights.keySet().stream().filter(at -> isRoad(ground, at.get(0), at.get(1))).toList();
    }

    /** O piso do lote, ou vazio quando ele não cabe, não está livre ou passa do desnível. */
    private Integer floorOf(FreeGround ground, int x, int z, int sizeX, int sizeZ, int spread) {
        List<Integer> floors = new ArrayList<>();

        for (int dx = 0; dx < sizeX; dx++) {
            for (int dz = 0; dz < sizeZ; dz++) {
                if (!isOpen(ground, x + dx, z + dz)) {
                    return null;
                }
                floors.add(heights.get(List.of(x + dx, z + dz)));
            }
        }
        floors.sort(null);
        return floors.getLast() - floors.getFirst() > spread ? null : floors.get(floors.size() / 2);
    }

    private static String key(FreeGround.Candidate at) {
        return at.originX() + "," + at.originZ() + " recuo " + at.setback() + " piso " + at.floor();
    }

    private static void assertOrderedByScore(List<FreeGround.Candidate> found) {
        for (int i = 1; i < found.size(); i++) {
            assertTrue(found.get(i - 1).score() <= found.get(i).score(), "fora da ordem da nota em " + i);
        }
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void theFarSearchFindsExactlyTheLotsThatWalkToAStreet(Side door) {
        int lots = 0;

        for (long seed = 1; seed <= 12; seed++) {
            heights.clear();
            FreeGround ground = roughGround(seed);
            Map<List<Integer>, Integer> steps = stepsFrom(ground, roadsOf(ground));

            for (int most : new int[] {3, 6}) {
                List<String> expected = new ArrayList<>();

                for (int x = MIN_X; x < MIN_X + WIDTH; x++) {
                    for (int z = MIN_Z; z < MIN_Z + DEPTH; z++) {
                        Integer floor = floorOf(ground, x, z, 4, 3, 2);
                        int[] front = frontOf(door, x, z, 4, 3);
                        Integer walk = steps.get(List.of(front[0], front[1]));

                        if (floor != null && walk != null && walk <= most) {
                            expected.add(x + "," + z + " recuo " + walk + " piso " + floor);
                        }
                    }
                }

                List<FreeGround.Candidate> found = ground.farCandidates(4, 3, door, most, 2, 0, 36, 10_000, at -> true);

                assertEquals(expected.stream().sorted().toList(), found.stream().map(FreeGroundSearchTest::key).sorted().toList(),
                        "terreno " + seed + ", porta " + door + ", até " + most);
                assertOrderedByScore(found);
                lots += found.size();

                for (FreeGround.Candidate at : found) {
                    int[] front = frontOf(door, at.originX(), at.originZ(), 4, 3);
                    List<Integer> road = List.of(at.roadX(), at.roadZ());

                    assertTrue(isRoad(ground, at.roadX(), at.roadZ()), "não é rua: " + at);
                    assertEquals(at.setback(), stepsFrom(ground, List.of(road)).get(List.of(front[0], front[1])),
                            "a rua do lote não é a do caminho medido: " + at);
                }
            }
        }
        assertTrue(lots > 100, "o terreno precisa ter lote para medir: " + lots);
    }

    @ParameterizedTest
    @EnumSource(Side.class)
    void theNearSearchGoesStraightFromTheDoorToTheStreet(Side door) {
        int lots = 0;

        for (long seed = 1; seed <= 12; seed++) {
            heights.clear();
            FreeGround ground = roughGround(seed);
            List<String> expected = new ArrayList<>();

            for (int x = MIN_X; x < MIN_X + WIDTH; x++) {
                for (int z = MIN_Z; z < MIN_Z + DEPTH; z++) {
                    Integer floor = floorOf(ground, x, z, 3, 4, 2);

                    if (floor == null) {
                        continue;
                    }

                    int[] at = frontOf(door, x, z, 3, 4);
                    int walk = 0;

                    while (walk < 3 && isOpen(ground, at[0], at[1])) {
                        at[0] += door.offsetX();
                        at[1] += door.offsetZ();
                        walk++;
                    }
                    if (isRoad(ground, at[0], at[1])) {
                        expected.add(x + "," + z + " recuo " + walk + " piso " + floor);
                    }
                }
            }

            List<FreeGround.Candidate> found = ground.candidates(3, 4, door, 3, 2, 0, 36, 10_000);

            assertEquals(expected.stream().sorted().toList(), found.stream().map(FreeGroundSearchTest::key).sorted().toList(),
                    "terreno " + seed + ", porta " + door);
            assertOrderedByScore(found);
            lots += found.size();
        }
        assertTrue(lots > 20, "o terreno precisa ter lote para medir: " + lots);
    }

    /** A medida guardada com poucos passos não serve para muitos, e a de muitos continua respeitando o limite menor. */
    @Test
    void askingFartherMeasuresAgainAndAskingNearerStillObeysTheLimit() {
        FreeGround ground = roughGround(3);
        FreeGround fresh = roughGround(3);
        List<FreeGround.Candidate> near = ground.farCandidates(3, 3, Side.SOUTH, 2, 2, 0, 36, 10_000, at -> true);
        List<FreeGround.Candidate> far = ground.farCandidates(3, 3, Side.SOUTH, 7, 2, 0, 36, 10_000, at -> true);

        assertTrue(far.size() > near.size(), "o terreno precisa de lote além de 2 passos");
        assertEquals(fresh.farCandidates(3, 3, Side.SOUTH, 7, 2, 0, 36, 10_000, at -> true), far);
        assertEquals(near, ground.farCandidates(3, 3, Side.SOUTH, 2, 2, 0, 36, 10_000, at -> true));
    }

    @Test
    void theLimitKeepsTheBestAndTheFilterRunsBeforeIt() {
        FreeGround ground = roughGround(3);
        List<FreeGround.Candidate> all = ground.farCandidates(3, 3, Side.SOUTH, 7, 2, 0, 36, 10_000, at -> true);

        assertTrue(all.size() > 3);
        assertEquals(all.subList(0, 3), ground.farCandidates(3, 3, Side.SOUTH, 7, 2, 0, 36, 3, at -> true));

        FreeGround.Candidate last = all.getLast();
        assertEquals(List.of(last), ground.farCandidates(3, 3, Side.SOUTH, 7, 2, 0, 36, 1, last::equals));
    }

    /** Regra 772: com lote de sobra, só os da frente são medidos, e são os mesmos da procura sem limite. */
    @ParameterizedTest
    @EnumSource(Side.class)
    void theSearchMeasuresOnlyTheLotsItReturns(Side door) {
        int compared = 0;

        for (long seed = 1; seed <= 12; seed++) {
            FreeGround ground = roughGround(seed);

            for (boolean away : new boolean[] {false, true}) {
                int[] asked = {0};
                java.util.function.Predicate<FreeGround.Candidate> allowed = at -> {
                    asked[0]++;
                    return at.originX() % 5 != 0;
                };
                List<FreeGround.Candidate> all = away
                        ? ground.farCandidates(3, 3, door, 6, 2, 0, 36, 10_000, at -> at.originX() % 5 != 0)
                        : ground.candidates(3, 3, door, 3, 2, 0, 36, 10_000, at -> at.originX() % 5 != 0);
                List<FreeGround.Candidate> best = away ? ground.farCandidates(3, 3, door, 6, 2, 0, 36, 4, allowed)
                        : ground.candidates(3, 3, door, 3, 2, 0, 36, 4, allowed);

                assertEquals(all.subList(0, Math.min(4, all.size())), best, "terreno " + seed + ", porta " + door);

                if (all.size() > 12) {
                    compared++;
                    assertTrue(asked[0] <= 12, "mediu " + asked[0] + " lotes de " + all.size() + " para devolver 4");
                }
            }
        }
        assertTrue(compared > 5, "o terreno precisa ter lote de sobra: " + compared);
    }
}
