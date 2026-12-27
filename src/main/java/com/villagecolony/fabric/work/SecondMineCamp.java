package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BuildSiteScanner;
import com.villagecolony.fabric.integration.ConstructionPalette;
import com.villagecolony.fabric.integration.MineCamp;
import com.villagecolony.fabric.integration.MineGate;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import com.villagecolony.fabric.integration.VillageArea;
import com.villagecolony.fabric.world.ColonyDay;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O segundo arco e a sua casa entram na fila comum de obra quando a vila chega a 26 construções prontas, ou antes, quando
 * a primeira mina se esgota (Regra 606).
 */
final class SecondMineCamp {

    private static final int REQUIRED_BUILDINGS = 26;

    /** Quanto se espera para procurar de novo uma boca depois de nenhuma servir: a busca anda a vila inteira a pé. */
    private static final int RETRY = 1_200;

    /** Colônia → a hora da próxima busca. */
    private static final Map<UUID, Long> NEXT_TRY = new HashMap<>();

    /** Colônia → a última recusa registrada no log. */
    private static final Map<UUID, String> REFUSED = new HashMap<>();

    static {
        ServerMemory.register(SecondMineCamp.class, () -> {
            NEXT_TRY.clear();
            REFUSED.clear();
        });
    }

    private SecondMineCamp() {
    }

    /** Sem canteiro desta vez (Regra 605): o motivo vai para o log quando muda, no máximo uma vez por dia. */
    private static Optional<ConstructionProject> refuse(ServerWorld world, UUID colonyId, String reason) {
        String today = reason + "@" + ColonyDay.of(world);
        if (!today.equals(REFUSED.put(colonyId, today))) {
            VillageColonyMod.LOGGER.info("VC_SECOND_MINE_WAIT colony={} reason={} buildings={} rule=605", colonyId, reason,
                    VillageColonyMod.BUILDINGS.ofColony(colonyId).stream().filter(Building::finished).count());
        }
        return Optional.empty();
    }

    static boolean isDue(List<Building> buildings, Mine mine) {
        return (MineExtensions.isSpent(mine) || MineStopped.isStopped(mine) || buildings.stream().filter(Building::finished)
                .limit(REQUIRED_BUILDINGS).count() == REQUIRED_BUILDINGS)
                && buildings.stream().noneMatch(building -> building.finished() && isCamp(building));
    }

    static boolean isCamp(Building building) {
        return MineCamp.descentOf(building.blueprint()).isPresent();
    }

    static Optional<ConstructionProject> plan(ServerWorld world, Colony colony, int builders) {
        UUID colonyId = colony.id();
        List<Mine> mines = VillageColonyMod.MINES.inColony(colonyId);
        if (mines.size() != 1 || colony.bounds().isEmpty()
                || !isDue(VillageColonyMod.BUILDINGS.ofColony(colonyId), mines.getFirst())) {
            return Optional.empty();
        }
        if (VillageColonyMod.CONSTRUCTIONS.openOf(colonyId).isPresent()
                || VillageColonyMod.CONSTRUCTIONS.pendingOf(colonyId).isPresent()) {
            return refuse(world, colonyId, "another_work_open");
        }
        long now = world.getTime();
        long next = NEXT_TRY.getOrDefault(colonyId, now);
        if (now < next && next - now <= RETRY) {
            return Optional.empty();
        }
        NEXT_TRY.put(colonyId, now + RETRY);

        Map<Direction, Blueprint> plans = plans(world, colony);
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        BlockPos avoid = MinecraftTypeAdapter.toBlockPos(MineEntrance.surfaceOf(world, colonyId, mines.getFirst()));
        Optional<ConstructionProject> camp = MineEdge.inside(world, colonyId, center, avoid, choice -> {
            Direction descent = MinecraftTypeAdapter.toDirection(choice.side());
            Blueprint blueprint = plans.get(descent);
            return blueprint != null && MineCamp.fitsHouseApproach(world, choice.mouth(), descent)
                    && MineCamp.fitsConstruction(world, Building.of(project(colonyId, blueprint, choice.mouth(), descent),
                            true));
        }, true).flatMap(choice -> {
            Direction descent = MinecraftTypeAdapter.toDirection(choice.side());
            ConstructionProject raw = project(colonyId, plans.get(descent), choice.mouth(), descent);
            Blueprint palette = ConstructionPalette.atSite(world, colony, raw.blueprint(), raw.origin());
            ConstructionProject project = ConstructionProject.plan(colonyId, palette, raw.origin());
            BuildSiteScanner.Site site = new BuildSiteScanner.Site(project.origin(), descent.getOpposite(),
                    palette.size());
            Optional<ConstructionProject> opened = SiteOpening.openPlanned(
                    world, colony, site, project, builders, "the second mine camp");
            if (opened.isPresent()) {
                MineCamp.prepareHouseApproach(world, choice.mouth(), descent);
                MineOwners.workBegan(world, colony, choice.mouth()); // Regra 720
            }
            return opened;
        });
        return camp.isPresent() ? camp : refuse(world, colonyId, "no_mouth_on_foot_fits");
    }

    private static Map<Direction, Blueprint> plans(ServerWorld world, Colony colony) {
        String style = HousePlans.paletteOf(world, colony.center()).style();
        Map<Direction, Blueprint> plans = new EnumMap<>(Direction.class);
        for (Direction descent : Direction.Type.HORIZONTAL) {
            for (String path : List.of("colony/" + style + "/mine_camp", "colony/mine_camp")) {
                ResourceId id = MineCamp.orientedModel(new ResourceId("villagecolony", path), descent);
                Optional<Blueprint> plan = StructureBlueprintReader.read(world, id);
                if (plan.isPresent()) {
                    plans.put(descent, plan.get());
                    break;
                }
            }
        }
        return plans;
    }

    static ConstructionProject project(UUID colonyId, Blueprint blueprint, BlockPos mouth, Direction descent) {
        BlockPos corner = MineCamp.corner(mouth, descent);
        BlockPos origin = corner.subtract(pivotShift(blueprint.size(), descent));
        return ConstructionProject.plan(colonyId, blueprint, MinecraftTypeAdapter.toColonyPos(origin));
    }

    private static BlockPos pivotShift(ColonyPos rotated, Direction descent) {
        int turns = MineCamp.turns(descent);
        Vec3i size = turns % 2 == 0 ? new Vec3i(rotated.x(), rotated.y(), rotated.z())
                : new Vec3i(rotated.z(), rotated.y(), rotated.x());
        return MinerHomeFoundation.pivotShift(size, turns);
    }

    static Optional<Mine> activate(ServerWorld world, Colony colony) {
        List<Mine> mines = VillageColonyMod.MINES.inColony(colony.id());
        if (mines.size() != 1) {
            return Optional.empty();
        }

        for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            Optional<Direction> orientation = MineCamp.descentOf(building.blueprint());
            if (!building.finished() || orientation.isEmpty()) {
                continue;
            }
            Direction descent = orientation.get();
            ColonyPos size = new ColonyPos(building.max().x() - building.min().x() + 1,
                    building.max().y() - building.min().y() + 1, building.max().z() - building.min().z() + 1);
            BlockPos corner = MinecraftTypeAdapter.toBlockPos(building.min()).add(pivotShift(size, descent));
            BlockPos mouth = MineCamp.mouthAt(corner, descent);
            if (!MineCamp.hasArchFloor(world, mouth, descent)
                    || MineGate.standingAtMouth(world, mouth, descent).isEmpty()) {
                continue;
            }

            Mine.Camp camp = new Mine.Camp(building.id(), MinecraftTypeAdapter.toColonyPos(mouth),
                    MinecraftTypeAdapter.toSide(descent));
            return VillageColonyMod.MINES.openCamp(colony.id(), camp).map(mine -> {
                mine.archIsUp();
                MineEntrance.opened(mine.id(), mine.entry());
                remember(world, colony, camp);
                VillageColonyMod.LOGGER.info("VC_SECOND_MINE colony={} camp={} mouth={}", colony.id(),
                        building.id(), mouth.toShortString());
                return mine;
            });
        }
        return Optional.empty();
    }

    static void remember(ServerWorld world, Colony colony, Mine.Camp camp) {
        BlockPos mouth = MinecraftTypeAdapter.toBlockPos(camp.mouth());
        Direction descent = MinecraftTypeAdapter.toDirection(camp.descent());
        if (!MineMouths.of(colony.id()).containsKey(mouth) && world.isChunkLoaded(mouth)) {
            MineMouths.remember(colony.id(), mouth, descent);
            VillageArea.growByMine(colony.id(), mouth, descent);
        }
    }
}
