package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.ActiveArea;
import com.villagecolony.fabric.integration.ColonyChests;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A visita de abate — Regra 677. No expediente, o pastor livre anda até o curral que tem mais adultos acima da reserva
 * e abate a sobra ({@link FlockHarvest}, Regra 676) antes de buscar outro animal. Um pastor por curral; o curral que ele
 * não alcança em {@link #PATIENCE} tiques fica {@link #REST} tiques sem visita.
 */
final class ShepherdCull {

    static {
        ServerMemory.register(ShepherdCull.class, ShepherdCull::clearAll);
    }

    /** Um minuto para chegar e abater, o dobro do prazo da ronda: o rebanho anda dentro do curral. */
    static final long PATIENCE = 1_200;

    /** Dois minutos e meio antes de tentar de novo o curral que ele não alcançou. */
    static final long REST = 3_000;

    private record Visit(Colony colony, BlockPos gate, long since) {
    }

    private static final Map<UUID, Visit> VISITS = new HashMap<>();

    /** Porteira → quando o curral pode ser tentado de novo. */
    private static final Map<BlockPos, Long> RESTING = new HashMap<>();

    private ShepherdCull() {
    }

    static boolean isWalking(UUID shepherd) {
        return VISITS.containsKey(shepherd);
    }

    /**
     * Manda o pastor livre ao curral com mais sobra.
     *
     * @return se há sobra a abater e ele foi
     */
    static boolean start(ServerWorld world, Colony colony, VillagerEntity shepherd) {
        long now = world.getTime();
        RESTING.values().removeIf(until -> until <= now);

        for (FlockHarvest.Surplus surplus : FlockHarvest.surplusOf(PenFlock.read(world, colony), Map.of())) {
            BlockPos gate = surplus.stock().pen().gate();

            if (RESTING.containsKey(gate) || VISITS.values().stream().anyMatch(visit -> visit.gate.equals(gate))
                    || !ActiveArea.covers(world, surplus.stock().pen().outside()) // Regra 567
                    || victim(world, shepherd, surplus).isEmpty()) {
                continue;
            }

            VISITS.put(shepherd.getUuid(), new Visit(colony, gate, now));
            VillageColonyMod.LOGGER.info("VC_CULL version=1 colony={} worker={} gate={} species={} surplus={} event=START",
                    colony.id().toString().substring(0, 8), shepherd.getUuid().toString().substring(0, 8),
                    gate.toShortString(), surplus.species().getUntranslatedName(), surplus.count());
            return true;
        }

        return false;
    }

    /** Um passo de cada visita, a cada cinco tiques. */
    static void tick(ServerWorld world) {
        if (VISITS.isEmpty() || world.getTime() % 5 != 0) {
            return;
        }

        VISITS.entrySet().removeIf(entry -> {
            boolean over = !step(world, entry.getKey(), entry.getValue());

            if (over) {
                WorkTargets.clear(entry.getKey());
            }

            return over;
        });
    }

    /** Anda até o animal mais perto da espécie que mais sobra e abate o que alcança; falso quando a visita acaba. */
    private static boolean step(ServerWorld world, UUID shepherdId, Visit visit) {
        if (!(world.getEntity(shepherdId) instanceof VillagerEntity shepherd) || !shepherd.isAlive()
                || !WorkHours.isWorkTime(world, shepherd)) {
            return false;
        }

        PenFlock flock = PenFlock.read(world, visit.colony);
        Optional<AnimalEntity> next = FlockHarvest.surplusOf(flock, Map.of()).stream()
                .filter(surplus -> surplus.stock().pen().gate().equals(visit.gate))
                .flatMap(surplus -> victim(world, shepherd, surplus).stream()).findFirst();

        if (next.isEmpty()) {
            return false;
        }

        if (shepherd.squaredDistanceTo(next.get()) <= ShepherdFlock.ACTION_REACH_SQUARED) {
            List<ColonyPos> chests = ColonyChests.nearestFirst(world, visit.colony.id(), visit.colony.center());
            FlockHarvest.step(world, visit.colony, flock, chests, Map.of());
            return true; // o próximo passo vê se ainda há sobra fora do alcance
        }

        if (world.getTime() - visit.since > PATIENCE) {
            RESTING.put(visit.gate, world.getTime() + REST);
            VillageColonyMod.LOGGER.info("VC_CULL version=1 colony={} worker={} gate={} at={} event=GAVE_UP",
                    visit.colony.id().toString().substring(0, 8), shepherdId.toString().substring(0, 8),
                    visit.gate.toShortString(), shepherd.getBlockPos().toShortString());
            return false;
        }

        ShepherdLead.walkTo(world, shepherd, next.get().getBlockPos(), 2);
        return true;
    }

    private static Optional<AnimalEntity> victim(ServerWorld world, VillagerEntity shepherd, FlockHarvest.Surplus surplus) {
        return surplus.stock().adults(surplus.species()).stream()
                .filter(animal -> FlockHarvest.canButcher(world, animal))
                .min(Comparator.comparingDouble(shepherd::squaredDistanceTo));
    }

    static void clearAll() {
        VISITS.clear();
        RESTING.clear();
    }
}
