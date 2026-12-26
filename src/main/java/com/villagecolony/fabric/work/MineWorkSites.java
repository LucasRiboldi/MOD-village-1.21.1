package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.core.worker.service.ProfessionDemand;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestMarker;
import com.villagecolony.fabric.integration.ChestScanner;
import com.villagecolony.fabric.integration.VillageFoundation;
import net.minecraft.block.BedBlock;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.world.poi.PointOfInterest;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** O morador da casa junto ao segundo arco trabalha na mina dessa casa. */
final class MineWorkSites {

    private record Resident(UUID worker, UUID mine) {
    }

    private static final Map<UUID, Resident> RESIDENTS = new HashMap<>();

    static {
        ServerMemory.register(MineWorkSites.class, RESIDENTS::clear);
    }

    private MineWorkSites() {
    }

    static Optional<Mine> forWorker(UUID colonyId, @org.jspecify.annotations.Nullable UUID workerId) {
        Resident resident = RESIDENTS.get(colonyId);
        if (resident != null && resident.worker().equals(workerId)) {
            return VillageColonyMod.MINES.byId(resident.mine())
                    .filter(mine -> mine.colonyId().equals(colonyId))
                    .or(() -> VillageColonyMod.MINES.of(colonyId));
        }
        return VillageColonyMod.MINES.of(colonyId);
    }

    static UUID idOf(UUID colonyId, @org.jspecify.annotations.Nullable UUID workerId) {
        return forWorker(colonyId, workerId).map(Mine::id).orElse(colonyId);
    }

    static Optional<Mine> byIdOrPrimary(UUID id) {
        return VillageColonyMod.MINES.of(id).or(() -> VillageColonyMod.MINES.byId(id));
    }

    static void update(ServerWorld world, Colony colony) {
        MineOwners.update(world, colony);
        SecondMineCamp.activate(world, colony);
        List<Mine> mines = VillageColonyMod.MINES.inColony(colony.id());
        mines.forEach(mine -> MineGuard.check(world, mine)); // Regra 751: a mina parada também é cuidada
        // Cada arco de mina tem o mineiro dele (Regra 491), e a mina em obra também (Regra 720).
        int miningPosts = mines.size() + (MineOwners.isWanted(colony.id()) && mines.size() < 2 ? 1 : 0);
        ProfessionDemand.setFloor(colony.id(), ProfessionType.MINER, miningPosts);
        // Com todas as minas esgotadas, só ficam os que ela já pede (Regra 606).
        ProfessionDemand.setCap(colony.id(), ProfessionType.MINER, !mines.isEmpty()
                && mines.stream().allMatch(MineExtensions::isSpent) ? miningPosts : Integer.MAX_VALUE);
        if (mines.size() < 2) {
            assign(colony.id(), null, null);
            return;
        }

        Mine mine = mines.getLast();
        mine.camp().ifPresent(camp -> SecondMineCamp.remember(world, colony, camp));
        Optional<Building> house = houseOf(world, colony.id(), mine);
        if (house.isEmpty()) {
            assign(colony.id(), null, null);
            return;
        }

        List<Worker> workers = VillageColonyMod.WORKERS.ofColony(colony.id());
        List<VillagerEntity> miners = workers.stream()
                .filter(worker -> worker.profession().filter(ProfessionType.MINER::equals).isPresent())
                .map(worker -> world.getEntity(worker.villagerId()))
                .filter(VillagerEntity.class::isInstance)
                .map(VillagerEntity.class::cast)
                .filter(villager -> villager.isAlive() && !villager.isBaby())
                .toList();
        Building home = house.get();
        Optional<UUID> owner = MineOwners.idOf(colony.id());
        if (owner.isPresent()) {
            if (world.getEntity(owner.get()) instanceof VillagerEntity villager && villager.isAlive()
                    && BedChoice.homeOf(world, villager).filter(at -> MineWalk.inRoom(mine, at)
                            || home.contains(MinecraftTypeAdapter.toColonyPos(at))).isEmpty()
                    && MineOwners.moveIn(world, colony.id(), home, villager, workers)) {
                logResident(colony, mine, villager);
            }
            MineOwners.settled(colony.id(), owner.get());
            assign(colony.id(), mine.id(), owner.get());
            return;
        }
        // O titular mantém o baú e a mina ao dormir no bunker (ADR-080), inclusive após recarga.
        Optional<VillagerEntity> resident = miners.stream()
                .filter(villager -> BedChoice.homeOf(world, villager)
                        .filter(at -> MineWalk.inRoom(mine, at)).isPresent())
                .findFirst()
                .or(() -> miners.stream()
                        .filter(villager -> BedChoice.homeOf(world, villager).map(MinecraftTypeAdapter::toColonyPos)
                                .filter(home::contains).isPresent())
                        .findFirst());

        if (resident.isEmpty()) {
            resident = settle(world, colony, mine, home, miners, workers);
        }
        resident.ifPresent(found -> MineOwners.settled(colony.id(), found.getUuid()));
        assign(colony.id(), mine.id(), resident.map(VillagerEntity::getUuid).orElse(null));
    }

    private static Optional<Building> houseOf(ServerWorld world, UUID colonyId, Mine mine) {
        List<Building> buildings = VillageColonyMod.BUILDINGS.ofColony(colonyId);
        if (mine.camp().isPresent()) {
            UUID id = mine.camp().get().buildingId();
            return buildings.stream().filter(Building::finished).filter(building -> building.id().equals(id))
                    .findFirst();
        }

        // Uma mina primária que entrou pela fusão conserva a casa mais próxima da sua boca.
        BlockPos mouth = MinecraftTypeAdapter.toBlockPos(MineEntrance.surfaceOf(world, colonyId, mine));
        return buildings.stream().filter(Building::finished)
                .filter(building -> MineHomePlans.isMinerHouse(building.blueprint()) && MineHomePlans.near(mouth, building))
                .min(Comparator.comparingDouble(building ->
                        mouth.getSquaredDistance(MinecraftTypeAdapter.toBlockPos(building.min()))));
    }

    private static Optional<VillagerEntity> settle(ServerWorld world, Colony colony, Mine mine, Building home,
                                                     List<VillagerEntity> miners, List<Worker> workers) {
        BlockPos anchor = MinecraftTypeAdapter.toBlockPos(home.min());
        Optional<VillagerEntity> candidate = miners.stream().filter(villager -> !villager.isSleeping())
                .min(Comparator.comparingDouble(villager -> villager.squaredDistanceTo(anchor.toCenterPos())));
        if (candidate.isEmpty()) {
            return Optional.empty();
        }

        VillagerEntity miner = candidate.get();

        if (!bringHome(world, colony.id(), home, miner, ProfessionType.MINER, workers)) {
            return Optional.empty();
        }
        logResident(colony, mine, miner);
        return candidate;
    }

    private static void logResident(Colony colony, Mine mine, VillagerEntity miner) {
        VillageColonyMod.LOGGER.info("VC_SECOND_MINE_RESIDENT colony={} mine={} miner={}",
                colony.id(), mine.id(), miner.getUuid());
    }

    /** Dá a este aldeão a cama e o baú desta casa: os livres, ou os de quem dorme nela, que fica com os dele. */
    static boolean bringHome(ServerWorld world, UUID colonyId, Building home, VillagerEntity villager,
                             ProfessionType trade, List<Worker> workers) {
        BlockPos anchor = MinecraftTypeAdapter.toBlockPos(home.min());
        PointOfInterestStorage pois = world.getPointOfInterestStorage();
        int range = Math.max(home.max().x() - home.min().x(), home.max().z() - home.min().z()) + 1;
        Optional<BlockPos> bed = pois.getInSquare(type -> type.matchesKey(PointOfInterestTypes.HOME), anchor, range,
                        PointOfInterestStorage.OccupationStatus.HAS_SPACE)
                .map(PointOfInterest::getPos)
                .filter(pos -> home.contains(MinecraftTypeAdapter.toColonyPos(pos)))
                .filter(world::isChunkLoaded)
                .filter(pos -> world.getBlockState(pos).getBlock() instanceof BedBlock)
                .findFirst();
        return bed.map(pos -> move(world, colonyId, home, villager, trade, pos)).orElseGet(
                () -> swap(world, colonyId, home, villager, trade, workers));
    }

    private static boolean move(ServerWorld world, UUID colonyId, Building home, VillagerEntity miner, ProfessionType trade,
                                BlockPos bed) {
        return ChestScanner.freeChestBeside(world, bed, VillageColonyMod.STORAGES, Optional.of(trade))
                .filter(chest -> home.contains(MinecraftTypeAdapter.toColonyPos(chest)))
                .map(chest -> {
                    VillageFoundation.giveHome(world, miner, bed);
                    setChest(world, colonyId, miner, Optional.of(trade),
                            MinecraftTypeAdapter.toColonyPos(chest));
                    return true;
                }).orElse(false);
    }

    /** Se o Vanilla já deu a cama, troca com o próprio mineiro para conservar as duas moradias. */
    private static boolean swap(ServerWorld world, UUID colonyId, Building home, VillagerEntity miner, ProfessionType trade,
                                List<Worker> workers) {
        Optional<BlockPos> oldBed = BedChoice.homeOf(world, miner)
                .filter(world::isChunkLoaded)
                .filter(pos -> world.getBlockState(pos).getBlock() instanceof BedBlock);
        Optional<WorkerStorage> oldStorage = VillageColonyMod.STORAGES.of(miner.getUuid());
        if (oldBed.isEmpty() || oldStorage.isEmpty()) {
            return false;
        }

        for (Worker worker : workers) {
            if (!(world.getEntity(worker.villagerId()) instanceof VillagerEntity other)
                    || other == miner || !other.isAlive() || other.isSleeping()) {
                continue;
            }
            Optional<BlockPos> bed = BedChoice.homeOf(world, other).filter(world::isChunkLoaded)
                    .filter(pos -> home.contains(MinecraftTypeAdapter.toColonyPos(pos)))
                    .filter(pos -> world.getBlockState(pos).getBlock() instanceof BedBlock);
            Optional<WorkerStorage> storage = VillageColonyMod.STORAGES.of(other.getUuid())
                    .filter(found -> home.contains(found.chestPosition()));
            if (bed.isEmpty() || storage.isEmpty()) {
                continue;
            }

            miner.releaseTicketFor(MemoryModuleType.HOME);
            miner.getBrain().forget(MemoryModuleType.HOME);
            VillageFoundation.giveHome(world, other, oldBed.get());
            VillageFoundation.giveHome(world, miner, bed.get());
            setChest(world, colonyId, other, worker.profession(), oldStorage.get().chestPosition());
            setChest(world, colonyId, miner, Optional.of(trade), storage.get().chestPosition());
            return true;
        }
        return false;
    }

    static void setChest(ServerWorld world, UUID colonyId, VillagerEntity villager,
                                 Optional<ProfessionType> profession, ColonyPos chest) {
        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));
        profession.ifPresent(type -> ChestMarker.markHomeAt(world, MinecraftTypeAdapter.toBlockPos(chest), type,
                villager, colonyId));
    }

    private static void assign(UUID colonyId, @org.jspecify.annotations.Nullable UUID mineId,
                               @org.jspecify.annotations.Nullable UUID workerId) {
        Resident previous = RESIDENTS.get(colonyId);
        Resident next = workerId == null ? null : new Resident(workerId, java.util.Objects.requireNonNull(mineId));
        if (java.util.Objects.equals(previous, next)) {
            return;
        }
        if (previous != null) {
            resetTarget(previous.worker());
        }
        if (next == null) {
            RESIDENTS.remove(colonyId);
        } else {
            RESIDENTS.put(colonyId, next);
            resetTarget(next.worker());
        }
    }

    private static void resetTarget(UUID workerId) {
        MinerWork.Job job = MinerWork.JOBS.get(workerId);
        if (job != null) {
            MinerHands.release(workerId, job);
            job.stepDown = null;
            job.accessDetour = false;
        }
        MineClaims.release(workerId);
    }
}
