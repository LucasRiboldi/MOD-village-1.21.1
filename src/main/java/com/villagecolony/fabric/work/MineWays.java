package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/**
 * Os caminhos já achados na escadaria da mina (Regra 780). O caminho até um lance serve a todo mineiro que estiver nele,
 * enquanto o mapa da mina não muda e os passos à frente continuam abertos. Com os salões abertos, o lance seguinte só
 * aparece depois de centenas de lugares, e refazer a busca a cada bloco andado travaria o jogo.
 */
final class MineWays {

    /** Por quantos tiques um caminho achado vale: a mina cavada pode ter aberto um mais curto. */
    static final int KEEP = 600;

    /** Por quantos tiques a resposta "não há caminho daqui" vale. */
    static final int EMPTY = 100;

    /** A volta pela caverna muda a cada passo. */
    private static final int BACK = 10;

    private record Goal(BlockPos marker, int direction) {
    }

    private record Dead(BlockPos from, Goal goal) {
    }

    private record Back(long until, Optional<BlockPos> waypoint) {
    }

    /** Os passos de um lance: de cada lugar, o seguinte. */
    private record Way(long until, Map<BlockPos, BlockPos> next) {
    }

    private static final class Known {
        private final long revision;
        private final Map<Goal, Way> ways = new HashMap<>();
        private final Map<Dead, Long> dead = new HashMap<>();
        private final Map<BlockPos, Back> back = new HashMap<>();

        private Known(long revision) {
            this.revision = revision;
        }
    }

    private static final Map<Mine, Known> KNOWN = new WeakHashMap<>();

    static {
        ServerMemory.register(MineWays.class, KNOWN::clear);
    }

    private MineWays() {
    }

    /** O próximo ponto a até {@value MineWalk#LEG} passos, rumo ao lugar que serve em volta de {@code marker}. */
    static Optional<BlockPos> next(ServerWorld world, Mine mine, BlockPos here, BlockPos marker, int direction,
                                   Predicate<BlockPos> arrived) {
        long now = world.getTime();
        Known known = known(mine, now);
        Goal goal = new Goal(marker, direction);
        Way way = known.ways.get(goal);
        Optional<BlockPos> ahead = way == null || !lasts(way.until(), now, KEEP) ? Optional.empty()
                : follow(world, way.next(), here);
        if (ahead.isPresent()) {
            return ahead;
        }
        Dead from = new Dead(here.toImmutable(), goal);
        if (lasts(known.dead.getOrDefault(from, 0L), now, EMPTY)) {
            return Optional.empty();
        }
        List<BlockPos> path = MineWalk.path(world, mine, here, arrived);
        if (path.isEmpty()) {
            known.dead.put(from, now + EMPTY);
            return Optional.empty();
        }
        Map<BlockPos, BlockPos> steps = new HashMap<>();
        for (int step = 1; step < path.size(); step++) {
            steps.put(path.get(step - 1), path.get(step));
        }
        // O caminho de antes continua valendo para quem está nele; onde os dois se cruzam, segue o de antes, se está aberto.
        if (way != null && lasts(way.until(), now, KEEP) && !way.next().containsKey(here)) {
            steps.putAll(way.next());
            known.ways.put(goal, new Way(way.until(), steps));
        } else {
            known.ways.put(goal, new Way(now + KEEP, steps));
        }
        return Optional.of(path.get(Math.min(MineWalk.LEG, path.size() - 1)));
    }

    /** O passo de volta de quem saiu da mina debaixo da terra (Regra 565). */
    static Optional<BlockPos> back(ServerWorld world, Mine mine, BlockPos here) {
        long now = world.getTime();
        Known known = known(mine, now);
        Back back = known.back.get(here);
        if (back != null && lasts(back.until(), now, BACK)
                && back.waypoint().filter(at -> !MineWalk.open(world, at)).isEmpty()) {
            return back.waypoint();
        }
        known.back.values().removeIf(old -> !lasts(old.until(), now, BACK));
        Optional<BlockPos> waypoint = MineWalk.wayBack(world, mine, here);
        known.back.put(here.toImmutable(), new Back(now + BACK, waypoint));
        return waypoint;
    }

    private static Known known(Mine mine, long now) {
        Known known = KNOWN.get(mine);
        if (known == null || known.revision != mine.graph().revision()) {
            known = new Known(mine.graph().revision());
            KNOWN.put(mine, known);
        }
        known.dead.values().removeIf(until -> !lasts(until, now, EMPTY));
        return known;
    }

    /** O relógio do mundo pode voltar: um prazo além do inteiro não vale. */
    private static boolean lasts(long until, long now, int whole) {
        return now < until && until <= now + whole;
    }

    private static Optional<BlockPos> follow(ServerWorld world, Map<BlockPos, BlockPos> next, BlockPos here) {
        BlockPos at = here;
        for (int step = 0; step < MineWalk.LEG && next.containsKey(at); step++) {
            at = next.get(at);
            if (!MineWalk.open(world, at)) {
                return Optional.empty();
            }
        }
        return at.equals(here) ? Optional.empty() : Optional.of(at);
    }
}
