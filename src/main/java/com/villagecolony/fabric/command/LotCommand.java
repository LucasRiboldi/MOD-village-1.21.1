package com.villagecolony.fabric.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * {@code /vc lotes ligar} e {@code /vc lotes desligar} — Regra 408 (ADR-067): liga ou desliga, só para quem pede, o
 * sinalizador da escolha de lotes ({@link LotMarker}), e mostra a legenda das cores no chat.
 */
public final class LotCommand {

    /** A ordem da legenda: o aceito primeiro, depois os motivos. */
    static final List<String> LEGEND = List.of("ACCEPTED", "OCCUPIED", "OFF_ROAD_LEVEL", "NO_GROUND",
            "NOT_NATURAL_GROUND", "ROAD", "PROTECTED", "TOO_CLOSE", "BED", "NO_WAY", "STEEP");

    private LotCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
        LotMarker.register();
    }

    private static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("vc")
                .then(CommandManager.literal("lotes")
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

        if (!on) {
            source.sendFeedback(() -> Text.literal("Sinalizador de lotes desligado.").formatted(Formatting.GRAY), false);
            return 1;
        }

        source.sendFeedback(() -> Text.literal("Sinalizador de lotes ligado (Regra 408). Branco: o último lote testado"
                + " e a coluna de onde a busca partiu.").formatted(Formatting.AQUA), false);

        for (String outcome : LEGEND) {
            source.sendFeedback(() -> Text.literal("  " + LotMarker.COLOR_NAMES.get(outcome) + ": " + outcome)
                    .formatted(Formatting.GRAY), false);
        }

        source.sendFeedback(() -> Text.literal("  grade do mapa: ciano livre, verde-lima árvore removível, laranja árvore protegida (Regra 415)")
                .formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal("  faíscas: colunas lidas agora. A barra acima da hotbar mostra o"
                + " progresso. As tentativas desaparecem após 15 segundos de jogo.").formatted(Formatting.GRAY), false);
        return 1;
    }
}
