package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.coordination.CraftFamily;
import com.villagecolony.core.coordination.TaskLoopGuard;
import com.villagecolony.core.coordination.WorkAssignment;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestCounts;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.integration.ConstructionPalette;
import com.villagecolony.fabric.integration.CraftingLookup;
import com.villagecolony.fabric.integration.StructureBlueprintReader;
import com.villagecolony.fabric.integration.VillageGoods;
import com.villagecolony.fabric.integration.VillageStructures;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O estoque das oficinas — Regra 707.
 *
 * <p>Os itens são os que as construções do estilo da vila usam e os ingredientes deles,
 * descendo a receita até {@link #DEPTH} degraus, a escada de mão e as variações de madeira,
 * pedra e cor ({@link VillageGoods#isVariation}, Regra 715), divididos entre os ofícios pelo
 * {@link CraftFamily}. O que está fora da lista dos itens da vila ({@link VillageGoods}, Regra 714) não entra. Cada um
 * vai até a reserva da classe dele ({@link StockReserve}, ADR-062, Regra 340: 16, 48 ou 2, e um só de cada barco; a
 * bancada do mod nunca), em rodízio. A obra vem antes: a ordem de estoque é uma
 * tarefa de fabricação, e o artesão atende primeiro a peça que a obra espera
 * ({@code CraftingSteps.produceForWork}); com a obra aberta parada esperando material, nenhuma ordem de estoque abre e a
 * que está em curso cede a bancada (Regra 232).
 *
 * <p>A ordem é nominal ({@link #NOMINAL}), como o pedido de peça de obra: o item mora
 * aqui, não no {@code ResourceType}, que declara só 68 recursos.
 */
public final class ItemStock {

    static {
        ServerMemory.register(ItemStock.class, ItemStock::clearAll);
    }

    /** Os ofícios que mantêm estoque. */
    static final List<TaskType> FAMILIES = List.of(TaskType.CRAFT_WOOD_MATERIAL, TaskType.CRAFT_STONE_MATERIAL,
            TaskType.CRAFT_METAL_MATERIAL);

    /** Alvo nominal da ordem — outro que o do pedido de peça de obra, para um não calar o outro. */
    static final ResourceType NOMINAL = ResourceType.DIRT;

    /** Degraus de receita abaixo das peças das plantas. */
    static final int DEPTH = 3;

    /** Releitura das plantas; o estilo da vila não muda. */
    static final long REFRESH = 6_000;

    /** Quanto tempo o item que não se conseguiu fazer fica fora do rodízio: uma hora de jogo (Regra 232). */
    static final long SKIP_FOR = 72_000;

    private static final Map<UUID, Map<TaskType, List<Item>>> ITEMS = new HashMap<>();

    private static final Map<UUID, Long> READ_AT = new HashMap<>();

    private static final Map<UUID, Item> ORDERS = new HashMap<>();

    private static final Map<String, Integer> CURSORS = new HashMap<>();

    private static final Map<Item, Long> SKIPPED = new HashMap<>();

    /** As oficinas que não acharam nada a estocar: só o ciclo volta a procurar. */
    private static final Set<String> DRY = new HashSet<>();

    private ItemStock() {
    }

    static void clearAll() {
        ITEMS.clear();
        READ_AT.clear();
        ORDERS.clear();
        CURSORS.clear();
        SKIPPED.clear();
        DRY.clear();
    }

    /** Regra 232: o estoque cede à obra. O pedreiro ocupa a bancada livre com material de sobra (Regra 578). */
    private static boolean stockMustYield(UUID colonyId, TaskType family) {
        return family != TaskType.CRAFT_STONE_MATERIAL && buildWaits(colonyId);
    }

    static boolean buildWaits(UUID colonyId) {
        return VillageColonyMod.CONSTRUCTIONS.openOf(colonyId)
                .filter(project -> project.state() == com.villagecolony.core.construction.model.ConstructionState.WAITING_RESOURCES)
                .isPresent();
    }

    /** Os itens de estoque desta colônia, por oficina (para o teste e o relatório). */
    static List<Item> itemsOf(UUID colonyId, TaskType family) {
        return ITEMS.getOrDefault(colonyId, Map.of()).getOrDefault(family, List.of());
    }

    /** Uma vez por ciclo: abre as ordens de estoque das oficinas com artesão sem pedido (Regra 485). */
    public static void openOrders(ServerWorld world, Colony colony) {
        ChestCounts.during(() -> search(world, colony)); // a procura só lê, e cada baú uma vez (Regra 772)
    }

    private static void search(ServerWorld world, Colony colony) {
        long now = world.getTime();

        ORDERS.keySet().removeIf(id -> VillageColonyMod.TASKS.find(id).filter(Task::isOpen).isEmpty());

        if (!READ_AT.containsKey(colony.id()) || now - READ_AT.get(colony.id()) >= REFRESH) {
            READ_AT.put(colony.id(), now);
            ITEMS.put(colony.id(), read(world, colony));
        }

        for (TaskType family : FAMILIES) {
            DRY.remove(keyOf(colony.id(), family));
            refill(world, colony, family);
        }
    }

    /** O artesão acabou de fechar {@code done}: a ordem seguinte nasce agora, e não no próximo ciclo (Regra 485). */
    static void refill(ServerWorld world, Task done) {
        if (FAMILIES.contains(done.type())) {
            VillageColonyMod.COLONIES.find(done.colonyId())
                    .ifPresent(colony -> ChestCounts.during(() -> refill(world, colony, done.type())));
        }
    }

    /** Completa um pedido que dá para fazer por artesão do ofício. O pedido sem material não ocupa vaga (Regra 484). */
    private static void refill(ServerWorld world, Colony colony, TaskType family) {
        if (itemsOf(colony.id(), family).isEmpty() || DRY.contains(keyOf(colony.id(), family))
                || stockMustYield(colony.id(), family)) {
            return;
        }

        int hands = WorkAssignment.countCapableOf(colony.id(), family.required(), VillageColonyMod.WORKERS);
        long ready = VillageColonyMod.TASKS.ofColony(colony.id()).stream()
                .filter(task -> task.type() == family && task.isOpen())
                .filter(task -> task.isHeld() || (!TaskLoopGuard.isHeld(task) && CraftInput.ready(world, task)))
                .count();

        for (; ready < hands; ready++) {
            Optional<Item> item = next(world, colony, family, world.getTime());

            if (item.isEmpty()) {
                DRY.add(keyOf(colony.id(), family));

                return;
            }

            Task order = VillageColonyMod.TASKS.create(colony.id(), family, TaskPriority.PRODUCTION, NOMINAL,
                    StockReserve.of(item.get()));

            ORDERS.put(order.id(), item.get());
            VillageColonyMod.LOGGER.info("Colony {} asks the {} to stock {} of {}",
                    colony.id().toString().substring(0, 8), CraftFamily.subjectOf(family), StockReserve.of(item.get()),
                    pathOf(item.get()));
        }
    }

    private static String keyOf(UUID colonyId, TaskType family) {
        return colonyId + "|" + family;
    }

    /** Se o pedido é ordem de estoque: o item que falha sai do rodízio sozinho ({@link #SKIP_FOR}). */
    static boolean isStockOrder(Task task) {
        return FAMILIES.contains(task.type()) && task.targetResource() == NOMINAL;
    }

    /** Se fazer este item tira material da obra aberta ou de um pedido que está esperando por ele (Regra 484). */
    static boolean takesWhatOthersNeed(
            ServerWorld world, Colony colony, List<ColonyPos> chests, Item item, Set<Item> awaited) {
        return BuildReserve.takenFromTheBuild(world, colony, chests, item).isPresent()
                || Crusher.needsTheCobbleOf(world, colony, chests, item) // Regra 644
                || (ColonyChests.countIn(world, chests, Items.SAND) <= ValueGoods.KEEP_RAW
                        && spendsAwaited(world, chests, item, Set.of(Items.SAND), DEPTH)) // Regra 762: a areia do vidro
                || ColonySupply.strippedFrom(item).filter(log -> pathOf(log).endsWith("_log")
                        && ColonyChests.countIn(world, chests, log) <= ValueGoods.KEEP_RAW).isPresent()
                || (!awaited.isEmpty() && spendsAwaited(world, chests, item, awaited, DEPTH));
    }

    /** Desce a receita pelos degraus que a oficina faria: a corrente gasta lingote também na pepita. */
    private static boolean spendsAwaited(
            ServerWorld world, List<ColonyPos> chests, Item item, Set<Item> awaited, int depth) {
        if (ColonySupply.strippedFrom(item).filter(awaited::contains).isPresent()) {
            return true; // descascar gasta a tora (Regra 674)
        }

        return CraftingLookup.billByStock(world, item, ingredient -> ColonyChests.countIn(world, chests, ingredient))
                .or(() -> CraftingLookup.billFor(world, item, any -> true))
                .filter(bill -> bill.ingredients().entrySet().stream().anyMatch(part -> awaited.contains(part.getKey())
                        || (depth > 0 && ColonyChests.countIn(world, chests, part.getKey()) < part.getValue()
                                && spendsAwaited(world, chests, part.getKey(), awaited, depth - 1))))
                .isPresent();
    }

    /**
     * Um passo da ordem de estoque, dentro do {@code CraftingWork}.
     *
     * @return vazio quando a tarefa não é ordem de estoque; senão, se o trabalho segue
     */
    static Optional<Boolean> step(ServerWorld world, CraftingWork.Job job, UUID workerId) {
        Item item = ORDERS.get(job.task.id());
        Optional<Colony> colony = VillageColonyMod.COLONIES.find(job.task.colonyId());

        if (item == null || colony.isEmpty()) {
            return Optional.empty();
        }

        // A obra tem prioridade na bancada (Regras 232 e 578).
        if (stockMustYield(colony.get().id(), job.task.type())) {
            ORDERS.remove(job.task.id());
            CraftingWork.finish(job, workerId, "the open build waits for material", pathOf(item), "RESERVED_FOR_BUILD");

            return Optional.of(false);
        }

        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.get().id(), colony.get().center());

        int reserve = StockReserve.of(item);

        if (ColonyChests.countIn(world, chests, item) >= reserve) {
            ORDERS.remove(job.task.id());
            CraftingWork.finish(job, workerId, "stocked " + reserve + " of " + pathOf(item), pathOf(item),
                    "GOAL_MET");

            return Optional.of(false);
        }

        if (takesWhatOthersNeed(world, colony.get(), chests, item, CraftInput.awaited(world, colony.get().id()))) {
            ORDERS.remove(job.task.id());
            CraftingWork.finish(job, workerId, "another order needs the material of " + pathOf(item), pathOf(item),
                    "RESERVED_FOR_ORDER");

            return Optional.of(false);
        }

        Optional<ColonyPos> own = VillageColonyMod.STORAGES.of(workerId).map(WorkerStorage::chestPosition);
        ColonySupply.StockResult result =
                ColonySupply.stockResult(world, colony.get().id(), colony.get().center(), item, reserve, own);

        if (!result.successful()) {
            SKIPPED.put(item, world.getTime());
            ORDERS.remove(job.task.id());
            CraftingWork.finish(job, workerId, "could not make " + pathOf(item) + " for the stock", pathOf(item),
                    result.status().name());

            return Optional.of(false);
        }

        CraftingWork.recordDeposit(workerId, job, item, result.delivered());
        job.crafted++;

        return Optional.of(true);
    }

    /** O próximo item da oficina, em rodízio, abaixo da reserva dele e que a colônia consegue fazer. */
    private static Optional<Item> next(ServerWorld world, Colony colony, TaskType family, long now) {
        List<Item> items = itemsOf(colony.id(), family);

        if (items.isEmpty()) {
            return Optional.empty();
        }

        String key = keyOf(colony.id(), family);
        int start = CURSORS.getOrDefault(key, 0);
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());

        Set<Item> awaited = CraftInput.awaited(world, colony.id());
        Set<Item> ordered = VillageColonyMod.TASKS.ofColony(colony.id()).stream()
                .filter(Task::isOpen).map(task -> ORDERS.get(task.id())).filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());

        for (int step = 0; step < items.size(); step++) {
            int index = Math.floorMod(start + step, items.size());
            Item item = items.get(index);
            Long skipped = SKIPPED.get(item);

            if ((skipped != null && now - skipped < SKIP_FOR) || ordered.contains(item)
                    || ColonyChests.countIn(world, chests, item) >= StockReserve.of(item)
                    || !ColonySupply.canCraft(world, chests, item)
                    || takesWhatOthersNeed(world, colony, chests, item, awaited)) {
                continue;
            }

            CURSORS.put(key, index + 1);

            return Optional.of(item);
        }

        return Optional.empty();
    }

    /** Os itens das plantas do estilo da vila e os ingredientes deles, por oficina. */
    static Map<TaskType, List<Item>> read(ServerWorld world, Colony colony) {
        String style = HousePlans.paletteOf(world, colony.center()).style();
        Set<Item> seen = new LinkedHashSet<>();
        List<Item> plans = new ArrayList<>();

        for (ResourceId id : VillageStructures.housesFor(style)) {
            HousePlans.READ.computeIfAbsent(id, missing -> StructureBlueprintReader.read(world, missing))
                    .map(plan -> com.villagecolony.fabric.integration.BiomeBlueprints.styledAt(world, colony.center(), plan))
                    .map(plan -> ConstructionPalette.forStock(world, colony, plan))
                    .map(Blueprint::blocks)
                    .ifPresent(blocks -> blocks.forEach(block -> MinecraftTypeAdapter.toBlock(block.block())
                            .map(Block::asItem)
                            .filter(item -> item != Items.AIR && seen.add(item))
                            .ifPresent(plans::add)));
        }

        List<Item> layer = plans;

        for (int depth = 0; depth < DEPTH && !layer.isEmpty(); depth++) {
            List<Item> below = new ArrayList<>();

            for (Item item : layer) {
                CraftingLookup.billFor(world, item, any -> true).ifPresent(bill -> bill.ingredients().keySet()
                        .forEach(ingredient -> {
                            if (seen.add(ingredient)) {
                                below.add(ingredient);
                            }
                        }));
            }

            layer = below;
        }

        // A mesma peça em toda madeira, pedra e cor, além das do estilo (Regras 59 e 715).
        seen.add(Items.LADDER);
        Registries.ITEM.stream().filter(VillageGoods::isVariation).forEach(seen::add);

        seen.remove(Items.TRAPPED_CHEST); // Regra 660: só a obra que o pede o faz
        seen.removeIf(item -> !VillageGoods.mayCreate(item)); // Regra 714

        // Sem argila, a reserva das oficinas acompanha a troca da obra (Regra 352).
        if (!ConstructionPalette.hasClay(world, colony)) {
            seen.removeIf(item -> item instanceof BlockItem block && ConstructionPalette.isTerracotta(block.getBlock()));
        }

        Map<TaskType, List<Item>> byFamily = new HashMap<>();

        for (Item item : seen) {
            TaskType family = CraftFamily.of(pathOf(item));

            if (FAMILIES.contains(family) && (ColonySupply.strippedFrom(item).isPresent()
                    || CraftingLookup.billFor(world, item, any -> true).isPresent())) {
                byFamily.computeIfAbsent(family, ignored -> new ArrayList<>()).add(item);
            }
        }

        return byFamily;
    }

    static String pathOf(Item item) {
        return Registries.ITEM.getId(item).getPath();
    }
}
