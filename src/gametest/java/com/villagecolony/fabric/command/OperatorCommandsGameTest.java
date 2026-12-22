package com.villagecolony.fabric.command;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.util.List;

/** Regra 585 (DEC-110): os comandos que leem ou gravam dados da vila pedem permissão de operador. */
public final class OperatorCommandsGameTest implements FabricGameTest {

    private static final List<String> OPERATOR_ONLY =
            List.of("vc salvar", "vc blocos", "vc log", "vc bioma", "vc bioma nota teste", "vc dados");

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "operator_commands", tickLimit = 20)
    public void onlyAnOperatorReachesTheAnalysisCommands(TestContext context) {
        var server = context.getWorld().getServer();
        ServerCommandSource operator = server.getCommandSource().withLevel(2);
        ServerCommandSource player = server.getCommandSource().withLevel(1);

        for (String command : OPERATOR_ONLY) {
            context.assertTrue(reaches(player, command) < command.length(), "/" + command + " atendeu quem não é operador");
            context.assertTrue(reaches(operator, command) == command.length(), "/" + command + " recusou o operador");
        }

        context.assertTrue(reaches(player, "vc grafos ligar") == "vc grafos ligar".length(), "/vc grafos ligar é de qualquer jogador");

        context.complete();
    }

    /** Até que letra o comando é aceito para esta fonte, sem executá-lo; o comando inteiro quando ela pode usá-lo. */
    private static int reaches(ServerCommandSource source, String command) {
        var parsed = source.getServer().getCommandManager().getDispatcher().parse(command, source);

        return parsed.getContext().getCommand() == null ? 0 : parsed.getReader().getCursor();
    }
}
