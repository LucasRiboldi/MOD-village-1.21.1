package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.math.BlockBox;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * A altura da rua de cada casa da vila gerada, lida do molde dela — ADR-112, Regra 797. É a mesma conta no nascimento do
 * mundo ({@link VillagePieces}) e no plano de alturas do Zelador: o que está em cima do chão (abóbora, estante, neve, folha)
 * não muda a altura da casa.
 */
public final class PieceLevels {

    /** As ruas de cada vila gerada: a peça pronta não muda de lugar, e ler o molde é caro. */
    private static final Map<StructureStart, Map<BlockBox, Integer>> STREETS =
            Collections.synchronizedMap(new WeakHashMap<>());

    static {
        ServerMemory.register(PieceLevels.class, STREETS::clear);
    }

    private PieceLevels() {
    }

    /**
     * A altura da rua de uma peça de piso {@code floor}: a da entrada mais baixa. Com degrau na porta, a rua fica um abaixo do
     * piso, com a entrada (Regra 313); mais do que isso é porão.
     *
     * @param doors as entradas da peça ({@link DoorFronts#of})
     */
    static int streetOf(int floor, Map<Long, Integer> doors) {
        return Math.max(floor - 1, doors.values().stream().mapToInt(Integer::intValue).min().orElse(floor));
    }

    /** A altura da rua de cada casa da vila gerada que alcança esta coluna, pela caixa da peça; chunk carregado. */
    public static Map<BlockBox, Integer> streetsAt(ServerWorld world, int x, int z) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return Map.of();
        }

        List<StructureStart> villages = GeneratedVillages.villagesReaching(world, x >> 4, z >> 4);
        Map<BlockBox, Integer> streets = new HashMap<>();

        for (StructureStart village : villages) {
            streets.putAll(STREETS.computeIfAbsent(village, start -> streetsOf(world, start)));
        }

        return streets;
    }

    private static Map<BlockBox, Integer> streetsOf(ServerWorld world, StructureStart start) {
        Map<BlockBox, Integer> streets = new HashMap<>();

        for (StructurePiece piece : start.getChildren()) {
            if (piece instanceof PoolStructurePiece pool
                    && pool.getPoolElement().getProjection() == StructurePool.Projection.RIGID) {
                Map<Long, Integer> doors = DoorFronts.of(pool, world.getStructureTemplateManager(), world.getRegistryManager());

                if (!doors.isEmpty()) {
                    streets.put(piece.getBoundingBox(), streetOf(GeneratedVillages.floorOf(pool), doors));
                }
            }
        }

        return Map.copyOf(streets);
    }
}
