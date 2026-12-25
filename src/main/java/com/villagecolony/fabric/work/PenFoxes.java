package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.PenFloors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.passive.FoxEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A raposa não entra no curral — Regra 679. Ela pula a cerca atrás da galinha e do coelho; quando passa por cima do chão
 * de um curral, volta para o último lugar em que pisou fora dele e larga a caça. A raposa na corda ou num veículo entra
 * com quem a leva, e a que já nasceu ou acordou lá dentro fica.
 */
public final class PenFoxes {

    /** A que altura do chão do curral a raposa no meio do pulo ainda conta como dentro dele. */
    private static final int LEAP_HEIGHT = 4;

    /** Raposa carregada → o último lugar firme fora de curral; nulo enquanto ela não pisou fora. */
    private static final Map<FoxEntity, Vec3d> OUTSIDE = new HashMap<>();

    static {
        ServerMemory.register(PenFoxes.class, OUTSIDE::clear);
    }

    private PenFoxes() {
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof FoxEntity fox) {
                OUTSIDE.put(fox, null);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof FoxEntity fox) {
                OUTSIDE.remove(fox);
            }
        });
        ServerTickEvents.END_WORLD_TICK.register(PenFoxes::tick);
    }

    static void tick(ServerWorld world) {
        for (FoxEntity fox : List.copyOf(OUTSIDE.keySet())) {
            if (fox.getWorld() != world || !fox.isAlive()) {
                continue;
            }

            if (fox.isLeashed() || fox.hasVehicle()) {
                OUTSIDE.put(fox, null);
            } else if (!isOverPen(fox.getBlockPos())) {
                if (fox.isOnGround() && !world.getBlockState(fox.getBlockPos().down()).isIn(BlockTags.FENCES)
                        && !world.getBlockState(fox.getBlockPos().down()).isIn(BlockTags.FENCE_GATES)) {
                    OUTSIDE.put(fox, fox.getPos());
                }
            } else if (OUTSIDE.get(fox) != null) {
                sendBack(fox, OUTSIDE.get(fox));
            }
        }
    }

    private static boolean isOverPen(BlockPos feet) {
        for (int down = 0; down <= LEAP_HEIGHT; down++) {
            if (PenFloors.isPenFloor(feet.down(down))) {
                return true;
            }
        }

        return false;
    }

    private static void sendBack(FoxEntity fox, Vec3d outside) {
        VillageColonyMod.LOGGER.debug("Fox {} leapt into a pen at {} and went back out",
                fox.getUuid().toString().substring(0, 8), fox.getBlockPos().toShortString());
        fox.setTarget(null);
        fox.getNavigation().stop();
        fox.setVelocity(Vec3d.ZERO);
        fox.requestTeleport(outside.x, outside.y, outside.z);
    }
}
