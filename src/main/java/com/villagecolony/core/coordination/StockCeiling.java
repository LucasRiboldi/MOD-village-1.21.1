package com.villagecolony.core.coordination;

import com.villagecolony.core.storage.model.VillageItemCap;
import com.villagecolony.core.type.ResourceType;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * O teto geral do estoque da vila — ADR-062, Regra 340: o fabricado vai até a reserva
 * da classe dele ({@link BlockReserve}: 16, 48 ou 2), o cru até 256 (regra do autor de
 * 2026-10-11).
 *
 * <p>No playtest da 0.3.26 a vila guardava 363 escadas, 330 lajes de pedra lisa e
 * 382 tábuas, e as metas pediam 751 toras. Nenhuma meta passa do teto, a não ser
 * a que a obra aberta ainda pede: a obra nunca fica sem a peça por causa dele.
 * Quem chega ao teto fica sem tarefa do ofício e vai ajudar a obra
 * (construtor).
 */
public final class StockCeiling {

    /** Bloco cru: colhido, minerado, cortado, tosquiado. */
    public static final int RAW = BlockReserve.RAW_CEILING;

    /** Quanto arenito liso guarda a vila de arenito, onde a maioria das peças das casas é dele (Regra 783). */
    static final int DESERT_SMOOTH_SANDSTONE = 128;

    /** O recurso declarado empilha 64; o teto da vila (Regra 432) vale também para a obra. */
    private static final int FULL_STACK = 64;

    private StockCeiling() {
    }

    /** O teto deste recurso, sem obra: a reserva da classe dele (ADR-062, Regra 340), 256 para o cru. */
    public static int base(ResourceType type) {
        return BlockReserve.reserveOf(type);
    }

    /**
     * As metas com o teto: cada uma vai até {@link #base} ou até o que a obra ainda
     * pede, o que for maior, sem passar do teto da vila ({@link VillageItemCap}, Regra 432). A ordem das metas é mantida.
     */
    public static Map<ResourceType, Integer> cap(
            Map<ResourceType, Integer> goals, Map<ResourceType, Integer> buildNeeds) {

        Objects.requireNonNull(goals, "goals");
        Objects.requireNonNull(buildNeeds, "buildNeeds");

        Map<ResourceType, Integer> capped = new LinkedHashMap<>();

        goals.forEach((type, goal) -> capped.put(type,
                Math.min(Math.min(goal, VillageItemCap.of(FULL_STACK)),
                        Math.max(reserveOf(type, goals), buildNeeds.getOrDefault(type, 0)))));

        return Collections.unmodifiableMap(capped);
    }

    /** A vila que tem meta de arenito cru é a que constrói com ele. */
    private static int reserveOf(ResourceType type, Map<ResourceType, Integer> goals) {
        return type == ResourceType.SMOOTH_SANDSTONE && goals.containsKey(ResourceType.SANDSTONE)
                ? DESERT_SMOOTH_SANDSTONE : base(type);
    }
}
