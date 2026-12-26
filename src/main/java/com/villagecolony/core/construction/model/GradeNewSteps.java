package com.villagecolony.core.construction.model;

import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * O plano não cria degrau onde o chão de hoje não tem — Regra 745, ADR-104. O degrau de 2 ou mais que só o plano faz some assim: uma das
 * duas colunas volta, bloco a bloco, na direção do chão de hoje. O trecho que mudou só vale quando sobra menos degrau do que no plano;
 * entre duas construções sem espaço para a escada, continua o muro no meio do vão (Regra 687). A última conferência do plano
 * (Regra 759) faz o mesmo só com o degrau de {@value #WALL} ou mais. Puro, sem Minecraft.
 */
final class GradeNewSteps {

    /** O degrau que é paredão: nem pulando se sobe. */
    static final int WALL = 3;

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final int[][] target;
    private final int[][] natural;
    private final int[][] eased;
    private final boolean[][] ground;
    private final boolean[][] fixed;
    private final boolean[][] street;
    /** O menor degrau que conta. */
    private final int least;
    private final int width;
    private final int depth;

    private GradeNewSteps(int[][] target, int[][] natural, boolean[][] ground, boolean[][] fixed, boolean[][] street,
                          int least) {
        this.target = target;
        this.natural = natural;
        this.ground = ground;
        this.fixed = fixed;
        this.street = street;
        this.least = least;
        width = target.length;
        depth = target[0].length;
        eased = new int[width][];

        for (int x = 0; x < width; x++) {
            eased[x] = target[x].clone();
        }
    }

    /**
     * O plano sem os degraus novos que dá para tirar.
     *
     * @param target a altura decidida; não muda
     * @param natural o chão de hoje
     * @param ground se a coluna é chão que conta: a que o plano decide e a que só segura o vizinho
     * @param fixed se a altura decidida da coluna não muda: a faixa colada, a frente de porta e a que o plano não mexe
     * @param street se a coluna é de rua, que cede por último
     */
    static int[][] without(int[][] target, int[][] natural, boolean[][] ground, boolean[][] fixed, boolean[][] street) {
        return without(target, natural, ground, fixed, street, 2);
    }

    /** O mesmo, só com os degraus de {@code least} blocos ou mais. */
    static int[][] without(int[][] target, int[][] natural, boolean[][] ground, boolean[][] fixed, boolean[][] street, int least) {
        GradeNewSteps steps = new GradeNewSteps(target, natural, ground, fixed, street, least);

        steps.ease();
        steps.keepTheBetter();

        return steps.eased;
    }

    /** Quantos degraus de {@code least} ou mais o plano tem onde o chão de hoje não tem. */
    static int count(int[][] target, int[][] natural, boolean[][] ground, int least) {
        GradeNewSteps steps = new GradeNewSteps(target, natural, ground, ground, ground, least);
        int count = 0;

        for (int x = 0; x < steps.width; x++) {
            for (int z = 0; z < steps.depth; z++) {
                count += (steps.isNew(x, z, x + 1, z) ? 1 : 0) + (steps.isNew(x, z, x, z + 1) ? 1 : 0);
            }
        }

        return count;
    }

    private void ease() {
        Deque<int[]> open = new ArrayDeque<>();

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                open.add(new int[] {x, z});
            }
        }

        while (!open.isEmpty()) {
            int[] at = open.remove();

            for (int[] side : SIDES) {
                int x = at[0] + side[0];
                int z = at[1] + side[1];

                while (isNew(at[0], at[1], x, z)) {
                    int[] moved = goingBack(at, new int[] {x, z});

                    if (moved == null) {
                        break;
                    }

                    eased[moved[0]][moved[1]] += Integer.signum(natural[moved[0]][moved[1]] - eased[moved[0]][moved[1]]);
                    open.add(moved);
                }
            }
        }
    }

    /** Se há um degrau que conta entre as duas colunas e o chão de hoje não o tem. */
    private boolean isNew(int x, int z, int otherX, int otherZ) {
        return counts(x, z) && counts(otherX, otherZ) && Math.abs(natural[x][z] - natural[otherX][otherZ]) < least
                && Math.abs(eased[x][z] - eased[otherX][otherZ]) >= least;
    }

    private boolean counts(int x, int z) {
        return x >= 0 && z >= 0 && x < width && z < depth && ground[x][z];
    }

    /** A que volta um bloco: a que não é rua, e entre iguais a mais longe do chão de hoje; nula quando nenhuma pode. */
    private int @Nullable [] goingBack(int[] one, int[] other) {
        int first = distance(one);
        int second = distance(other);

        if (first == 0 && second == 0) {
            return null;
        }
        if (first == 0 || second == 0) {
            return first == 0 ? other : one;
        }
        if (street[one[0]][one[1]] != street[other[0]][other[1]]) {
            return street[one[0]][one[1]] ? other : one;
        }

        return second > first ? other : one;
    }

    /** Quantos blocos a coluna ainda pode voltar. */
    private int distance(int[] at) {
        return fixed[at[0]][at[1]] ? 0 : Math.abs(eased[at[0]][at[1]] - natural[at[0]][at[1]]);
    }

    /** Cada trecho que mudou fica com a altura decidida quando a nova não tem menos degraus, ou tem paredão mais alto (Regra 759). */
    private void keepTheBetter() {
        boolean[][] seen = new boolean[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (!seen[x][z] && eased[x][z] != target[x][z]) {
                    List<int[]> stretch = stretch(x, z, seen);

                    if (steps(stretch, eased) >= steps(stretch, target)
                            || (least == WALL && tallest(stretch, eased) > tallest(stretch, target))) {
                        stretch.forEach(at -> eased[at[0]][at[1]] = target[at[0]][at[1]]);
                    }
                }
            }
        }
    }

    private List<int[]> stretch(int x, int z, boolean[][] seen) {
        List<int[]> found = new ArrayList<>(List.of(new int[] {x, z}));

        seen[x][z] = true;

        for (int i = 0; i < found.size(); i++) {
            for (int[] side : SIDES) {
                int nextX = found.get(i)[0] + side[0];
                int nextZ = found.get(i)[1] + side[1];

                if (counts(nextX, nextZ) && !seen[nextX][nextZ] && eased[nextX][nextZ] != target[nextX][nextZ]) {
                    seen[nextX][nextZ] = true;
                    found.add(new int[] {nextX, nextZ});
                }
            }
        }

        return found;
    }

    /** O maior degrau que toca o trecho. */
    private int tallest(List<int[]> stretch, int[][] heights) {
        int tallest = 0;

        for (int[] at : stretch) {
            for (int[] side : SIDES) {
                if (counts(at[0] + side[0], at[1] + side[1])) {
                    tallest = Math.max(tallest, Math.abs(heights[at[0]][at[1]] - heights[at[0] + side[0]][at[1] + side[1]]));
                }
            }
        }

        return tallest;
    }

    /** Quantos degraus que contam tocam o trecho; o de dentro dele conta dos dois lados, nas duas contas. */
    private int steps(List<int[]> stretch, int[][] heights) {
        int steps = 0;

        for (int[] at : stretch) {
            for (int[] side : SIDES) {
                int x = at[0] + side[0];
                int z = at[1] + side[1];

                if (counts(x, z) && Math.abs(heights[at[0]][at[1]] - heights[x][z]) >= least) {
                    steps += target[x][z] == eased[x][z] ? 2 : 1;
                }
            }
        }

        return steps;
    }
}
