package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.fabric.brain.WorkHours;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Quem está livre para uma ajuda — uma lista só: toda ajuda nova entra aqui, e o aldeão nunca fica com dois alvos ao mesmo tempo.
 * Quem já faz uma ajuda continua livre para ela mesma. O adulto sem ofício é morador, e não entra (Regra 788).
 */
final class IdleWorkers {

    /** As ajudas de quem está sem tarefa do ofício. */
    enum Help { GROVE, SNOW, PATH, ROAD_CLEARING, GROUND_PICKUP, UPKEEP, LEVELING }

    private IdleWorkers() {
    }

    /** Se ele é morador da colônia, sem ofício: nenhuma busca de trabalho conta com ele (Regra 788). */
    static boolean isResident(UUID id) {
        return VillageColonyMod.WORKERS.find(id).filter(worker -> worker.profession().isEmpty()).isPresent();
    }

    /** No expediente, com ofício, acordado, sem tarefa dele, solto, e sem outra ajuda em curso além de {@code own}. */
    static boolean isFree(ServerWorld world, VillagerEntity villager, @Nullable Help own) {
        return !isResident(villager.getUuid()) && isIdle(world, villager, own);
    }

    /** O mesmo, contando também o morador: para o passeio, que não é trabalho. */
    static boolean isIdle(ServerWorld world, VillagerEntity villager, @Nullable Help own) {
        UUID id = villager.getUuid();

        return villager.isAlive() && !villager.isSleeping()
                && VillageColonyMod.TASKS.assignedTo(id).isEmpty()
                && WorkHours.isWorkTime(world, villager)
                && (own == Help.LEVELING || !LevelingShift.isActive(world, villager))
                && !StrandedWorkers.isStranded(id) && !PenEscape.isEscaping(id) && !ShepherdHerding.isHerding(id) && !ShepherdRound.isWalking(id) && !ShepherdCull.isWalking(id) && !FarmRound.isOnRound(id)
                && (own == Help.GROVE || !IdleHelps.isHelping(id))
                && (own == Help.SNOW || !SnowShovel.isShoveling(id))
                && (own == Help.PATH || !PathPaving.isPaving(id))
                && (own == Help.ROAD_CLEARING || !BuilderPaving.isPaving(id))
                && (own == Help.GROUND_PICKUP || !GroundPickup.isHelping(id))
                && (own == Help.UPKEEP || !BuildingUpkeep.isVisiting(id));
    }

    /** O que ocupa o Zelador no expediente, para o diário dele (Regra 570); vazio fora da hora ou com ele livre. */
    static Optional<String> busyWith(ServerWorld world, VillagerEntity villager) {
        UUID id = villager.getUuid();

        if (!WorkHours.isWorkTime(world, villager) || isFree(world, villager, Help.PATH)) {
            return Optional.empty();
        }

        return Optional.of(villager.isSleeping() ? "asleep"
                : !VillageColonyMod.TASKS.assignedTo(id).isEmpty() ? "task"
                : StrandedWorkers.isStranded(id) ? "stranded"
                : PenEscape.isEscaping(id) ? "leaving_a_pen"
                : IdleHelps.isHelping(id) ? "grove"
                : SnowShovel.isShoveling(id) ? "snow"
                : BuilderPaving.isPaving(id) ? "road_clearing"
                : GroundPickup.isHelping(id) ? "ground_item"
                : BuildingUpkeep.isVisiting(id) ? "upkeep"
                : "other");
    }
}
