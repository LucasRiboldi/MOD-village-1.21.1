package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.Comparator;

/** Regra 475. O acesso e a segurança usam as passagens da própria mina, inclusive em mundos antigos. */
final class MineRefuge {
    private MineRefuge() {
    }

    static void guideChildren(ServerWorld world) {
        for (var id : com.villagecolony.fabric.brain.MineArea.childrenToGuide()) {
            if (!(world.getEntity(id) instanceof VillagerEntity villager) || !villager.isBaby()) {
                continue;
            }
            for (Mine mine : VillageColonyMod.MINES.all()) {
                if (MineWalk.inside(mine, villager.getBlockPos())) {
                    walk(villager, MineWalk.exit(world, mine, villager.getBlockPos()));
                    break;
                }
            }
        }
    }

    static void closeDoor(ServerWorld world, MineBunker room) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(room.door().get(0));
        var state = world.getBlockState(at);
        if (state.getBlock() instanceof DoorBlock door && state.get(DoorBlock.OPEN)
                && world.getEntitiesByClass(LivingEntity.class, new Box(at).stretch(0, 1, 0).expand(0.2),
                        LivingEntity::isAlive).isEmpty()) {
            door.setOpen(null, world, state, at, false);
        }
    }

    static boolean threatened(VillagerEntity miner) {
        return !WorkHours.isCalm(miner) || miner.getBrain().hasMemoryModule(MemoryModuleType.NEAREST_HOSTILE);
    }

    static boolean flee(ServerWorld world, Mine mine, VillagerEntity miner) {
        if (!threatened(miner)) {
            return false;
        }
        MinerHands.pause(miner);
        BlockPos here = miner.getBlockPos();
        for (MineBunker room : mine.graph().bunkers().stream()
                .sorted(Comparator.comparingDouble(b -> here.getSquaredDistance(MinecraftTypeAdapter.toBlockPos(b.wall()))))
                .toList()) {
            if (enter(world, mine, miner, here, room)) {
                break;
            }
        }
        // Sem abrigo alcançável, preserva a fuga do jogo. Nos dois casos a extração continua suspensa.
        return true;
    }

    private static boolean enter(ServerWorld world, Mine mine, VillagerEntity miner, BlockPos here, MineBunker room) {
        BlockPos safe = MinecraftTypeAdapter.toBlockPos(room.asGallery().cell(room.wall(), 3, 0, 0));
        if (!MineWalk.open(world, safe)) {
            return false;
        }
        if (here.isWithinDistance(safe, 1.5)) {
            miner.getNavigation().stop();
            miner.getBrain().forget(MemoryModuleType.WALK_TARGET);
            return true;
        }
        BlockPos door = MinecraftTypeAdapter.toBlockPos(room.door().get(0));
        var state = world.getBlockState(door);
        if (here.isWithinDistance(door, 2.5) && state.getBlock() instanceof DoorBlock block) {
            block.setOpen(miner, world, state, door, true);
            BlockPos aisle = MinecraftTypeAdapter.toBlockPos(room.asGallery().cell(room.wall(), 2, 0, 0));
            if ((here.equals(door) || here.equals(aisle) || here.equals(MinecraftTypeAdapter.toBlockPos(room.wall())))
                    && MineWalk.open(world, aisle)) {
                walk(miner, safe);
                return true;
            }
        }
        Path path = miner.getNavigation().findPathTo(safe, 0);
        if (path != null && path.reachesTarget()) {
            walk(miner, safe);
            return true;
        }
        BlockPos wall = MinecraftTypeAdapter.toBlockPos(room.wall());
        var leg = MineWalk.toward(world, mine, here, wall);
        if (leg.isPresent()) {
            walk(miner, leg.get().waypoint());
            return true;
        }
        return false;
    }

    private static void walk(VillagerEntity villager, BlockPos target) {
        villager.getBrain().remember(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 0.8F, 0));
    }
}
