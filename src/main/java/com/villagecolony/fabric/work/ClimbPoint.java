package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * O ponto da subida que o mineiro segura até chegar nele — Regra 780. A subida dá um ponto alguns passos à frente de
 * cada lugar, e ele muda a cada bloco andado. Cada troca de destino faz o jogo refazer o caminho; com o ponto seguro ele anda
 * o lance inteiro de uma vez. Quem desce segura o ponto só dentro do bunker, onde a troca o levava de volta à cama
 * (Regra 820); na escada, cada degrau dá o seguinte.
 */
final class ClimbPoint {

    /** Por quantos tiques o ponto vale, se ele não chega. */
    static final int KEEP = 60;

    private record Held(BlockPos goal, BlockPos point, long until) {
    }

    private static final Map<UUID, Held> HELD = new HashMap<>();

    /** O de quem sai do bunker para um nível mais fundo (Regra 820). */
    private static final Map<UUID, Held> LEAVING = new HashMap<>();

    static {
        ServerMemory.register(ClimbPoint.class, () -> {
            HELD.clear();
            LEAVING.clear();
        });
    }

    private ClimbPoint() {
    }

    /**
     * O destino de agora: o que ele segura, ou o de {@code next} quando chegou, o prazo venceu, o lugar fechou ou o
     * trabalho mudou.
     */
    static Optional<BlockPos> of(ServerWorld world, UUID miner, BlockPos here, BlockPos goal,
                                 Supplier<Optional<BlockPos>> next) {
        return hold(HELD, world, miner, here, goal, next);
    }

    /** O destino de quem desce: no bunker ele segura o ponto até sair pela porta; fora dele vale o de {@code next} (Regra 820). */
    static Optional<BlockPos> outOfTheBunker(ServerWorld world, UUID miner, BlockPos here, BlockPos goal,
                                             Supplier<Optional<BlockPos>> next) {
        var cell = MinecraftTypeAdapter.toColonyPos(here);

        if (VillageColonyMod.MINES.all().stream().noneMatch(mine -> mine.graph().protectsBunker(cell))) {
            LEAVING.remove(miner);

            return next.get();
        }

        return hold(LEAVING, world, miner, here, goal, next);
    }

    private static Optional<BlockPos> hold(Map<UUID, Held> points, ServerWorld world, UUID miner, BlockPos here,
                                           BlockPos goal, Supplier<Optional<BlockPos>> next) {
        long now = world.getTime();
        Held held = points.get(miner);

        if (held != null && held.goal().equals(goal) && now < held.until() && held.until() <= now + KEEP
                && !held.point().equals(here) && MineWalk.open(world, held.point())) {
            return Optional.of(held.point());
        }

        Optional<BlockPos> point = next.get();

        if (point.isPresent()) {
            points.put(miner, new Held(goal.toImmutable(), point.get().toImmutable(), now + KEEP));
        } else {
            points.remove(miner);
        }

        return point;
    }
}
