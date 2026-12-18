package com.villagecolony.client;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.VillagerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.VillagerResemblingModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.Identifier;

/**
 * Desenha a roupa do ofício por cima da roupa do bioma — Regra 537, ADR-086. O ofício vanilla do trabalhador continua
 * {@code NONE} (Regra 44, ADR-029), então o jogo não desenha roupa de ofício nenhuma para ele. Quem tem profissão vem
 * do painel ({@link ClientOverlayState}), que o servidor já manda.
 */
public final class ProfessionClothingLayer
        extends FeatureRenderer<VillagerEntity, VillagerResemblingModel<VillagerEntity>> {

    public ProfessionClothingLayer(
            FeatureRendererContext<VillagerEntity, VillagerResemblingModel<VillagerEntity>> context) {
        super(context);
    }

    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof VillagerEntityRenderer villagers) {
                helper.register(new ProfessionClothingLayer(villagers));
            }
        });
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, VillagerEntity villager,
            float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
        String profession = ClientOverlayState.professionOf(villager.getUuid());
        Identifier texture = ProfessionClothing.textureOf(profession);

        if (texture == null || villager.isInvisible() || !ProfessionClothing.dresses(profession, villager.isBaby())) {
            return;
        }

        renderModel(getContextModel(), texture, matrices, vertexConsumers, light, villager, -1);
    }
}
