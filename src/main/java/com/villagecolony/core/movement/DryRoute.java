package com.villagecolony.core.movement;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Optional;

/**
 * A volta a seco até um destino — Regra 698. Uma busca em largura parte do destino pela grade de alturas da superfície e
 * diz, de cada coluna, qual é a próxima. Vizinho serve quando está seco e o degrau é de até {@link #MAX_STEP}; a
 * diagonal só vale com os dois lados secos. A até {@link #LOOSE} blocos do destino o degrau para cima não conta: ele pode
 * estar dentro de uma casa, e a altura da coluna é a do telhado. O chão muito abaixo do destino segue fechado.
 *
 * <p>Puro: as alturas vêm de fora, e a coluna molhada ou descarregada vem como {@link #WET}.
 */
public final class DryRoute {

    /** A altura da coluna em que não se anda. */
    public static final int WET = Integer.MIN_VALUE;

    /** O degrau que o aldeão da colônia vence. */
    static final int MAX_STEP = 2;

    /** Até onde do destino, e de quem anda, a altura da casa não fecha a passagem. */
    static final int LOOSE = 8;

    private static final int[][] WAYS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private final int minX;
    private final int minZ;
    private final int width;
    private final int depth;
    private final int[] tops;
    private final int[] next;
    private final int[] steps;

    private DryRoute(int[] tops, int minX, int minZ, int width) {
        this.minX = minX;
        this.minZ = minZ;
        this.width = width;
        this.depth = tops.length / width;
        this.tops = tops;
        this.next = new int[width * depth];
        this.steps = new int[width * depth];
        Arrays.fill(steps, -1);
    }

    /** Um ponto da volta. */
    public record Column(int x, int z) {
    }

    /**
     * As voltas de toda coluna da grade até o destino, dado pelos pés; {@code tops} traz o bloco de cima de cada coluna, em
     * linhas de {@code width} colunas.
     */
    public static DryRoute to(int[] tops, int minX, int minZ, int width, int toX, int toY, int toZ) {
        DryRoute route = new DryRoute(tops, minX, minZ, width);
        route.spread(toX - minX, toY - 1, toZ - minZ);

        return route;
    }

    /** Se a grade tem esta coluna. */
    public boolean covers(int x, int z) {
        return x >= minX && z >= minZ && x < minX + width && z < minZ + depth;
    }

    private void spread(int toX, int floor, int toZ) {
        int start = nearest(toX, toZ, at -> tops[at] != WET);

        if (start < 0) {
            return;
        }

        Deque<Integer> open = new ArrayDeque<>();
        steps[start] = 0;
        next[start] = start;
        open.add(start);

        while (!open.isEmpty()) {
            int at = open.poll();
            int x = at % width;
            int z = at / width;

            for (int[] way : WAYS) {
                int nx = x + way[0];
                int nz = z + way[1];

                if (nx < 0 || nz < 0 || nx >= width || nz >= depth) {
                    continue;
                }

                int to = nz * width + nx;
                boolean loose = Math.max(Math.abs(nx - toX), Math.abs(nz - toZ)) <= LOOSE
                        && Math.min(tops[to], tops[at]) >= floor - MAX_STEP;

                if (steps[to] >= 0 || tops[to] == WET || (!loose && Math.abs(tops[to] - tops[at]) > MAX_STEP)
                        || tops[z * width + nx] == WET || tops[nz * width + x] == WET) {
                    continue;
                }

                steps[to] = steps[at] + 1;
                next[to] = at;
                open.add(to);
            }
        }
    }

    /**
     * O ponto da volta a cerca de {@code length} passos de quem está com os pés neste ponto; vazio quando não há volta
     * a seco. Quem está numa casa parte da coluna mais perto que tenha a altura dele, com folga de {@link #LOOSE}. A distância
     * que falta dali ao destino é múltipla de {@code grid}, então o ponto não muda a cada bloco andado.
     */
    public Optional<Column> leg(int fromX, int fromY, int fromZ, int length, int grid) {
        int at = nearest(fromX - minX, fromZ - minZ, column -> steps[column] >= 0 && Math.abs(tops[column] + 1 - fromY) <= LOOSE);

        if (at < 0) {
            return Optional.empty();
        }

        int goal = Math.max(0, Math.ceilDiv(steps[at] - length, grid) * grid);

        while (steps[at] > goal) {
            at = next[at];
        }

        return Optional.of(new Column(minX + at % width, minZ + at / width));
    }

    /** A coluna aceita mais perto, em anéis de até {@link #LOOSE} blocos; -1 sem nenhuma. */
    private int nearest(int x, int z, java.util.function.IntPredicate accepts) {
        for (int radius = 0; radius <= LOOSE; radius++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    int atX = x + dx;
                    int atZ = z + dz;

                    if (Math.max(Math.abs(dx), Math.abs(dz)) == radius && atX >= 0 && atZ >= 0 && atX < width && atZ < depth
                            && accepts.test(atZ * width + atX)) {
                        return atZ * width + atX;
                    }
                }
            }
        }

        return -1;
    }
}
