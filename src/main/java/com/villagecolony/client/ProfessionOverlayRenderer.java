package com.villagecolony.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.entity.passive.VillagerEntity;
import com.villagecolony.fabric.overlay.StateColors;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** Ícone e título da profissão sobre o aldeão, a partir do snapshot do cliente. */
public final class ProfessionOverlayRenderer {

    private static final double MAX_DISTANCE = 32.0;
    private static final double MAX_DISTANCE_SQUARED = MAX_DISTANCE * MAX_DISTANCE;

    private ProfessionOverlayRenderer() {
    }

    public static void register() {
        WorldRenderEvents.LAST.register(ProfessionOverlayRenderer::render);
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.world == null || client.player == null || client.options.hudHidden) {
            return;
        }

        Vec3d camera = context.camera().getPos();
        Box search = new Box(camera, camera).expand(MAX_DISTANCE);
        float tickDelta = context.tickCounter().getTickDelta(true);
        VertexConsumerProvider.Immediate buffers = OverlayDrawing.buffers();

        for (VillagerEntity villager : client.world.getEntitiesByClass(VillagerEntity.class, search,
                candidate -> ClientOverlayState.professionOf(candidate.getUuid()) != null)) {
            if (villager.squaredDistanceTo(camera) > MAX_DISTANCE_SQUARED) {
                continue;
            }

            String profession = ClientOverlayState.professionOf(villager.getUuid());
            Vec3d above = villager.getLerpedPos(tickDelta).add(0.0, villager.getHeight() + 0.55, 0.0);
            Text name = Text.translatable("overlay.profession." + profession.toLowerCase(Locale.ROOT));
            int color = StateColors.colorOf(ClientOverlayState.stateOf(villager.getUuid()));
            @Nullable Text reason = reasonText(ClientOverlayState.reasonOf(villager.getUuid()));

            OverlayDrawing.label(context.camera(), buffers, above,
                    OverlayDrawing.id(OverlaySprites.profession(profession)),
                    reason == null ? new Text[] {name} : new Text[] {name, reason},
                    reason == null ? new int[] {color} : new int[] {color, StateColors.REASON});
        }

        buffers.draw();
    }

    /**
     * A linha curta do motivo embaixo do nome (Regra 463): "esperando tábua", "sem pedido", "à toa"; nula quando o
     * aldeão trabalha ou caminha.
     */
    static @Nullable Text reasonText(String code) {
        if (code.isEmpty()) {
            return null;
        }

        int colon = code.indexOf(':');

        if (colon > 0) {
            Identifier id = Identifier.tryParse(code.substring(colon + 1));
            Text item = id != null && Registries.ITEM.containsId(id)
                    ? Registries.ITEM.get(id).getName() : Text.literal(code.substring(colon + 1));

            return Text.translatable("overlay.reason." + code.substring(0, colon), item);
        }

        return Text.translatable("overlay.reason." + code);
    }
}
