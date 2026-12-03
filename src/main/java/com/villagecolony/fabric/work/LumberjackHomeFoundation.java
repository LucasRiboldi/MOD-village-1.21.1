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
import com.villagecolony.fabric.integration.LotClearance;
import com.villagecolony.fabric.integration.LotJournal;
import com.villagecolony.fabric.integration.LotTerraform;
import com.villagecolony.fabric.integration.MineHomeSiteSearch;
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
 * ({@code majest_lumberjack}, com cama e baú) é posta pronta dentro da caixa, perto da borda do lado mais longe da boca da
 * mina, e registrada como construção terminada, como a casa do mineiro (Regra 260, {@link MinerHomeFoundation}); doze
 * árvores nascem em volta dela ({@link LumberjackGrove}) e as camas são reavaliadas na hora. Sem planta ou sem lote
 * dentro da caixa, nada é posto.
 */
public final class LumberjackHomeFoundation {

    /** O modelo da casa do lenhador. */
    static final String MODEL = "majest_lumberjack";

    /** Quantos blocos para dentro da borda a busca do lote começa. */
    static final int INSET = 8;

    /** Até onde, em anéis, a busca procura o lote. */
    static final int RADIUS = 24;

    /** Quantas chamadas da busca por cursor a fundação faz. */
    private static final int SEARCH_CALLS = 8;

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
        Optional<BuildSiteScanner.Site> site = findInside(world, colony, box, start, plan.get());

        if (site.isEmpty()) {
            VillageColonyMod.LOGGER.info("VC_LUMBER_HOME colony={}: no lot inside the village near {} on foundation",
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

    /** O meio do lado, {@value #INSET} blocos para dentro da caixa. */
    static ColonyPos startOn(VillageBounds box, Side side, int y) {
        int midX = (box.minX() + box.maxX()) / 2;
        int midZ = (box.minZ() + box.maxZ()) / 2;

        return switch (side) {
            case NORTH -> new ColonyPos(midX, y, box.minZ() + INSET);
            case SOUTH -> new ColonyPos(midX, y, box.maxZ() - INSET);
            case WEST -> new ColonyPos(box.minX() + INSET, y, midZ);
            case EAST -> new ColonyPos(box.maxX() - INSET, y, midZ);
        };
    }

    /** Se a pegada do lote fica toda dentro da caixa. */
    static boolean inside(VillageBounds box, ColonyPos origin, ColonyPos size) {
        return origin.x() >= box.minX() && origin.z() >= box.minZ()
                && origin.x() + size.x() - 1 <= box.maxX() && origin.z() + size.z() - 1 <= box.maxZ();
    }

    /** A busca em anéis a partir do ponto, até achar um lote todo dentro da caixa. */
    private static Optional<BuildSiteScanner.Site> findInside(ServerWorld world, Colony colony, VillageBounds box,
                                                              ColonyPos start, Blueprint plan) {
        List<BuildSiteScanner.Footprint> footprints = SiteOpening.footprintsFor(List.of(plan));

        for (int call = 0; call < SEARCH_CALLS; call++) {
            LotJournal.searching(colony.id(), LotJournal.Search.LUMBERJACK_HOME, start.x(), start.z());
            MineHomeSiteSearch.Result search = MineHomeSiteSearch.find(world, colony.id(), start, RADIUS, footprints);

            if (search.site().filter(site -> inside(box, site.origin(), site.size())).isPresent()) {
                return search.site();
            }

            if (search.complete()) {
                break;
            }
        }

        return Optional.empty();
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
