package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.GradeCorridors;
import com.villagecolony.core.construction.model.GradeTerraces;

import java.util.List;

/**
 * A ordem das colunas do plano de alturas — Regra 593 (autor 2026-12-23, jogo da 0.4.295: nove em cada dez colunas da fila
 * estavam a mais de 12 blocos de qualquer estrutura): o Zelador termina as ruas, a volta das estruturas e o vão entre elas
 * antes da margem distante. Número menor vem antes.
 */
final class GradeOrder {

    static final int FRONT = 0;

    /** A linha do grafo e o caminho. */
    static final int ROAD = 1;

    /** A faixa colada nas estruturas. */
    static final int RING = 2;

    /** O vão entre duas estruturas próximas. */
    static final int GAP = 3;

    /** O calombo ou o buraco pequeno perto de estrutura ou rua. */
    static final int SMALL = 4;

    static final int NEAR = 5;

    /** Longe das estruturas e das ruas, só quando não resta mais nada; o calombo e o buraco pequenos primeiro. */
    static final int FAR = 6;

    /** O resto da margem distante. */
    static final int FAR_REST = 7;

    /** Até quantos blocos de uma estrutura a coluna é perto. */
    static final int NEAR_STRUCTURE = 12;

    /** Até quantos blocos da linha do grafo a coluna é perto. */
    static final int NEAR_ROAD = 4;

    private final int[][] terraces;
    private final boolean[][] near;

    private GradeOrder(int[][] terraces, boolean[][] near) {
        this.terraces = terraces;
        this.near = near;
    }

    static GradeOrder of(List<GradeCorridors.Room> rooms, int[][] terraces, boolean[][] line) {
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

        return new GradeOrder(terraces, near);
    }

    /** A ordem da coluna de chão livre. */
    int of(int x, int z, boolean smallFeature) {
        return terraces[x][z] != GradeTerraces.NONE ? GAP : !near[x][z] ? smallFeature ? FAR : FAR_REST
                : smallFeature ? SMALL : NEAR;
    }

    private static void mark(boolean[][] near, int minX, int minZ, int maxX, int maxZ) {
        for (int x = Math.max(0, minX); x <= Math.min(near.length - 1, maxX); x++) {
            for (int z = Math.max(0, minZ); z <= Math.min(near[0].length - 1, maxZ); z++) {
                near[x][z] = true;
            }
        }
    }
}
