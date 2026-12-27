package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.GradeCorridors;
import com.villagecolony.core.construction.model.GradeTerraces;

import java.util.List;

/**
 * A ordem das colunas do plano de alturas. Depois das frentes de porta, o Zelador nivela em anéis de {@value #RING_WIDTH}
 * blocos do centro da vila para fora (Regra 597): o anel de fora só abre quando o de dentro está pronto ou sem acesso
 * ({@link GradePick}). Dentro do anel, as ruas, a volta das estruturas e o vão entre elas vêm antes da margem distante
 * (Regra 593). Número menor vem antes.
 */
final class GradeOrder {

    static final int FRONT = 0;

    /** A linha do grafo e o caminho. */
    static final int ROAD = 1;

    /** A faixa colada nas estruturas. */
    static final int RING = 2;

    /** O vão entre duas estruturas próximas e a faixa plana em volta delas (Regra 613). */
    static final int GAP = 3;

    /** O calombo ou o buraco pequeno perto de estrutura ou rua. */
    static final int SMALL = 4;

    static final int NEAR = 5;

    /** Longe das estruturas e das ruas, só quando não resta mais nada; o calombo e o buraco pequenos primeiro. */
    static final int FAR = 6;

    /** O resto da margem distante. */
    static final int FAR_REST = 7;

    /** A largura de cada anel em volta do centro, em blocos. */
    static final int RING_WIDTH = 16;

    /** A distância, em ordem, entre um anel e o seguinte: maior que toda ordem de dentro do anel. */
    static final int RING_SPAN = 8;

    /** Até quantos blocos de uma estrutura a coluna é perto. */
    static final int NEAR_STRUCTURE = 12;

    /** Até quantos blocos da linha do grafo a coluna é perto. */
    static final int NEAR_ROAD = 4;

    private final int[][] terraces;
    private final boolean[][] near;
    private final int centerX;
    private final int centerZ;

    private GradeOrder(int[][] terraces, boolean[][] near, int centerX, int centerZ) {
        this.terraces = terraces;
        this.near = near;
        this.centerX = centerX;
        this.centerZ = centerZ;
    }

    /** @param centerX o centro da vila, na conta das colunas da leitura */
    static GradeOrder of(List<GradeCorridors.Room> rooms, int[][] terraces, boolean[][] line, int centerX, int centerZ) {
        boolean[][] near = new boolean[line.length][line[0].length];

        for (GradeCorridors.Room room : rooms) {
            mark(near, room.minX() - NEAR_STRUCTURE, room.minZ() - NEAR_STRUCTURE, room.maxX() + NEAR_STRUCTURE,
                    room.maxZ() + NEAR_STRUCTURE);
        }

        for (int x = 0; x < line.length; x++) {
            for (int z = 0; z < line[0].length; z++) {
                if (line[x][z]) {
                    mark(near, x - NEAR_ROAD, z - NEAR_ROAD, x + NEAR_ROAD, z + NEAR_ROAD);
                }
            }
        }

        return new GradeOrder(terraces, near, centerX, centerZ);
    }

    /** A ordem da coluna de chão livre dentro do anel. */
    int of(int x, int z, boolean smallFeature) {
        return terraces[x][z] != GradeTerraces.NONE ? GAP : !near[x][z] ? smallFeature ? FAR : FAR_REST
                : smallFeature ? SMALL : NEAR;
    }

    /** A ordem {@code rank} da coluna, contado o anel dela; a frente de porta vem antes de todo anel. */
    int at(int x, int z, int rank) {
        return rank == FRONT ? FRONT : Math.max(Math.abs(x - centerX), Math.abs(z - centerZ)) / RING_WIDTH * RING_SPAN + rank;
    }

    /** O anel de uma ordem: 0 em volta do centro e na frente de porta. */
    static int ringOf(int order) {
        return order / RING_SPAN;
    }

    static void mark(boolean[][] near, int minX, int minZ, int maxX, int maxZ) {
        for (int x = Math.max(0, minX); x <= Math.min(near.length - 1, maxX); x++) {
            for (int z = Math.max(0, minZ); z <= Math.min(near[0].length - 1, maxZ); z++) {
                near[x][z] = true;
            }
        }
    }
}
