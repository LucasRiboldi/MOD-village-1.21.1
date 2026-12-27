package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.BlueprintKind;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/** Colheita de melancia e abóbora com haste viva e semeadura nas fazendas (Regra 478). */
public final class StemFruit {

    private static final int RESCAN_TICKS = 200;

    private StemFruit() {
    }

    public static boolean isFruit(BlockState state) {
        return state.isOf(Blocks.MELON) || state.isOf(Blocks.PUMPKIN);
    }

    public static boolean isSeed(Item item) {
        return item == Items.MELON_SEEDS || item == Items.PUMPKIN_SEEDS;
    }

    /** Revalida a lavoura ou o fruto imediatamente antes da colheita (Regra 478). */
    public static boolean canHarvest(ServerWorld world, UUID colonyId, BlockPos at) {
        if (!world.isChunkLoaded(at)) {
            return false;
        }
        BlockState state = world.getBlockState(at);
        return !ItemCeiling.stopsCrop(colonyId, state) // o que está no teto da vila fica no pé (Regra 432)
                && (CropPatch.isRipe(state) || canHarvestFruit(world, colonyId, at, state));
    }

    private static boolean canHarvestFruit(ServerWorld world, UUID colonyId, BlockPos fruit, BlockState state) {
        if (!isFruit(state) || PenFloors.isPenFloor(fruit)) {
            return false;
        }

        Colony colony = VillageColonyMod.COLONIES.find(colonyId).orElse(null);
        VillageBounds bounds = colony == null ? null : colony.bounds().orElse(null);

        if (bounds == null || !bounds.containsColumn(fruit.getX(), fruit.getZ())) {
            return false;
        }

        Block attached = state.isOf(Blocks.MELON) ? Blocks.ATTACHED_MELON_STEM : Blocks.ATTACHED_PUMPKIN_STEM;

        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos stem = fruit.offset(direction);

            if (!world.isChunkLoaded(stem) || PenFloors.isPenFloor(stem)) {
                continue;
            }

            BlockState growth = world.getBlockState(stem);
            if (growth.isOf(attached) && growth.get(Properties.HORIZONTAL_FACING) == direction.getOpposite()
                    && CropPatch.isFarmland(world.getBlockState(stem.down()))) {
                return BlockProtection.mayBreak(world, fruit, state)
                        || inStandingFarm(world, colonyId, bounds, fruit, stem);
            }
        }

        return false;
    }

    private static boolean inStandingFarm(ServerWorld world, UUID colonyId, VillageBounds bounds, BlockPos fruit, BlockPos stem) {
        ColonyPos crop = MinecraftTypeAdapter.toColonyPos(fruit);
        if (BlockProtection.protectsWorksite(crop)) {
            return false;
        }

        ColonyPos plant = MinecraftTypeAdapter.toColonyPos(stem);
        if (VillageColonyMod.BUILDINGS.ofColony(colonyId).stream().anyMatch(farm ->
                farm.finished() && BlueprintKind.isFarm(farm.blueprint()) && farm.contains(crop) && farm.contains(plant))) {
            return true;
        }

        BlockBox area = new BlockBox(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ());
        return VillageFarms.within(world, colonyId, area).stream()
                .anyMatch(farm -> farm.box().contains(fruit) && farm.box().contains(stem));
    }

    /** Acrescenta a busca de frutos depois da procura de lavoura madura (Regra 478). */
    static CropPatch.Field include(ServerWorld world, UUID colonyId, BlockPos center, CropPatch.Field crops,
                                   Predicate<BlockPos> eligible) {
        if (crops.ripe().isPresent()) {
            return crops;
        }
        Optional<BlockPos> fruit = survey(world, colonyId, center, eligible);
        return new CropPatch.Field(fruit.orElse(null), crops.nearestPlot(),
                fruit.isEmpty() && (crops.incomplete() || RingSweep.pausedAt(colonyId, RingSweep.Scan.STEM_FRUIT).isPresent()));
    }

    /** Percorre a superfície da caixa inteira em passagens limitadas, inclusive encostas altas (Regra 478). */
    private static Optional<BlockPos> survey(ServerWorld world, UUID colonyId, BlockPos center,
                                             Predicate<BlockPos> eligible) {
        VillageBounds bounds = VillageColonyMod.COLONIES.find(colonyId).flatMap(Colony::bounds).orElse(null);

        if (bounds == null) {
            return Optional.empty();
        }

        int radius = Math.max(Math.max(Math.abs(center.getX() - bounds.minX()), Math.abs(center.getX() - bounds.maxX())),
                Math.max(Math.abs(center.getZ() - bounds.minZ()), Math.abs(center.getZ() - bounds.maxZ())));
        return RingSweep.aroundWithCooldown(colonyId, RingSweep.Scan.STEM_FRUIT, center, radius,
                at -> bounds.containsColumn(at.getX(), at.getZ()), at -> {
                    WorldChunk chunk = world.getChunkManager().getWorldChunk(at.getX() >> 4, at.getZ() >> 4);

                    if (chunk == null) {
                        return Optional.empty();
                    }

                    BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at).down();
                    return eligible.test(top) && canHarvestFruit(world, colonyId, top, chunk.getBlockState(top))
                            ? Optional.of(top) : Optional.empty();
                }, world.getTime(), RESCAN_TICKS);
    }

    /** Um canteiro da fazenda com espaço para o fruto também dentro da propriedade. */
    public static boolean hasRoom(ServerWorld world, BlockBox farm, BlockPos plot) {
        if (!farm.contains(plot) || PenFloors.isPenFloor(plot.up())) {
            return false;
        }

        for (Direction direction : Direction.Type.HORIZONTAL) {
            BlockPos side = plot.offset(direction);

            if (farm.contains(side) && world.isChunkLoaded(side) && world.getBlockState(side.up()).isAir()
                    && !PenFloors.isPenFloor(side.up())
                    && (world.getBlockState(side).isIn(BlockTags.DIRT) || CropPatch.isFarmland(world.getBlockState(side)))) {
                return true;
            }
        }

        return false;
    }

    public static boolean sow(ServerWorld world, BlockPos plot, Item seed) {
        return isSeed(seed) && CropPatch.isEmptyPlot(world, plot) && world.setBlockState(plot.up(),
                (seed == Items.MELON_SEEDS ? Blocks.MELON_STEM : Blocks.PUMPKIN_STEM).getDefaultState(), Block.NOTIFY_ALL);
    }
}
