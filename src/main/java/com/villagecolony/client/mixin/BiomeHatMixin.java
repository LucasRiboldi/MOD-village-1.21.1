package com.villagecolony.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.villagecolony.client.ClientOverlayState;
import com.villagecolony.client.ProfessionClothing;
import net.minecraft.client.render.entity.feature.VillagerClothingFeatureRenderer;
import net.minecraft.client.render.entity.feature.VillagerResourceMetadata;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * O chapéu do bioma não aparece embaixo do chapéu do ofício — Regra 537, ADR-086. O jogo já esconde a cabeça da roupa do
 * bioma quando o ofício vanilla tem chapéu inteiro; o do trabalhador é {@code NONE}, e aqui ele passa a responder pela
 * roupa do mod. A decisão mora em {@link ProfessionClothing#dresses} (ADR-004 §4, Regra 3).
 */
@Mixin(VillagerClothingFeatureRenderer.class)
public abstract class BiomeHatMixin {

    // Chamado pelo Mixin por injeção de bytecode. A segunda chamada de getHatType é a do ofício.
    @SuppressWarnings("UnusedMethod")
    @ModifyExpressionValue(
            method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", ordinal = 1,
                    target = "Lnet/minecraft/client/render/entity/feature/VillagerClothingFeatureRenderer;getHatType(Lit/unimi/dsi/fastutil/objects/Object2ObjectMap;Ljava/lang/String;Lnet/minecraft/registry/DefaultedRegistry;Ljava/lang/Object;)Lnet/minecraft/client/render/entity/feature/VillagerResourceMetadata$HatType;"))
    private VillagerResourceMetadata.HatType villagecolony$professionHatHidesTheBiomeHat(
            VillagerResourceMetadata.HatType original, @Local(argsOnly = true) LivingEntity entity) {
        return ProfessionClothing.dresses(ClientOverlayState.professionOf(entity.getUuid()), entity.isBaby())
                ? VillagerResourceMetadata.HatType.FULL : original;
    }
}
