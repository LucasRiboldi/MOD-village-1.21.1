package com.villagecolony.client;

import com.villagecolony.client.network.ClientProfessionPolicies;
import com.villagecolony.fabric.overlay.OverlaySnapshotPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Entry point físico do cliente. Nenhuma classe do servidor importa MinecraftClient. */
public final class VillageColonyClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientProfessionPolicies.register();
        ClientPlayNetworking.registerGlobalReceiver(OverlaySnapshotPayload.ID,
                (payload, context) -> ClientOverlayState.replace(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.villagecolony.fabric.overlay.RoadMapPayload.ID,
                (payload, context) -> RoadMapRenderer.replace(payload));
        // Ao sair do mundo, ninguém leva a roupa e o painel para o mundo seguinte.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientOverlayState.clear());
        ProfessionClothingLayer.register();
        RoadMapRenderer.register();
        ProfessionOverlayRenderer.register();
        ConstructionOverlayRenderer.register();
        // A tocha da colônia tem partes transparentes, como a tocha comum.
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlocks(
                net.minecraft.client.render.RenderLayer.getCutout(),
                com.villagecolony.fabric.content.ModContent.COLONY_TORCH,
                com.villagecolony.fabric.content.ModContent.COLONY_WALL_TORCH);
    }
}
