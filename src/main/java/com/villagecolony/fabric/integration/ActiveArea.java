package com.villagecolony.fabric.integration;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.function.BiPredicate;

/**
 * A área ativa em volta do jogador — Regra 567: só onde o jogo move entidades o aldeão anda. Além dela o chunk pode estar
 * carregado, mas quem cruza a borda para no lugar até o jogador chegar perto. O trabalho escolhido fica dentro dela.
 */
public final class ActiveArea {

    /** O que responde por um bloco; só o teste a troca, e a devolve no mesmo tique. */
    static final BiPredicate<ServerWorld, BlockPos> SIMULATED =
            (world, at) -> world.getPlayers().isEmpty() || world.shouldTickEntity(at);

    private static BiPredicate<ServerWorld, BlockPos> answer = SIMULATED;

    private ActiveArea() {
    }

    /** Se um aldeão consegue andar e trabalhar neste bloco agora. Sem jogador no mundo não há borda a respeitar. */
    public static boolean covers(ServerWorld world, BlockPos at) {
        return answer.test(world, at);
    }

    /** O mesmo, pela coluna: a altura não conta. */
    public static boolean covers(ServerWorld world, int x, int z) {
        return covers(world, new BlockPos(x, world.getSeaLevel(), z));
    }

    /** Para o teste: responde com {@code stub} até {@link #restore}. */
    public static void answerWith(BiPredicate<ServerWorld, BlockPos> stub) {
        answer = stub;
    }

    public static void restore() {
        answer = SIMULATED;
    }
}
