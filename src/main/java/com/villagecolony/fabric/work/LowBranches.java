package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.fabric.integration.RoadIndex;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * A folha natural baixa em cima da rua — Regra 801. O caminho do jogo não atravessa folha, e quem passa por baixo para e a corta;
 * o lenhador sem tarefa a poda antes. A folha posta à mão e a de obra ficam ({@link LeafPassage#isCuttable}).
 */
final class LowBranches {

    /** Até quantos blocos acima do chão da rua a folha atrapalha: os pés, a cabeça e o pulo de um degrau. */
    static final int HEAD = 3;

    /** Até quantos blocos dali ele poda de uma vez, sem andar. */
    static final int REACH = 4;

    private LowBranches() {
    }

    /** O chão da coluna de rua com folha baixa mais perto do lenhador. */
    static Optional<BlockPos> nearest(ServerWorld world, Colony colony, VillagerEntity lumberjack) {
        return streets(world, colony).stream().filter(ground -> !over(world, ground).isEmpty())
                .min(Comparator.comparingDouble(ground -> ground.getSquaredDistance(lumberjack.getBlockPos())));
    }

    /** O lenhador ao lado poda as folhas baixas da rua à volta deste chão; devolve quantas. */
    static int prune(ServerWorld world, Colony colony, VillagerEntity lumberjack, BlockPos at) {
        int pruned = 0;

        for (BlockPos ground : streets(world, colony)) {
            if (!ground.isWithinDistance(at, REACH)) {
                continue;
            }

            for (BlockPos leaf : over(world, ground)) {
                world.breakBlock(leaf, true, lumberjack);
                pruned++;
            }
        }

        if (pruned > 0) {
            ActionJournal.action(lumberjack.getUuid(), "PRUNED", "leaves", pruned, at, "low branches over the street");
        }

        return pruned;
    }

    private static List<BlockPos> over(ServerWorld world, BlockPos ground) {
        List<BlockPos> leaves = new ArrayList<>();

        for (int up = 1; up <= HEAD; up++) {
            if (LeafPassage.isCuttable(world, ground.up(up))) {
                leaves.add(ground.up(up));
            }
        }

        return leaves;
    }

    /** O chão de cada coluna de rua da vila, nos pedaços carregados. */
    private static List<BlockPos> streets(ServerWorld world, Colony colony) {
        List<BlockPos> streets = new ArrayList<>();

        for (long column : RoadIndex.roadsOf(colony.id()).map(ColonyRoads::columns).orElse(List.of())) {
            int x = ColonyRoads.xOf(column);
            int z = ColonyRoads.zOf(column);

            if (world.isChunkLoaded(x >> 4, z >> 4)) {
                streets.add(new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z));
            }
        }

        return streets;
    }
}
