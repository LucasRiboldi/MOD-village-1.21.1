package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.VillageFoundation;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * O mineiro e o lenhador começam na casa do próprio ofício — Regra 472. Quando a fundação põe a casa do ofício, o
 * titular vai uma vez para a cama dela: a dele, se já está lá dentro (Regra 286); senão, uma cama da casa sem dono.
 * Sem titular ainda, ou sem cama livre, nada muda.
 */
final class TradeHomeArrival {

    private TradeHomeArrival() {
    }

    /** Leva o titular do ofício para a cama da casa; verdadeiro quando ele foi. */
    static boolean bring(ServerWorld world, Colony colony, Building house, ProfessionType trade) {
        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            if (worker.profession().filter(trade::equals).isEmpty()
                    || !(world.getEntity(worker.villagerId()) instanceof VillagerEntity villager)
                    || !villager.isAlive() || villager.isBaby()) {
                continue;
            }

            if (BedTeleport.bedOf(world, villager).filter(bed -> inside(house, bed)).isEmpty()) {
                Optional<BlockPos> free = freeBed(world, colony, house);

                if (free.isEmpty()) {
                    continue;
                }
                VillageFoundation.giveHome(world, villager, free.get());
            }

            boolean moved = BedTeleport.toBed(world, villager, worker.villagerId(), "starts in its trade home");
            VillageColonyMod.LOGGER.info("VC_TRADE_HOME colony={} trade={}: {} {} the home at {}",
                    colony.id().toString().substring(0, 8), trade, worker.villagerId().toString().substring(0, 8),
                    moved ? "starts in" : "has no room to stand in", house.min());
            return moved;
        }

        VillageColonyMod.LOGGER.info("VC_TRADE_HOME colony={} trade={}: no adult of the trade with a bed in the home",
                colony.id().toString().substring(0, 8), trade);
        return false;
    }

    /** O pé de uma cama da casa cuja cabeça não é a casa de nenhum trabalhador da colônia. */
    private static Optional<BlockPos> freeBed(ServerWorld world, Colony colony, Building house) {
        Set<BlockPos> taken = new HashSet<>();

        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            if (world.getEntity(worker.villagerId()) instanceof VillagerEntity villager) {
                BedChoice.homeOf(world, villager).ifPresent(taken::add);
            }
        }

        for (BlockPos at : BlockPos.iterate(MinecraftTypeAdapter.toBlockPos(house.min()),
                MinecraftTypeAdapter.toBlockPos(house.max()))) {
            BlockState state = world.getBlockState(at);

            if (state.getBlock() instanceof BedBlock && state.get(Properties.BED_PART) == BedPart.FOOT
                    && !taken.contains(at.offset(state.get(Properties.HORIZONTAL_FACING)))) {
                return Optional.of(at.toImmutable());
            }
        }

        return Optional.empty();
    }

    private static boolean inside(Building house, BlockPos pos) {
        return house.contains(MinecraftTypeAdapter.toColonyPos(pos));
    }
}
