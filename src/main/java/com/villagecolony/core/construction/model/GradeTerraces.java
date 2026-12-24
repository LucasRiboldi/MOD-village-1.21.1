package com.villagecolony.core.construction.model;

import java.util.List;

/**
 * Os patamares entre as estruturas — Regra 592, ADR-063 (autor 2026-12-23, jogo da 0.4.295: "retirar alturas" e "nivelar o
 * espaço entre uma estrutura e outra"). No vão de até {@value #MAX_GAP} blocos entre duas estruturas, o chão fica na
 * altura da entrada da mais próxima; a diferença entre as duas vira uma escada curta de degraus de 1 no meio do vão, no
 * lugar de uma encosta espalhada. Puro, sem Minecraft.
 *
 * <p>O patamar tira ou põe no máximo {@value #MOST} blocos do chão de cada coluna: a casa encravada no morro não abre
 * cratera (Regra 556). Quem chama calcula os patamares só no alvo novo, antes de conservar o já planejado ({@link
 * KeptGrade}): o limite conta do chão do dia em que o plano foi feito, e não desce aos poucos.
 */
public final class GradeTerraces {

    /** O maior vão entre duas estruturas que vira patamar, em blocos. */
    public static final int MAX_GAP = 12;

    /** Quanto o patamar tira ou põe do chão de uma coluna, no máximo, em blocos. */
    public static final int MOST = 3;

    /** A coluna fora de todo vão. */
    public static final int NONE = CutLimit.NONE;

    private GradeTerraces() {
    }

    /**
     * A altura do patamar de cada coluna, ou {@link #NONE} fora dos vãos: a da entrada da estrutura mais perto, e a mais
     * baixa das duas quando elas estão à mesma distância. Está no vão a coluna cujas distâncias às duas estruturas mais
     * perto somam no máximo o vão de {@value #MAX_GAP}.
     */
    public static int[][] levels(int width, int depth, List<GradeCorridors.Room> rooms) {
        int[][] level = CutLimit.noAccess(width, depth);
        int[][] nearest = CutLimit.noAccess(width, depth);
        int[][] second = CutLimit.noAccess(width, depth);

        for (GradeCorridors.Room room : rooms) {
            for (int x = Math.max(0, room.minX() - MAX_GAP); x <= Math.min(width - 1, room.maxX() + MAX_GAP); x++) {
                for (int z = Math.max(0, room.minZ() - MAX_GAP); z <= Math.min(depth - 1, room.maxZ() + MAX_GAP); z++) {
                    int away = distance(room, x, z);

                    if (away < nearest[x][z] || (away == nearest[x][z] && room.level() < level[x][z])) {
                        second[x][z] = nearest[x][z];
                        nearest[x][z] = away;
                        level[x][z] = room.level();
                    } else {
                        second[x][z] = Math.min(second[x][z], away);
                    }
                }
            }
        }

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < depth; z++) {
                // As duas distâncias contam a própria coluna: o vão de 12 soma 13.
                if (nearest[x][z] == 0 || second[x][z] == NONE || nearest[x][z] + second[x][z] > MAX_GAP + 1) {
                    level[x][z] = NONE;
                }
            }
        }

        return level;
    }

    /**
     * A faixa plana em volta de cada estrutura — Regra 613: a altura da entrada da estrutura mais perto nas colunas a até
     * {@value #MOST} blocos dela, e {@link #NONE} no resto. À mesma distância de duas, a mais baixa.
     */
    public static int[][] yard(int width, int depth, List<GradeCorridors.Room> rooms) {
        int[][] level = CutLimit.noAccess(width, depth);
        int[][] nearest = CutLimit.noAccess(width, depth);

        for (GradeCorridors.Room room : rooms) {
            for (int x = Math.max(0, room.minX() - MOST); x <= Math.min(width - 1, room.maxX() + MOST); x++) {
                for (int z = Math.max(0, room.minZ() - MOST); z <= Math.min(depth - 1, room.maxZ() + MOST); z++) {
                    int away = distance(room, x, z);

                    if (away < nearest[x][z] || (away == nearest[x][z] && room.level() < level[x][z])) {
                        nearest[x][z] = away;
                        level[x][z] = room.level();
                    }
                }
            }
        }

        return level;
    }

    /**
     * O alvo com os patamares: a coluna de vão vai à altura dele, e o encontro de dois patamares vira escada no meio.
     *
     * @param target o alvo de agora; não muda
     * @param natural o chão de hoje
     * @param held se a coluna não pode ser mexida: ela não pede patamar
     * @param levels a altura de cada patamar ({@link #levels})
     */
    public static int[][] settle(int[][] target, int[][] natural, GradePlan.Kind[][] kinds, boolean[][] held, int[][] levels) {
        int width = target.length;
        int depth = target[0].length;
        int[][] seeds = CutLimit.noAccess(width, depth);
        int[][] settled = new int[width][];

        for (int x = 0; x < width; x++) {
            settled[x] = target[x].clone();

            for (int z = 0; z < depth; z++) {
                if (levels[x][z] != NONE && kinds[x][z] != GradePlan.Kind.OUT && !held[x][z]) {
                    seeds[x][z] = Math.clamp(levels[x][z], natural[x][z] - MOST, natural[x][z] + MOST);
                }
            }
        }

        GradeRamps.between(settled, kinds, seeds);

        return settled;
    }

    /** O alvo com a rua na altura {@code road} ({@link #NONE} fora dela), e o chão ao lado dela em degraus de 1. */
    public static int[][] follow(int[][] settled, GradePlan.Kind[][] kinds, int[][] road) {
        int[][] followed = new int[settled.length][];

        for (int x = 0; x < settled.length; x++) {
            followed[x] = settled[x].clone();
        }

        GradeRamps.between(followed, kinds, road);

        return followed;
    }

    /** A distância em blocos da coluna à pegada, em quadrado: 0 dentro dela, 1 na faixa colada. */
    private static int distance(GradeCorridors.Room room, int x, int z) {
        int dx = Math.max(0, Math.max(room.minX() - x, x - room.maxX()));
        int dz = Math.max(0, Math.max(room.minZ() - z, z - room.maxZ()));

        return Math.max(dx, dz);
    }
}
