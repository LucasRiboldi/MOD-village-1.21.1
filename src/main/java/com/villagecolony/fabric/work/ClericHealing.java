package com.villagecolony.fabric.work;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.AmbientEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.GolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.village.VillagerProfession;

/**
 * O clérigo do jogo cura quem está perto — Regra 499. Uma vez por segundo, a até {@value #RADIUS} blocos dele, o
 * jogador ganha um coração e um ponto de fome e o golem ou animal fica com a vida cheia. Monstro não é curado, nem o que
 * o jogo classifica como golem (shulker) ou animal (hoglin).
 *
 * <p>É só a presença dele: nenhuma tarefa, caminho ou memória do aldeão muda, e a cabeça dele segue a do jogo.
 */
public final class ClericHealing {

    /** Até quantos blocos do clérigo a cura chega, em linha reta. */
    static final int RADIUS = 5;

    private static final int EVERY = 20;

    /** Um coração, ou um ponto na barra de fome. */
    private static final int PER_PASS = 2;

    private ClericHealing() {
    }

    public static void register() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getTime() % EVERY == 0) {
                pass(world);
            }
        });
    }

    private static void pass(ServerWorld world) {
        for (VillagerEntity cleric : world.getEntitiesByType(EntityType.VILLAGER, ClericHealing::isCleric)) {
            world.getEntitiesByClass(LivingEntity.class, cleric.getBoundingBox().expand(RADIUS),
                    entity -> entity.isAlive() && cleric.squaredDistanceTo(entity) <= RADIUS * RADIUS)
                    .forEach(ClericHealing::heal);
        }
    }

    private static boolean isCleric(VillagerEntity villager) {
        return villager.isAlive() && villager.getVillagerData().getProfession() == VillagerProfession.CLERIC;
    }

    private static void heal(LivingEntity entity) {
        if (entity instanceof PlayerEntity player) {
            player.heal(PER_PASS);

            if (player.getHungerManager().isNotFull()) {
                player.getHungerManager().add(PER_PASS, 0.0f);
            }
        } else if (isGolemOrAnimal(entity)) {
            entity.setHealth(entity.getMaxHealth());
        }
    }

    private static boolean isGolemOrAnimal(LivingEntity entity) {
        return !(entity instanceof Monster) && (entity instanceof GolemEntity || entity instanceof AnimalEntity
                || entity instanceof WaterCreatureEntity || entity instanceof AmbientEntity);
    }
}
