package com.villagecolony.fabric.integration;

import com.villagecolony.core.movement.DryRoute;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * A caminhada longa contorna a água — Regra 698. Quando a linha reta até o destino cruza a água, o aldeão vai pela volta
 * a seco ({@link DryRoute}), em pernas de {@link #LEG} passos; sem volta a seco na janela, vai como antes, a nado. Vale
 * só na superfície: quem está na mina, ou vai para ela, segue o caminho da mina.
 *
 * <p>A volta de cada destino fica guardada por {@link #KEEP} tiques, e no máximo uma é medida por tique.
 */
public final class DryLegs {

    /** O tamanho da perna, em passos: cabe com folga na busca de caminho do jogo. */
    static final int LEG = 24;

    /** De quanto em quanto a perna avança. */
    static final int GRID = 8;

    /** Quantas colunas de água na linha reta pedem a volta: o rego da plantação tem uma só. */
    static final int WET_COLUMNS = 2;

    /** Quanto além dos dois pontos a volta pode passar. */
    static final int MARGIN = 48;

    /** O lado máximo da janela medida. */
    static final int MAX_SIDE = 208;

    /** Por quanto tempo a volta medida vale. */
    static final long KEEP = 600;

    /** Quantas voltas ficam guardadas. */
    static final int MAX_ROUTES = 32;

    /** Tão abaixo do chão ele está na mina, e não debaixo de um telhado. */
    static final int DEEP = 12;

    private record Held(DryRoute route, long at) {
    }

    private static final Map<BlockPos, Held> ROUTES = new HashMap<>();

    private static long measuredAt = Long.MIN_VALUE;

    static {
        ServerMemory.register(DryLegs.class, DryLegs::clearAll);
    }

    private DryLegs() {
    }

    /** A próxima perna da volta a seco; vazio quando a linha reta já é seca ou quando não há volta. */
    public static Optional<BlockPos> around(ServerWorld world, BlockPos from, BlockPos to) {
        if (!crossesWater(world, from, to) || isDeep(world, from) || isDeep(world, to)) {
            return Optional.empty();
        }

        return routeTo(world, from, to).flatMap(route -> legOn(world, route, from));
    }

    private static Optional<BlockPos> legOn(ServerWorld world, DryRoute route, BlockPos from) {
        for (int length = LEG; length > 0; length -= GRID) {
            Optional<BlockPos> feet = route.leg(from.getX(), from.getY(), from.getZ(), length, GRID)
                    .map(leg -> new BlockPos(leg.x(),
                            world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, leg.x(), leg.z()), leg.z()))
                    .filter(at -> isFree(world, at) && isFree(world, at.up()));

            if (feet.isPresent()) {
                return feet;
            }
        }

        return Optional.empty();
    }

    private static boolean isFree(ServerWorld world, BlockPos at) {
        return world.getBlockState(at).getCollisionShape(world, at).isEmpty();
    }

    /** Se a linha reta entre os dois passa por água na superfície. */
    static boolean crossesWater(ServerWorld world, BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX();
        int dz = to.getZ() - from.getZ();
        int columns = Math.max(Math.abs(dx), Math.abs(dz));
        int wet = 0;

        for (int step = 1; step < columns; step++) {
            int x = from.getX() + Math.round((float) dx * step / columns);
            int z = from.getZ() + Math.round((float) dz * step / columns);

            if (world.isChunkLoaded(x >> 4, z >> 4)
                    && !world.getFluidState(new BlockPos(x, topOf(world, x, z), z)).isEmpty() && ++wet >= WET_COLUMNS) {
                return true;
            }
        }

        return false;
    }

    private static int topOf(ServerWorld world, int x, int z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    private static boolean isDeep(ServerWorld world, BlockPos at) {
        return !world.isChunkLoaded(at) || topOf(world, at.getX(), at.getZ()) - at.getY() > DEEP;
    }

    private static Optional<DryRoute> routeTo(ServerWorld world, BlockPos from, BlockPos to) {
        long now = world.getTime();
        Held held = ROUTES.get(to);

        if (held != null && now - held.at() < KEEP && held.route().covers(from.getX(), from.getZ())) {
            return Optional.of(held.route());
        }

        int minX = Math.min(from.getX(), to.getX()) - MARGIN;
        int minZ = Math.min(from.getZ(), to.getZ()) - MARGIN;
        int width = Math.max(from.getX(), to.getX()) + MARGIN - minX + 1;
        int depth = Math.max(from.getZ(), to.getZ()) + MARGIN - minZ + 1;

        if (width > MAX_SIDE || depth > MAX_SIDE || measuredAt == now) {
            return Optional.empty();
        }

        measuredAt = now;
        ROUTES.values().removeIf(old -> now - old.at() >= KEEP);

        if (ROUTES.size() >= MAX_ROUTES) {
            ROUTES.clear();
        }

        DryRoute route = DryRoute.to(tops(world, minX, minZ, width, depth), minX, minZ, width,
                to.getX(), to.getY(), to.getZ());
        ROUTES.put(to.toImmutable(), new Held(route, now));

        return Optional.of(route);
    }

    private static int[] tops(ServerWorld world, int minX, int minZ, int width, int depth) {
        int[] tops = new int[width * depth];
        BlockPos.Mutable at = new BlockPos.Mutable();

        for (int dz = 0; dz < depth; dz++) {
            WorldChunk chunk = null;

            for (int dx = 0; dx < width; dx++) {
                int x = minX + dx;
                int z = minZ + dz;

                if (chunk == null || chunk.getPos().x != x >> 4) {
                    chunk = world.getChunkManager().getWorldChunk(x >> 4, z >> 4);
                }

                int top = chunk == null ? DryRoute.WET
                        : chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15);

                tops[dz * width + dx] = chunk == null || !chunk.getFluidState(at.set(x, top, z)).isEmpty()
                        ? DryRoute.WET : top;
            }
        }

        return tops;
    }

    static void clearAll() {
        ROUTES.clear();
        measuredAt = Long.MIN_VALUE;
    }
}
