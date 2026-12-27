package com.villagecolony.fabric.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.villagecolony.fabric.overlay.RoadMapSync;
import com.villagecolony.fabric.work.MineGraphCommand;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Um comando liga todos os desenhos de grafo do mod de uma vez (Regra 430): {@code /vc grafos ligar|desligar} — o
 * sinalizador de lotes e do mapa de zonas livres (Regra 408), o grafo da vila ({@code /vc mae mostrar}) e o grafo da
 * mina ({@code /vc mina grafo}). Os comandos de cada um continuam valendo.
 */
public final class GraphsCommand {

    private GraphsCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("vc")
                .then(CommandManager.literal("grafos")
                        .then(CommandManager.literal("ligar").executes(context -> toggle(context, true)))
                        .then(CommandManager.literal("desligar").executes(context -> toggle(context, false)))));
    }

    private static int toggle(CommandContext<ServerCommandSource> context, boolean on) {
        ServerCommandSource source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.literal("Este comando só pode ser usado por um jogador."));
            return 0;
        }

        LotMarker.set(player.getUuid(), on);
        RoadMapSync.set(player, on);
        MineGraphCommand.view(player.getUuid(), on);
        source.sendFeedback(() -> Text.literal(on
                ? "Todos os grafos ligados: lotes e zonas livres, grafo da vila (linha amarela, nó rosa) e grafo da mina"
                        + " (ciano planejado, verde aberto, laranja alvo, vermelho bloqueado). Quadrados ao lado das casas: lado"
                        + " nivelado hoje (vermelho), ontem (laranja) e anteontem (branco)."
                : "Todos os grafos desligados.").formatted(on ? Formatting.AQUA : Formatting.GRAY), false);

        return 1;
    }
}
