package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChildBedSearch;
import com.villagecolony.fabric.integration.VillagerScanner;
import com.villagecolony.fabric.world.ColonyDay;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A cama do filho em qualquer lugar da vila — Regra 696, ADR-097. O jogo só procura cama livre a até 48 blocos do casal, e
 * o casal namora em volta do sino: a vila espalhada parava de crescer com camas livres mais longe. Quando a busca do jogo
 * não acha, vale a cama livre da vila mais perto do casal, a que se chega a pé da vila. Cama de bunker não conta.
 *
 * <p>A vila só tem mais um filho com cama sobrando para todos os moradores, crianças incluídas, e no máximo
 * {@value #A_DAY} por dia — Regra 832, ADR-115.
 */
public final class ChildBeds {

    static {
        ServerMemory.register(ChildBeds.class, ChildBeds::clearAll);
    }

    /** Mais longe que isto do casal o aldeão do jogo larga a cama no caminho para ela. */
    static final int FARTHEST = 150;

    /** Por quanto tempo o que se alcança a pé fica medido: o casal tenta de novo a cada poucos segundos. */
    static final long KEEP = 2_400;

    /** Quantos filhos a vila tem por dia (Regra 832). */
    static final int A_DAY = 2;

    /** Quanto espera quem não pôde ter filho agora: o namoro do jogo gasta a comida do casal mesmo sem o filho nascer. */
    static final int WAIT = 6_000;

    /** Os nascimentos do dia de cada colônia. */
    private record Births(long day, int count) {
    }

    private static final Map<UUID, Births> BIRTHS = new HashMap<>();

    private record Reach(Set<BlockPos> cells, long at) {
    }

    private static final Map<UUID, Reach> REACHES = new HashMap<>();

    private ChildBeds() {
    }

    public static void register() {
        ChildBedSearch.answerWith(ChildBeds::bedFor);
    }

    /** A cama que o jogo achou, ou a livre em outro lugar da vila; vazio enquanto a vila não pode ter mais um (Regra 832). */
    static Optional<BlockPos> bedFor(ServerWorld world, VillagerEntity parent, Optional<BlockPos> near) {
        Optional<Colony> colony = colonyOf(parent);

        if (colony.isEmpty()) {
            return near;
        }

        long day = ColonyDay.of(world);
        Births births = BIRTHS.getOrDefault(colony.get().id(), new Births(day, 0));
        int today = births.day() == day ? births.count() : 0;
        int people = VillagerScanner.livingPopulation(world, colony.get());

        if (!mayBeBorn(people, colony.get().observedBeds(), today)) {
            near.ifPresent(world.getPointOfInterestStorage()::releaseTicket);
            parent.setBreedingAge(WAIT);
            VillageColonyMod.LOGGER.info("VC_CHILD_WAIT colony={} people={} beds={} today={} rule=832",
                    colony.get().id().toString().substring(0, 8), people, colony.get().observedBeds(), today);
            return Optional.empty();
        }

        Optional<BlockPos> bed = near.isPresent() ? near : farther(world, parent);
        bed.ifPresent(at -> BIRTHS.put(colony.get().id(), new Births(day, today + 1)));

        return bed;
    }

    /** Se cabe mais um: cama para todos e para ele, e menos de {@value #A_DAY} nascidos hoje. */
    static boolean mayBeBorn(int people, int beds, int today) {
        return people < beds && today < A_DAY;
    }

    private static Optional<Colony> colonyOf(VillagerEntity parent) {
        return VillageColonyMod.WORKERS.find(parent.getUuid())
                .flatMap(worker -> VillageColonyMod.COLONIES.find(worker.colonyId()));
    }

    /** A cama livre da vila para o filho deste morador, já reservada como a busca do jogo a reserva. */
    static Optional<BlockPos> farther(ServerWorld world, VillagerEntity parent) {
        Optional<Colony> colony = colonyOf(parent);

        if (colony.isEmpty() || colony.get().bounds().isEmpty()) {
            return Optional.empty();
        }

        BlockPos here = parent.getBlockPos();
        List<BlockPos> free = BedChoice.freeBeds(world, colony.get().bounds().get()).stream()
                .map(MinecraftTypeAdapter::toBlockPos)
                .filter(bed -> bed.isWithinDistance(here, FARTHEST))
                .sorted(Comparator.comparingDouble(bed -> bed.getSquaredDistance(here))).toList();

        if (free.isEmpty()) {
            return Optional.empty();
        }

        Set<BlockPos> cells = reachOf(world, colony.get());
        Optional<BlockPos> bed = free.stream()
                .filter(at -> cells.isEmpty() || ReachMap.reaches(cells, at, 2)).findFirst()
                .flatMap(at -> world.getPointOfInterestStorage().getPosition(
                        type -> type.matchesKey(PointOfInterestTypes.HOME), (type, pos) -> pos.equals(at), at, 1));

        bed.ifPresent(at -> VillageColonyMod.LOGGER.info("VC_CHILD_BED colony={} parent={} bed={} distance={} free={} rule=696",
                colony.get().id().toString().substring(0, 8), parent.getUuid().toString().substring(0, 8), at.toShortString(),
                (int) Math.sqrt(at.getSquaredDistance(here)), free.size()));

        return bed;
    }

    private static Set<BlockPos> reachOf(ServerWorld world, Colony colony) {
        long now = world.getTime();
        Reach known = REACHES.get(colony.id());

        if (known == null || now - known.at() >= KEEP || now < known.at()) {
            known = new Reach(ReachMap.reachableCells(world, colony), now);
            REACHES.put(colony.id(), known);
        }

        return known.cells();
    }

    static void clearAll() {
        REACHES.clear();
        BIRTHS.clear();
    }
}
