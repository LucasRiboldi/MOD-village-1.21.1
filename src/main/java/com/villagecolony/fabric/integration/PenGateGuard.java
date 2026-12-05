package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ServerMemory;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Mantém os animais entregues no lugar enquanto a porteira está aberta (Regra 417, ADR-058). */
public final class PenGateGuard {

    private static final Map<AnimalEntity, BlockPos> RESIDENTS = new WeakHashMap<>();

    static {
        ServerMemory.register(PenGateGuard.class, RESIDENTS::clear);
    }

    private PenGateGuard() {
    }

    /** Aguarda a passagem livre para não imobilizar um morador que impediria o fechamento. */
    public static boolean hold(BlockPos gate, List<AnimalEntity> residents) {
        Box entrance = new Box(gate);
        if (residents.stream().anyMatch(animal -> animal.getBoundingBox().intersects(entrance))) {
            return false;
        }

        for (AnimalEntity animal : residents) {
            animal.getNavigation().stop();
            RESIDENTS.put(animal, gate.toImmutable());
        }
        return true;
    }

    public static void release(ServerWorld world, BlockPos gate) {
        RESIDENTS.entrySet().removeIf(entry -> entry.getKey().getWorld() == world
                && entry.getValue().equals(gate));
    }

    /** A física de queda continua. A pausa não muda a IA nem é gravada no mundo. */
    public static Vec3d movement(Entity entity, Vec3d motion) {
        if (!(entity instanceof AnimalEntity animal) || !(animal.getWorld() instanceof ServerWorld world)) {
            return motion;
        }
        BlockPos gate = RESIDENTS.get(animal);
        if (gate == null) {
            return motion;
        }
        var state = world.getBlockState(gate);
        if (!(state.getBlock() instanceof FenceGateBlock) || !state.get(FenceGateBlock.OPEN)) {
            RESIDENTS.remove(animal);
            return motion;
        }
        animal.setVelocity(0, Math.min(0, animal.getVelocity().y), 0);
        return new Vec3d(0, Math.min(0, motion.y), 0);
    }
}
