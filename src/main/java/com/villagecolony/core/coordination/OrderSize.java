package com.villagecolony.core.coordination;

import com.villagecolony.core.type.ResourceType;

/**
 * O tamanho do pedido de coleta que o ciclo abre. O pedido de ferro é pequeno (Regra 781): de 64 em 64, cada um custava
 * cerca de nove mil blocos de mina antes de alguém reavaliar se valia a pena. O de arenito, cru ou liso, é de um pack
 * (Regra 783).
 */
public final class OrderSize {

    /** Quanto ferro cru um pedido pede, no máximo. */
    public static final int IRON = 16;

    /** Quanto arenito, cru ou liso, um pedido pede, no máximo. */
    public static final int SANDSTONE = 64;

    private OrderSize() {
    }

    /** A parte de cada trabalhador, {@code share}, no limite do recurso. */
    static int of(ResourceType resource, int share) {
        return switch (resource) {
            case RAW_IRON -> Math.min(share, IRON);
            case SANDSTONE, SMOOTH_SANDSTONE -> Math.min(share, SANDSTONE);
            default -> share;
        };
    }
}
