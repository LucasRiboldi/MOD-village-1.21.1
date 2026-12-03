package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.service.VillageDetector;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.poi.PointOfInterest;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * O centro da vila é o lugar do sino — Regra 393, ADR-066.
 *
 * <p>Toda vila gerada pelo jogo nasce com sino na peça do centro, e o registro dele (o ponto de encontro) nasce com o
 * chunk. A colônia fixa o centro nesse lugar uma vez e não o move mais. Com dois sinos, vale o mais perto do meio das
 * camas. Sem sino (vila zumbi de taiga, vila de camas do jogador), o mod põe um no chão livre mais perto do meio das
 * camas — exceção à Regra 364, como a casa fundadora. Se o jogador quebrar o sino depois, o centro fica onde estava.
 */
public final class BellCenter {

    /** Até onde, do meio das camas, um sino conta como o da vila. */
    static final int SEARCH = VillageDetector.CLUSTER_DISTANCE;

    /** Até onde, do meio das camas, se procura chão livre para pôr o sino que falta. */
    static final int PLACE_RADIUS = 12;

    private BellCenter() {
    }

    /** O sino da vila: entre os sinos perto das camas, o mais perto do meio delas. */
    public static Optional<ColonyPos> bellFor(ServerWorld world, List<ColonyPos> beds) {
        if (beds.isEmpty()) {
            return Optional.empty();
        }

        BlockPos middle = middleOf(beds);

        return world.getPointOfInterestStorage()
                .getInCircle(poi -> poi.matchesKey(PointOfInterestTypes.MEETING), middle, SEARCH,
                        PointOfInterestStorage.OccupationStatus.ANY)
                .map(PointOfInterest::getPos)
                .min(Comparator.<BlockPos>comparingDouble(pos -> pos.getSquaredDistance(middle))
                        .thenComparingLong(BlockPos::asLong))
                .map(MinecraftTypeAdapter::toColonyPos);
    }

    /**
     * Fixa o centro desta colônia no sino, uma vez só; a colônia gravada antes da regra é ancorada aqui também.
     *
     * @return se o centro foi fixado agora
     */
    public static boolean ensure(ServerWorld world, Colony colony, List<ColonyPos> beds) {
        if (colony.isBellCenter() || beds.isEmpty()) {
            return false;
        }

        Optional<ColonyPos> bell = bellFor(world, beds).or(() -> placeBell(world, beds));

        if (bell.isEmpty()) {
            return false;
        }

        ColonyPos before = colony.center();
        boolean moved = colony.anchorAtBell(bell.get());

        VillageColonyMod.LOGGER.info("VC_BELL_CENTER colony={} bell={},{},{} from={},{},{} moved={} rule=393",
                colony.id().toString().substring(0, 8), bell.get().x(), bell.get().y(), bell.get().z(),
                before.x(), before.y(), before.z(), moved);

        return true;
    }

    /** O sino que falta, no chão livre a céu aberto mais perto do meio das camas. */
    static Optional<ColonyPos> placeBell(ServerWorld world, List<ColonyPos> beds) {
        BlockPos middle = middleOf(beds);

        for (int radius = 0; radius <= PLACE_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }

                    int x = middle.getX() + dx;
                    int z = middle.getZ() + dz;

                    if (world.getChunkManager().getWorldChunk(x >> 4, z >> 4) == null) {
                        continue;
                    }

                    BlockPos at = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);

                    if (fitsBell(world, at)) {
                        world.setBlockState(at, Blocks.BELL.getDefaultState(), Block.NOTIFY_ALL);
                        VillageColonyMod.LOGGER.info("VC_BELL_PLACED at={} beds={} rule=393", at.toShortString(),
                                beds.size());

                        return Optional.of(MinecraftTypeAdapter.toColonyPos(at));
                    }
                }
            }
        }

        return Optional.empty();
    }

    /** Chão natural ou rua embaixo, dois livres e secos em cima, céu aberto: o sino fica na rua, não no telhado. */
    static boolean fitsBell(ServerWorld world, BlockPos at) {
        BlockState floor = world.getBlockState(at.down());

        return (SiteSurroundings.isNaturalGround(floor) || StreetSurface.isStreetMaterial(floor))
                && world.getBlockState(at).isAir()
                && world.getBlockState(at.up()).isAir()
                && world.getFluidState(at).isEmpty()
                && world.isSkyVisible(at);
    }

    private static BlockPos middleOf(List<ColonyPos> beds) {
        long x = 0;
        long y = 0;
        long z = 0;

        for (ColonyPos bed : beds) {
            x += bed.x();
            y += bed.y();
            z += bed.z();
        }

        return new BlockPos((int) Math.floorDiv(x, beds.size()), (int) Math.floorDiv(y, beds.size()),
                (int) Math.floorDiv(z, beds.size()));
    }
}
