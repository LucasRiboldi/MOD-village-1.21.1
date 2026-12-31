package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.integration.BuildSiteScanner;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import com.villagecolony.fabric.integration.VillagerScanner;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Currais grandes da vila — Regra 374, sem alterar os cercados legados. Com
 * {@link #CROWDED_POST} animais amarrados num mesmo poste ({@link #crowdedPost}) o curral também é a
 * próxima obra, com prioridade, e o pastor leva os do poste para ele um a um (Regra 130, autor 2026-10-27).
 */
final class PenPlans {

    /** O nome do curral no catálogo do jogo, em todos os estilos. */
    static final String TYPE = "animal_pen";
    static final ResourceId MODEL = new ResourceId("villagecolony", "colony/large_animal_pen");

    /** Quantos animais num mesmo poste pedem um curral (autor, 2026-10-27). */
    static final int CROWDED_POST = 5;

    /** Moradores por curral grande e por plantação grande — Regra 833. */
    static final int PEOPLE_PER_FARM = 20;
    private static final int PEN_SPACING = 100;
    private static final int HOUSE_REACH = 10;

    private PenPlans() {
    }

    /**
     * A planta de curral grande devida pela Regra 374. Cercados legados continuam
     * reconhecidos por {@link ShepherdPens}, mas não contam como este modelo novo.
     */
    static List<Blueprint> forColony(ServerWorld world, Colony colony, List<Building> buildings) {
        if (!ShepherdFlock.hasShepherd(colony) || !owesLargePen(buildings, VillagerScanner.livingPopulation(world, colony))
                || (hasLargePen(buildings) && LotTypeRefusals.isRefused(
                        colony.id(), HousePlans.constructionType(MODEL), world.getTime()))) {
            return List.of();
        }

        if (PlanRefusals.skip(world, colony.id(), colony.center(), MODEL)) {
            return List.of();
        }
        return HousePlans.READ.computeIfAbsent(MODEL, missing -> StructureBlueprintReader.read(world, missing))
                .map(List::of).orElseGet(List::of);
    }

    static List<ResourceId> withMediumPens(Colony colony, List<Building> buildings, List<ResourceId> catalog) {
        if (!ShepherdFlock.hasShepherd(colony)) return catalog;
        List<ResourceId> candidates = new ArrayList<>(catalog);
        candidates.addAll(missingMediumPens(buildings));
        return candidates;
    }

    /** Uma variante de cada tema construído no rodízio normal das vilas com pastor (Regras 168 e 559). */
    static List<ResourceId> missingMediumPens(List<Building> buildings) {
        return MediumPenType.built().stream()
                .map(MediumPenType::model)
                .filter(id -> buildings.stream().noneMatch(building -> building.blueprint().equals(id)
                        && building.finished()))
                .toList();
    }

    /** A vaga inicial também conta a obra abandonada deste modelo, como na Regra 130. */
    static boolean hasLargePen(List<Building> buildings) {
        return buildings.stream().anyMatch(building -> isLargePen(building.blueprint()));
    }

    static boolean owesLargePen(List<Building> buildings, int people) {
        long existing = buildings.stream().filter(building -> isLargePen(building.blueprint())).count();
        return existing < largeFor(people);
    }

    /** Quantos currais grandes, e quantas plantações grandes, esta população pede: um a cada {@value #PEOPLE_PER_FARM}. */
    static int largeFor(int people) {
        return Math.max(1, (people + PEOPLE_PER_FARM - 1) / PEOPLE_PER_FARM);
    }

    static boolean isAdditional(Colony colony, Blueprint blueprint) {
        return isLargePen(blueprint.id()) && hasLargePen(VillageColonyMod.BUILDINGS.ofColony(colony.id()));
    }

    /** Os lotes adicionais passam pelo scanner normal, com as distâncias calculadas entre as bordas no plano. */
    static List<BuildSiteScanner.Footprint> footprints(ServerWorld world, Colony colony, List<Blueprint> plans) {
        var buildings = VillageColonyMod.BUILDINGS.ofColony(colony.id());
        var pens = buildings.stream().filter(building -> isLargePen(building.blueprint())).map(Bounds::of).toList();
        List<Bounds> houses = new ArrayList<>();
        buildings.stream().filter(building -> building.finished() && HousePlans.isHouse(building.blueprint()))
                .map(Bounds::of).forEach(houses::add);
        for (var box : GeneratedVillages.housesAt(world, colony.center().x(), colony.center().z())) {
            houses.add(new Bounds(box.getMinX(), box.getMinZ(), box.getMaxX(), box.getMaxZ()));
        }
        BiPredicate<ColonyPos, ColonyPos> location = (origin, size) -> validLot(
                new Bounds(origin.x(), origin.z(), origin.x() + size.x() - 1, origin.z() + size.z() - 1), pens, houses);
        return SiteOpening.footprintsFor(plans).stream()
                .map(footprint -> new BuildSiteScanner.Footprint(footprint.size(), footprint.doorSide(), location))
                .toList();
    }

    static boolean validLot(Bounds lot, List<Bounds> pens, List<Bounds> houses) {
        return pens.stream().allMatch(pen -> lot.squaredGap(pen) > PEN_SPACING * PEN_SPACING)
                && houses.stream().anyMatch(house -> lot.squaredGap(house) <= HOUSE_REACH * HOUSE_REACH);
    }

    record Bounds(int minX, int minZ, int maxX, int maxZ) {
        static Bounds of(Building building) {
            return new Bounds(building.min().x(), building.min().z(), building.max().x(), building.max().z());
        }

        long squaredGap(Bounds other) {
            long x = Math.max(0, Math.max(minX - other.maxX, other.minX - maxX));
            long z = Math.max(0, Math.max(minZ - other.maxZ, other.minZ - maxZ));
            return x * x + z * z;
        }
    }

    /** Se algum poste da vila segura {@link #CROWDED_POST} animais ou mais. */
    static boolean crowdedPost(ServerWorld world, Colony colony) {
        net.minecraft.util.math.Box area = colony.bounds()
                .map(box -> new net.minecraft.util.math.Box(box.minX() - 16, box.minY() - 8, box.minZ() - 16,
                        box.maxX() + 17, box.maxY() + 8, box.maxZ() + 17))
                .orElseGet(() -> new net.minecraft.util.math.Box(
                        com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toBlockPos(colony.center())).expand(48));

        return world.getEntitiesByClass(net.minecraft.entity.decoration.LeashKnotEntity.class, area, knot -> true)
                .stream()
                .anyMatch(knot -> NearbyFences.tiedAt(world, knot.getAttachedBlockPos()) >= CROWDED_POST);
    }

    static boolean isPen(ResourceId id) {
        return id.path().contains(TYPE);
    }

    static boolean isLargePen(ResourceId id) {
        return MODEL.equals(id);
    }
}
