package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.Worker;
import net.minecraft.block.BedBlock;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.GlobalPos;

import java.util.Map;
import java.util.WeakHashMap;

/** Regra 572: mede a perda de HOME e o estado observado da cama sem mexer na memória ou no POI. */
final class BedLossLog {

    // A referência fraca deixa o registro expirar junto com o aldeão descarregado.
    private static final Map<VillagerEntity, GlobalPos> HOMES = new WeakHashMap<>();

    static {
        ServerMemory.register(BedLossLog.class, HOMES::clear);
    }

    private BedLossLog() {
    }

    static void sample(ServerWorld world, Worker worker, VillagerEntity villager) {
        var home = villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME);
        if (home.isPresent()) {
            HOMES.put(villager, home.get());
            return;
        }

        GlobalPos lost = HOMES.remove(villager);
        if (lost == null) {
            return;
        }

        VillageColonyMod.LOGGER.info(
                "VC_BED_LOST tick={} colony={} villager={} profession={} pos={} home_dim={} bed={} observed={}",
                world.getTime(), worker.colonyId(), villager.getUuid(),
                worker.profession().map(Enum::name).orElse("none"), villager.getBlockPos().toShortString(),
                lost.dimension().getValue(), lost.pos().toShortString(), observed(world, lost));
    }

    private static String observed(ServerWorld world, GlobalPos lost) {
        if (!lost.dimension().equals(world.getRegistryKey())) {
            return "other_dimension";
        }
        var pos = lost.pos();
        var chunk = world.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) {
            return "chunk_unloaded";
        }
        var state = chunk.getBlockState(pos);
        if (!(state.getBlock() instanceof BedBlock)) {
            return "bed_missing";
        }
        boolean shared = HOMES.keySet().stream().anyMatch(other -> other != null && other.isAlive()
                && other.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME).filter(lost::equals).isPresent());
        return "bed_present,occupied=" + state.get(BedBlock.OCCUPIED) + ",shared_home=" + shared
                + ",free_tickets=" + world.getPointOfInterestStorage().getFreeTickets(pos);
    }
}
