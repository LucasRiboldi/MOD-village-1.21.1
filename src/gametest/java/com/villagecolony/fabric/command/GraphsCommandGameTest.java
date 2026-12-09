package com.villagecolony.fabric.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.villagecolony.fabric.overlay.RoadMapSync;
import com.villagecolony.fabric.work.MineGraphCommand;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.util.UUID;

/** Regra 430: um comando liga e desliga, para um jogador comum, todos os grafos que o mod desenha. */
public class GraphsCommandGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "graphs_command")
    public void oneCommandTogglesEveryGraph(TestContext context) {
        var server = context.getWorld().getServer();
        ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
        UUID id = player.getUuid();
        var dispatcher = server.getCommandManager().getDispatcher();
        var source = player.getCommandSource().withLevel(0);
        try {
            context.assertTrue(dispatcher.execute("vc grafos ligar", source) == 1, "o comando devia responder");
            context.assertTrue(LotMarker.isOn(id) && RoadMapSync.isWatching(id) && MineGraphCommand.isViewing(id),
                    "Regra 430: lotes, grafo da vila e grafo da mina deviam ligar juntos: lotes=" + LotMarker.isOn(id)
                            + " vila=" + RoadMapSync.isWatching(id) + " mina=" + MineGraphCommand.isViewing(id));
            context.assertTrue(dispatcher.execute("vc grafos desligar", source) == 1, "o comando devia responder");
            context.assertTrue(!LotMarker.isOn(id) && !RoadMapSync.isWatching(id) && !MineGraphCommand.isViewing(id),
                    "Regra 430: os três grafos deviam desligar juntos");
            context.complete();
        } catch (CommandSyntaxException exception) {
            throw new AssertionError("O servidor deve reconhecer /vc grafos ligar e desligar", exception);
        } finally {
            LotMarker.set(id, false);
            MineGraphCommand.view(id, false);
            server.getPlayerManager().remove(player);
        }
    }
}
