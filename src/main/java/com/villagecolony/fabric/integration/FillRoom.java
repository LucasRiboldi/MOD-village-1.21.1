package com.villagecolony.fabric.integration;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

import java.util.List;

/**
 * Ninguém é soterrado pelo aterro da colônia — Regra 488: quem está na coluna que vai subir sobe com ela; sem altura livre
 * em cima, ou com o jogador ali, a coluna espera. O vão embaixo do chão não é preenchido com alguém dentro. A coluna que
 * taparia uma porta não sobe (Regra 557).
 */
public final class FillRoom {

    private FillRoom() {
    }

    /** Se há alguém vivo entre as alturas {@code low} e {@code high}, inclusive, nesta coluna. */
    public static boolean isOccupied(ServerWorld world, int x, int low, int high, int z) {
        return !standing(world, x, low, high, z).isEmpty();
    }

    /**
     * Abre espaço para o aterro de {@code low} a {@code high}: põe em cima dele quem está na coluna.
     *
     * @return falso, sem mover ninguém, quando alguém não cabe em cima ou é o jogador, ou quando taparia uma porta
     */
    public static boolean lift(ServerWorld world, int x, int low, int high, int z) {
        if (DoorPassages.keepsClear(world, x, low, high, z)) {
            return false;
        }

        List<LivingEntity> standing = standing(world, x, low, high, z);

        for (LivingEntity entity : standing) {
            if (entity instanceof PlayerEntity || entity.hasVehicle()
                    || !world.isSpaceEmpty(entity, entity.getBoundingBox().offset(0, high + 1 - entity.getY(), 0))) {
                return false;
            }
        }

        for (LivingEntity entity : standing) {
            entity.requestTeleport(entity.getX(), high + 1, entity.getZ());
            entity.fallDistance = 0;
        }

        return true;
    }

    private static List<LivingEntity> standing(ServerWorld world, int x, int low, int high, int z) {
        return world.getEntitiesByClass(LivingEntity.class, new Box(x, low, z, x + 1, high + 1, z + 1),
                LivingEntity::isAlive);
    }
}
