package com.villagecolony.core.construction.model;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.Size;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras 586 e 587: o alvo fecha em rampa de 1 em 1, sem cortar mais fundo do que o limite da Regra 556 deixa. */
class GradeRampsTest {

    private static final int SIDE = 24;

    private static int[][] flat(int side, int y) {
        int[][] grid = new int[side][side];

        for (int[] row : grid) {
            Arrays.fill(row, y);
        }

        return grid;
    }

    private static GradePlan.Kind[][] free(int side) {
        GradePlan.Kind[][] kinds = new GradePlan.Kind[side][side];

        for (GradePlan.Kind[] row : kinds) {
            Arrays.fill(row, GradePlan.Kind.FREE);
        }

        return kinds;
    }

    private static int steps(int[][] grid, GradePlan.Kind[][] kinds) {
        int steps = 0;

        for (int x = 0; x < grid.length; x++) {
            for (int z = 0; z < grid[0].length; z++) {
                if (kinds[x][z] == GradePlan.Kind.OUT) {
                    continue;
                }
                steps += x + 1 < grid.length && kinds[x + 1][z] != GradePlan.Kind.OUT
                        && Math.abs(grid[x + 1][z] - grid[x][z]) > 1 ? 1 : 0;
                steps += z + 1 < grid[0].length && kinds[x][z + 1] != GradePlan.Kind.OUT
                        && Math.abs(grid[x][z + 1] - grid[x][z]) > 1 ? 1 : 0;
            }
        }

        return steps;
    }

    /** A ravina que o limite de corte protege tinha parede reta até o fundo; agora o fundo sobe em rampa e o platô fica. */
    @Test
    void aTrappedCutClosesInARampWithoutDiggingThePlateau() {
        int[][] natural = flat(SIDE, 65);

        for (int x = 11; x <= 14; x++) {
            Arrays.fill(natural[x], 58);
        }

        GradePlan.Kind[][] kinds = free(SIDE);
        GradePlan plan = new GradePlan(SIDE, SIDE);
        boolean[][] soil = new boolean[SIDE][SIDE];

        for (int x = 0; x < SIDE; x++) {
            Arrays.fill(soil[x], true);
            for (int z = 0; z < SIDE; z++) {
                plan.ground(x, z, natural[x][z]);
            }
        }

        int[][] limited = plan.plan().target();
        CutLimit.apply(natural, limited, soil, CutLimit.noAccess(SIDE, SIDE));

        assertTrue(steps(limited, kinds) > 0, "o limite de corte sozinho deixa parede");

        int[][] closed = GradeRamps.close(limited, kinds, GradeRamps.none(SIDE, SIDE), GradeRamps.none(SIDE, SIDE),
                new boolean[SIDE][SIDE]);

        assertEquals(0, steps(closed, kinds));
        assertEquals(65, closed[9][12]);
        assertEquals(65, closed[16][12]);
    }

    /** Duas casas coladas, 5 de diferença: as faixas vão ao meio, e a porta de cada uma fica na altura dela. */
    @Test
    void theBandsOfTwoTouchingHousesMeetInTheMiddle() {
        int[][] limited = flat(SIDE, 60);
        int[][] soft = GradeRamps.none(SIDE, SIDE);
        int[][] firm = GradeRamps.none(SIDE, SIDE);
        GradePlan.Kind[][] kinds = free(SIDE);

        // A de baixo ocupa x 3..9 e a de cima x 12..18; as faixas são x = 10 e x = 11.
        band(kinds, soft, limited, 3, 9, 60);
        band(kinds, soft, limited, 12, 18, 65);
        firm[6][5] = 60;
        firm[15][5] = 65;

        int[][] closed = GradeRamps.close(limited, kinds, soft, firm, new boolean[SIDE][SIDE]);

        assertEquals(0, steps(closed, kinds));
        assertEquals(60, closed[6][5]);
        assertEquals(65, closed[15][5]);
        assertTrue(Math.abs(closed[10][10] - closed[11][10]) <= 1);
    }

    private static void band(GradePlan.Kind[][] kinds, int[][] soft, int[][] limited, int minX, int maxX, int level) {
        for (int x = minX - 1; x <= maxX + 1; x++) {
            for (int z = 5; z <= 15; z++) {
                boolean inside = x >= minX && x <= maxX && z >= 6 && z <= 14;

                kinds[x][z] = inside ? GradePlan.Kind.OUT : GradePlan.Kind.ANCHOR;
                soft[x][z] = inside ? CutLimit.NONE : level;
                limited[x][z] = level;
            }
        }
    }

    @Test
    void whatCannotBeMovedStaysAndTheGroundClimbsToIt() {
        int[][] limited = flat(SIDE, 60);
        boolean[][] held = new boolean[SIDE][SIDE];

        limited[12][12] = 64;
        held[12][12] = true;

        int[][] closed = GradeRamps.close(limited, free(SIDE), GradeRamps.none(SIDE, SIDE), GradeRamps.none(SIDE, SIDE), held);

        assertEquals(64, closed[12][12]);
        assertEquals(63, closed[13][12]);
        assertEquals(60, closed[16][12]);
    }

    /** Regra 589: o tronco fica fora do plano, e o chão em volta dele sobe até um bloco abaixo da base, em rampa. */
    @Test
    void theGroundAroundATrunkClimbsToItsBase() {
        int[][] limited = flat(SIDE, 60);
        int[][] trunks = GradeRamps.none(SIDE, SIDE);
        GradePlan.Kind[][] kinds = free(SIDE);

        kinds[12][12] = GradePlan.Kind.OUT;
        kinds[12][13] = GradePlan.Kind.OUT;
        trunks[12][12] = 64;
        trunks[0][0] = 58;
        kinds[0][0] = GradePlan.Kind.OUT;

        GradeRamps.aroundTrees(limited, kinds, trunks);

        int[][] closed = GradeRamps.close(limited, kinds, GradeRamps.none(SIDE, SIDE), GradeRamps.none(SIDE, SIDE),
                new boolean[SIDE][SIDE]);

        assertEquals(63, closed[11][12]);
        assertEquals(63, closed[13][12]);
        assertEquals(63, closed[12][11]);
        assertEquals(60, closed[12][13]);
        assertEquals(62, closed[14][12]);
        assertEquals(60, closed[1][0]);
        assertEquals(0, steps(closed, kinds));
    }

    /** Sem nada preso, qualquer alvo com quaisquer faixas em conflito fecha em degrau de no máximo 1. */
    @Property(tries = 300)
    void everyReliefClosesInStepsOfOne(@ForAll @Size(64) List<@IntRange(min = 50, max = 70) Integer> heights,
                                       @ForAll @Size(64) List<@IntRange(min = 0, max = 9) Integer> roles) {
        int[][] limited = new int[8][8];
        int[][] soft = GradeRamps.none(8, 8);
        GradePlan.Kind[][] kinds = free(8);

        for (int at = 0; at < 64; at++) {
            limited[at / 8][at % 8] = heights.get(at);
            if (roles.get(at) == 0) {
                kinds[at / 8][at % 8] = GradePlan.Kind.OUT;
            } else if (roles.get(at) == 1) {
                kinds[at / 8][at % 8] = GradePlan.Kind.ANCHOR;
                soft[at / 8][at % 8] = heights.get(at);
            }
        }

        assertEquals(0, steps(GradeRamps.close(limited, kinds, soft, GradeRamps.none(8, 8), new boolean[8][8]), kinds));
    }

    /** Sem faixa de estrutura, nenhuma coluna desce: o fecho só aterra, e a Regra 556 continua inteira. */
    @Property(tries = 300)
    void closingNeverDigsBelowTheLimit(@ForAll @Size(64) List<@IntRange(min = 50, max = 70) Integer> heights) {
        int[][] limited = new int[8][8];

        for (int at = 0; at < 64; at++) {
            limited[at / 8][at % 8] = heights.get(at);
        }

        int[][] closed = GradeRamps.close(limited, free(8), GradeRamps.none(8, 8), GradeRamps.none(8, 8), new boolean[8][8]);

        for (int at = 0; at < 64; at++) {
            assertTrue(closed[at / 8][at % 8] >= limited[at / 8][at % 8]);
        }
    }
}
