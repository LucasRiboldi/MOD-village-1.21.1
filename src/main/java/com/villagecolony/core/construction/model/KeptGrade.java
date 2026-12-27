package com.villagecolony.core.construction.model;

/**
 * O alvo que fica de uma leitura do plano de alturas para a outra — Regra 588 (autor 2026-12-22, jogo da 0.4.294: 4.714
 * colunas niveladas em seis dias e a fila só 2.241 menor, porque o alvo de umas 2.000 mudava a cada dia). O alvo sai da
 * média do chão de hoje; feito um pedaço, a média muda. Aqui a coluna já planejada guarda a altura dela, e só muda perto
 * do que mudou de papel: construção, porta ou rua do grafo. A coluna pronta não muda nem ali (Regra 651). Puro, sem Minecraft.
 */
public final class KeptGrade {

    /** Fora do plano. */
    public static final int OUT = Integer.MIN_VALUE;

    /** Chão livre ou caminho: um vira o outro sem mudar o plano. */
    public static final int GROUND = Integer.MIN_VALUE + 2;

    /** Até onde a mudança de papel refaz o alvo em volta, em blocos: o mesmo alcance do limite de corte. */
    public static final int RADIUS = CutLimit.RADIUS;

    private final int minX;
    private final int minZ;
    private final int[][] target;
    private final int[][] roles;

    /**
     * @param minX o {@code x} do mundo da coluna 0
     * @param minZ o {@code z} do mundo da coluna 0
     * @param target o alvo de cada coluna
     * @param roles o papel de cada coluna ({@link #OUT}, {@link #GROUND} ou a altura que a estrutura pede, com a rua)
     */
    public KeptGrade(int minX, int minZ, int[][] target, int[][] roles) {
        this.minX = minX;
        this.minZ = minZ;
        this.target = target;
        this.roles = roles;
    }

    /** O papel da coluna do plano: a altura que a estrutura pede, ou {@link CutLimit#NONE}, e se é rua do grafo. */
    public static int role(int structure, boolean line) {
        return (structure == CutLimit.NONE ? GROUND : structure * 2) + (line ? 1 : 0);
    }

    /**
     * O alvo novo com o guardado por cima, onde nada mudou de papel a até {@value #RADIUS} blocos e na coluna pronta
     * ({@link #ready}).
     *
     * @param fresh o alvo de agora; não muda
     * @param now o papel de agora de cada coluna
     * @param today a altura de hoje de cada coluna
     */
    public int[][] over(int[][] fresh, int[][] now, int[][] today, int atX, int atZ) {
        int width = fresh.length;
        int depth = fresh[0].length;
        int[][] changed = new int[width + 1][depth + 1];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                int before = roleAt(x + atX, z + atZ);
                boolean differs = before != OUT && now[x][z] != OUT && before != now[x][z];

                changed[x + 1][z + 1] = (differs ? 1 : 0) + changed[x][z + 1] + changed[x + 1][z] - changed[x][z];
            }
        }

        boolean[][] ready = ready(now, today, atX, atZ);
        int[][] merged = new int[width][depth];

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                boolean stands = now[x][z] != OUT && roleAt(x + atX, z + atZ) != OUT && (ready[x][z] || !anyChanged(changed, x, z));

                merged[x][z] = stands ? target[x + atX - minX][z + atZ - minZ] : fresh[x][z];
            }
        }

        return merged;
    }

    /** As colunas que já chegaram ao alvo guardado e não mudaram de papel: elas ficam, com obra nova ao lado ou não (Regra 651). */
    public boolean[][] ready(int[][] now, int[][] today, int atX, int atZ) {
        boolean[][] ready = new boolean[now.length][now[0].length];

        for (int x = 0; x < now.length; x++) {
            for (int z = 0; z < now[0].length; z++) {
                ready[x][z] = now[x][z] != OUT && roleAt(x + atX, z + atZ) == now[x][z]
                        && target[x + atX - minX][z + atZ - minZ] == today[x][z];
            }
        }

        return ready;
    }

    private int roleAt(int x, int z) {
        int dx = x - minX;
        int dz = z - minZ;

        return dx < 0 || dz < 0 || dx >= roles.length || dz >= roles[0].length ? OUT : roles[dx][dz];
    }

    private static boolean anyChanged(int[][] sums, int x, int z) {
        int fromX = Math.max(0, x - RADIUS);
        int fromZ = Math.max(0, z - RADIUS);
        int toX = Math.min(sums.length - 1, x + RADIUS + 1);
        int toZ = Math.min(sums[0].length - 1, z + RADIUS + 1);

        return sums[toX][toZ] - sums[fromX][toZ] - sums[toX][fromZ] + sums[fromX][fromZ] > 0;
    }
}
