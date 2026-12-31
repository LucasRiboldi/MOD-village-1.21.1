package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.FoxEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.PolarBearEntity;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.Comparator;
import java.util.Optional;

/**
 * O golem da vila caça raposa, lobo e urso — Regra 831. No jogo o golem só ataca monstro, e estes três matam o rebanho.
 * O alvo é dado de fora, sem mexer nos objetivos dele: quem o persegue e bate é o combate do próprio jogo. O bicho de alguém
 * (domado, com nome, na corda ou montado) e o filhote ficam em paz.
 */
final class GolemGuard {

    /** De quanto em quanto tempo o golem olha em volta. */
    static final int LOOK_EVERY = 20;

    /** Até onde ele vê o bicho, a mesma distância em que o golem do jogo vê monstro. */
    static final int REACH = 16;

    /** Longe assim da área da vila ele larga a caça e volta. */
    private static final int LEASH = 16;

    private GolemGuard() {
    }

    static void watch(ServerWorld world, IronGolemEntity golem) {
        if (golem.age % LOOK_EVERY == 0) {
            look(world, golem);
        }
    }

    /** Dá o alvo ao golem que não tem nenhum, e tira o que saiu da área da vila. */
    static void look(ServerWorld world, IronGolemEntity golem) {
        LivingEntity target = golem.getTarget();

        if (target != null) {
            if (isPrey(target) && !mayHunt(golem, target)) {
                golem.setTarget(null);
            }

            return;
        }

        Optional<MobEntity> prey = world.getEntitiesByClass(MobEntity.class, golem.getBoundingBox().expand(REACH, REACH / 2.0, REACH),
                        mob -> isPrey(mob) && mayHunt(golem, mob) && golem.canSee(mob)).stream()
                .min(Comparator.comparingDouble(golem::squaredDistanceTo));

        prey.ifPresent(mob -> {
            golem.setTarget(mob);
            VillageColonyMod.LOGGER.debug("Golem {} hunts {} at {}", golem.getUuid(), mob.getType(), mob.getBlockPos().toShortString());
        });
    }

    /** Raposa, lobo ou urso adulto que não é de ninguém. */
    static boolean isPrey(LivingEntity mob) {
        if (!(mob instanceof AnimalEntity animal) || animal.isBaby() || !animal.isAlive() || animal.hasCustomName()
                || animal.isLeashed() || animal.hasVehicle()) {
            return false;
        }

        return animal instanceof FoxEntity || animal instanceof PolarBearEntity
                || (animal instanceof WolfEntity wolf && !wolf.isTamed());
    }

    private static boolean mayHunt(IronGolemEntity golem, LivingEntity mob) {
        return mob.isAlive() && golem.squaredDistanceTo(mob) <= 4.0 * REACH * REACH
                && VillageColonyMod.COLONIES.all().stream().anyMatch(colony -> isNear(colony, mob));
    }

    private static boolean isNear(Colony colony, LivingEntity mob) {
        return PenGolems.boxOf(colony).expand(LEASH).contains(mob.getPos());
    }
}
