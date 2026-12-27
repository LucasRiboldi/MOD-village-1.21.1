package com.villagecolony.fabric.brain;

import net.minecraft.block.BedBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.task.SingleTickTask;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

/**
 * Permite refazer o caminho de descanso sem liberar uma cama válida (Regra 579) e guarda a reserva de quem dorme (Regra
 * 610). O Vanilla, ao achar a cama ocupada, esquece a cama e solta a reserva dela
 * ({@code ForgetCompletedPointOfInterestTask}); a reserva é de quem dorme ali, e solta ela chama outro aldeão para a mesma
 * cama. Aqui quem chegou só esquece.
 */
final class KeepValidHomeTask extends SingleTickTask<VillagerEntity> {

    /** Prazo da caminhada Vanilla até HOME em {@code VillagerTaskListProvider.createRestTasks}. */
    private static final long HOME_WALK_TIMEOUT = 1_200;

    @Override
    public boolean trigger(ServerWorld world, VillagerEntity villager, long time) {
        if (yieldToSleeper(world, villager)) {
            return true;
        }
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

    /** Quem está de pé e tem a cama de um aldeão que dorme esquece a cama; a reserva fica com quem dorme. */
    private static boolean yieldToSleeper(ServerWorld world, VillagerEntity villager) {
        if (villager.isSleeping()) {
            return false;
        }
        var home = villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME)
                .filter(bed -> bed.dimension().equals(world.getRegistryKey()) && world.isChunkLoaded(bed.pos()));
        if (home.isEmpty()) {
            return false;
        }
        BlockPos head = home.get().pos();
        var state = world.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock) || !state.get(BedBlock.OCCUPIED)) {
            return false;
        }
        var sleeper = world.getEntitiesByClass(VillagerEntity.class, new Box(head).expand(1), other -> other != villager
                && other.isAlive() && other.getSleepingPosition().filter(head::equals).isPresent()).stream().findFirst();
        if (sleeper.isEmpty()) {
            return false;
        }

        villager.getBrain().forget(MemoryModuleType.HOME);
        var storage = world.getPointOfInterestStorage();
        if (storage.getType(head).isPresent() && storage.getFreeTickets(head) > 0) {
            storage.getPosition(type -> type.matchesKey(PointOfInterestTypes.HOME), (type, at) -> at.equals(head), head, 1);
        }
        if (sleeper.get().getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME).isEmpty()) {
            sleeper.get().getBrain().remember(MemoryModuleType.HOME, home.get());
        }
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
