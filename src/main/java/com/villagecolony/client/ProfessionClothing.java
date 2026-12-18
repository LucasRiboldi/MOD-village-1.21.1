package com.villagecolony.client;

import com.villagecolony.core.worker.model.ProfessionType;
import net.minecraft.util.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * A roupa de cada profissão do mod — Regra 537, ADR-086. A textura segue o molde 64 × 64 do aldeão
 * ({@code VillagerResemblingModel}) e sai de {@code scripts/make_profession_clothes.py}.
 */
public final class ProfessionClothing {

    private static final Map<String, Identifier> TEXTURES = Arrays.stream(ProfessionType.values())
            .collect(Collectors.toUnmodifiableMap(ProfessionType::name, ProfessionClothing::pathOf));

    private ProfessionClothing() {
    }

    private static Identifier pathOf(ProfessionType profession) {
        return Identifier.of(OverlaySprites.NAMESPACE,
                "textures/entity/villager/profession/" + profession.name().toLowerCase(Locale.ROOT) + ".png");
    }

    /** A textura da roupa, ou nulo para quem não tem profissão do mod (ou tem uma que este cliente não conhece). */
    public static @Nullable Identifier textureOf(@Nullable String profession) {
        return profession == null ? null : TEXTURES.get(profession);
    }

    /** Se a roupa do ofício é vestida. Toda roupa tem algo na cabeça, então ela esconde o chapéu do bioma. */
    public static boolean dresses(@Nullable String profession, boolean baby) {
        return !baby && textureOf(profession) != null;
    }
}
