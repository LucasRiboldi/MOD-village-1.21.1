package com.villagecolony.fabric.work;

import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Escolha e espera das ovelhas na tarefa de tosquia (Regras 150 e 736). */
final class ShepherdShearingTargets {

    /** Tiques antes de considerar a mesma ovelha de novo. */
    static final int WAIT = 600;

    private static final int SEARCH_INTERVAL = 100;

    private final Map<UUID, Long> pausedUntil = new HashMap<>();

    private long searchAfter;

    private boolean allLost;

    void pause(long now, SheepEntity sheep) {
        pausedUntil.put(sheep.getUuid(), now + WAIT);
    }

    boolean shouldSearch(long now) {
        return now >= searchAfter;
    }

    /** Se nenhuma ovelha com lã da última procura tinha volta à vila: para a tosquia, é como não haver nenhuma. */
    boolean areAllLost() {
        return allLost;
    }

    /** A ovelha mais perto de onde se volta a pé (Regra 736); vazio quando não há, ou quando as outras esperam. */
    SheepEntity nearest(ServerWorld world, VillagerEntity villager, List<SheepEntity> flock) {
        List<SheepEntity> left = new ArrayList<>(flock);
        allLost = false;

        while (!left.isEmpty()) {
            SheepEntity sheep = choose(world, villager, left);

            // Do curral se sai pelo portão ou pelo salto (Regra 452), com cerca em volta ou não.
            if (sheep == null || ShepherdFlock.isPenned(world, sheep) || WayBack.exists(world, villager, PenFeet.of(sheep))) {
                return sheep;
            }

            left.remove(sheep);
        }

        allLost = true;
        return null;
    }

    private SheepEntity choose(ServerWorld world, VillagerEntity villager, List<SheepEntity> flock) {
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
