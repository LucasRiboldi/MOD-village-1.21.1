package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CraftingLookup;
import com.villagecolony.fabric.integration.VillageGoods;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.BlockItem;
import net.minecraft.recipe.RecipeType;
import net.minecraft.server.world.ServerWorld;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * O fundidor ocioso adianta a produção — regra do autor, 2026-10-12: <i>"deve ficar
 * produzindo blocos intermediários aos finais para ir adiantando produção e liberando
 * espaço para novos blocos crus"</i> (o pedido diz ferreiro; no mod o ofício do forno é
 * o fundidor). No playtest 0.3.35 os fundidores ficaram 58% esperando.
 *
 * <p>A cada ciclo, o fundidor sem tarefa repõe blocos de receitas de fornalha até
 * a reserva da classe de cada tipo ({@link StockReserve}, Regra 340), só dos itens da vila
 * ({@link VillageGoods}, Regra 714). Depois reserva somente lingotes de minérios físicos,
 * até {@link #INGOT_RESERVE} por tipo. Fica nos baús o que a obra aberta pede do cru e
 * mais {@link #KEEP}. Sem lugar para o produto, o cru volta.
 */
public final class SmelterAdvance {

    /** Quantos cada fundidor ocioso funde por ciclo; ele trabalha neles na forja ({@link ReserveShift}, Regra 817). */
    static final int PER_SMELTER = 8;

    /** Quanto do cru fica nos baús além do que a obra pede (Regra 349). */
    static final int KEEP = 4;

    /** O pedregulho que fica para o piso e a beirada da mina, além da obra (Regra 349). */
    static final int MINE_FILL = 16;

    /** Os minérios que viram reserva ociosa; o cobre fica cru, porque a vila não usa lingote dele (Regra 714). */
    static final List<Item> INGOT_RAWS = List.of(Items.RAW_IRON, Items.RAW_GOLD);

    /** Meta máxima de cada lingote mineral disponível à vila. */
    static final int INGOT_RESERVE = 64;

    private SmelterAdvance() {
    }

    /**
     * Uma fornada por fundidor sem tarefa.
     *
     * @return quantos itens foram fundidos
     */
    public static int smeltForIdleSmelters(ServerWorld world, Colony colony) {
        // A fundição que ninguém pega por falta de cru chama o pedreiro antes (Regra 249).
        FurnaceFeed.orderForWaitingSmelts(world, colony);

        List<ColonyPos> village = ColonyChests.nearestFirst(world, colony.id(), colony.center());
        int coalMissing = CharcoalOrder.missing(world, colony, village);
        int coalMade = 0;
        int smelted = 0;

        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            if (worker.profession().filter(ProfessionType.SMELTER::equals).isPresent()) {
                ArtisanStockLog stockLog = new ArtisanStockLog();
                if (!VillageColonyMod.TASKS.assignedTo(worker.villagerId()).isEmpty()) {
                    stockLog.report(world, colony, worker, "smelter_advance", "assigned", 0);
                    continue;
                }
                List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
                // O carvão que a oficina espera vem antes da reserva (Regra 839).
                int coal = CharcoalOrder.smelt(world, colony, worker.villagerId(), chests, coalMissing - coalMade);
                coalMade += coal;
                int made = coal > 0 ? coal : smeltOnce(world, colony, worker.villagerId(), chests, stockLog);
                stockLog.stockResult(world, colony, worker, "smelter_advance", chests.isEmpty(), made);
                if (made > 0) {
                    WorkTime.produced(worker.villagerId(), world.getTime());
                    ReserveShift.begin(worker.villagerId(), made);
                    smelted += made;
                }
            }
        }

        CharcoalOrder.close(world, colony, village, coalMissing, coalMade);

        return smelted;
    }

    /** Uma fornada: o primeiro cru com sobra cujo produto ainda cabe no teto. */
    private static int smeltOnce(ServerWorld world, Colony colony, UUID worker, List<ColonyPos> chests,
                                 ArtisanStockLog stockLog) {
        for (var entry : world.getRecipeManager().listAllOfType(RecipeType.SMELTING)) {
            Item made = entry.value().getResult(world.getRegistryManager()).getItem();
            if (!(made instanceof BlockItem) || !VillageGoods.mayCreate(made)) {
                continue;
            }
            if (ColonyChests.countIn(world, chests, made) >= StockReserve.of(made)) {
                stockLog.candidate(0, 1, 0, true);
                continue;
            }
            for (var ingredient : entry.value().getIngredients()) {
                for (ItemStack option : ingredient.getMatchingStacks()) {
                    Item raw = option.getItem();
                    if (Crusher.isWaitingFor(world, colony, raw, made)) { // Regra 644
                        continue;
                    }
                    int keep = raw == Items.COBBLESTONE || raw == Items.COBBLED_DEEPSLATE ? MINE_FILL : KEEP;
                    int available = ColonyChests.countIn(world, chests, raw);
                    int buildNeed = BuildReserve.buildNeedOf(colony, raw);
                    int free = available - buildNeed;
                    KeepLedger.atMost(keep == KEEP ? "smelter_raw" : "mine_fill", free, keep);
                    int spare = free - keep;
                    int room = StockReserve.of(made) - ColonyChests.countIn(world, chests, made);
                    stockLog.candidate(available, 1, keep + buildNeed, room <= 0);
                    int amount = Math.min(PER_SMELTER, Math.min(spare, room));
                    if (amount <= 0) {
                        continue;
                    }
                    int taken = ColonyChests.withdraw(world, chests, raw, amount);
                    int left = ColonyChests.deposit(world, chests, made, taken);
                    if (left > 0) {
                        ColonyChests.deposit(world, chests, raw, left);
                    }
                    if (taken > left) {
                        SmeltDone.stocked(colony.id(), worker, made, taken - left, "SMELTED_STOCK", "stock replenishment");
                        return taken - left;
                    }
                }
            }
        }

        for (Item raw : INGOT_RAWS) {
            Optional<ItemStack> product = CraftingLookup.smelted(world, new ItemStack(raw));

            if (product.isEmpty() || product.get().isEmpty()) {
                continue;
            }

            Item made = product.get().getItem();
            if (made instanceof BlockItem) {
                continue;
            }
            int available = ColonyChests.countIn(world, chests, raw);
            int buildNeed = BuildReserve.buildNeedOf(colony, raw);
            int free = available - buildNeed;
            int ingots = ColonyChests.countIn(world, chests, made);
            KeepLedger.atMost("smelter_raw", free, KEEP);
            int spare = free - KEEP;
            int room = INGOT_RESERVE - ingots;
            stockLog.candidate(available, 1, KEEP + buildNeed, room <= 0);
            int amount = Math.min(PER_SMELTER, Math.min(spare, room));

            if (amount <= 0) {
                continue;
            }

            int taken = ColonyChests.withdraw(world, chests, raw, amount);
            int left = ColonyChests.deposit(world, chests, made, taken);

            if (left > 0) {
                // Sem lugar para o produto: o cru que não virou volta.
                ColonyChests.deposit(world, chests, raw, left);
            }

            if (taken - left > 0) {
                SmeltDone.stocked(colony.id(), worker, made, taken - left, "SMELTED_STOCK", "stock replenishment");
                VillageColonyMod.LOGGER.info(
                        "Colony {} — an idle smelter reserved {} {} as {}",
                        colony.id().toString().substring(0, 8), taken - left, raw, made);

                return taken - left;
            }
        }

        return 0;
    }
}
