package com.villagecolony.fabric.brain;

import net.minecraft.block.BedBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.task.SingleTickTask;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

/** Permite refazer o caminho de descanso sem liberar uma cama válida (Regra 579). */
final class KeepValidHomeTask extends SingleTickTask<VillagerEntity> {

    /** Prazo da caminhada Vanilla até HOME em {@code VillagerTaskListProvider.createRestTasks}. */
    private static final long HOME_WALK_TIMEOUT = 1_200;

    @Override
    public boolean trigger(ServerWorld world, VillagerEntity villager, long time) {
        var brain = villager.getBrain();
        var failedSince = brain.getOptionalRegisteredMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        if (failedSince.isEmpty() || time - failedSince.get() <= HOME_WALK_TIMEOUT
                || villager.isBaby() || villager.isSleeping() || !WorkHours.isOfColony(villager)) {
            return false;
        }
        if (brain.getOptionalRegisteredMemory(MemoryModuleType.HOME)
                .filter(home -> isReservedBed(world, home)).isEmpty()) {
            return false;
        }

        brain.forget(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        return true;
    }

    private static boolean isReservedBed(ServerWorld world, GlobalPos home) {
        BlockPos head = home.pos();
        if (!home.dimension().equals(world.getRegistryKey()) || !world.isChunkLoaded(head)) {
            return false;
        }
        var headState = world.getBlockState(head);
        if (!(headState.getBlock() instanceof BedBlock) || headState.get(BedBlock.PART) != BedPart.HEAD
                || headState.get(BedBlock.OCCUPIED)) {
            return false;
        }
        var facing = headState.get(BedBlock.FACING);
        BlockPos foot = head.offset(facing.getOpposite());
        if (!world.isChunkLoaded(foot)) {
            return false;
        }
        var footState = world.getBlockState(foot);
        if (!footState.isOf(headState.getBlock()) || footState.get(BedBlock.PART) != BedPart.FOOT
                || footState.get(BedBlock.FACING) != facing) {
            return false;
        }
        return world.getPointOfInterestStorage().getInChunk(type -> type.matchesKey(PointOfInterestTypes.HOME),
                        new ChunkPos(head), PointOfInterestStorage.OccupationStatus.IS_OCCUPIED)
                .anyMatch(poi -> poi.getPos().equals(head));
    }
}
