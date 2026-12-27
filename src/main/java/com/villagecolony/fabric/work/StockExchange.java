package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ChestWithdrawer;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.VillageGoods;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Regra 480: troca de estoque 1:1 em resposta a uma falta da obra ou da fila de produção. */
public final class StockExchange {
    private static final int MAX_PER_CYCLE = 16;
    private static final Set<Item> MINERALS = Set.of(Items.COAL, Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD,
            Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT, Items.REDSTONE, Items.LAPIS_LAZULI,
            Items.DIAMOND, Items.EMERALD, Items.QUARTZ, Items.AMETHYST_SHARD, Items.CALCITE, Items.ANCIENT_DEBRIS,
            Items.NETHERITE_SCRAP, Items.NETHERITE_INGOT, Items.GOLD_NUGGET, Items.GLOWSTONE_DUST);

    private StockExchange() {
    }

    public static void pass(ServerWorld world, Colony colony) {
        Map<Item, Integer> shortage = new HashMap<>();
        ConstructionDemand.materialsNeededBy(colony).forEach((resource, amount) -> MinecraftTypeAdapter.toBlock(resource)
                .ifPresent(block -> shortage.merge(block.asItem(), amount, Math::max)));
        for (Task task : VillageColonyMod.TASKS.ofColony(colony.id())) {
            if (task.isOpen() && task.type().isResourceRequest()) {
                MinecraftTypeAdapter.toItem(task.targetResource()).ifPresent(item -> shortage.putIfAbsent(item, 1));
            }
        }
        shortage.keySet().removeIf(item -> !exchangeable(item) || !VillageGoods.mayCreate(item)); // Regra 714
        if (shortage.isEmpty()) return;

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
        shortage.entrySet().stream()
                .sorted(Comparator.comparing(entry -> Registries.ITEM.getId(entry.getKey())))
                .forEach(entry -> {
                    int missing = entry.getValue() - ColonyChests.countIn(world, chests, entry.getKey());
                    if (missing > 0) exchange(world, colony, chests, entry.getKey(), Math.min(missing, MAX_PER_CYCLE));
                });
    }

    static int exchange(ServerWorld world, Colony colony, List<ColonyPos> chests, Item output, int amount) {
        if (!exchangeable(output) || amount <= 0) return 0;
        Map<Item, Integer> available = new HashMap<>();
        for (ColonyPos chest : chests) {
            ChestWithdrawer.contents(world, chest).forEach((item, count) -> {
                if (exchangePair(item, output)) available.merge(item, count, Integer::sum);
            });
        }
        int total = 0;
        for (Item input : available.keySet().stream()
                .sorted(Comparator.comparing((Item item) -> item != Items.STONE)
                        .thenComparing(Registries.ITEM::getId)).toList()) {
            int surplus = available.get(input) - BuildReserve.buildNeedOf(colony, input);
            int wanted = Math.min(surplus, amount - total);
            for (ColonyPos source : chests) {
                int count = Math.min(wanted, ChestWithdrawer.countIn(world, source, input));
                if (count <= 0) continue;
                int delivered = replace(world, colony, chests, source, input, output, count);
                total += delivered;
                wanted -= delivered;
            }
            if (total >= amount) break;
        }
        return total;
    }

    private static int replace(ServerWorld world, Colony colony, List<ColonyPos> chests, ColonyPos source,
            Item input, Item output, int count) {
        int delivered = 0;
        for (ColonyPos destination : chests) {
            int fits = Math.min(count - delivered, ChestDepositor.freeSpaceFor(world, destination, output));
            if (fits == 0) continue;
            int taken = ChestWithdrawer.withdraw(world, source, input, fits);
            int leftover = ChestDepositor.deposit(world, destination, output, taken);
            if (leftover > 0) ChestDepositor.deposit(world, source, input, leftover);
            delivered += taken - leftover;
            if (delivered == count) break;
        }
        if (delivered > 0) VillageColonyMod.LOGGER.info(
                "VC_STOCK_EXCHANGE colony={} input={} output={} amount={} rule=480",
                colony.id(), Registries.ITEM.getId(input), Registries.ITEM.getId(output), delivered);
        return delivered;
    }

    private static boolean exchangePair(Item input, Item output) {
        if (input == output) return false;
        if (output == Items.DIRT) return soil(input);
        if (output == Items.SANDSTONE || soil(output)) return input == Items.DIRT;
        return rock(input);
    }

    private static boolean exchangeable(Item item) {
        return item == Items.SANDSTONE || soil(item) || item == Items.COBBLESTONE || MINERALS.contains(item)
                || (item instanceof BlockItem block && Registries.BLOCK.getId(block.getBlock()).getPath().endsWith("_ore"));
    }

    private static boolean soil(Item item) {
        return item instanceof BlockItem block && (block.getBlock().getDefaultState().isIn(BlockTags.DIRT)
                || block.getBlock().getDefaultState().isIn(BlockTags.SAND)
                || item == Items.GRAVEL || item == Items.CLAY || item == Items.SOUL_SOIL || item == Items.SOUL_SAND);
    }

    private static boolean rock(Item item) {
        if (!(item instanceof BlockItem block)) return false;
        var state = block.getBlock().getDefaultState();
        return state.isIn(BlockTags.BASE_STONE_OVERWORLD) || state.isIn(BlockTags.BASE_STONE_NETHER)
                || item == Items.COBBLESTONE || item == Items.COBBLED_DEEPSLATE;
    }
}
