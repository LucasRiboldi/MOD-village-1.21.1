package com.villagecolony.fabric.work;

import com.villagecolony.fabric.brain.WorkRest;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.LeashKnotEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Optional;
import java.util.UUID;

/** Como o pastor anda com o animal na corda até um curral longe — Regra 196. */
final class ShepherdLead {

    /** A corda arrebenta aos 10 blocos e só puxa de 6 em diante: a esta distância ele volta para o animal. */
    private static final int SLACK = 9;
    private static final double PEN_LEASH_LENGTH = 2.0;

    private ShepherdLead() {
    }

    /** Longe, por pernas: a navegação não traça o caminho inteiro de uma vez. */
    static void walkTo(ServerWorld world, VillagerEntity shepherd, BlockPos goal, int arrival) {
        walkTo(world, shepherd, goal, arrival, false);
    }

    /** Usa a navegação externa durante a condução (ADR-004). */
    static void leadTo(ServerWorld world, VillagerEntity shepherd, BlockPos goal, int arrival) {
        walkTo(world, shepherd, goal, arrival, true);
    }

    private static void walkTo(ServerWorld world, VillagerEntity shepherd, BlockPos goal,
            int arrival, boolean leadingAnimal) {
        Optional<BlockPos> leg = WalkLegs.towards(world, shepherd.getBlockPos(), goal);
        BlockPos destination = leg.orElse(goal);
        int tolerance = leg.isPresent() ? 2 : arrival;

        if (leadingAnimal) {
            if (!WorkTargets.isLeadingAnimal(shepherd.getUuid())) {
                // A navegação Vanilla pode reutilizar o caminho feito antes de prender a guia (ADR-004).
                WorkRest.release(shepherd);
            }
            WorkTargets.setLeadingAnimal(shepherd.getUuid(), destination, tolerance);
        } else {
            WorkTargets.set(shepherd.getUuid(), destination, tolerance);
        }
    }

    static boolean reachedOutsideAnimal(ServerWorld world, VillagerEntity shepherd, AnimalEntity animal) {
        int reach = ShepherdHerding.REACH;
        if (shepherd.squaredDistanceTo(animal) > reach * reach) {
            return false;
        }
        if (HerdCandidates.sheltersAnimal(world, shepherd.getBlockPos())) {
            WorkTargets.set(shepherd.getUuid(), animal.getBlockPos(), 0);
            return false;
        }
        return true;
    }

    static void takeLeash(VillagerEntity shepherd, AnimalEntity animal) {
        WorkTargets.clear(shepherd.getUuid());
        WorkRest.release(shepherd);
        animal.attachLeash(shepherd, true);
    }

    /** Uma coleta antiga não toma a corda de outro pastor ou jogador (Regra 299). */
    static boolean heldByAnother(AnimalEntity animal, UUID shepherdId) {
        Entity holder = animal.getLeashHolder();
        return holder != null && !(holder instanceof LeashKnotEntity) && !holder.getUuid().equals(shepherdId);
    }

    /** Guia o animal até a célula externa pela navegação dele, ainda na corda (Regra 299). */
    static void alignAtGate(AnimalEntity animal, BlockPos outside) {
        var navigation = animal.getNavigation();
        if (!navigation.isIdle() && outside.equals(navigation.getTargetPos())) {
            return;
        }

        var path = navigation.findPathTo(outside, 0);
        if (path != null && path.reachesTarget()) {
            navigation.startMovingAlong(path, 1.0);
        }
    }

    static boolean isTooFar(VillagerEntity shepherd, AnimalEntity animal) {
        return shepherd.squaredDistanceTo(animal) > SLACK * SLACK;
    }

    /** Regra 479: perto da porteira, a guia fica esticada a partir de dois blocos. */
    static void shortenLeash(VillagerEntity shepherd, AnimalEntity animal) {
        if (animal.getLeashHolder() != shepherd) return;

        Vec3d offset = shepherd.getPos().subtract(animal.getPos());
        double distance = offset.length();
        if (distance <= PEN_LEASH_LENGTH) return;

        Vec3d direction = offset.multiply(1.0 / distance);
        double outward = Math.max(0.0, -animal.getVelocity().dotProduct(direction));
        double tension = Math.min(0.4, (distance - PEN_LEASH_LENGTH) * 0.2);
        animal.addVelocity(direction.multiply(outward + tension));
    }

    /** O nó que ficou sem nenhum animal sai da cerca. */
    static void removeIfEmpty(ServerWorld world, LeashKnotEntity knot) {
        if (world.getEntitiesByClass(AnimalEntity.class, knot.getBoundingBox().expand(SLACK * 2),
                animal -> animal.getLeashHolder() == knot).isEmpty()) {
            knot.discard();
        }
    }
}
