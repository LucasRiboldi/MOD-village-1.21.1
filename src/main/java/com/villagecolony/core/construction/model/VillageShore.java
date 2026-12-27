package com.villagecolony.core.construction.model;

import java.util.List;

/**
 * O contorno da água na geração (ADR-063, decisão 4). A distância até a peça mais próxima arredonda a união das
 * casas e ruas. A largura varia suavemente nas coordenadas do mundo; a mesma coluna tem a mesma forma em todo chunk.
 */
public final class VillageShore {
    private static final int MAX_RADIUS = 6;
    private static final int SHELF_WIDTH = 8;
    private static final int REACH = MAX_RADIUS + SHELF_WIDTH;
    private static final byte FOOTPRINT = Byte.MAX_VALUE;
    private final byte[][] heights;

    public VillageShore(List<VillageBlend.Area> pieces, int width, int depth, int minX, int minZ,
                        VillageBlend.Area reach) {
        heights = new byte[width][depth];
        for (VillageBlend.Area piece : pieces) {
            add(piece, minX, minZ, reach, width, depth);
        }
    }

    private void add(VillageBlend.Area piece, int minX, int minZ, VillageBlend.Area reach, int width, int depth) {
        int fromX = Math.max(0, Math.max(reach.minX(), piece.minX() - REACH));
        int untilX = Math.min(width - 1, Math.min(reach.maxX(), piece.maxX() + REACH));
        int fromZ = Math.max(0, Math.max(reach.minZ(), piece.minZ() - REACH));
        int untilZ = Math.min(depth - 1, Math.min(reach.maxZ(), piece.maxZ() + REACH));
        for (int x = fromX; x <= untilX; x++) {
            for (int z = fromZ; z <= untilZ; z++) {
                if (heights[x][z] == FOOTPRINT) {
                    continue;
                }
                if (piece.contains(x, z)) {
                    heights[x][z] = FOOTPRINT;
                } else {
                    double height = radius(minX + x, minZ + z) - piece.distance(x, z);
                    heights[x][z] = (byte) Math.max(heights[x][z], SHELF_WIDTH + (int) Math.floor(height));
                }
            }
        }
    }

    /** De 3 a 5,9 blocos, com ondas de 15 a 18 blocos: a beira não repete o lado reto da casa (Regra 694). */
    private static double radius(int x, int z) {
        return 4.45 + 0.9 * Math.sin(x * 0.34 + z * 0.23) + 0.55 * Math.cos(z * 0.41 - x * 0.19);
    }

    /**
     * Se a coluna da margem é de areia — Regra 694: a areia fica em manchas na beira e na rampa submersa, cerca de um
     * terço delas, e entra um bloco na terra só no meio da mancha. No resto, o chão da vila chega à água.
     */
    public static boolean isSandy(int x, int z, int offset) {
        if (offset > 1) {
            return false;
        }
        double patch = Math.sin(x * 0.27 + z * 0.19) + Math.sin(z * 0.31 - x * 0.23);
        return patch > (offset == 1 ? 1.2 : 0.55);
    }

    public boolean shapes(int x, int z) {
        return heights[x][z] > 0;
    }

    public boolean drainsWater(int x, int z) {
        return heights[x][z] >= SHELF_WIDTH;
    }

    public boolean supportsPiece(int x, int z) {
        return heights[x][z] == FOOTPRINT;
    }

    public int offset(int x, int z) {
        return heights[x][z] - SHELF_WIDTH;
    }

    /** O topo da praia nunca sobe acima do plano; sob a água a rampa chega ao leito original. */
    public static int target(int bed, int water, int planned, int offset) {
        if (offset >= 0) {
            return Math.clamp(planned, water, water + offset);
        }
        return bed + (water - bed) * Math.max(0, SHELF_WIDTH + offset) / SHELF_WIDTH;
    }
}
