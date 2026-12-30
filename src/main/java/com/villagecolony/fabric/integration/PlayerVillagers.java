package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.worker.model.Worker;
import net.minecraft.entity.passive.VillagerEntity;

/**
 * O aldeão que o jogador já tomou para si — Regra 810, DEC-107: o que ganhou nome dele e o que já fez troca com ele. A
 * colônia não o adota, não o conta como morador e solta o que ainda não tinha ofício. Quem já trabalha para a vila
 * continua: dar nome a um trabalhador não o demite. O aldeão preso num cercado do jogador é visto por
 * {@code PlayerPen}.
 */
public final class PlayerVillagers {

    private PlayerVillagers() {
    }

    /** Se o aldeão é do jogador e não trabalha para a colônia. */
    static boolean isOutside(VillagerEntity villager) {
        return hasPlayerMark(villager) && !hasTrade(villager);
    }

    /** Se o aldeão tem ofício da colônia. */
    static boolean hasTrade(VillagerEntity villager) {
        return VillageColonyMod.WORKERS.find(villager.getUuid()).filter(Worker::hasProfession).isPresent();
    }

    private static boolean hasPlayerMark(VillagerEntity villager) {
        return villager.getExperience() > 0
                || (villager.getCustomName() != null && !WorkerNameplate.isColonyLabel(villager.getCustomName()));
    }
}
