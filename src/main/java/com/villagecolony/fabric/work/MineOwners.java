package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.data.save.ProfessionPolicySavedData;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.VanillaProfessionGuard;
import com.villagecolony.fabric.integration.VillageFoundation;
import com.villagecolony.fabric.integration.VillagerScanner;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O dono da mina nova — Regra 720, ADR-101: um morador sem ofício, contratado como mineiro quando a obra do segundo arco
 * começa. Pronta a obra, ele mora na casa do arco e abre a mina. Até lá trabalha na mina que há. Sem morador livre, a vila
 * tenta de novo a cada ciclo, e a mina que abre sem dono fica com o mineiro mais perto.
 */
final class MineOwners {

    /** Colônia → a boca da mina cuja obra começou e que ainda não tem morador. */
    private static final Map<UUID, BlockPos> WANTED = new HashMap<>();

    /** Colônia → o dono da segunda mina. */
    private static final Map<UUID, UUID> OWNERS = new HashMap<>();

    static {
        ServerMemory.register(MineOwners.class, () -> {
            WANTED.clear();
            OWNERS.clear();
        });
    }

    private MineOwners() {
    }

    /** A obra da mina nova começou: o dono é contratado já. */
    static void workBegan(ServerWorld world, Colony colony, BlockPos mouth) {
        WANTED.put(colony.id(), mouth.toImmutable());
        OWNERS.remove(colony.id());
        update(world, colony);
    }

    /** Contrata o dono que falta, se já houver morador livre. */
    static void update(ServerWorld world, Colony colony) {
        BlockPos mouth = WANTED.get(colony.id());

        if (mouth != null && idOf(colony.id()).isEmpty()) {
            hire(world, colony.id(), mouth);
        }
    }

    /** Se há mina em obra à espera do morador: a vila precisa de um mineiro a mais que o número de minas. */
    static boolean isWanted(UUID colonyId) {
        return WANTED.containsKey(colonyId);
    }

    /** O dono, enquanto ele vive e é mineiro, mesmo fora da área carregada. */
    static Optional<UUID> idOf(UUID colonyId) {
        return Optional.ofNullable(OWNERS.get(colonyId))
                .filter(owner -> VillageColonyMod.WORKERS.find(owner).filter(worker -> worker.belongsTo(colonyId))
                        .flatMap(Worker::profession).filter(ProfessionType.MINER::equals).isPresent());
    }

    /** A mina aberta tem morador: ele é o dono daqui em diante. */
    static void settled(UUID colonyId, UUID owner) {
        WANTED.remove(colonyId);
        OWNERS.put(colonyId, owner);
    }

    /** A cama e o baú da casa do arco são do dono; quem os pegou antes dele procura outros. */
    static boolean moveIn(ServerWorld world, UUID colonyId, Building home, VillagerEntity owner, List<Worker> workers) {
        if (owner.isSleeping()) {
            return false;
        }
        if (MineWorkSites.bringHome(world, colonyId, home, owner, ProfessionType.MINER, workers)) {
            return true;
        }

        for (Worker worker : workers) {
            if (!(world.getEntity(worker.villagerId()) instanceof VillagerEntity other) || other == owner
                    || other.isSleeping()) {
                continue;
            }

            Optional<BlockPos> bed = BedChoice.homeOf(world, other)
                    .filter(pos -> home.contains(MinecraftTypeAdapter.toColonyPos(pos)));
            Optional<WorkerStorage> chest = VillageColonyMod.STORAGES.of(other.getUuid())
                    .filter(found -> home.contains(found.chestPosition()));

            if (bed.isPresent() && chest.isPresent()) {
                other.releaseTicketFor(MemoryModuleType.HOME);
                other.getBrain().forget(MemoryModuleType.HOME);
                VillageColonyMod.STORAGES.remove(other.getUuid());
                owner.releaseTicketFor(MemoryModuleType.HOME);
                owner.getBrain().forget(MemoryModuleType.HOME);
                VillageFoundation.giveHome(world, owner, bed.get());
                MineWorkSites.setChest(world, colonyId, owner, Optional.of(ProfessionType.MINER),
                        chest.get().chestPosition());
                return true;
            }
        }

        return false;
    }

    private static void hire(ServerWorld world, UUID colonyId, BlockPos mouth) {
        if (!ProfessionPolicySavedData.get(world.getServer()).policies().policyOf(ProfessionType.MINER).enabled()) {
            return;
        }

        VillageColonyMod.WORKERS.ofColony(colonyId).stream()
                .filter(worker -> !worker.hasProfession() && !worker.isBetweenTrades()
                        && !worker.isShunning(ProfessionType.MINER))
                .map(worker -> world.getEntity(worker.villagerId()))
                .filter(VillagerEntity.class::isInstance).map(VillagerEntity.class::cast)
                .filter(VillagerScanner::canWork)
                .min(Comparator.comparingDouble(villager -> villager.squaredDistanceTo(mouth.toCenterPos())))
                .ifPresent(villager -> {
                    VillageColonyMod.WORKERS.find(villager.getUuid()).orElseThrow().assign(ProfessionType.MINER);
                    OWNERS.put(colonyId, villager.getUuid());
                    VanillaProfessionGuard.sweep(world, colonyId);
                    VillageColonyMod.LOGGER.info("VC_HIRED version=1 colony={} worker={} trade={} reason=mine_owner mouth={} rule=720",
                            colonyId.toString().substring(0, 8), villager.getUuid().toString().substring(0, 8),
                            ProfessionType.MINER, mouth.toShortString());
                });
    }
}
