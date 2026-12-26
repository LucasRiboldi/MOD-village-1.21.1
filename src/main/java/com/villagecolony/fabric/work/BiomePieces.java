package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.coordination.AdvanceStock;
import com.villagecolony.core.coordination.TickSlices;
import com.villagecolony.core.type.Production;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import com.villagecolony.fabric.integration.VillageStructures;
import net.minecraft.block.Block;
import net.minecraft.server.world.ServerWorld;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * As peças que as casas do bioma da vila usam — ADR-039 item 4: o adiantamento
 * de carpinteiro, pedreiro e fundidor segue as plantas da vila (pinheiro na
 * taiga, acácia na savana, arenito no deserto), das mais usadas para as menos.
 * Sem planta lida, cada fila fica com a lista fixa de antes. As plantas são lidas uma por pedaço ({@link TickSlices}, Regra 739).
 */
public final class BiomePieces {

    static {
        ServerMemory.register(BiomePieces.class, BiomePieces::clearAll);
    }

    /** Releitura das plantas: o estilo da vila não muda de um ciclo para outro. */
    static final int REFRESH_TICKS = 6_000;

    private static final Map<UUID, Long> READ_AT = new HashMap<>();

    /** O maior uso de cada peça numa só casa do estilo da vila. */
    private static final Map<UUID, Map<ResourceType, Integer>> LARGEST = new HashMap<>();

    private BiomePieces() {
    }

    static void clearAll() {
        READ_AT.clear();
        LARGEST.clear();
    }

    /**
     * Anota, para cada fila, as peças que as casas do estilo desta vila pedem,
     * e publica a cada ciclo o teto do adiantamento ({@link AdvanceStock#ceilings}).
     */
    public static void refresh(ServerWorld world, Colony colony) {
        long now = world.getTime();
        Long last = READ_AT.get(colony.id());

        if (last == null || now - last >= REFRESH_TICKS) {
            READ_AT.put(colony.id(), now);
            TickSlices.add("BiomePieces", plansOf(world, colony));
        }

        // Até a primeira leitura acabar não há teto conhecido, e cada fila segue com a lista fixa.
        if (LARGEST.containsKey(colony.id())) {
            publish(colony);
        }
    }

    private static void publish(Colony colony) {
        AdvanceStock.ceilings(colony.id(), ceilings(
                LARGEST.getOrDefault(colony.id(), Map.of()), ConstructionDemand.materialsNeededBy(colony)));
    }

    /** A leitura das plantas do estilo, uma por pedaço; o último publica as filas e o teto. */
    static TickSlices.Work plansOf(ServerWorld world, Colony colony) {
        Iterator<ResourceId> left = structuresOf(HousePlans.paletteOf(world, colony.center()).style()).iterator();
        Map<ResourceType, Integer> used = new EnumMap<>(ResourceType.class);
        Map<ResourceType, Integer> largest = new EnumMap<>(ResourceType.class);

        return () -> {
            if (left.hasNext()) {
                HousePlans.READ.computeIfAbsent(left.next(), missing -> StructureBlueprintReader.read(world, missing))
                        .map(plan -> com.villagecolony.fabric.integration.BiomeBlueprints.styledAt(world, colony.center(), plan))
                        .map(plan -> com.villagecolony.fabric.integration.ConstructionPalette.forStock(world, colony, plan))
                        .map(BiomePieces::usedBy)
                        .ifPresent(plan -> plan.forEach((type, amount) -> {
                            used.merge(type, amount, Integer::sum);
                            largest.merge(type, amount, Math::max);
                        }));

                return false;
            }

            lanesOf(used).forEach((lane, pieces) -> AdvanceStock.piecesOfTheVillage(colony.id(), lane, pieces));
            LARGEST.put(colony.id(), largest);
            publish(colony);

            return true;
        };
    }

    private static Map<ResourceType, Integer> usedBy(Blueprint blueprint) {
        Map<ResourceType, Integer> used = new EnumMap<>(ResourceType.class);

        blueprint.blocks().forEach(block -> count(block, used));

        return used;
    }

    /**
     * Todas as estruturas que uma vila deste estilo ergue, e não só as casas: as do jogo, as casas de ofício e o armazém
     * da colônia, a casa do mineiro, o curral grande e a plantação grande (Regra 258). Com mais peças na fila, o artesão
     * da vila madura tem o que adiantar abaixo do teto de 64.
     */
    static List<ResourceId> structuresOf(String style) {
        java.util.Set<ResourceId> all = new java.util.LinkedHashSet<>(VillageStructures.housesFor(style));

        all.addAll(com.villagecolony.fabric.integration.ColonyModels.tradeHousesFor(style));

        for (String path : List.of("colony/" + style + "/" + MineHomePlans.MODEL, "colony/" + MineHomePlans.MODEL)) {
            if (BiomePieces.class.getResource("/data/villagecolony/structure/" + path + ".nbt") != null) {
                all.add(new ResourceId("villagecolony", path));
                break;
            }
        }

        all.add(PenPlans.MODEL);
        for (MediumPenType theme : MediumPenType.built()) {
            all.add(theme.model());
        }
        all.add(LargeFarmPlans.MODEL);

        return List.copyOf(all);
    }

    /** O maior uso de cada peça numa só planta: a próxima casa é sorteada, e a maior cobre qualquer uma. */
    static Map<ResourceType, Integer> largestUse(List<Blueprint> plans) {
        Map<ResourceType, Integer> largest = new EnumMap<>(ResourceType.class);

        for (Blueprint blueprint : plans) {
            usedBy(blueprint).forEach((type, amount) -> largest.merge(type, amount, Math::max));
        }

        return largest;
    }

    /** A reserva fixa de cada peça das plantas, acima da maior casa; o teto geral ainda manda. */
    static final int RESERVE = 32;

    /** O teto: a maior casa do estilo, a reserva e o que a obra aberta ainda pede de cada peça. */
    static Map<ResourceType, Integer> ceilings(
            Map<ResourceType, Integer> largest, Map<ResourceId, Integer> openBuild) {

        Map<ResourceType, Integer> ceilings = new EnumMap<>(ResourceType.class);

        // E uma reserva fixa por peça (item 2 do autor, 2026-10-13): sem ela, coberta a casa
        // típica, o artesão parava enquanto nenhuma obra abria (reanálise de 13-10, C2).
        largest.forEach((type, amount) -> ceilings.put(type, amount + RESERVE));
        openBuild.forEach((id, amount) -> MinecraftTypeAdapter.toBlock(id)
                .map(Block::asItem)
                .flatMap(MinecraftTypeAdapter::toResourceType)
                .ifPresent(type -> ceilings.merge(type, amount, Integer::sum)));

        return ceilings;
    }

    /** As peças de cada fila nestas plantas, das mais usadas para as menos; fila sem peça fica de fora. */
    static Map<String, List<ResourceType>> lanesFrom(List<Blueprint> plans) {
        Map<ResourceType, Integer> used = new EnumMap<>(ResourceType.class);

        plans.forEach(blueprint -> blueprint.blocks().forEach(block -> count(block, used)));

        return lanesOf(used);
    }

    private static Map<String, List<ResourceType>> lanesOf(Map<ResourceType, Integer> used) {
        Map<String, List<ResourceType>> lanes = new java.util.LinkedHashMap<>();

        put(lanes, "carpenter", used, type -> type.production() == Production.CRAFTED_WOOD
                && type.group() == ResourceGroup.NONE);
        put(lanes, "mason", used, type -> type.production() == Production.CRAFTED_STONE);
        put(lanes, "smelter", used, type -> (type.production() == Production.SMELTED
                && type != ResourceType.IRON_INGOT) || type.production() == Production.CRAFTED_METAL); // Regra 462

        return lanes;
    }

    private static void count(BlueprintBlock block, Map<ResourceType, Integer> used) {
        MinecraftTypeAdapter.toBlock(block.block())
                .map(Block::asItem)
                .flatMap(MinecraftTypeAdapter::toResourceType)
                .ifPresent(type -> used.merge(type, 1, Integer::sum));
    }

    private static void put(Map<String, List<ResourceType>> lanes, String lane, Map<ResourceType, Integer> used,
            java.util.function.Predicate<ResourceType> ofTheLane) {
        List<ResourceType> pieces = used.entrySet().stream()
                .filter(entry -> ofTheLane.test(entry.getKey()))
                .sorted(Map.Entry.<ResourceType, Integer>comparingByValue(Comparator.reverseOrder()))
                .map(Map.Entry::getKey)
                .toList();

        if (!pieces.isEmpty()) {
            lanes.put(lane, pieces);
        }
    }
}
