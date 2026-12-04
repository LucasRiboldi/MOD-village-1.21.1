package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BuildSiteScanner;
import com.villagecolony.fabric.integration.EdgeLotSearch;
import com.villagecolony.fabric.integration.LotClearance;
import com.villagecolony.fabric.integration.LotJournal;
import com.villagecolony.fabric.integration.LotTerraform;
import com.villagecolony.fabric.integration.RoadRegionEvents;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import com.villagecolony.fabric.integration.TreeSpecies;
import com.villagecolony.fabric.integration.VillageBiomes;
import com.villagecolony.fabric.integration.VillageForest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A casa do lenhador nasce com a vila — Regra 409 (ADR-067). Na fundação, depois da mina, a casa do lenhador
 * ({@code majest_lumberjack}, com cama e baú) é posta pronta e registrada como construção terminada, como a casa do
 * mineiro (Regra 260, {@link MinerHomeFoundation}); doze árvores nascem em volta dela ({@link LumberjackGrove}) e as
 * camas são reavaliadas na hora. O lote é o da borda (Regra 411, ADR-068, {@link EdgeLotSearch}): da beira da vila até
 * dez blocos para fora, a começar pelo lado mais longe da boca da mina; sem lugar ali, para dentro, nunca no centro.
 * Sem planta ou sem lote, nada é posto.
 */
public final class LumberjackHomeFoundation {

    /** O modelo da casa do lenhador. */
    static final String MODEL = "majest_lumberjack";

    /** Quantos anéis de lugares o bosque pode usar. */
    private static final int GROVE_RINGS = 3;

    private LumberjackHomeFoundation() {
    }

    /** Põe a casa do lenhador e o bosque dela; verdadeiro quando a casa foi posta. Só para vila sem casa do lenhador. */
    public static boolean ensure(ServerWorld world, Colony colony) {
        if (colony.bounds().isEmpty() || LumberjackGrove.homeOf(colony.id()).isPresent()) {
            return false;
        }

        Optional<Blueprint> plan = planFor(world, colony);

        if (plan.isEmpty()) {
            return false;
        }

        VillageBounds box = colony.bounds().get();
        Optional<ColonyPos> mouth = VillageColonyMod.MINES.of(colony.id()).map(mine -> mine.shaft().entry());
        ColonyPos start = startOn(box, farSide(box, mouth), colony.center().y());
        LotJournal.searching(colony.id(), LotJournal.Search.LUMBERJACK_HOME, start.x(), start.z());
        Optional<BuildSiteScanner.Site> site = EdgeLotSearch.find(world, colony.id(), box, start,
                SiteOpening.footprintsFor(List.of(plan.get())));

        if (site.isEmpty()) {
            VillageColonyMod.LOGGER.info("VC_LUMBER_HOME colony={}: no lot on the edge of the village from {} on foundation",
                    colony.id().toString().substring(0, 8), start);
            return false;
        }

        Optional<Building> house = place(world, colony, plan.get(), site.get());
        house.ifPresent(built -> plantGrove(world, colony, built));
        return house.isPresent();
    }

    /** A planta do estilo da vila, ou a comum. */
    static Optional<Blueprint> planFor(ServerWorld world, Colony colony) {
        String style = HousePlans.paletteOf(world, colony.center()).style();

        for (String path : List.of("colony/" + style + "/" + MODEL, "colony/" + MODEL)) {
            Optional<Blueprint> plan = StructureBlueprintReader.read(world, new ResourceId("villagecolony", path));

            if (plan.isPresent()) {
                return plan;
            }
        }

        return Optional.empty();
    }

    /** O lado da caixa mais longe da boca da mina; sem mina, o norte. */
    static Side farSide(VillageBounds box, Optional<ColonyPos> mouth) {
        if (mouth.isEmpty()) {
            return Side.NORTH;
        }

        Side far = Side.NORTH;
        long best = -1;

        for (Side side : Side.values()) {
            ColonyPos middle = startOn(box, side, mouth.get().y());
            long dx = (long) middle.x() - mouth.get().x();
            long dz = (long) middle.z() - mouth.get().z();

            if (dx * dx + dz * dz > best) {
                best = dx * dx + dz * dz;
                far = side;
            }
        }

        return far;
    }

    /** O meio do lado, na borda da caixa. */
    static ColonyPos startOn(VillageBounds box, Side side, int y) {
        int midX = (box.minX() + box.maxX()) / 2;
        int midZ = (box.minZ() + box.maxZ()) / 2;

        return switch (side) {
            case NORTH -> new ColonyPos(midX, y, box.minZ());
            case SOUTH -> new ColonyPos(midX, y, box.maxZ());
            case WEST -> new ColonyPos(box.minX(), y, midZ);
            case EAST -> new ColonyPos(box.maxX(), y, midZ);
        };
    }

    /** A planta virada para a porta do lote, posta inteira pelo molde e registrada como terminada. */
    private static Optional<Building> place(ServerWorld world, Colony colony, Blueprint plan,
                                            BuildSiteScanner.Site site) {
        Side road = MinecraftTypeAdapter.toSide(site.doorSide());
        int turns = plan.doorSide().map(door -> door.turnsTo(road)).orElse(0);
        Blueprint turned = PlanPlacement.turnedToTheRoad(plan, road);
        ColonyPos origin = turned.originFor(site.origin());

        LotClearance.clearLightDecor(world, origin, turned.size());
        LotTerraform.level(world, ConstructionProject.plan(colony.id(), turned, origin));

        if (!MinerHomeFoundation.stamp(world, plan, origin, turns, "lumberjack_home")) {
            return Optional.empty();
        }

        ColonyPos max = new ColonyPos(origin.x() + turned.size().x() - 1, origin.y() + turned.size().y() - 1,
                origin.z() + turned.size().z() - 1);
        Building house = new Building(UUID.randomUUID(), colony.id(), plan.id(), origin, max, true);
        VillageColonyMod.BUILDINGS.register(house);
        RoadRegionEvents.buildingPlaced(colony.id());
        VillageColonyMod.LOGGER.info("VC_LUMBER_HOME colony={}: the lumberjack home {} stands at {} on foundation",
                colony.id().toString().substring(0, 8), plan.id(), origin);
        MinerHomeFoundation.settleBeds(world, colony);
        return Optional.of(house);
    }

    /** As doze árvores em volta da casa, das espécies do bioma, sem copa tocando copa nem a casa. */
    private static void plantGrove(ServerWorld world, Colony colony, Building house) {
        List<TreeSpecies> species = VillageBiomes.forestSpeciesAt(world, colony.center()).orElse(List.of());

        if (species.isEmpty()) {
            return;
        }

        int canopy = LumberjackGrove.canopyOf(species);
        List<BlockPos> planted = VillageForest.plantGrove(world, colony, species,
                LumberjackGrove.places(house, canopy, GROVE_RINGS), LumberjackGrove.TREES,
                LumberjackGrove.spacingFor(canopy), canopy);

        VillageColonyMod.LOGGER.info("VC_LUMBER_HOME colony={}: {} of {} grove trees around the home, {} blocks apart",
                colony.id().toString().substring(0, 8), planted.size(), LumberjackGrove.TREES,
                LumberjackGrove.spacingFor(canopy));
    }
}
