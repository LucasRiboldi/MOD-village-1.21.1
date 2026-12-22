package com.villagecolony.fabric.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.service.VillageDetector;
import com.villagecolony.core.telemetry.model.ActivityTrace;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.integration.VillageFocus;
import com.villagecolony.fabric.work.HousePlans;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;
import java.util.Optional;

/** {@code /vc log}: o resumo de atividade da colônia no chat, para o operador (Regra 585). */
public final class VillageLogCommand {

    private static final int ENTRY_LIMIT = 8;

    private VillageLogCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                register(dispatcher));
    }

    private static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("vc")
                .then(CommandManager.literal("log")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(VillageLogCommand::show)));
    }

    private static int show(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
            source.sendError(Text.literal("Este menu só pode ser aberto por um jogador."));
            return 0;
        }

        if (!player.getServerWorld().getRegistryKey().equals(World.OVERWORLD)) {
            source.sendFeedback(
                    () -> Text.literal("Village Colony: o diagnóstico da vila funciona no mundo principal.")
                            .formatted(Formatting.YELLOW),
                    false);
            return 1;
        }

        ColonyPos playerPos = new ColonyPos(player.getBlockX(), player.getBlockY(), player.getBlockZ());
        Optional<Colony> colony = villageAtPlayerColumn(player, playerPos);

        if (colony.isEmpty()) {
            source.sendFeedback(
                    () -> Text.literal("Village Colony: nenhuma vila ativa está perto de você. "
                                    + "A busca ignora altura, então subir ou descer dentro da vila continua contando.")
                            .formatted(Formatting.YELLOW),
                    false);
            return 1;
        }

        Colony nearby = colony.get();
        int workers = VillageColonyMod.WORKERS.countOfColony(nearby.id());
        ActivityTrace trace = VillageColonyMod.ACTIVITY_TRACES.of(nearby.id())
                .orElseGet(ActivityTrace::new);

        source.sendFeedback(
                () -> Text.literal("Village Colony - situação da vila")
                        .formatted(Formatting.AQUA, Formatting.BOLD),
                false);
        source.sendFeedback(
                () -> Text.literal(villageStatusLine(nearby, workers))
                        .formatted(Formatting.GRAY),
                false);
        String constructionPriority = VillageLogPresenter.constructionPriority(
                com.villagecolony.fabric.work.ConstructionTurn.priorityFor(source.getWorld(), nearby), workers, nearby.observedBeds());
        source.sendFeedback(
                () -> Text.literal(constructionPriority).formatted(Formatting.YELLOW),
                false);

        // A felicidade da última reunião — ADR-036 20.
        com.villagecolony.fabric.work.VillageMood.of(nearby.id()).ifPresent(happiness -> {
            String line = VillageLogPresenter.happiness(happiness);
            source.sendFeedback(() -> Text.literal(line).formatted(
                    happiness.mood() == com.villagecolony.core.colony.model.VillageHappiness.Mood.UNHAPPY
                            ? Formatting.RED : Formatting.GREEN), false);
        });
        // O retrato da vila agora: quem está no ofício, ajudando ou travado, estoque, obra, tarefas, mina
        // (VC_STATE, pedido do autor de 2026-10-28).
        source.sendFeedback(() -> Text.literal("Estado agora:").formatted(Formatting.WHITE), false);
        for (String line : StateLines.of(com.villagecolony.fabric.work.ColonyState.of(source.getWorld(), nearby))) {
            source.sendFeedback(() -> Text.literal(line).formatted(
                    line.contains("travados:") ? Formatting.RED : Formatting.GRAY), false);
        }

        source.sendFeedback(
                () -> Text.literal("Atividades mais recentes:").formatted(Formatting.WHITE),
                false);

        List<String> entries = VillageLogPresenter.entries(trace, ENTRY_LIMIT);
        for (String entry : entries) {
            source.sendFeedback(() -> statusText(entry), false);
        }

        // O que a obra aberta espera, e por quê — ADR-035 §3.
        VillageColonyMod.CONSTRUCTIONS.openOf(nearby.id()).ifPresent(project ->
                com.villagecolony.fabric.work.MaterialRequests.of(project.id()).ifPresent(request -> {
                    String line = VillageLogPresenter.materialRequest(
                            project.blueprint().id().path(), request, source.getWorld().getTime());
                    source.sendFeedback(() -> Text.literal(line).formatted(
                            request.delivered() ? Formatting.GRAY : Formatting.YELLOW), false);

                    // E a cadeia que traz a peça, elo por elo — E5. Ver ProductionChain.
                    if (!request.delivered()) {
                        net.minecraft.registry.Registries.ITEM.getOrEmpty(
                                        com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toIdentifier(
                                                request.material()))
                                .ifPresent(item -> {
                                    String chain = "[CADEIA] " + com.villagecolony.fabric.work.ProductionChain.describe(
                                            com.villagecolony.fabric.work.ProductionChain.of(
                                                    source.getWorld(), nearby.id(), item,
                                                    com.villagecolony.fabric.integration.ColonyChests.nearestFirst(
                                                            source.getWorld(), nearby.id(), project.origin())));
                                    source.sendFeedback(() -> Text.literal(chain).formatted(Formatting.GOLD), false);
                                });
                    }
                }));

        // O alcance a pé desde o centro da vila — M2, 2026-10-08. Ver ReachMap.
        com.villagecolony.fabric.work.ReachMap.of(nearby.id()).ifPresent(reach -> {
            String line = VillageLogPresenter.reach(reach.reached(), reach.places(), reach.unreached());
            source.sendFeedback(() -> Text.literal(line).formatted(
                    reach.unreached().isEmpty() ? Formatting.GRAY : Formatting.YELLOW), false);
        });

        // O tempo de cada ofício na última janela de cinco minutos, com a regra
        // do ócio — ADR-041 #4. O comando continua aberto a todo jogador.
        source.sendFeedback(() -> Text.literal("Tempo dos ofícios (última janela de 5 min):")
                .formatted(Formatting.WHITE), false);

        for (String line : VillageLogPresenter.tradeTime(
                com.villagecolony.fabric.work.WorkTime.lastWindowOf(nearby.id()))) {
            source.sendFeedback(() -> Text.literal(line).formatted(
                    line.contains("regra do ócio") ? Formatting.YELLOW : Formatting.GRAY), false);
        }

        // As esperas longas, com o motivo e o tempo — B-5, 2026-10-02.
        List<String> waits = VillageLogPresenter.longWaits(
                com.villagecolony.fabric.work.IdleLog.waitingOf(nearby.id()), System.currentTimeMillis());

        if (!waits.isEmpty()) {
            source.sendFeedback(() -> Text.literal("Esperas longas:").formatted(Formatting.WHITE), false);

            for (String wait : waits) {
                source.sendFeedback(() -> Text.literal(wait).formatted(Formatting.YELLOW), false);
            }
        }

        if (trace.overflowCount() > 0) {
            source.sendFeedback(
                    () -> Text.literal("Histórico resumido: " + trace.overflowCount()
                                    + " eventos antigos foram descartados para evitar peso.")
                            .formatted(Formatting.GRAY),
                    false);
        }

        return 1;
    }

    static Optional<Colony> villageAtPlayerColumn(ServerPlayerEntity player, ColonyPos playerPos) {
        Optional<Colony> insideMeasuredVillage = VillageColonyMod.COLONIES.all().stream()
                .filter(colony -> VillageFocus.isInside(colony, player.getBlockX(), player.getBlockZ()))
                .min((left, right) -> Long.compare(
                        playerPos.horizontalDistanceSquared(left.center()),
                        playerPos.horizontalDistanceSquared(right.center())));

        return insideMeasuredVillage.or(() ->
                VillageColonyMod.COLONIES.findNearest(playerPos, VillageDetector.SEARCH_RADIUS));
    }

    private static String villageStatusLine(Colony colony, int workers) {
        String state = colony.isActive()
                ? "Colônia ativa"
                : "Colônia encontrada nesta coluna, mas a região ainda não está ativa";

        return state + " | " + workers + " profissionais registrados";
    }

    private static Text statusText(String entry) {
        Formatting color = entry.startsWith("[TRAVADO]") ? Formatting.RED
                : entry.startsWith("[AGUARDANDO]") ? Formatting.YELLOW
                : entry.startsWith("[ATENÇÃO]") ? Formatting.GOLD
                : Formatting.GREEN;

        return Text.literal(entry).formatted(color);
    }
}
