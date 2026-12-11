package com.villagecolony.fabric.command;

import com.mojang.brigadier.CommandDispatcher;
import com.villagecolony.fabric.overlay.StateColors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * A legenda das cores do nome sobre o aldeão — Regra 463: {@code /vc legenda} lista cada estado na cor dele, e diz que
 * a linha cinza embaixo do nome é o motivo.
 */
public final class LegendCommand {

    private LegendCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("vc")
                .then(CommandManager.literal("legenda").executes(context -> {
                    context.getSource().sendFeedback(LegendCommand::legend, false);
                    return 1;
                })));
    }

    /** As cores, uma por estado, e a linha do motivo. */
    public static Text legend() {
        MutableText out = Text.literal("Cor do nome do aldeão: ").formatted(Formatting.GRAY);

        for (int i = 0; i < StateColors.LEGEND.size(); i++) {
            StateColors.Entry entry = StateColors.LEGEND.get(i);

            out.append(Text.literal(entry.label()).styled(style -> style.withColor(entry.color() & 0xFFFFFF)));
            out.append(Text.literal(i + 1 < StateColors.LEGEND.size() ? ", " : ".").formatted(Formatting.GRAY));
        }

        return out.append(Text.literal(" A linha cinza embaixo do nome diz o motivo (\"esperando tábua\").")
                .formatted(Formatting.GRAY));
    }
}
