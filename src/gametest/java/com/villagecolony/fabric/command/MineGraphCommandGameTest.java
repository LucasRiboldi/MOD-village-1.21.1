package com.villagecolony.fabric.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

/** Confere os dois comandos do grafo no servidor para um jogador comum (ADR-042 D7). */
public class MineGraphCommandGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_graph_command")
    public void aPlayerCanToggleTheGraphWithoutOperatorPermissions(TestContext context) {
        var server = context.getWorld().getServer();
        ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
        var dispatcher = server.getCommandManager().getDispatcher();
        var source = player.getCommandSource().withLevel(0);
        try {
            context.assertTrue(dispatcher.execute("vc mina grafo ligar", source) == 1,
                    "O jogador deve conseguir ligar o grafo da mina");
            context.assertTrue(dispatcher.execute("vc mina grafo desligar", source) == 1,
                    "O jogador deve conseguir desligar o grafo da mina");
            context.complete();
        } catch (CommandSyntaxException exception) {
            throw new AssertionError("O servidor deve reconhecer /vc mina grafo ligar e desligar", exception);
        } finally {
            server.getPlayerManager().remove(player);
        }
    }
}
