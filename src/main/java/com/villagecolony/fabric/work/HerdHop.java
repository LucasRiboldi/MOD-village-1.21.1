package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O animal preso na corda salta — Regra 418 (opção 8C do autor; jogo 0.4.166: a ovelha ficou 17 minutos na corda, o
 * pastor alternando entre parado e andando no mesmo lugar). Rumo ao curral, cada passo com a corda esticada (mais de
 * {@value #TAUT} blocos, onde a corda do jogo começa a puxar) e o animal no mesmo bloco é uma puxada. A cada
 * {@value #PULLS} puxadas, o animal salta uns 3 blocos para cima numa diagonal sorteada. Depois de {@value #HOPS}
 * saltos sem chegar mais perto do destino, ele é posto ao lado do pastor. Cada salto e cada colocação gravam uma linha
 * {@code VC_HERD_HOP}.
 */
final class HerdHop {

    static {
        ServerMemory.register(HerdHop.class, HerdHop::clearAll);
    }

    /** A partir desta distância do pastor a corda do jogo puxa o animal ({@code Leashable.tickLeash}). */
    static final double TAUT = 6.0;

    /** Puxadas no mesmo bloco antes do salto. */
    static final int PULLS = 10;

    /** Saltos sem avançar antes de o animal ser posto ao lado do pastor. */
    static final int HOPS = 3;

    /** O impulso para cima: uns 3 blocos de salto, com a gravidade e o arrasto do jogo. */
    static final double LIFT = 0.75;

    /** O impulso de lado, na diagonal sorteada. */
    static final double SIDEWAYS = 0.25;

    /** O avanço que conta como progresso, em blocos mais perto do destino. */
    static final double PROGRESS = 2.0;

    private static final class Stuck {
        BlockPos block;
        int pulls;
        int hops;
        double distanceAtFirstHop;

        Stuck(BlockPos block) {
            this.block = block;
        }
    }

    private static final Map<UUID, Stuck> STUCK = new HashMap<>();

    private HerdHop() {
    }

    /**
     * Um passo do pastor levando o animal na corda rumo a {@code goal}.
     *
     * @return se o animal saltou ou foi posto ao lado do pastor neste passo
     */
    static boolean pull(ServerWorld world, VillagerEntity shepherd, AnimalEntity animal, BlockPos goal) {
        BlockPos at = animal.getBlockPos();
        Stuck stuck = STUCK.computeIfAbsent(animal.getUuid(), id -> new Stuck(at));
        double toGoal = Math.sqrt(at.getSquaredDistance(goal));

        if (stuck.hops > 0 && toGoal < stuck.distanceAtFirstHop - PROGRESS) {
            STUCK.remove(animal.getUuid());
            return false;
        }

        if (!at.equals(stuck.block)) {
            stuck.block = at;
            stuck.pulls = 0;
            return false;
        }

        if (shepherd.distanceTo(animal) <= TAUT || ++stuck.pulls < PULLS) {
            return false;
        }

        stuck.pulls = 0;

        if (stuck.hops >= HOPS) {
            STUCK.remove(animal.getUuid());
            placeBeside(world, shepherd, animal);
            log(shepherd, animal, at, HOPS, "PLACED");
            return true;
        }

        if (stuck.hops == 0) {
            stuck.distanceAtFirstHop = toGoal;
        }

        stuck.hops++;
        hop(world, animal);
        log(shepherd, animal, at, stuck.hops, "HOP");
        return true;
    }

    /** O salto: para cima, numa das quatro diagonais, sem dano da queda. */
    static void hop(ServerWorld world, AnimalEntity animal) {
        int diagonal = world.getRandom().nextInt(4);
        double x = (diagonal & 1) == 0 ? SIDEWAYS : -SIDEWAYS;
        double z = (diagonal & 2) == 0 ? SIDEWAYS : -SIDEWAYS;

        animal.getNavigation().stop();
        animal.setVelocity(x, LIFT, z);
        animal.velocityModified = true;
        animal.fallDistance = 0;
    }

    /** Põe o animal num lugar de pé encostado no pastor; sem nenhum livre, no lugar do pastor. */
    static void placeBeside(ServerWorld world, VillagerEntity shepherd, AnimalEntity animal) {
        BlockPos feet = shepherd.getBlockPos();
        BlockPos spot = feet;

        for (Direction side : Direction.Type.HORIZONTAL) {
            if (BuilderApproach.standable(world, feet.offset(side))) {
                spot = feet.offset(side);
                break;
            }
        }

        animal.getNavigation().stop();
        animal.setVelocity(0, 0, 0);
        animal.fallDistance = 0;
        animal.refreshPositionAndAngles(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, animal.getYaw(),
                animal.getPitch());
    }

    private static void log(VillagerEntity shepherd, AnimalEntity animal, BlockPos at, int hop, String action) {
        VillageColonyMod.LOGGER.info("VC_HERD_HOP version=1 worker={} animal={} at={} hop={} action={} rule=418",
                shepherd.getUuidAsString().substring(0, 8), animal.getUuidAsString().substring(0, 8),
                at.toShortString(), hop, action);
    }

    static void clearAll() {
        STUCK.clear();
    }
}
