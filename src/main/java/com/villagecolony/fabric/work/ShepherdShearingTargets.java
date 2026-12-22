package com.villagecolony.fabric.work;

import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Escolha e espera das ovelhas na tarefa de tosquia (Regra 150). */
final class ShepherdShearingTargets {

    /** Tiques antes de considerar a mesma ovelha de novo. */
    static final int WAIT = 600;

    private static final int SEARCH_INTERVAL = 100;

    private final Map<UUID, Long> pausedUntil = new HashMap<>();

    private long searchAfter;

    void pause(long now, SheepEntity sheep) {
        pausedUntil.put(sheep.getUuid(), now + WAIT);
    }

    boolean shouldSearch(long now) {
        return now >= searchAfter;
    }

    SheepEntity nearest(ServerWorld world, VillagerEntity villager, List<SheepEntity> flock) {
        long now = world.getTime();
        pausedUntil.values().removeIf(until -> until <= now);
        Comparator<SheepEntity> byDistance = Comparator.comparingDouble(
                sheep -> sheep.getBlockPos().getSquaredDistance(villager.getBlockPos()));
        if (pausedUntil.isEmpty()) {
            return flock.stream().min(byDistance).orElseThrow();
        }

        SheepEntity alternative = flock.stream()
                .filter(sheep -> !pausedUntil.containsKey(sheep.getUuid()))
                .sorted(byDistance)
                .filter(sheep -> canReach(villager, sheep))
                .findFirst()
                .orElse(null);
        if (alternative == null) {
            // Ainda há lã. Segure a tarefa e dê tempo para o rebanho ou a passagem mudar.
            searchAfter = now + SEARCH_INTERVAL;
        }
        return alternative;
    }

    private static boolean canReach(VillagerEntity villager, SheepEntity sheep) {
        if (ShepherdWork.isWithinReach(villager, sheep)) {
            return true;
        }
        Path path = villager.getNavigation().findPathTo(sheep.getBlockPos(), 0);
        return path != null && path.reachesTarget();
    }
}
