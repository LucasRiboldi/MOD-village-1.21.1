package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.GradeSides;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Os lados por onde se chega ao lote aplainado (Regra 459, ADR-064): o lote vale com 2 lados ou mais acessíveis,
 * ligados entre si por fora da pegada.
 *
 * <p>Um lado é acessível quando uma coluna logo fora dele fica, depois da terraplanagem, a até 1 bloco da base. A
 * altura depois da obra é a do corredor da Regra 131 ({@link LotTerraform#cutRing}): a coluna a {@code d} blocos da
 * pegada que pode ser cortada desce até {@code base + d - 1}; o aterro não sai da pegada, então a coluna abaixo
 * fica como está. Dois lados acessíveis contam quando se anda de um ao outro pela faixa de 2 blocos em volta do
 * lote, com degrau de no máximo 1, em até {@link #MAX_STEPS} passos. O lado da rua é um deles na prática: a rua
 * fica na altura da base.
 */
final class LotAccess {

    /** Quantos passos se anda pela faixa em volta do lote para ir de um lado acessível a outro. */
    static final int MAX_STEPS = 16;

    /**
     * Um lote é encosta forte quando mais de uma em cada tantas colunas da volta fica em degrau. Dos 772 lotes aceitos nos
     * jogos de dezembro, 48% não tinham nenhuma; pela estimativa do tamanho da volta, uns 6% passavam de um quarto dela.
     */
    static final int STEEP_SHARE = 4;

    /** Onde a escada do nivelamento acaba, em blocos da pegada (Regra 685), e a largura da faixa em que se confere o fim dela. */
    private static final int STAIR = GradeSides.REACH;
    private static final int STAIR_END = 4;

    /** A largura da faixa em volta da pegada por onde se anda. */
    private static final int BAND = 2;

    private static final int NONE = Integer.MIN_VALUE;

    private LotAccess() {
    }

    /** Quantos lados acessíveis se ligam ao primeiro deles por fora da pegada (0, 1, 2, 3 ou 4). */
    static int reachableSides(ServerWorld world, int originX, int originZ, int sizeX, int sizeZ, int baseY) {
        Map<Long, Integer> height = new HashMap<>();

        for (int dx = -BAND; dx < sizeX + BAND; dx++) {
            for (int dz = -BAND; dz < sizeZ + BAND; dz++) {
                if (dx >= 0 && dx < sizeX && dz >= 0 && dz < sizeZ) {
                    continue;
                }
                int ring = Math.max(dx < 0 ? -dx : Math.max(0, dx - sizeX + 1), dz < 0 ? -dz : Math.max(0, dz - sizeZ + 1));
                height.put(key(dx, dz), heightAfter(world, originX + dx, originZ + dz, baseY, ring));
            }
        }

        int best = 0;

        for (int side = 0; side < 4; side++) {
            int sides = 0;
            boolean[] reached = reachedSides(height, sizeX, sizeZ, baseY, side);
            for (boolean hit : reached) {
                sides += hit ? 1 : 0;
            }
            best = Math.max(best, sides);
        }

        return best;
    }

    /**
     * Se o lote fica em encosta forte — Regra 590: pronta a terraplanagem, mais de um quarto das colunas coladas na
     * pegada tem degrau maior que 1 até a base, ou não tem chão por perto. O chunk fora da memória não conta.
     */
    static boolean isSteep(ServerWorld world, int originX, int originZ, int sizeX, int sizeZ, int baseY) {
        int around = 0;
        int steep = 0;

        for (int dx = -1; dx <= sizeX; dx++) {
            for (int dz = -1; dz <= sizeZ; dz++) {
                if (sideOf(dx, dz, sizeX, sizeZ) < 0 || !world.isChunkLoaded((originX + dx) >> 4, (originZ + dz) >> 4)) {
                    continue;
                }

                around++;
                steep += entrance(heightAfter(world, originX + dx, originZ + dz, baseY, 1), baseY) ? 0 : 1;
            }
        }

        return steep * STEEP_SHARE > around;
    }

    /**
     * Se o lote pediria muro — Regra 746: em mais de um quarto do chão onde a escada acaba, um bloco por coluna a partir da pegada não
     * chega à altura do terreno. Só conta o chão do bioma, em coluna sim, coluna não; o chunk fora da memória não conta.
     */
    static boolean needsAWall(ServerWorld world, int originX, int originZ, int sizeX, int sizeZ, int baseY) {
        int seen = 0;
        int beyond = 0;

        for (int dx = -STAIR; dx < sizeX + STAIR; dx++) {
            for (int dz = -STAIR; dz < sizeZ + STAIR; dz++) {
                int away = Math.max(Math.max(-dx, dx - sizeX + 1), Math.max(-dz, dz - sizeZ + 1));
                int x = originX + dx;
                int z = originZ + dz;

                if (away <= STAIR - STAIR_END || (dx + dz) % 2 != 0 || !world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                BlockPos top = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);

                if (LotGround.isBiomeGround(world, top)) {
                    seen++;
                    beyond += Math.abs(top.getY() - baseY) > away ? 1 : 0;
                }
            }
        }

        return beyond * STEEP_SHARE > seen;
    }

    /** A partir das colunas de entrada do lado {@code start}, quais lados se alcança andando pela faixa. */
    private static boolean[] reachedSides(Map<Long, Integer> height, int sizeX, int sizeZ, int baseY, int start) {
        boolean[] reached = new boolean[4];
        Map<Long, Integer> steps = new HashMap<>();
        ArrayDeque<long[]> queue = new ArrayDeque<>();

        for (Map.Entry<Long, Integer> column : height.entrySet()) {
            int dx = (int) (column.getKey() >> 32);
            int dz = (int) (long) column.getKey();
            if (sideOf(dx, dz, sizeX, sizeZ) == start && entrance(column.getValue(), baseY)) {
                steps.put(column.getKey(), 0);
                queue.add(new long[] {dx, dz});
            }
        }

        while (!queue.isEmpty()) {
            long[] at = queue.poll();
            int dx = (int) at[0];
            int dz = (int) at[1];
            int here = height.get(key(dx, dz));
            int side = sideOf(dx, dz, sizeX, sizeZ);
            if (side >= 0 && entrance(here, baseY)) {
                reached[side] = true;
            }
            int walked = steps.get(key(dx, dz));
            if (walked >= MAX_STEPS) {
                continue;
            }
            for (int[] move : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                long next = key(dx + move[0], dz + move[1]);
                Integer there = height.get(next);
                if (there == null || there == NONE || steps.containsKey(next) || Math.abs(there - here) > 1) {
                    continue;
                }
                steps.put(next, walked + 1);
                queue.add(new long[] {dx + move[0], dz + move[1]});
            }
        }

        return reached;
    }

    /** O lado da coluna colada na pegada, sem as quinas: 0 norte, 1 sul, 2 oeste, 3 leste; -1 fora disso. */
    private static int sideOf(int dx, int dz, int sizeX, int sizeZ) {
        boolean alongX = dx >= 0 && dx < sizeX;
        boolean alongZ = dz >= 0 && dz < sizeZ;
        if (alongX && dz == -1) {
            return 0;
        }
        if (alongX && dz == sizeZ) {
            return 1;
        }
        if (alongZ && dx == -1) {
            return 2;
        }
        if (alongZ && dx == sizeX) {
            return 3;
        }
        return -1;
    }

    /** A coluna colada na pegada é entrada quando fica a até 1 bloco da base. */
    private static boolean entrance(int height, int baseY) {
        return height != NONE && Math.abs(height - baseY) <= 1;
    }

    /** O chão da coluna depois do corredor da Regra 131, ou {@link #NONE} sem chão na janela. */
    private static int heightAfter(ServerWorld world, int x, int z, int baseY, int ring) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return NONE;
        }
        Optional<BlockPos> ground = LotGround.groundInColumn(world, x, z, baseY, LotTerraform.MAX_CUT);
        if (ground.isEmpty()) {
            return NONE;
        }
        int groundY = ground.get().getY();
        int target = baseY + ring - 1;
        if (groundY > target && !VillageRoad.isPaving(world, ground.get())
                && LotTerraform.columnLevels(world, x, z, groundY, target)) {
            return target;
        }
        return groundY;
    }

    private static long key(int dx, int dz) {
        return ((long) dx << 32) | (dz & 0xFFFFFFFFL);
    }
}
