package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CropPatch;
import com.villagecolony.fabric.integration.ItemCeiling;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * A troca da lavoura cheia — Regra 784: a planta madura cujo item está no teto da vila dá lugar à lavoura que a vila tem menos,
 * entre as que têm semente guardada e não estão no teto. A planta tirada não é guardada. {@value #KEEP_PLANTS} pés de cada
 * lavoura ficam, para ela voltar a ser colhida quando o estoque cair.
 */
final class CropSwap {

    static {
        ServerMemory.register(CropSwap.class, CropSwap::clearAll);
    }

    /** Quantos pés da lavoura cheia continuam na roça. */
    static final int KEEP_PLANTS = 16;

    /** Entre duas olhadas sem nada a trocar. */
    private static final long QUIET = 600;

    private static final List<Item> SEEDS = List.of(Items.WHEAT_SEEDS, Items.CARROT, Items.POTATO, Items.BEETROOT_SEEDS);

    private static final Map<UUID, Long> NEXT = new HashMap<>();

    private CropSwap() {
    }

    /**
     * Põe no trabalho dele a planta a trocar mais perto, se há uma.
     *
     * @return se ele vai trocar uma lavoura
     */
    static boolean aim(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage) {
        UUID colonyId = job.task.colonyId();
        long now = world.getTime();

        if (!ItemCeiling.stopsAnyCrop(colonyId) || now < NEXT.getOrDefault(colonyId, Long.MIN_VALUE)) {
            return false;
        }

        if (seedFor(world, colonyId, storage.chestPosition()).isPresent()) {
            Predicate<BlockPos> open = FarmShares.openTo(farmer.getUuid(), now);
            Map<Block, Integer> standing = new HashMap<>();
            Map<Block, BlockPos> nearest = new HashMap<>();

            for (BlockPos plot : CropPatch.knownOf(colonyId)) {
                BlockPos plant = plot.up();

                if (!world.isChunkLoaded(plant.getX() >> 4, plant.getZ() >> 4)) {
                    continue;
                }

                BlockState state = world.getBlockState(plant);

                if (!ItemCeiling.stopsCrop(colonyId, state)) {
                    continue;
                }

                standing.merge(state.getBlock(), 1, Integer::sum);

                if (CropPatch.isRipe(state) && open.test(plant) && !FarmerSetAside.isSetAside(farmer.getUuid(), plant, now)) {
                    nearest.merge(state.getBlock(), plant, (one, other) -> one.getSquaredDistance(farmer.getBlockPos())
                            <= other.getSquaredDistance(farmer.getBlockPos()) ? one : other);
                }
            }

            Optional<BlockPos> plant = nearest.entrySet().stream()
                    .filter(entry -> standing.get(entry.getKey()) > KEEP_PLANTS).map(Map.Entry::getValue).findFirst();

            if (plant.isPresent()) {
                job.target = plant.get();
                job.chore = FarmerWork.Chore.SWAP;
                job.stalled = 0;
                return true;
            }
        }

        NEXT.put(colonyId, now + QUIET);

        return false;
    }

    /** Se a planta ainda é madura e de item cheio, e há o que pôr no lugar. */
    static boolean stillWorth(ServerWorld world, UUID colonyId, BlockPos plant, ColonyPos own) {
        BlockState state = world.getBlockState(plant);

        return CropPatch.isRipe(state) && ItemCeiling.stopsCrop(colonyId, state) && seedFor(world, colonyId, own).isPresent();
    }

    static void swap(ServerWorld world, VillagerEntity farmer, FarmerWork.Job job, WorkerStorage storage) {
        UUID colonyId = job.task.colonyId();
        BlockPos plant = job.target;
        ColonyPos own = storage.chestPosition();
        Optional<Item> seed = seedFor(world, colonyId, own);
        List<ColonyPos> chests = ColonyChests.ownFirst(world, colonyId, own);

        if (seed.isPresent() && stillWorth(world, colonyId, plant, own)
                && ColonyChests.withdraw(world, chests, seed.get(), 1) == 1) {
            BlockState before = world.getBlockState(plant);
            world.setBlockState(plant, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);

            if (CropPatch.sow(world, plant.down(), seed.get())) {
                farmer.swingHand(Hand.MAIN_HAND);
                VillageColonyMod.LOGGER.info("Farmer {} swapped {} for {} at {} — the village is full of it rule=784",
                        farmer.getUuid().toString().substring(0, 8), before.getBlock(), seed.get(), plant.toShortString());
                ActionJournal.action(farmer.getUuid(), "SWAPPED", ActionJournal.idOf(seed.get()), 1, plant, "full crop");
                WorkerStrikes.worked(farmer.getUuid(), job.task);
            } else {
                world.setBlockState(plant, before, Block.NOTIFY_LISTENERS);
                ChestDepositor.deposit(world, own, seed.get(), 1);
            }
        }

        FarmerWork.release(farmer.getUuid(), job);
    }

    /** A semente guardada da lavoura que a vila tem menos, entre as que não estão no teto. */
    static Optional<Item> seedFor(ServerWorld world, UUID colonyId, ColonyPos own) {
        List<ColonyPos> chests = ColonyChests.ownFirst(world, colonyId, own);
        Item best = null;
        int fewest = Integer.MAX_VALUE;

        for (Item seed : SEEDS) {
            Item crop = FarmerChores.cropOf(seed);
            int have = ItemCeiling.stops(colonyId, crop) ? Integer.MAX_VALUE : ColonyChests.countIn(world, chests, crop);

            if (have < fewest && ColonyChests.countIn(world, chests, seed) > 0) {
                best = seed;
                fewest = have;
            }
        }

        return Optional.ofNullable(best);
    }

    static void lookAgain(UUID colonyId) {
        NEXT.remove(colonyId);
    }

    static void clearAll() {
        NEXT.clear();
    }
}
