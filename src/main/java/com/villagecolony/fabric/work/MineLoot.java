package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.PublicChests;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.vehicle.AbstractMinecartEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** O conteúdo de baús e carrinhos da estrutura absorvida, e o caminho dele até os baús da vila — Regra 558. */
final class MineLoot {

    private MineLoot() {
    }

    /** Tira tudo do baú. O baú que ninguém abriu sorteia o prêmio dele ao ser lido, como para o jogador. */
    static List<ItemStack> emptied(Inventory chest) {
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < chest.size(); slot++) {
            ItemStack stack = chest.removeStack(slot);
            if (!stack.isEmpty()) {
                items.add(stack);
            }
        }
        return items;
    }

    /** Os carrinhos vazios de gente ao alcance, com o que levam dentro. */
    static List<ItemStack> carts(ServerWorld world, Mine mine, VillagerEntity villager) {
        List<ItemStack> items = new ArrayList<>();
        for (AbstractMinecartEntity cart : world.getEntitiesByClass(AbstractMinecartEntity.class,
                villager.getBoundingBox().expand(MineSalvage.HAND), cart -> cart.isAlive() && !cart.hasPassengers())) {
            BlockPos at = cart.getBlockPos();
            if (!mine.graph().annexed(at.getX(), at.getY(), at.getZ(), 0)) {
                continue;
            }
            if (cart instanceof Inventory chest) {
                items.addAll(emptied(chest));
            }
            items.add(cart.getPickBlockStack());
            cart.discard();
        }
        return items;
    }

    /**
     * Guarda nos baús da vila; o que eles não aceitam vai ao baú do mineiro, e só então ao chão. O item pedido pela
     * tarefa vai ao baú dela. Item com encantamento, poção ou desgaste entra como é.
     */
    static MinerHaul.Haul store(ServerWorld world, MinerWork.Job job, WorkerStorage storage, List<ItemStack> items,
            BlockPos at) {
        UUID colonyId = job.task.colonyId();
        Item wanted = MinecraftTypeAdapter.toItem(job.wanted).orElse(null);
        int stored = 0;
        int asked = 0;
        int spilled = 0;
        List<ItemStack> own = new ArrayList<>();
        for (ItemStack stack : items) {
            int count = stack.getCount();
            if (stack.isEmpty()) {
                continue;
            }
            if (wanted != null && stack.isOf(wanted)) {
                own.add(stack);
            } else if (stack.getComponentChanges().isEmpty()) {
                int left = PublicChests.store(world, colonyId, at, stack.getItem(), count);
                stored += count - left;
                if (left > 0) {
                    own.add(new ItemStack(stack.getItem(), left));
                }
            } else if (storeExact(world, colonyId, storage.chestPosition(), stack, at)) {
                stored += count;
            } else {
                world.spawnEntity(new ItemEntity(world, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, stack));
                spilled += count;
            }
        }
        if (!own.isEmpty()) {
            MinerHaul.Haul haul = MinerHaul.deposit(world, colonyId, storage, own, at, wanted);
            stored += haul.stored();
            asked += haul.wanted();
            spilled += haul.spilled();
        }
        MinerHaul.Haul total = new MinerHaul.Haul(stored, asked, spilled);
        MinerHaul.credit(job, total);
        return total;
    }

    private static boolean storeExact(ServerWorld world, UUID colonyId, ColonyPos own, ItemStack stack, BlockPos at) {
        for (ColonyPos chest : PublicChests.of(world, colonyId, at)) {
            if (ChestDepositor.depositExact(world, chest, stack)) {
                return true;
            }
        }
        return ChestDepositor.depositExact(world, own, stack);
    }
}
