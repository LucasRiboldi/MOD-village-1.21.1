package com.villagecolony.fabric.integration;

import com.villagecolony.core.colony.service.VillageDetector;
import com.villagecolony.core.resource.model.ColonyResources;
import com.villagecolony.core.resource.model.ResourceTally;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.server.world.ServerWorld;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A contagem dos baús de uma colônia, feita aos poucos — Regra 705.
 *
 * <p>Cada baú é lido no máximo uma vez por minuto, e todos cabem nesse minuto: a fatia de cada ciclo cresce com o número de
 * baús. O que se sabe de cada baú vale até a leitura seguinte dele. O baú que entra é lido antes dos outros, o que sai deixa
 * de contar, e nada disso recomeça a contagem.
 *
 * <p>Não é estoque virtual: é o que foi visto em cada baú, nunca vai ao disco, e a retirada confere o item no mundo. Só na
 * primeira volta de uma colônia a conta sai parcial.
 */
public final class ColonyChestSurvey {

    /** A menor fatia de um ciclo, em baús. */
    public static final int CHESTS_PER_CYCLE = 8;

    /** Por quanto tempo a leitura de um baú vale. */
    public static final int SURVEY_INTERVAL_TICKS = 1_200;

    /** Em quantos ciclos a contagem fecha: os de um intervalo. */
    private static final int CYCLES = SURVEY_INTERVAL_TICKS / VillageDetector.CYCLE_TICKS;

    private static final Map<UUID, Count> COUNTS = new HashMap<>();

    static {
        ServerMemory.register(ColonyChestSurvey.class, ColonyChestSurvey::clearAll);
    }

    private ColonyChestSurvey() {
    }

    /** O que se viu num baú, e quando; {@code reached} é falso no baú de pedaço de mundo descarregado. */
    private record Reading(ResourceTally resources, Map<ResourceGroup, Integer> freeSpace, boolean reached, long at) {
    }

    private record Count(List<ResourceGroup> groups, Map<ColonyPos, Reading> readings) {
    }

    /** Lê a fatia deste ciclo e devolve a conta. */
    public static ChestInventoryReader.ChestSurvey advance(
            ServerWorld world, UUID colonyId, List<ColonyPos> chests, ResourceGroup... capacityGroups) {

        return advance(world, colonyId, chests, Set.of(), capacityGroups);
    }

    /** O mesmo; na primeira volta, os baús compartilhados são lidos antes dos reservados a profissões. */
    public static ChestInventoryReader.ChestSurvey advance(
            ServerWorld world,
            UUID colonyId,
            List<ColonyPos> chests,
            Set<ColonyPos> professionChests,
            ResourceGroup... capacityGroups) {

        ProfessionChestOverflow.relieve(world, colonyId, chests, professionChests);

        List<ColonyPos> known = chests.stream()
                .sorted(Comparator.comparing(professionChests::contains))
                .toList();
        List<ResourceGroup> groups = List.of(capacityGroups);
        Count count = COUNTS.get(colonyId);

        if (count == null || !count.groups().equals(groups)) {
            count = new Count(groups, new HashMap<>());
            COUNTS.put(colonyId, count);
        }

        Map<ColonyPos, Reading> readings = count.readings();
        long now = world.getTime();

        readings.keySet().retainAll(new HashSet<>(known));
        known.stream()
                .filter(chest -> readAt(readings.get(chest)) <= now - SURVEY_INTERVAL_TICKS)
                .sorted(Comparator.comparingLong(chest -> readAt(readings.get(chest))))
                .limit(Math.max(CHESTS_PER_CYCLE, Math.ceilDiv(known.size(), CYCLES)))
                .toList()
                .forEach(chest -> readings.put(chest, read(world, chest, now, capacityGroups)));

        return sum(known, readings, groups);
    }

    /** Quando o baú foi lido; o que nunca foi vem antes de todos. */
    private static long readAt(@Nullable Reading reading) {
        return reading == null ? Long.MIN_VALUE : reading.at();
    }

    private static Reading read(ServerWorld world, ColonyPos chest, long now, ResourceGroup... groups) {
        ChestInventoryReader.ChestSurvey seen = ChestInventoryReader.survey(world, List.of(chest), groups);

        return new Reading(seen.resources().byChest().getOrDefault(chest, ResourceTally.empty()), seen.freeSpaceByGroup(),
                seen.chestsUnreachable() == 0, now);
    }

    private static ChestInventoryReader.ChestSurvey sum(
            List<ColonyPos> known, Map<ColonyPos, Reading> readings, List<ResourceGroup> groups) {
        Map<ColonyPos, ResourceTally> byChest = new LinkedHashMap<>();
        Map<ResourceGroup, Integer> freeSpace = new EnumMap<>(ResourceGroup.class);
        int unreachable = 0;

        groups.forEach(group -> freeSpace.put(group, 0));

        for (ColonyPos chest : known) {
            Reading reading = readings.get(chest);

            if (reading != null && reading.reached()) {
                byChest.put(chest, reading.resources());
                reading.freeSpace().forEach((group, room) -> freeSpace.merge(group, room, Integer::sum));
            } else if (reading != null) {
                unreachable++;
            }
        }

        return new ChestInventoryReader.ChestSurvey(ColonyResources.of(byChest), freeSpace, byChest.size(), unreachable,
                known.size() - byChest.size() - unreachable);
    }

    /** Esquece a contagem de uma colônia que saiu ou mudou de estado. */
    public static void forget(UUID colonyId) {
        COUNTS.remove(colonyId);
    }

    /** Esquece as contagens ao parar o servidor. */
    public static void clearAll() {
        COUNTS.clear();
    }
}
