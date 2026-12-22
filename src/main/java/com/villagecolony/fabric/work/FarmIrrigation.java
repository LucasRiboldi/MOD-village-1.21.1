package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.BlueprintKind;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.EditLedger;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Contém a irrigação nas roças aprovadas, na obra e na primeira ronda do dia (Regra 31). */
final class FarmIrrigation {

    private record Farm(UUID colony, BlockBox box) { }

    private static final Map<Farm, Long> CHECKED = new HashMap<>();

    static {
        ServerMemory.register(FarmIrrigation.class, CHECKED::clear);
    }

    private FarmIrrigation() { }

    static boolean isIrrigation(ConstructionProject project, BlockState state) {
        return state.isOf(Blocks.WATER) && BlueprintKind.isFarm(project.blueprint().id());
    }

    /** Prepara a calha inteira antes de pôr qualquer fonte. Uma fonte vizinha da planta ainda pode estar vazia. */
    static boolean prepare(ServerWorld world, ConstructionProject project) {
        Set<BlockPos> sources = new HashSet<>();
        project.blueprint().blocks().stream()
                .filter(block -> block.block().namespace().equals("minecraft") && block.block().path().equals("water"))
                .map(project::worldPositionOf)
                .map(MinecraftTypeAdapter::toBlockPos)
                .forEach(sources::add);
        return seal(world, project.colonyId(), sources, null);
    }

    static void checkOnFirstRound(ServerWorld world, UUID colony, VillagerEntity farmer) {
        if (WorkHours.isWorkTime(world, farmer)) {
            checkOnFirstRound(world, colony, farmer.getUuid());
        }
    }

    static void checkOnFirstRound(ServerWorld world, UUID colony, UUID farmer) {
        var owned = FarmOwners.farmOf(farmer);
        if (owned.isEmpty()) {
            return;
        }

        BlockBox box = owned.get();
        Farm farm = new Farm(colony, box);
        long day = BoneMealRound.dayOf(world);
        if (CHECKED.getOrDefault(farm, Long.MIN_VALUE) == day) {
            return;
        }
        for (int x = (box.getMinX() - 1) >> 4; x <= (box.getMaxX() + 1) >> 4; x++) {
            for (int z = (box.getMinZ() - 1) >> 4; z <= (box.getMaxZ() + 1) >> 4; z++) {
                if (!world.isChunkLoaded(x, z)) {
                    return;
                }
            }
        }

        CHECKED.keySet().removeIf(previous -> CHECKED.get(previous) < day);
        CHECKED.put(farm, day);
        Set<BlockPos> sources = new HashSet<>();
        for (BlockPos at : BlockPos.iterate(box.getMinX(), box.getMinY() - 1, box.getMinZ(),
                box.getMaxX(), box.getMaxY() + 1, box.getMaxZ())) {
            if (world.getBlockState(at).isOf(Blocks.WATER) && world.getFluidState(at).isStill()) {
                sources.add(at.toImmutable());
            }
        }
        // Só fonte junto de canteiro. Fontes vizinhas na mesma roça fazem parte da mesma calha.
        Set<BlockPos> irrigation = new HashSet<>();
        var connected = new ArrayList<BlockPos>();
        sources.stream().filter(at -> nearBed(world, at)).forEach(connected::add);
        for (int index = 0; index < connected.size(); index++) {
            BlockPos source = connected.get(index);
            if (!irrigation.add(source)) {
                continue;
            }
            for (Direction face : Direction.Type.HORIZONTAL) {
                BlockPos neighbor = source.offset(face);
                if (sources.contains(neighbor) && !irrigation.contains(neighbor)) {
                    connected.add(neighbor);
                }
            }
        }
        // Uma calha protegida não impede a manutenção das outras fontes.
        boolean contained = true;
        for (BlockPos source : irrigation) {
            contained &= seal(world, colony, Set.of(source), box, irrigation);
        }
        if (!contained) {
            VillageColonyMod.LOGGER.info("VC_FARM_WATER_WAIT colony={} farm={} reason=protected_or_unsupported", colony, box);
        }
    }

    private static boolean nearBed(ServerWorld world, BlockPos at) {
        for (Direction face : Direction.Type.HORIZONTAL) {
            if (world.getBlockState(at.offset(face)).isOf(Blocks.FARMLAND)) {
                return true;
            }
        }
        return false;
    }

    private static boolean seal(ServerWorld world, UUID colony, Set<BlockPos> sources, BlockBox farm) {
        return seal(world, colony, sources, farm, sources);
    }

    private static boolean seal(ServerWorld world, UUID colony, Set<BlockPos> sources, BlockBox farm,
                                Set<BlockPos> channels) {
        Set<BlockPos> dirt = new HashSet<>();
        for (BlockPos source : sources) {
            for (Direction face : Direction.values()) {
                if (face == Direction.UP) {
                    continue;
                }
                BlockPos at = source.offset(face);
                if (channels.contains(at)) {
                    continue;
                }
                if (!world.isInBuildLimit(at) || !world.isChunkLoaded(at)) {
                    return false;
                }
                BlockState state = world.getBlockState(at);
                if (state.isOf(Blocks.FARMLAND) || (state.getFluidState().isEmpty()
                        && state.isSideSolidFullSquare(world, at, face.getOpposite()))) {
                    continue;
                }
                if (!maySeal(world, at, state, farm)) {
                    return false;
                }
                dirt.add(at);
            }
        }
        for (BlockPos at : dirt) {
            BlockState state = Blocks.DIRT.getDefaultState();
            world.setBlockState(at, state, Block.NOTIFY_ALL);
            EditLedger.mod(world, at, state, "farm_irrigation");
            VillageColonyMod.LOGGER.info("VC_FARM_WATER_EDGE colony={} at={}", colony, at.toShortString());
        }
        return true;
    }

    private static boolean maySeal(ServerWorld world, BlockPos at, BlockState state, BlockBox farm) {
        BlockPos below = at.down();
        boolean inside = farm != null && farm.contains(at);
        return (state.isAir() || (state.isOf(Blocks.WATER) && !state.getFluidState().isStill()))
                && !EditLedger.isPlayers(at)
                && world.isInBuildLimit(below)
                && world.getBlockState(below).isSideSolidFullSquare(world, below, Direction.UP)
                && (inside || BlockProtection.mayBuildOver(world, at, state))
                && world.getOtherEntities(null, new Box(at)).isEmpty();
    }
}
