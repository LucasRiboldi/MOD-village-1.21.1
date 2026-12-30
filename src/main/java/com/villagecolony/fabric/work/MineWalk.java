package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineVolume;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.fabric.brain.MineArea;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** ADR-080. Só a geometria fica em memória. Cada busca confirma piso, vão e carga no mundo. */
final class MineWalk {
    private static final int[] HEIGHTS = {0, 1, -1};
    static final int LEG = 6;
    private static final int BELOW_THE_MOUTH = 4;
    private static final int WAY_BACK = 768;
    private static final int ANOTHER_LEVEL = 4;

    /** Quantos lugares a rota até uma pedra visita: a rede inteira de um nível com quatro salões (Regra 631). */
    static final int ROUTE_LIMIT = 8192;

    private MineWalk() {
    }

    static boolean inside(Mine mine, BlockPos at) {
        return MineArea.inside(mine, at);
    }

    /** Regra 565. Debaixo da terra, abaixo da boca e fora das células da mina: a fenda ou a caverna que ela cruzou. */
    static boolean isLost(ServerWorld world, Mine mine, BlockPos at) {
        int mouth = MineVolume.circleTop(mine).orElse(mine.shaft()).entry().y();
        return at.getY() < mouth - BELOW_THE_MOUTH && !inside(mine, at) && world.isChunkLoaded(at)
                && at.getY() < world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 2;
    }

    /** O próximo trecho a pé até a célula aberta mais perto da mina, pela caverna, com quedas que não ferem. */
    static Optional<BlockPos> wayBack(ServerWorld world, Mine mine, BlockPos start) {
        Map<BlockPos, BlockPos> parent = new LinkedHashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        parent.put(start, start);
        queue.add(start);
        while (!queue.isEmpty() && parent.size() < WAY_BACK) {
            BlockPos at = queue.removeFirst();
            for (Direction way : Direction.Type.HORIZONTAL) {
                for (int dy = MinerWork.CLIMB; dy >= -MiningTarget.DROP; dy--) {
                    BlockPos next = at.offset(way).up(dy);
                    if (!open(world, next) || !MiningTarget.stepAllowed(world, at, way, dy)) {
                        continue;
                    }
                    if (parent.putIfAbsent(next, at) == null) {
                        if (inside(mine, next)) {
                            return Optional.of(leg(start, next, parent).waypoint());
                        }
                        queue.addLast(next);
                    }
                    break;
                }
            }
        }
        return Optional.empty();
    }

    static boolean inRoom(Mine mine, BlockPos at) {
        return MineArea.inRoom(mine, at);
    }

    static boolean open(ServerWorld world, BlockPos at) {
        return world.isChunkLoaded(at) && (BuilderApproach.standable(world, at) || isDoorway(world, at));
    }

    /** Regra 557. O aldeão abre a porta de madeira sozinho, então a porta fechada do bunker é passagem, e não parede. */
    private static boolean isDoorway(ServerWorld world, BlockPos at) {
        return DoorBlock.canOpenByHand(world, at)
                && world.getBlockState(at).get(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                && !BuilderApproach.passable(world, at.down());
    }

    /** Em ordem de distância. O limite inclui o ponto de partida e independe do tamanho da mina. */
    static Map<BlockPos, BlockPos> reachable(ServerWorld world, Mine mine, BlockPos start, BlockPos goal, int limit) {
        return reachable(world, mine, start, goal == null ? at -> false : goal::equals, limit);
    }

    /** Regra 631. Tudo o que se alcança a pé de {@code start} sem sair {@code band} blocos da altura dele. */
    static Set<BlockPos> around(ServerWorld world, Mine mine, BlockPos start, int band, int limit) {
        return reachable(world, mine, start, at -> false, limit,
                at -> Math.abs(at.getY() - start.getY()) < band).keySet();
    }

    private static Map<BlockPos, BlockPos> reachable(
            ServerWorld world, Mine mine, BlockPos start, Predicate<BlockPos> goal, int limit) {
        return reachable(world, mine, start, goal, limit, at -> true);
    }

    private static Map<BlockPos, BlockPos> reachable(ServerWorld world, Mine mine, BlockPos start,
            Predicate<BlockPos> goal, int limit, Predicate<BlockPos> allowed) {
        Map<BlockPos, BlockPos> parent = new LinkedHashMap<>();
        if (!inside(mine, start) || !open(world, start)) {
            return parent;
        }
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        parent.put(start, start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos at = queue.removeFirst();
            for (Direction face : Direction.Type.HORIZONTAL) {
                BlockPos step = neighbor(world, mine, at, face, parent);
                if (step == null || !allowed.test(step)) {
                    continue;
                }
                parent.put(step, at);
                if (goal.test(step) || parent.size() >= limit) {
                    return parent;
                }
                queue.addLast(step);
            }
        }
        return parent;
    }

    private static BlockPos neighbor(ServerWorld world, Mine mine, BlockPos at, Direction face,
                                     Map<BlockPos, BlockPos> parent) {
        BlockPos next = at.offset(face);
        for (int dy : HEIGHTS) {
            BlockPos step = next.up(dy);
            if (!inside(mine, step) || parent.containsKey(step) || !open(world, step)) {
                continue;
            }
            if (dy != 0) {
                BlockPos above = (dy > 0 ? at : step).up(2);
                if (!world.getBlockState(above).getCollisionShape(world, above).isEmpty()) {
                    continue;
                }
            }
            return step;
        }
        return null;
    }

    /** A boca pode ficar vários níveis acima. Siga trechos da escada já aberta na subida. */
    static BlockPos exit(ServerWorld world, Mine mine, BlockPos here) {
        var route = MineEntrance.route(world, mine.colonyId(), mine);
        if (mine.shaft().isCircle()) {
            return MineCircleLegs.up(world, mine, route, here).orElse(route.getFirst());
        }
        BlockPos next = route.getFirst();
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < route.size(); i++) {
            double distance = here.getSquaredDistance(route.get(i));
            if (distance < nearest) {
                nearest = distance;
                next = route.get(distance <= 4 && i > 0 ? i - 1 : i);
            }
        }
        return toward(world, mine, here, next).map(Leg::waypoint).orElse(next);
    }

    /** ADR-080. O trabalho de superfície começa pela saída acessível da própria mina. */
    private static Optional<BlockPos> ascentToWork(ServerWorld world, MinerWork.Job job, BlockPos here) {
        boolean sand = job.wanted.group() == ResourceGroup.SAND;
        if (!sand && job.target.getY() <= here.getY() && !seesTheSky(world, job.target)) {
            return Optional.empty();
        }
        return MinerWork.mineOf(job).filter(mine -> mine.shaft().isCircle()
                        && inside(mine, here))
                .flatMap(mine -> {
                    var route = MineEntrance.route(world, mine.colonyId(), mine);
                    if (inside(mine, job.target)) { // Regra 564: a pedra de um nível de cima
                        return job.target.getY() - here.getY() > ANOTHER_LEVEL
                                ? MineCircleLegs.up(world, mine, route, here) : Optional.empty();
                    }
                    int surfaceY = route.getFirst().getY();
                    // Regra 780: a pedreira da superfície pode ficar mais baixa que a boca da mina.
                    boolean surfaceWork = sand || job.target.getY() >= surfaceY || seesTheSky(world, job.target);
                    return here.getY() < surfaceY && surfaceWork
                            ? MineCircleLegs.up(world, mine, route, here) : Optional.empty();
                });
    }

    /** Se este bloco é o topo da coluna dele: trabalho da superfície, e não da mina. */
    static boolean seesTheSky(ServerWorld world, BlockPos at) {
        return at.getY() >= world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - 1;
    }

    /** Se ele está na mina, abaixo da boca dela: antes de andar pela superfície, sai pela escada. */
    static boolean hasToClimbOut(ServerWorld world, Mine mine, BlockPos here) {
        return inside(mine, here) && here.getY() < MineEntrance.route(world, mine.colonyId(), mine).getFirst().getY();
    }

    static boolean followAscent(ServerWorld world, VillagerEntity miner, MinerWork.Job job) {
        Optional<BlockPos> up = ClimbPoint.of(world, miner.getUuid(), miner.getBlockPos(), job.target,
                () -> ascentToWork(world, job, miner.getBlockPos()));
        if (up.isEmpty()) {
            return false;
        }
        job.lease.reset();
        job.stalled = 0;
        if (job.stall.stuck(world, miner) || job.descent.outOfTimeOnAscent(world, miner, job.target)) {
            MinerDetours.stuck(world, miner, job, Optional.empty(), "it stopped making progress up the mine stair");
        } else {
            WorkTargets.set(miner.getUuid(), up.get(), MinerReach.ARRIVAL);
        }
        return true;
    }

    static boolean follow(ServerWorld world, VillagerEntity miner, MinerWork.Job job) {
        BlockPos here = miner.getBlockPos();
        if (job.waypoint != null && (here.equals(job.waypoint) || !open(world, job.waypoint))) {
            job.nextRoute = 0;
        }
        if (world.getTime() >= job.nextRoute) {
            job.nextRoute = world.getTime() + 40;
            var leg = MinerWork.mineOf(job).flatMap(mine -> toward(world, mine, here, job.approach));
            job.waypoint = leg.map(Leg::waypoint).orElse(null);
            if (leg.isPresent() && leg.get().remaining() < job.shortestRoute) {
                if (job.shortestRoute != Integer.MAX_VALUE) {
                    job.lease.reset();
                }
                job.shortestRoute = leg.get().remaining();
            }
        }
        if (job.waypoint == null) {
            return false;
        }
        WorkTargets.set(miner.getUuid(), job.waypoint, 0);
        return true;
    }

    record Leg(BlockPos waypoint, int remaining) {
    }

    static Optional<Leg> toward(ServerWorld world, Mine mine, BlockPos start, BlockPos goal) {
        if (start.equals(goal) || !inside(mine, goal)) {
            return Optional.empty();
        }
        Map<BlockPos, BlockPos> parent = reachable(world, mine, start, goal, ROUTE_LIMIT);
        return parent.containsKey(goal) ? Optional.of(leg(start, goal, parent)) : Optional.empty();
    }

    /** O caminho inteiro, com a partida, até o primeiro lugar que serve; vazio sem caminho. */
    static List<BlockPos> path(ServerWorld world, Mine mine, BlockPos start, Predicate<BlockPos> goal) {
        Map<BlockPos, BlockPos> parent = reachable(world, mine, start, goal, ROUTE_LIMIT);
        Optional<BlockPos> end = parent.keySet().stream().filter(at -> !at.equals(start) && goal.test(at)).findFirst();
        if (end.isEmpty()) {
            return List.of();
        }
        List<BlockPos> path = new ArrayList<>(List.of(start));
        path.addAll(steps(start, end.get(), parent));
        return path;
    }

    private static ArrayDeque<BlockPos> steps(BlockPos start, BlockPos goal, Map<BlockPos, BlockPos> parent) {
        ArrayDeque<BlockPos> route = new ArrayDeque<>();
        for (BlockPos at = goal; !at.equals(start); at = parent.get(at)) {
            route.addFirst(at);
        }
        return route;
    }

    private static Leg leg(BlockPos start, BlockPos goal, Map<BlockPos, BlockPos> parent) {
        ArrayDeque<BlockPos> route = steps(start, goal, parent);
        int remaining = route.size();
        while (route.size() > LEG) {
            route.removeLast();
        }
        return new Leg(route.getLast(), remaining);
    }
}
