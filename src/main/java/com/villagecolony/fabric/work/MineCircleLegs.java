package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineYard;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Regras 119 e 468, ADR-080. Os marcos dão o rumo e as faixas abertas da escada dão o próximo passo. */
final class MineCircleLegs {
    private static final int SAME_FLOOR = 3;
    /** O lance seguinte costuma estar perto. Do fim de uma galeria até o degrau vale a rede inteira (Regra 670). */
    private static final int SEARCH_LIMIT = 256;
    private static final int RECHECK_TICKS = 10;
    private static final Map<Mine, Searches> SEARCHES = new WeakHashMap<>();

    static {
        ServerMemory.register(MineCircleLegs.class, SEARCHES::clear);
    }

    private record Leg(BlockPos start, BlockPos marker, int direction) {
    }

    private record Searches(long until, Map<Leg, Optional<BlockPos>> results) {
    }

    private MineCircleLegs() {
    }

    /** A boca da superfície é uma posição de pé. Os demais marcos são pisos. */
    static Optional<BlockPos> down(ServerWorld world, Mine mine, List<BlockPos> route, BlockPos here,
                                   BlockPos target, boolean nearShaft) {
        // Regra 565. Quem saiu da mina debaixo da terra volta a ela pela caverna; a boca lá em cima o fazia escalar a fenda.
        if (MineWalk.isLost(world, mine, here)) {
            Optional<BlockPos> back = cached(world, mine, new Leg(here, here, 0),
                    () -> MineWalk.wayBack(world, mine, here));
            if (back.isPresent()) {
                return back;
            }
        }
        // Regras 119 e 302. O arco é a primeira etapa na superfície, inclusive para os cortes rasos da boca.
        if (!nearShaft && !MineWalk.inside(mine, here)) {
            if (!MineWalk.inside(mine, target)) {
                return Optional.empty();
            }
            BlockPos entrance = surfaceFooting(world, mine, route.getFirst());
            if (!here.equals(entrance)) {
                return Optional.of(entrance);
            }
        }
        if (route.size() < 2 || here.getY() - target.getY() <= SAME_FLOOR) {
            return Optional.empty();
        }
        for (int i = 1; i < route.size(); i++) {
            BlockPos marker = route.get(i).up();
            if (marker.getY() < here.getY() - 1 && marker.getY() >= target.getY() - 1) {
                // O guarda de descida continua responsável pela espera quando o próximo lance ainda está fechado.
                return Optional.of(through(world, mine, here, marker, -1).orElse(marker));
            }
        }
        return Optional.empty();
    }

    private static BlockPos surfaceFooting(ServerWorld world, Mine mine, BlockPos mouth) {
        var descent = mine.camp().map(Mine.Camp::descent).orElseGet(() -> mine.shaft().descent());
        BlockPos floor = MineYard.underTheArch(mouth, MinecraftTypeAdapter.toDirection(descent));
        return MineWalk.open(world, floor.up()) && world.getBlockState(floor).isOf(Blocks.DIRT_PATH)
                ? floor.up() : MineEntrance.footing(world, mouth);
    }

    /** O mesmo traçado, em ordem inversa, inclusive no primeiro lance acima do bunker. */
    static Optional<BlockPos> up(ServerWorld world, Mine mine, List<BlockPos> route, BlockPos here) {
        for (int i = route.size() - 1; i > 0; i--) {
            BlockPos marker = route.get(i).up();
            if (marker.getY() > here.getY() + 1) {
                return through(world, mine, here, marker, 1);
            }
        }
        BlockPos mouth = route.getFirst();
        return cached(world, mine, new Leg(here, mouth, 1),
                () -> MineWalk.toward(world, mine, here, mouth).map(MineWalk.Leg::waypoint));
    }

    /** Busca só no vão previsto, aceita a faixa alcançável e reconfere o próximo passo enquanto o mineiro anda. */
    private static Optional<BlockPos> through(
            ServerWorld world, Mine mine, BlockPos here, BlockPos marker, int direction) {
        Predicate<BlockPos> nextLeg = feet -> direction * (feet.getY() - here.getY()) > 0
                && Math.abs(feet.getY() - marker.getY()) <= 1
                && Math.abs(feet.getX() - marker.getX()) <= 2
                && Math.abs(feet.getZ() - marker.getZ()) <= 2;
        int limit = direction > 0 ? MineWalk.ROUTE_LIMIT : SEARCH_LIMIT;
        return cached(world, mine, new Leg(here, marker, direction),
                () -> MineWalk.toward(world, mine, here, nextLeg, limit).map(MineWalk.Leg::waypoint));
    }

    /** O passo já achado vale por {@value #RECHECK_TICKS} tiques, enquanto continua aberto. */
    private static Optional<BlockPos> cached(
            ServerWorld world, Mine mine, Leg leg, Supplier<Optional<BlockPos>> search) {
        Searches searches = SEARCHES.get(mine);
        if (searches == null || world.getTime() >= searches.until()) {
            searches = new Searches(world.getTime() + RECHECK_TICKS, new HashMap<>());
            SEARCHES.put(mine, searches);
        }
        Optional<BlockPos> known = searches.results().get(leg);
        if (known != null && (known.isEmpty() || MineWalk.open(world, known.get()))) {
            return known;
        }
        Optional<BlockPos> next = search.get();
        searches.results().put(leg, next);
        return next;
    }
}
