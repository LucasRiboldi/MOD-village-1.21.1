package com.villagecolony.core.construction.model;

import java.util.Map;
import java.util.TreeMap;

/**
 * Os patamares com que a vila em morro nasce — Regra 747, ADR-104. O chão do miolo é arredondado em faixas de {@value #STEP} em
 * {@value #STEP} blocos de altura, pela média do terreno em volta, e cada peça assenta na altura da faixa dela. Entre duas faixas o
 * próprio chão desce em degraus de 1 ({@link VillageSurface}): não há bloco de escada. Puro, sem Minecraft.
 *
 * <p>A coluna que muda anda no máximo {@value #MOST} blocos. A margem da água fica natural, e o chão seco nunca desce ao nível dela. A
 * vila com menos de {@value #STEP} blocos de desnível não tem faixas.
 */
public final class VillageTerraces {

    /** De quantos em quantos blocos de altura fica um patamar. */
    public static final int STEP = 4;

    /** Quanto uma coluna sobe ou desce até o patamar, no máximo. */
    static final int MOST = 4;

    /** O raio da média que decide a faixa da coluna: um calombo não vira patamar. */
    static final int AROUND = 8;

    /** A vila sem patamares: nenhuma altura muda. */
    public static final VillageTerraces NONE = new VillageTerraces(false, 0, 0);

    private final boolean on;

    private final int base;

    private final int sea;

    private VillageTerraces(boolean on, int base, int sea) {
        this.on = on;
        this.base = base;
        this.sea = sea;
    }

    /**
     * Arredonda em patamares o chão do miolo, em {@code natural}, e devolve as alturas deles.
     *
     * @param natural a altura de cada coluna; só a do chão livre do miolo muda
     * @param sea a altura do bloco de água do mar: a coluna e a casa que estão nela ou acima não passam para baixo
     */
    public static VillageTerraces cut(int[][] natural, VillageSurface.Kind[][] kinds, VillageCore core, int sea) {
        int[][] mean = means(natural, kinds, core);
        Map<Integer, Integer> heights = new TreeMap<>();

        for (int x = 0; x < mean.length; x++) {
            for (int z = 0; z < mean[x].length; z++) {
                if (isGround(kinds, core, x, z)) {
                    heights.merge(mean[x][z], 1, Integer::sum);
                }
            }
        }

        int[] levels = heights.keySet().stream().mapToInt(Integer::intValue).toArray();

        if (levels.length == 0 || levels[levels.length - 1] - levels[0] < STEP) {
            return NONE;
        }

        VillageTerraces terraces = new VillageTerraces(true, baseOf(heights), sea);
        int[][] water = VillageBlend.waterDistance(kinds);

        for (int x = 0; x < mean.length; x++) {
            for (int z = 0; z < mean[x].length; z++) {
                if (isGround(kinds, core, x, z) && water[x][z] > VillageBlend.WATER_FADE) {
                    int ground = natural[x][z];
                    int near = Math.max(ground - MOST, Math.min(ground + MOST, terraces.nearest(mean[x][z])));

                    natural[x][z] = Math.max(Math.min(ground, sea), near);
                }
            }
        }

        return terraces;
    }

    /**
     * O piso da peça: o patamar mais perto do que ela pede, entre {@code low} e {@code high}, que as peças já assentadas deixam. O
     * patamar a mais de uma faixa do pedido não serve, porque a fila de casas coladas afundaria inteira no da primeira, e o abaixo do
     * nível do mar também não, para a casa em chão seco. Aí vale a altura mais perto do pedido.
     */
    int floorFor(int wanted, int low, int high) {
        int lowest = Math.max(low, Math.min(wanted, sea));

        for (int step = 0; on && step <= STEP; step += STEP) {
            for (int terrace : new int[] {nearest(wanted) - step, nearest(wanted) + step}) {
                if (terrace >= lowest && terrace <= high && Math.abs(terrace - wanted) <= STEP) {
                    return terrace;
                }
            }
        }

        return Math.max(low, Math.min(high, wanted));
    }

    /** O patamar mais perto da altura; no meio do caminho, o de cima. */
    private int nearest(int height) {
        return base + Math.floorDiv(height - base + STEP / 2, STEP) * STEP;
    }

    /** Onde começam as faixas: na altura em que mais chão da vila já está num patamar. */
    private static int baseOf(Map<Integer, Integer> heights) {
        int[] columns = new int[STEP];

        heights.forEach((height, count) -> columns[Math.floorMod(height, STEP)] += count);

        int base = 0;

        for (int i = 1; i < STEP; i++) {
            base = columns[i] > columns[base] ? i : base;
        }

        return base;
    }

    private static boolean isGround(VillageSurface.Kind[][] kinds, VillageCore core, int x, int z) {
        return core.contains(x, z) && kinds[x][z] == VillageSurface.Kind.FREE;
    }

    /** A altura média do chão livre num quadrado em volta de cada coluna do miolo. */
    private static int[][] means(int[][] natural, VillageSurface.Kind[][] kinds, VillageCore core) {
        int width = natural.length;
        int depth = natural[0].length;
        long[][] sum = new long[width + 1][depth + 1];
        int[][] count = new int[width + 1][depth + 1];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                boolean free = kinds[x][z] == VillageSurface.Kind.FREE;

                sum[x + 1][z + 1] = sum[x][z + 1] + sum[x + 1][z] - sum[x][z] + (free ? natural[x][z] : 0);
                count[x + 1][z + 1] = count[x][z + 1] + count[x + 1][z] - count[x][z] + (free ? 1 : 0);
            }
        }

        int[][] means = new int[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                if (isGround(kinds, core, x, z)) {
                    int fromX = Math.max(0, x - AROUND);
                    int fromZ = Math.max(0, z - AROUND);
                    int toX = Math.min(width, x + AROUND + 1);
                    int toZ = Math.min(depth, z + AROUND + 1);
                    long total = sum[toX][toZ] - sum[fromX][toZ] - sum[toX][fromZ] + sum[fromX][fromZ];
                    int columns = count[toX][toZ] - count[fromX][toZ] - count[toX][fromZ] + count[fromX][fromZ];

                    means[x][z] = (int) Math.round(total / (double) columns);
                }
            }
        }

        return means;
    }
}
