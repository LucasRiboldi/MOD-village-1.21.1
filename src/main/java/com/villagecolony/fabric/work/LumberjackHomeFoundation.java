package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ServerMemory;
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
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * A casa do lenhador nasce com a vila — Regra 409 (ADR-067). Na fundação, depois da mina, a casa do lenhador
 * ({@code majest_lumberjack}, com cama e baú) é posta pronta e registrada como construção terminada, como a casa do
 * mineiro (Regra 260, {@link MinerHomeFoundation}), as camas são reavaliadas na hora e o lenhador começa dentro dela
 * (Regra 472). O lote é o da borda (Regra 411, ADR-068, {@link EdgeLotSearch}): da beira da vila até dez blocos para
 * fora, a começar pelo lado mais longe da boca da mina; sem lugar ali, para dentro, nunca no centro. O bosque vem depois
 * da casa (Regra 473): dezessete árvores em lugares sorteados em volta dela ({@link LumberjackGrove}), tantas quantas
 * couberem; o lote não espera o bosque.
 */
public final class LumberjackHomeFoundation {

    /** O modelo da casa do lenhador. */
    static final String MODEL = "majest_lumberjack";

    /** Quantos anéis de lugares o bosque pode usar. */
    private static final int GROVE_RINGS = 3;
    private static final long GROVE_RECHECK_TICKS = 6_000;
    private static final Map<UUID, Long> NEXT_GROVE_CHECK = new HashMap<>();

    static {
        ServerMemory.register(LumberjackHomeFoundation.class, NEXT_GROVE_CHECK::clear);
    }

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
                SiteOpening.footprintsFor(List.of(plan.get())), found -> true);

        if (site.isEmpty()) {
            VillageColonyMod.LOGGER.info("VC_LUMBER_HOME colony={}: no lot for the home from {} on foundation",
                    colony.id().toString().substring(0, 8), start);
            return false;
        }

        Optional<Building> house = place(world, colony, plan.get(), site.get());
        house.ifPresent(built -> {
            plantGrove(world, colony, built, speciesAt(world, colony));
            TradeHomeArrival.bring(world, colony, built, ProfessionType.LUMBERJACK);
        });
        return house.isPresent();
    }

    /** Recupera vagas seguras do bosque de uma casa existente (Regras 409 e 473). */
    public static void recoverGrove(ServerWorld world, Colony colony) {
        if (world.getTime() < NEXT_GROVE_CHECK.getOrDefault(colony.id(), Long.MIN_VALUE)) {
            return;
        }
        NEXT_GROVE_CHECK.put(colony.id(), world.getTime() + GROVE_RECHECK_TICKS);
        LumberjackGrove.homeOf(colony.id()).filter(Building::finished).ifPresent(house -> {
            BlockPos middle = MinecraftTypeAdapter.toBlockPos(LumberjackGrove.middleOf(house));
            List<TreeSpecies> species = speciesAt(world, colony);
            if (species.isEmpty() || !world.isChunkLoaded(middle)) {
                return;
            }

            int canopy = LumberjackGrove.canopyOf(species);
            List<BlockPos> places = grovePlaces(house, canopy);
            int occupied = (int) places.stream().filter(place -> occupiedGroveColumn(world, place)).count();
            if (occupied == 0 && LumberjackGrove.treeFor(world, colony.id(), middle, log -> true).isEmpty()) {
                plantGrove(world, colony, house, species);
            } else if (occupied < LumberjackGrove.TREES) {
                int planted = LumberjackGroveSapling.fillVacancies(world, colony, species, places,
                        LumberjackGrove.TREES - occupied, canopy, world.getRandom());
                if (planted > 0) {
                    VillageColonyMod.LOGGER.info("VC_LUMBER_HOME colony={}: {} occupied grove spots, {} saplings added",
                            colony.id().toString().substring(0, 8), occupied, planted);
                }
            }
        });
    }

    private static boolean occupiedGroveColumn(ServerWorld world, BlockPos place) {
        if (!world.isChunkLoaded(place)) {
            return false;
        }
        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, place.getX(), place.getZ());
        BlockPos surface = place.withY(top);
        return world.getBlockState(surface.down()).isIn(BlockTags.LOGS)
                || world.getBlockState(surface).isIn(BlockTags.SAPLINGS)
                || world.getBlockState(surface.down()).isIn(BlockTags.SAPLINGS);
    }

    private static List<TreeSpecies> speciesAt(ServerWorld world, Colony colony) {
        return VillageBiomes.forestSpeciesAt(world, colony.center()).orElse(List.of());
    }

    /** Os lugares do bosque em volta da casa, a até {@link LumberjackGrove#REACH} blocos do meio dela. */
    static List<BlockPos> grovePlaces(Building house, int canopy) {
        ColonyPos middle = LumberjackGrove.middleOf(house);
        return LumberjackGrove.places(house, canopy, GROVE_RINGS).stream()
                .filter(at -> LumberjackGrove.inGrove(middle, at)).toList();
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

        Building house = plot(colony, plan.id(), origin, turned.size());
        VillageColonyMod.BUILDINGS.register(house);
        RoadRegionEvents.buildingPlaced(colony.id());
        VillageColonyMod.LOGGER.info("VC_LUMBER_HOME colony={}: the lumberjack home {} stands at {} on foundation",
                colony.id().toString().substring(0, 8), plan.id(), origin);
        MinerHomeFoundation.settleBeds(world, colony);
        return Optional.of(house);
    }

    private static Building plot(Colony colony, ResourceId model, ColonyPos origin, ColonyPos size) {
        ColonyPos max = new ColonyPos(origin.x() + size.x() - 1, origin.y() + size.y() - 1, origin.z() + size.z() - 1);
        return new Building(UUID.randomUUID(), colony.id(), model, origin, max, true);
    }

    /** As árvores em volta da casa, em lugares sorteados, das espécies do bioma, sem copa tocando copa nem a casa. */
    private static void plantGrove(ServerWorld world, Colony colony, Building house, List<TreeSpecies> species) {
        if (species.isEmpty()) {
            return;
        }
        int canopy = LumberjackGrove.canopyOf(species);
        List<BlockPos> places = new ArrayList<>(grovePlaces(house, canopy));
        java.util.Collections.shuffle(places, new java.util.Random(world.getRandom().nextLong()));
        List<BlockPos> planted = VillageForest.plantGrove(world, colony, species, places, LumberjackGrove.TREES,
                LumberjackGrove.spacingFor(canopy), canopy);

        VillageColonyMod.LOGGER.info("VC_LUMBER_HOME colony={}: {} of {} grove trees around the home, {} blocks apart",
                colony.id().toString().substring(0, 8), planted.size(), LumberjackGrove.TREES,
                LumberjackGrove.spacingFor(canopy));
    }
}
