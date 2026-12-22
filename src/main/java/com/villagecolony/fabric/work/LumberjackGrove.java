package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyModels;
import com.villagecolony.fabric.integration.TreeScanner;
import com.villagecolony.fabric.integration.TreeSpecies;
import com.villagecolony.fabric.integration.VillageTrees;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * O bosque do lenhador — Regras 409, 410 e 473 (ADR-067). A casa do lenhador nasce com dezessete árvores em volta, no espaçamento
 * mínimo em que as copas não se tocam entre si nem tocam a casa; com a casa de pé, o lenhador corta primeiro as árvores
 * a até {@value #REACH} blocos dela.
 */
public final class LumberjackGrove {

    /** Quantas árvores nascem em volta da casa do lenhador. */
    public static final int TREES = 17;

    /** Até onde do meio da casa uma árvore conta como do bosque do lenhador. */
    static final int REACH = 24;

    private static final int NEARBY_SEARCH = 6;

    private LumberjackGrove() {
    }

    /** O raio da copa madura da espécie, em blocos a partir do tronco. */
    static int canopyOf(TreeSpecies species) {
        return switch (species) {
            case SPRUCE, ACACIA, MANGROVE -> 3;
            case CHERRY -> 4;
            default -> 2;
        };
    }

    /** O maior raio de copa entre as espécies. */
    static int canopyOf(List<TreeSpecies> species) {
        return species.stream().mapToInt(LumberjackGrove::canopyOf).max().orElse(2);
    }

    /** A distância entre troncos em que duas copas de raio {@code canopy} ficam com um bloco de ar entre elas. */
    static int spacingFor(int canopy) {
        return 2 * canopy + 2;
    }

    /**
     * Os lugares do bosque: anéis em volta da caixa da casa, o primeiro a {@code canopy + 2} blocos dela (um bloco de ar
     * entre a copa e a parede), os seguintes a {@code spacing} do anterior; em cada anel, pontos a {@code spacing} blocos.
     */
    static List<BlockPos> places(Building house, int canopy, int rings) {
        int spacing = spacingFor(canopy);
        List<BlockPos> out = new ArrayList<>();

        for (int ring = 0; ring < rings; ring++) {
            int gap = canopy + 2 + ring * spacing;
            int minX = house.min().x() - gap;
            int maxX = house.max().x() + gap;
            int minZ = house.min().z() - gap;
            int maxZ = house.max().z() + gap;
            int y = house.min().y();

            for (int x = minX; x <= maxX; x += spacing) {
                out.add(new BlockPos(x, y, minZ));
                out.add(new BlockPos(x, y, maxZ));
            }

            for (int z = minZ + spacing; z <= maxZ - spacing; z += spacing) {
                out.add(new BlockPos(minX, y, z));
                out.add(new BlockPos(maxX, y, z));
            }
        }

        return out;
    }

    /** A casa do lenhador desta colônia, se houver. */
    public static Optional<Building> homeOf(UUID colonyId) {
        return VillageColonyMod.BUILDINGS.ofColony(colonyId).stream()
                .filter(building -> ColonyModels.professionOf(building.blueprint())
                        .filter(ProfessionType.LUMBERJACK::equals).isPresent())
                .findFirst();
    }

    /** O meio do chão da casa. */
    static ColonyPos middleOf(Building house) {
        return new ColonyPos((house.min().x() + house.max().x()) / 2, house.min().y(),
                (house.min().z() + house.max().z()) / 2);
    }

    /** Se a tora fica no bosque da casa: a até {@value #REACH} blocos do meio dela, na horizontal. */
    static boolean inGrove(ColonyPos middle, BlockPos log) {
        long dx = (long) log.getX() - middle.x();
        long dz = (long) log.getZ() - middle.z();

        return dx * dx + dz * dz <= (long) REACH * REACH;
    }

    /**
     * Regra 410: a árvore do bosque da casa do lenhador mais perto dele. Antes de caminhar até uma árvore conhecida
     * distante, procura também no entorno imediato. Sem casa ou árvore madura no bosque, vale a busca de sempre.
     */
    static Optional<BlockPos> treeFor(ServerWorld world, UUID colonyId, BlockPos here, Predicate<BlockPos> usable) {
        Optional<Building> house = homeOf(colonyId);

        if (house.isEmpty()) {
            return Optional.empty();
        }

        ColonyPos middle = middleOf(house.get());
        Predicate<BlockPos> grove = log -> inGrove(middle, log) && usable.test(log);
        Optional<BlockPos> known = VillageTrees.nearest(world, colonyId, here, grove);

        double radius = known.map(log -> Math.min(NEARBY_SEARCH, Math.sqrt(here.getSquaredDistance(log))))
                .orElse((double) NEARBY_SEARCH);
        if (radius >= 1 && inGrove(middle, here)) {
            Optional<BlockPos> nearby = TreeScanner.findNearestLog(world, here, (int) Math.ceil(radius),
                    grove.and(log -> here.isWithinDistance(log, radius)));
            if (nearby.isPresent()) {
                VillageTrees.rememberTree(colonyId, nearby.get());
                return nearby;
            }
        }

        if (known.isPresent()) {
            return known;
        }

        Optional<BlockPos> found = TreeScanner.findNearestLog(world, MinecraftTypeAdapter.toBlockPos(middle), REACH,
                grove);
        found.ifPresent(log -> VillageTrees.rememberTree(colonyId, log));
        return found;
    }
}
