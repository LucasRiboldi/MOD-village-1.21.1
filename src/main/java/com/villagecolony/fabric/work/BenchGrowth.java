package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.BlueprintKind;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.integration.BenchPresence;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.WorldEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * As passivas de crescimento das bancadas do lenhador e do fazendeiro (autor, 2026-12-18, revisão das bancadas):
 * <ul>
 *   <li><b>lenhador, Regra 533:</b> as mudas crescem só no bosque do lenhador — a até {@link LumberjackGrove#REACH}
 *       da casa dele e nas mudas do bosque da vila ({@link VillageGrove}) —, onde quer que ele fique, com
 *       {@link #GROVE_STEPS} passos por muda; e a folha sem tronco ({@code distance} 7, não posta à mão) a até
 *       {@link #LEAF_REACH} da bancada cai na hora, soltando o que a folha solta;</li>
 *   <li><b>fazendeiro, Regra 534:</b> toda plantação da vila cresce pela bancada, onde quer que esteja, e a farinha de
 *       osso da compostagem vai direto à plantação; só a que sobra vai ao baú.</li>
 * </ul>
 */
final class BenchGrowth {

    /** Passos de crescimento por muda do bosque, por passagem. */
    static final int GROVE_STEPS = 2;

    /** Até onde da bancada do lenhador a folha sem tronco cai. */
    static final int LEAF_REACH = 24;

    /** Quantas folhas caem por passagem, no máximo. */
    static final int LEAVES_PER_PASS = 64;

    /** Quanto acima e abaixo do chão da casa do lenhador a muda do bosque é procurada. */
    static final int GROVE_DEPTH = 8;

    private BenchGrowth() {
    }

    /** Os passos de crescimento nas mudas do bosque do lenhador (Regra 533). */
    static int growGrove(ServerWorld world, Colony colony) {
        if (!BenchPresence.has(world, colony, ProfessionType.LUMBERJACK)) {
            return 0;
        }

        List<BlockPos> spots = new ArrayList<>();

        for (BlockPos planted : VillageGrove.of(colony.id())) {
            spots.add(planted);
            spots.add(planted.up());
        }

        LumberjackGrove.homeOf(colony.id()).ifPresent(house -> {
            ColonyPos middle = LumberjackGrove.middleOf(house);

            for (int dx = -LumberjackGrove.REACH; dx <= LumberjackGrove.REACH; dx++) {
                for (int dz = -LumberjackGrove.REACH; dz <= LumberjackGrove.REACH; dz++) {
                    BlockPos column = new BlockPos(middle.x() + dx, middle.y(), middle.z() + dz);

                    if (!LumberjackGrove.inGrove(middle, column) || !world.isChunkLoaded(column)) {
                        continue;
                    }

                    for (int dy = -GROVE_DEPTH; dy <= GROVE_DEPTH; dy++) {
                        BlockPos at = column.up(dy);

                        if (world.getBlockState(at).isIn(net.minecraft.registry.tag.BlockTags.SAPLINGS)) {
                            spots.add(at);
                        }
                    }
                }
            }
        });

        int grown = 0;

        for (BlockPos at : spots) {
            if (!world.isChunkLoaded(at)) {
                continue;
            }

            for (int step = 0; step < GROVE_STEPS && BenchPassives.growAt(world, at, true); step++) {
                grown++;
            }
        }

        return grown;
    }

    /** A folha sem tronco perto da bancada do lenhador cai, como cairia sozinha (Regra 533). */
    static int dropLooseLeaves(ServerWorld world, Colony colony) {
        int dropped = 0;

        for (BlockPos bench : BenchPresence.of(world, colony, ProfessionType.LUMBERJACK)) {
            for (int dx = -LEAF_REACH; dx <= LEAF_REACH && dropped < LEAVES_PER_PASS; dx++) {
                for (int dz = -LEAF_REACH; dz <= LEAF_REACH && dropped < LEAVES_PER_PASS; dz++) {
                    int x = bench.getX() + dx;
                    int z = bench.getZ() + dz;

                    if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                        continue;
                    }

                    int ground = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);

                    for (int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z) - 1; y >= ground; y--) {
                        BlockPos at = new BlockPos(x, y, z);
                        BlockState state = world.getBlockState(at);

                        if (state.getBlock() instanceof LeavesBlock && !state.get(LeavesBlock.PERSISTENT)
                                && state.get(LeavesBlock.DISTANCE) == LeavesBlock.MAX_DISTANCE) {
                            Block.dropStacks(state, world, at);
                            world.removeBlock(at, false);
                            dropped++;
                        }
                    }
                }
            }
        }

        return dropped;
    }

    /** As plantações da vila (Regra 534). */
    static List<Building> farms(Colony colony) {
        return VillageColonyMod.BUILDINGS.ofColony(colony.id()).stream()
                .filter(building -> BlueprintKind.isFarm(building.blueprint()))
                .toList();
    }

    /** Um passo de crescimento em plantas sorteadas de cada plantação da vila (Regra 534). */
    static int growFarms(ServerWorld world, Colony colony) {
        if (!BenchPresence.has(world, colony, ProfessionType.FARMER)) {
            return 0;
        }

        int grown = 0;

        for (Building farm : farms(colony)) {
            for (int sample = 0; sample < BenchPassives.SAMPLES; sample++) {
                int x = world.getRandom().nextBetween(farm.min().x(), farm.max().x());
                int z = world.getRandom().nextBetween(farm.min().z(), farm.max().z());

                if (cropIn(world, farm, x, z).filter(at -> BenchPassives.growAt(world, at, false)).isPresent()) {
                    grown++;
                }
            }
        }

        return grown;
    }

    /**
     * A farinha de osso da compostagem posta nas plantas das plantações da vila, uma por planta que ainda cresce
     * (Regra 534).
     *
     * @return quantas foram usadas; o resto vai ao baú
     */
    static int fertilize(ServerWorld world, Colony colony, int meals) {
        int used = 0;

        for (Building farm : farms(colony)) {
            for (int x = farm.min().x(); x <= farm.max().x() && used < meals; x++) {
                for (int z = farm.min().z(); z <= farm.max().z() && used < meals; z++) {
                    java.util.Optional<BlockPos> crop = cropIn(world, farm, x, z);

                    if (crop.isPresent()) {
                        BlockState state = world.getBlockState(crop.get());
                        ((CropBlock) state.getBlock()).grow(world, world.getRandom(), crop.get(), state);
                        world.syncWorldEvent(WorldEvents.BONE_MEAL_USED, crop.get(), 15);
                        used++;
                    }
                }
            }
        }

        return used;
    }

    /** A planta que ainda cresce nesta coluna da plantação, entre o chão e o alto da caixa dela. */
    private static java.util.Optional<BlockPos> cropIn(ServerWorld world, Building farm, int x, int z) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) {
            return java.util.Optional.empty();
        }

        for (int y = farm.min().y() - 1; y <= farm.max().y() + 1; y++) {
            BlockPos at = new BlockPos(x, y, z);
            BlockState state = world.getBlockState(at);

            if (state.getBlock() instanceof CropBlock crop && !crop.isMature(state)) {
                return java.util.Optional.of(at);
            }
        }

        return java.util.Optional.empty();
    }
}
