package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Escolha e espera das ovelhas na tarefa de tosquia (Regras 150, 736 e 769). */
final class ShepherdShearingTargets {

    /** Tiques antes de considerar a mesma ovelha de novo. */
    static final int WAIT = 600;

    /** Quantas vezes a mesma ovelha é largada no mesmo lugar antes da espera longa (Regra 769). */
    static final int TIMES = 3;

    /** Um dia de jogo, para a ovelha largada {@link #TIMES} vezes. */
    static final long LONG_WAIT = 24_000;

    /** Quantos blocos ela anda para contar como noutro lugar. */
    static final int MOVED = 8;

    private static final int SEARCH_INTERVAL = 100;

    private record Missed(BlockPos at, int times, long until) {

        boolean isStillThere(SheepEntity sheep) {
            return at.getSquaredDistance(sheep.getBlockPos()) <= (double) MOVED * MOVED;
        }
    }

    /** Ovelha → onde e quantas vezes foi largada; a tarefa que recomeça não esquece. */
    private static final Map<UUID, Missed> MISSED = new HashMap<>();

    static {
        ServerMemory.register(ShepherdShearingTargets.class, ShepherdShearingTargets::clearAll);
    }

    private final Map<UUID, Long> pausedUntil = new HashMap<>();

    private long searchAfter;

    private boolean allLost;

    /**
     * Larga esta ovelha por agora; devolve por quantos tiques. Largada {@link #TIMES} vezes no mesmo lugar, ela espera um
     * dia, em qualquer tarefa de tosquia (Regra 769).
     */
    long pause(long now, SheepEntity sheep) {
        UUID id = sheep.getUuid();
        Missed known = MISSED.get(id);
        int times = known != null && known.isStillThere(sheep) ? known.times() + 1 : 1;
        long wait = times >= TIMES ? LONG_WAIT : WAIT;

        MISSED.put(id, new Missed(sheep.getBlockPos().toImmutable(), times, now + wait));
        pausedUntil.put(id, now + WAIT);

        return wait;
    }

    /** Ela foi tosquiada: o lugar dela tem caminho. */
    static void sheared(SheepEntity sheep) {
        MISSED.remove(sheep.getUuid());
    }

    /** Se ela está na espera longa; a que andou para outro lugar, ou já esperou, volta a contar do zero. */
    private static boolean isOutOfReach(long now, SheepEntity sheep) {
        Missed known = MISSED.get(sheep.getUuid());

        if (known == null || known.times() < TIMES) {
            return false;
        }
        if (now < known.until() && known.isStillThere(sheep)) {
            return true;
        }

        MISSED.remove(sheep.getUuid());
        return false;
    }

    static void clearAll() {
        MISSED.clear();
    }

    boolean shouldSearch(long now) {
        return now >= searchAfter;
    }

    /**
     * Se nenhuma ovelha com lã da última procura servia, sem volta à vila ou na espera longa: para a tosquia, é como não
     * haver nenhuma.
     */
    boolean areAllLost() {
        return allLost;
    }

    /** A ovelha mais perto de onde se volta a pé (Regra 736); vazio quando não há, ou quando as outras esperam. */
    SheepEntity nearest(ServerWorld world, VillagerEntity villager, List<SheepEntity> flock) {
        List<SheepEntity> left = new ArrayList<>(flock);
        left.removeIf(sheep -> isOutOfReach(world.getTime(), sheep));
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
