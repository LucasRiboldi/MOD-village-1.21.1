package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.TradeHomes;
import com.villagecolony.fabric.integration.VillageFoundation;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * O mineiro e o lenhador começam na casa do próprio ofício — Regra 472. Quando a fundação põe a casa do ofício, o
 * titular vai uma vez para a cama dela: a dele, se já está lá dentro (Regra 286); senão, uma cama da casa sem dono.
 * Sem titular ainda, ou sem cama livre, nada muda. Depois disso a casa continua reservada ao ofício ({@link #claim}).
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

    /**
     * Regra 506: cada casa de ofício sem titular dentro recebe um dele, com a cama e o baú; quem dormia ali fica com os
     * que ele tinha. Quem dorme no bunker ou já mora na casa do ofício não conta como candidato.
     *
     * @return quantos titulares foram para a casa
     */
    static int claim(ServerWorld world, Colony colony) {
        List<Worker> workers = VillageColonyMod.WORKERS.ofColony(colony.id());
        int brought = 0;

        for (Building house : TradeHomes.of(colony.id())) {
            Optional<ProfessionType> trade = TradeHomes.ownerOf(house.blueprint());
            List<VillagerEntity> holders = workers.stream()
                    .filter(worker -> worker.profession().equals(trade))
                    .map(worker -> world.getEntity(worker.villagerId()))
                    .filter(entity -> entity instanceof VillagerEntity villager && villager.isAlive() && !villager.isBaby())
                    .map(VillagerEntity.class::cast).toList();

            if (holders.stream().anyMatch(holder -> BedChoice.homeOf(world, holder)
                    .filter(bed -> inside(house, bed)).isPresent())) {
                continue;
            }

            for (VillagerEntity holder : holders) {
                Optional<BlockPos> home = BedChoice.homeOf(world, holder);

                if (holder.isSleeping() || home.filter(bed -> MineBunkers.isBunkerBed(bed)
                        || TradeHomes.isOwn(colony.id(), trade, bed)).isPresent()) {
                    continue;
                }

                if (MineWorkSites.bringHome(world, colony.id(), house, holder, trade.orElseThrow(), workers)) {
                    brought++;
                    VillageColonyMod.LOGGER.info("VC_TRADE_HOME colony={} trade={}: {} goes back to the home at {}",
                            colony.id().toString().substring(0, 8), trade.get(),
                            holder.getUuid().toString().substring(0, 8), house.min());
                }
                break;
            }
        }

        return brought;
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
