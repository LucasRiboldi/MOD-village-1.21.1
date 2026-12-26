package com.villagecolony.core.construction.model;

import java.util.List;

/**
 * O patamar com que cada casa da vila nasce — Regras 305 e 730, ADR-102: o chão em volta dela, na altura da entrada, por até
 * {@value #WIDTH} blocos. Puro, sem Minecraft.
 *
 * <p>As {@value #LEAST} colunas coladas na casa são sempre dela; na disputa, a casa mais alta. Dali até {@value #WIDTH} a coluna
 * é da casa mais perto e só entra no patamar se:
 *
 * <ul>
 *   <li>sobra chão para descer ou subir em degraus de 1 até cada peça vizinha;</li>
 *   <li>o terreno ali está a no máximo {@value #MOST} blocos da casa: o morro não vira cratera (Regra 556);</li>
 *   <li>não é água: o lago fica no cenário (Regra 347).</li>
 * </ul>
 */
public final class VillageAprons {

    /** Até quantos blocos da casa o chão nasce na altura dela; a mesma medida do nivelamento (Regra 708). */
    public static final int WIDTH = GradeSides.FLAT;

    /** O patamar que toda casa tem, com qualquer vizinhança. */
    public static final int LEAST = 2;

    /** Quanto o patamar tira ou põe do terreno além das colunas coladas, no máximo, em blocos. */
    static final int MOST = 6;

    /** A coluna sem patamar. */
    public static final int NONE = Integer.MIN_VALUE;

    /**
     * Uma peça da vila.
     *
     * @param level a altura da entrada, para a casa; o piso, para as outras
     * @param house se ela tem porta, e por isso patamar
     */
    public record Piece(VillageBlend.Area footprint, int level, boolean house) {
    }

    private VillageAprons() {
    }

    /** A altura do patamar de cada coluna, ou {@link #NONE}; dentro das peças não há patamar. */
    public static int[][] of(int[][] natural, VillageSurface.Kind[][] kinds, List<Piece> pieces) {
        int[][] levels = new int[natural.length][natural[0].length];

        for (int[] column : levels) {
            java.util.Arrays.fill(column, NONE);
        }

        for (Piece piece : pieces) {
            if (!piece.house()) {
                continue;
            }

            VillageBlend.Area area = piece.footprint();

            for (int x = Math.max(0, area.minX() - WIDTH); x <= Math.min(natural.length - 1, area.maxX() + WIDTH); x++) {
                for (int z = Math.max(0, area.minZ() - WIDTH); z <= Math.min(natural[0].length - 1, area.maxZ() + WIDTH); z++) {
                    if (levels[x][z] == NONE) {
                        levels[x][z] = at(x, z, natural[x][z], kinds[x][z], pieces);
                    }
                }
            }
        }

        return levels;
    }

    private static int at(int x, int z, int ground, VillageSurface.Kind kind, List<Piece> pieces) {
        Piece owner = null;
        int away = WIDTH + 1;

        for (Piece piece : pieces) {
            int distance = distance(piece.footprint(), x, z);

            if (distance == 0) {
                return NONE;
            }
            if (!piece.house() || distance > WIDTH) {
                continue;
            }

            // Colada em mais de uma casa vale a mais alta; mais longe, a mais perto.
            boolean both = distance <= LEAST && away <= LEAST;
            boolean ours = owner == null || (both ? piece.level() > owner.level() : distance < away);

            if (ours) {
                owner = piece;
                away = distance;
            }
        }

        if (owner == null) {
            return NONE;
        }
        if (away <= LEAST) {
            return owner.level();
        }
        if (kind == VillageSurface.Kind.WATER || Math.abs(ground - owner.level()) > MOST) {
            return NONE;
        }

        for (Piece piece : pieces) {
            // A casa vizinha também tem patamar, do mesmo tamanho no meio do vão; a peça sem porta não.
            int steps = distance(piece.footprint(), x, z) - (piece.house() ? away : 0);

            if (piece != owner && Math.abs(piece.level() - owner.level()) > Math.max(0, steps)) {
                return NONE;
            }
        }

        return owner.level();
    }

    /** A distância em blocos da coluna à pegada, em quadrado: 0 dentro dela, 1 na coluna colada. */
    private static int distance(VillageBlend.Area area, int x, int z) {
        int dx = Math.max(0, Math.max(area.minX() - x, x - area.maxX()));
        int dz = Math.max(0, Math.max(area.minZ() - z, z - area.maxZ()));

        return Math.max(dx, dz);
    }
}
