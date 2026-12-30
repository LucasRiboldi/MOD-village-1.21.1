package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * O ponto da subida que o mineiro segura até chegar nele — Regra 780. A subida dá um ponto alguns passos à frente de
 * cada lugar, e ele muda a cada bloco andado. Trocar o destino faz o jogo refazer o caminho desde o bloco em que o aldeão
 * se apoia: na beira da cama do bunker isso é o meio dela, e ele voltava para lá sem nunca chegar à porta.
 */
final class ClimbPoint {

    /** Por quantos tiques o ponto vale, se ele não chega. */
    static final int KEEP = 60;

    private record Held(BlockPos goal, BlockPos point, long until) {
    }

    private static final Map<UUID, Held> HELD = new HashMap<>();

    static {
        ServerMemory.register(ClimbPoint.class, HELD::clear);
    }

    private ClimbPoint() {
    }

    /**
     * O destino de agora: o que ele segura, ou o de {@code next} quando chegou, o prazo venceu, o lugar fechou ou o
     * trabalho mudou.
     */
    static Optional<BlockPos> of(ServerWorld world, UUID miner, BlockPos here, BlockPos goal,
                                 Supplier<Optional<BlockPos>> next) {
        long now = world.getTime();
        Held held = HELD.get(miner);

        if (held != null && held.goal().equals(goal) && now < held.until() && held.until() <= now + KEEP
                && !held.point().equals(here) && MineWalk.open(world, held.point())) {
            return Optional.of(held.point());
        }

        Optional<BlockPos> point = next.get();

        if (point.isPresent()) {
            HELD.put(miner, new Held(goal.toImmutable(), point.get().toImmutable(), now + KEEP));
        } else {
            HELD.remove(miner);
        }

        return point;
    }
}
