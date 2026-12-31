package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.StockKind;
import com.villagecolony.core.coordination.TradeGoods;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.AliasedBlockItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A arrumação dos baús da vila — Regras 627 e 628, ADR-091 (decisão 2). A cada ciclo, com orçamento: o que o ofício não
 * usa sai do baú dele, a comida dos baús públicos vai para o barril, e o mesmo item espalhado se junta no baú público que
 * tem mais dele. A pilha só sai de um baú quando cabe inteira no outro: nada some e nada é criado.
 */
final class StockDepots {

    /** Pilhas que mudam de baú por ciclo, no máximo. */
    static final int STACKS_PER_CYCLE = 32;

    private StockDepots() {
    }

    /** O que esta arrumação leu da vila, uma vez por ciclo. */
    record Depots(Map<ColonyPos, ChestInventories.Handle> trades, Map<ColonyPos, Set<ProfessionType>> owners,
            List<ChestInventories.Handle> chests, List<ChestInventories.Handle> barrels, Set<Inventory> shelves) {

        Depots(List<ChestInventories.Handle> chests, List<ChestInventories.Handle> barrels) {
            this(Map.of(), Map.of(), chests, barrels, Set.of());
        }

        /** Todos os inventários da vila, sem os que o jogador nomeou. */
        List<Inventory> all() {
            List<Inventory> all = new ArrayList<>();
            trades.values().stream().filter(handle -> !handle.named()).forEach(handle -> all.add(handle.inventory()));
            chests.forEach(handle -> all.add(handle.inventory()));
            barrels.forEach(handle -> all.add(handle.inventory()));

            return all;
        }
    }

    static Depots read(ServerWorld world, Colony colony) {
        Map<ColonyPos, ChestInventories.Handle> trades = new LinkedHashMap<>();
        Map<ColonyPos, Set<ProfessionType>> owners = new HashMap<>();
        Set<ColonyPos> untrained = new java.util.HashSet<>();

        for (var worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            Optional<ChestInventories.Handle> handle = VillageColonyMod.STORAGES.of(worker.villagerId())
                    .map(WorkerStorage::chestPosition).flatMap(at -> ChestInventories.at(world, at));

            if (handle.isEmpty()) {
                continue;
            }

            ColonyPos key = handle.get().key();
            trades.putIfAbsent(key, handle.get());

            if (worker.profession().isPresent()) {
                owners.computeIfAbsent(key, any -> EnumSet.noneOf(ProfessionType.class)).add(worker.profession().get());
            } else {
                untrained.add(key);
            }
        }

        owners.keySet().removeAll(untrained); // o baú de quem não tem ofício fica como está

        Map<ColonyPos, ChestInventories.Handle> chests = new LinkedHashMap<>();
        for (ColonyPos at : PublicChests.of(world, colony.id(), MinecraftTypeAdapter.toBlockPos(colony.center()))) {
            ChestInventories.at(world, at)
                    .filter(handle -> !handle.named() && !trades.containsKey(handle.key()))
                    .ifPresent(handle -> chests.putIfAbsent(handle.key(), handle));
        }

        List<ChestInventories.Handle> barrels = VillageChests.barrels(world, colony).stream()
                .flatMap(at -> ChestInventories.at(world, at).stream()).toList();

        Set<Inventory> shelves = Collections.newSetFromMap(new IdentityHashMap<>());
        StorageShelves.chestsOf(colony.id(), chests.keySet()).forEach(at -> shelves.add(chests.get(at).inventory()));

        return new Depots(trades, owners, List.copyOf(chests.values()), barrels, shelves);
    }

    /** Uma passada de arrumação. @return quantos itens mudaram de baú */
    static int tidy(Depots depots) {
        int[] budget = {STACKS_PER_CYCLE};
        int moved = 0;

        for (Map.Entry<ColonyPos, Set<ProfessionType>> owned : depots.owners().entrySet()) {
            ChestInventories.Handle chest = depots.trades().get(owned.getKey());

            if (!chest.named()) {
                moved += sendAway(chest.inventory(), depots, budget,
                        stack -> owned.getValue().stream().noneMatch(trade -> keeps(trade, stack)));
            }
        }

        // O que não é comida sai do barril (Regra 628).
        for (ChestInventories.Handle barrel : depots.barrels()) {
            moved += sendAway(barrel.inventory(), new Depots(depots.chests(), List.of()), budget,
                    stack -> !isFood(stack));
        }

        if (!depots.barrels().isEmpty()) {
            for (ChestInventories.Handle chest : depots.chests()) {
                moved += sendAway(chest.inventory(), new Depots(List.of(), depots.barrels()), budget,
                        StockDepots::isFood);
            }
        }

        return moved + join(depots, budget);
    }

    private static boolean keeps(ProfessionType trade, ItemStack stack) {
        return TradeGoods.belongs(trade, Registries.ITEM.getId(stack.getItem()).getPath(), isFood(stack),
                stack.getItem() instanceof BlockItem && !(stack.getItem() instanceof AliasedBlockItem)); // a semente não é bloco
    }

    /** Se o item se come: é o que o barril guarda (Regra 628). */
    static boolean isFood(ItemStack stack) {
        return stack.contains(DataComponentTypes.FOOD);
    }

    private static int sendAway(Inventory from, Depots to, int[] budget, java.util.function.Predicate<ItemStack> leaves) {
        int moved = 0;

        for (int slot = 0; slot < from.size() && budget[0] > 0; slot++) {
            ItemStack stack = from.getStack(slot);

            if (stack.isEmpty() || !leaves.test(stack)) {
                continue;
            }

            for (Inventory place : placesFor(stack, to)) {
                if (move(from, slot, place)) {
                    moved += stack.getCount();
                    budget[0]--;
                    break;
                }
            }
        }

        return moved;
    }

    /** O barril para a comida; depois o baú que já tem o item; depois o que tem mais espaço vazio. */
    private static List<Inventory> placesFor(ItemStack stack, Depots depots) {
        List<Inventory> places = new ArrayList<>();

        if (isFood(stack)) {
            depots.barrels().stream().map(ChestInventories.Handle::inventory).forEach(places::add);
        }

        depots.chests().stream().map(ChestInventories.Handle::inventory)
                .sorted(java.util.Comparator.comparingInt((Inventory chest) -> chest.count(stack.getItem()))
                        .thenComparingInt(StockDepots::emptySlots).reversed())
                .forEach(places::add);

        return places;
    }

    /**
     * Junta cada item: no armazém, em baú só do tipo dele (Regra 834); sem armazém ou sem lugar nele, no baú público que
     * tem mais do item.
     */
    private static int join(Depots depots, int[] budget) {
        List<ChestInventories.Handle> chests = depots.chests();
        IdentityHashMap<Inventory, StockKind> kinds = kindsOf(depots.shelves());
        Map<Item, Inventory> homes = new HashMap<>();
        Map<Item, Integer> most = new HashMap<>();

        for (ChestInventories.Handle chest : chests) {
            for (Map.Entry<Item, Integer> held : countOf(chest.inventory()).entrySet()) {
                if (kinds.getOrDefault(chest.inventory(), kindOf(held.getKey())) == kindOf(held.getKey())
                        && held.getValue() > most.getOrDefault(held.getKey(), 0)) {
                    most.put(held.getKey(), held.getValue());
                    homes.put(held.getKey(), chest.inventory());
                }
            }
        }

        int moved = 0;

        for (ChestInventories.Handle chest : chests) {
            Inventory from = chest.inventory();

            for (int slot = 0; slot < from.size() && budget[0] > 0; slot++) {
                ItemStack stack = from.getStack(slot);

                if (stack.isEmpty()) {
                    continue;
                }

                int at = slot;
                StockKind kind = kindOf(stack.getItem());
                boolean inPlace = kinds.get(from) == kind;
                Inventory home = homes.get(stack.getItem());
                List<Inventory> places = inPlace ? List.of() : shelvesFor(stack.getItem(), kind, depots, kinds);
                Optional<Inventory> shelf = places.stream().filter(place -> move(from, at, place)).findFirst();

                if (shelf.isPresent()) {
                    kinds.put(shelf.get(), kind);
                }

                // O que já está no baú certo do armazém só se junta a outro do armazém.
                boolean joins = home != null && home != from && (!inPlace || depots.shelves().contains(home));

                if (shelf.isPresent() || (joins && move(from, slot, home))) {
                    moved += stack.getCount();
                    budget[0]--;
                }
            }
        }

        return moved;
    }

    /** O tipo de cada baú do armazém: o que ocupa mais espaços nele. O baú vazio não tem tipo e fica fora. */
    static IdentityHashMap<Inventory, StockKind> kindsOf(Set<Inventory> shelves) {
        IdentityHashMap<Inventory, StockKind> kinds = new IdentityHashMap<>();

        for (Inventory shelf : shelves) {
            Map<StockKind, Integer> slots = new EnumMap<>(StockKind.class);

            for (int slot = 0; slot < shelf.size(); slot++) {
                if (!shelf.getStack(slot).isEmpty()) {
                    slots.merge(kindOf(shelf.getStack(slot).getItem()), 1, Integer::sum);
                }
            }

            slots.entrySet().stream().max(Map.Entry.comparingByValue()).ifPresent(most -> kinds.put(shelf, most.getKey()));
        }

        return kinds;
    }

    /** Os baús do armazém para este item: os do tipo dele, primeiro o que já o tem e o mais vazio; depois os vazios. */
    private static List<Inventory> shelvesFor(Item item, StockKind kind, Depots depots, IdentityHashMap<Inventory, StockKind> kinds) {
        return depots.chests().stream().map(ChestInventories.Handle::inventory).filter(depots.shelves()::contains)
                .filter(shelf -> kinds.getOrDefault(shelf, kind) == kind)
                .sorted(java.util.Comparator.comparing((Inventory shelf) -> kinds.containsKey(shelf))
                        .thenComparingInt(shelf -> shelf.count(item)).thenComparingInt(StockDepots::emptySlots).reversed())
                .toList();
    }

    private static StockKind kindOf(Item item) {
        return StockKind.of(Registries.ITEM.getId(item).getPath(), isFood(item.getDefaultStack()));
    }

    static Map<Item, Integer> countOf(Inventory inventory) {
        Map<Item, Integer> counts = new LinkedHashMap<>();

        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);

            if (!stack.isEmpty()) {
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }

        return counts;
    }

    /** Leva a pilha inteira, ou nada. */
    private static boolean move(Inventory from, int slot, Inventory to) {
        ItemStack stack = from.getStack(slot);
        int empty = -1;
        int room = 0;

        for (int at = 0; at < to.size(); at++) {
            ItemStack stored = to.getStack(at);

            if (stored.isEmpty()) {
                empty = empty < 0 ? at : empty;
            } else if (ItemStack.areItemsAndComponentsEqual(stored, stack)) {
                room += stored.getMaxCount() - stored.getCount();
            }
        }

        if (empty < 0 && room < stack.getCount()) {
            return false;
        }

        ItemStack left = stack.copy();

        for (int at = 0; at < to.size() && !left.isEmpty(); at++) {
            ItemStack stored = to.getStack(at);

            if (!stored.isEmpty() && ItemStack.areItemsAndComponentsEqual(stored, left)) {
                int amount = Math.min(stored.getMaxCount() - stored.getCount(), left.getCount());
                stored.increment(amount);
                left.decrement(amount);
            }
        }

        if (!left.isEmpty()) {
            to.setStack(empty, left);
        }

        from.setStack(slot, ItemStack.EMPTY);
        from.markDirty();
        to.markDirty();

        return true;
    }

    private static int emptySlots(Inventory inventory) {
        int empty = 0;

        for (int slot = 0; slot < inventory.size(); slot++) {
            empty += inventory.getStack(slot).isEmpty() ? 1 : 0;
        }

        return empty;
    }
}
