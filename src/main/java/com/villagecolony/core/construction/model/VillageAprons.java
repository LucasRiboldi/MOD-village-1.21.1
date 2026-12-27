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
 *
 * <p>Entre duas casas com até {@link GradeOwners#GAP} blocos de vão, isso vale para o vão inteiro (Regra 766, ADR-106): a vila nasce
 * reta de uma casa até a outra, e duas alturas se encontram numa escadaria do próprio chão.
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
        boolean[][] seen = new boolean[natural.length][natural[0].length];

        for (int[] column : levels) {
            java.util.Arrays.fill(column, NONE);
        }

        for (Piece piece : pieces) {
            if (!piece.house()) {
                continue;
            }

            VillageBlend.Area area = piece.footprint();

            for (int x = Math.max(0, area.minX() - GradeOwners.GAP); x <= Math.min(natural.length - 1, area.maxX() + GradeOwners.GAP); x++) {
                for (int z = Math.max(0, area.minZ() - GradeOwners.GAP);
                     z <= Math.min(natural[0].length - 1, area.maxZ() + GradeOwners.GAP); z++) {
                    if (levels[x][z] == NONE && !seen[x][z]) {
                        seen[x][z] = true;
                        levels[x][z] = at(x, z, natural[x][z], kinds[x][z], pieces);
                    }
                }
            }
        }

        return levels;
    }

    private static int at(int x, int z, int ground, VillageSurface.Kind kind, List<Piece> pieces) {
        Piece owner = null;
        int away = GradeOwners.GAP + 1;
        int second = GradeOwners.GAP + 1;

        for (Piece piece : pieces) {
            int distance = distance(piece.footprint(), x, z);

            if (distance == 0) {
                return NONE;
            }
            if (!piece.house() || distance > GradeOwners.GAP) {
                continue;
            }

            // Colada em mais de uma casa vale a mais alta; mais longe, a mais perto.
            boolean both = distance <= LEAST && away <= LEAST;
            boolean ours = owner == null || (both ? piece.level() > owner.level() : distance < away);

            second = Math.min(second, ours ? away : distance);

            if (ours) {
                owner = piece;
                away = distance;
            }
        }

        if (owner == null || (away > WIDTH && !isGap(away, second))) {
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

    /**
     * O chão do vão entre as casas, que entra no miolo da vila — Regra 766: em tiras de uma coluna de largura, com {@value #LEAST} colunas
     * a mais de cada lado para o degrau de 1 começar. Ficam de fora a água e o que está a mais de {@value #MOST} blocos do chão da casa
     * mais perto.
     */
    public static List<VillageBlend.Area> gaps(int[][] natural, VillageSurface.Kind[][] kinds, List<VillageBlend.Area> houses) {
        List<VillageBlend.Area> gaps = new java.util.ArrayList<>();

        for (int x = 0; x < natural.length; x++) {
            int from = NONE;

            for (int z = 0; z <= natural[0].length; z++) {
                boolean in = z < natural[0].length && kinds[x][z] != VillageSurface.Kind.WATER && isInGap(x, z, natural, houses);

                if (in && from == NONE) {
                    from = z;
                } else if (!in && from != NONE) {
                    gaps.add(new VillageBlend.Area(x - LEAST, from - LEAST, x + LEAST, z - 1 + LEAST));
                    from = NONE;
                }
            }
        }

        return gaps;
    }

    private static boolean isInGap(int x, int z, int[][] natural, List<VillageBlend.Area> houses) {
        VillageBlend.Area owner = null;
        int away = GradeOwners.GAP + 1;
        int second = GradeOwners.GAP + 1;

        for (VillageBlend.Area house : houses) {
            int distance = distance(house, x, z);

            second = Math.min(second, Math.max(distance, away));

            if (distance < away) {
                owner = house;
                away = distance;
            }
        }

        if (owner == null || away <= WIDTH || !isGap(away, second)) {
            return false;
        }

        int houseX = Math.clamp((owner.minX() + owner.maxX()) / 2, 0, natural.length - 1);
        int houseZ = Math.clamp((owner.minZ() + owner.maxZ()) / 2, 0, natural[0].length - 1);

        return Math.abs(natural[x][z] - natural[houseX][houseZ]) <= MOST;
    }

    /** Se as distâncias às duas casas mais perto são as de um vão; as duas contam a própria coluna. */
    private static boolean isGap(int away, int second) {
        return second <= GradeOwners.GAP && away + second <= GradeOwners.GAP + 1;
    }

    /** A distância em blocos da coluna à pegada, em quadrado: 0 dentro dela, 1 na coluna colada. */
    private static int distance(VillageBlend.Area area, int x, int z) {
        int dx = Math.max(0, Math.max(area.minX() - x, x - area.maxX()));
        int dz = Math.max(0, Math.max(area.minZ() - z, z - area.maxZ()));

        return Math.max(dx, dz);
    }
}
