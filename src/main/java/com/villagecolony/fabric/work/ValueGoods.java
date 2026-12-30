package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.CraftingLookup;
import com.villagecolony.fabric.integration.VillageGoods;
import com.villagecolony.fabric.world.TickCost;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Produtos de valor com o titular sem tarefa — Regra 133 (autor, 2026-10-28; jogo da 0.3.99: lenhador 74%,
 * pedreiro 48% e fundidor 44% parados com o estoque cheio) e Regra 146 (autor, 2026-10-28; taiga simulada:
 * fundidor 80% e pedreiro 64% parados com 1.209 pedras, porque o produto batia no teto de 128). O titular
 * sem tarefa do ofício, no expediente, repõe até 16 por tipo: o lenhador faz carvão vegetal da tora; o
 * pedreiro faz tijolo, pedra polida, arenito cortado e as peças de pedregulho das obras; o carpinteiro faz tábua,
 * escada e laje da tora que a vila tem mais (O4), em toda madeira da lista da vila (Regras 714 e 715); o que a obra aberta pede vem primeiro (O1); o fazendeiro faz composto da
 * semente de sobra (O7); o fundidor funde o
 * minério cru, assa a carne, e faz pedra, pedra lisa, vidro, vidraça (T5, autor 2026-10-29), tijolo e terracota. Cada receita guarda uma
 * reserva do cru ({@link Recipe#keep}) e para com o produto na reserva da classe dele ({@link StockReserve}, Regra 340):
 * o estoque das obras vem primeiro. Além da reserva, todo ofício guarda o cru que a obra aberta ainda vai pôr (Regra 470),
 * e o pedreiro quebra a pedra de sobra no pedregulho que falta à obra (Regra 469).
 */
public final class ValueGoods {

    /** Quantos do cru um lote gasta, no máximo. */
    static final int BATCH = 8;

    /** A reserva de cru das matérias que as obras também usam (Regras 349 e 470). */
    static final int KEEP_RAW = 32;

    /** Uma receita: {@code in} do cru dão {@code out} do produto; o cru nunca desce de {@code keep}. */
    record Recipe(Item raw, int in, Item product, int out, int keep) {

        static Recipe oneToOne(Item raw, Item product) {
            return new Recipe(raw, 1, product, 1, KEEP_RAW);
        }

        /** Minério cru e carne: nada os usa crus, não há reserva. */
        static Recipe allOf(Item raw, Item product) {
            return new Recipe(raw, 1, product, 1, 0);
        }
    }

    /** O que cada ofício transforma, na ordem de preferência. */
    static final Map<ProfessionType, List<Recipe>> RECIPES = Map.of(
            ProfessionType.MASON, List.of(
                    Recipe.oneToOne(Items.STONE, Items.STONE_BRICKS),
                    new Recipe(Items.COBBLESTONE, 6, Items.COBBLESTONE_STAIRS, 4, KEEP_RAW),
                    new Recipe(Items.COBBLESTONE, 3, Items.COBBLESTONE_SLAB, 6, KEEP_RAW),
                    new Recipe(Items.COBBLESTONE, 6, Items.COBBLESTONE_WALL, 6, KEEP_RAW),
                    new Recipe(Items.STONE_BRICKS, 1, Items.CHISELED_STONE_BRICKS, 1, 8),
                    Recipe.oneToOne(Items.SANDSTONE, Items.CUT_SANDSTONE),
                    Recipe.oneToOne(Items.RED_SANDSTONE, Items.CUT_RED_SANDSTONE),
                    Recipe.oneToOne(Items.ANDESITE, Items.POLISHED_ANDESITE),
                    Recipe.oneToOne(Items.GRANITE, Items.POLISHED_GRANITE),
                    Recipe.oneToOne(Items.DIORITE, Items.POLISHED_DIORITE),
                    Recipe.oneToOne(Items.COBBLED_DEEPSLATE, Items.POLISHED_DEEPSLATE)),
            ProfessionType.SMELTER, List.of(
                    Recipe.allOf(Items.RAW_IRON, Items.IRON_INGOT),
                    Recipe.allOf(Items.RAW_GOLD, Items.GOLD_INGOT),
                    Recipe.allOf(Items.BEEF, Items.COOKED_BEEF),
                    Recipe.allOf(Items.PORKCHOP, Items.COOKED_PORKCHOP),
                    Recipe.allOf(Items.MUTTON, Items.COOKED_MUTTON),
                    Recipe.allOf(Items.CHICKEN, Items.COOKED_CHICKEN),
                    Recipe.allOf(Items.RABBIT, Items.COOKED_RABBIT),
                    Recipe.oneToOne(Items.COBBLESTONE, Items.STONE),
                    Recipe.oneToOne(Items.STONE, Items.SMOOTH_STONE),
                    Recipe.oneToOne(Items.SAND, Items.GLASS),
                    new Recipe(Items.GLASS, 6, Items.GLASS_PANE, 16, 8),
                    Recipe.oneToOne(Items.CLAY_BALL, Items.BRICK),
                    Recipe.oneToOne(Items.CLAY, Items.TERRACOTTA),
                    Recipe.oneToOne(Items.SANDSTONE, Items.SMOOTH_SANDSTONE)),
            // O composto do fazendeiro (O7): 24 sementes, a média do compostor do jogo, dão uma farinha de osso.
            ProfessionType.FARMER, List.of(
                    new Recipe(Items.WHEAT_SEEDS, 24, Items.BONE_MEAL, 1, KEEP_RAW)));

    private ValueGoods() {
    }

    public static void register() {
        TickCost.onServerTick(ValueGoods.class, server -> {
            ServerWorld world = server.getOverworld();
            long now = world.getTime();

            if (now % 1200 != 300) {
                return;
            }

            for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
                if (colony.isActive() && colony.isAttended(now)) {
                    pass(world, colony);
                }
            }
        });
    }

    /** Um lote por titular livre de cada ofício desta colônia. */
    static int pass(ServerWorld world, Colony colony) {
        List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
        int made = 0;

        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            Optional<ProfessionType> trade = worker.profession();

            if (trade.isEmpty()) {
                continue;
            }
            ArtisanStockLog stockLog = ArtisanStockLog.tracks(trade.get()) ? new ArtisanStockLog() : null;
            if (!(world.getEntity(worker.villagerId()) instanceof VillagerEntity villager)) {
                if (stockLog != null) {
                    stockLog.report(world, colony, worker, "value_goods", "worker_unavailable", 0);
                }
                continue;
            }
            if (!VillageColonyMod.TASKS.assignedTo(worker.villagerId()).isEmpty()) {
                if (stockLog != null) {
                    stockLog.report(world, colony, worker, "value_goods", "assigned", 0);
                }
                continue;
            }
            if (!WorkHours.isWorkTime(world, villager) || villager.isSleeping() || LevelingShift.isActive(world, villager)) {
                continue;
            }

            // A lã guardada vira tapete e lã tingida, de cor sorteada (Regra 240); antes, a flor vira corante (Regra 272).
            if (trade.get() == ProfessionType.SHEPHERD) {
                if (ShepherdDyes.step(world, colony, villager, chests)) {
                    made++;
                    continue;
                }

                // Com lã branca em falta, a guardada espera para ser tingida (Regra 791).
                Optional<ShepherdWoolGoods.Made> lot = ShepherdWhitening.isWanted(colony.id()) ? Optional.empty()
                        : ShepherdWoolGoods.step(world, chests, world.getRandom());

                lot.ifPresent(goods -> {
                    villager.swingHand(Hand.MAIN_HAND);
                    ActionJournal.action(worker.villagerId(), "CRAFTED", ActionJournal.idOf(goods.product()), goods.count(), null,
                            "value goods");
                });
                made += lot.isPresent() ? 1 : 0;

                continue;
            }

            java.util.function.ToIntFunction<Item> buildNeed = item -> BuildReserve.buildNeedOf(colony, item);

            // Regra 469: o pedregulho que falta à obra sai da pedra de sobra, antes de qualquer produto de valor.
            if (trade.get() == ProfessionType.MASON) {
                int cobble = cobbleForTheBuild(world, chests, buildNeed);

                if (cobble > 0) {
                    villager.swingHand(Hand.MAIN_HAND);
                    ActionJournal.action(worker.villagerId(), "CRAFTED", ActionJournal.idOf(Items.COBBLESTONE), cobble,
                            null, "cobble for the build");
                    made++;
                    if (stockLog != null) {
                        stockLog.report(world, colony, worker, "value_goods", "build_cobble", cobble);
                    }
                    continue;
                }
            }

            Optional<Recipe> recipe = select(world, chests, trade.get(), item -> buildNeed.applyAsInt(item) > 0,
                    buildNeed, lot -> Crusher.isWaitingFor(world, colony, lot.raw(), lot.product()), stockLog);
            int crafted = 0;

            if (recipe.isPresent()) {
                Recipe selected = recipe.get();
                crafted = batch(world, chests, selected, buildNeed.applyAsInt(selected.raw()));

                if (crafted > 0) {
                    villager.swingHand(Hand.MAIN_HAND);
                    if (trade.get() == ProfessionType.SMELTER && CraftingLookup.smeltingInputsFor(
                            world, selected.product()).contains(selected.raw())) {
                        SmeltDone.stocked(colony.id(), worker.villagerId(), selected.product(), crafted,
                                "SMELTED_STOCK", "value goods");
                    } else {
                        ActionJournal.action(worker.villagerId(), "CRAFTED", ActionJournal.idOf(selected.product()),
                                crafted, null, "value goods");
                    }
                    made++;
                }
            }
            if (stockLog != null) {
                stockLog.stockResult(world, colony, worker, "value_goods", chests.isEmpty(), crafted);
            }
        }

        return made;
    }

    /**
     * O lote com a obra aberta primeiro (Regra 470): o produto que ela pede vem antes, e o cru que ela ainda vai pôr
     * ({@code buildNeed}) fica no baú além da reserva.
     */
    static Optional<Recipe> recipeForBuild(ServerWorld world, List<ColonyPos> chests, ProfessionType trade,
                                           java.util.function.ToIntFunction<Item> buildNeed) {
        return select(world, chests, trade, item -> buildNeed.applyAsInt(item) > 0, buildNeed, lot -> false, null);
    }

    /**
     * O pedregulho que falta à obra aberta, quebrado da pedra de sobra — Regra 469: até {@link #BATCH} por vez, só
     * enquanto o baú tem menos pedregulho do que a obra pede, e sem tocar na reserva de pedra nem na pedra da obra.
     * Fora disso a pedra fica pedra: o fundidor faz o caminho inverso (pedregulho em pedra) com o que sobra.
     *
     * @return quantos pedregulhos saíram
     */
    static int cobbleForTheBuild(ServerWorld world, List<ColonyPos> chests,
                                 java.util.function.ToIntFunction<Item> buildNeed) {
        int lacking = buildNeed.applyAsInt(Items.COBBLESTONE) - ColonyChests.countIn(world, chests, Items.COBBLESTONE);
        int spare = ColonyChests.countIn(world, chests, Items.STONE) - KEEP_RAW - buildNeed.applyAsInt(Items.STONE);
        int wanted = Math.min(BATCH, Math.min(lacking, spare));

        if (wanted <= 0) {
            return 0;
        }

        int taken = ColonyChests.withdraw(world, chests, Items.STONE, wanted);
        int left = taken;

        for (ColonyPos chest : chests) {
            if (left <= 0) {
                break;
            }

            left = ChestDepositor.deposit(world, chest, Items.COBBLESTONE, left);
        }

        if (left > 0) {
            ChestDepositor.deposit(world, chests.getFirst(), Items.STONE, left);
        }

        return taken - left;
    }

    /** O lote que este ofício pode fazer agora: cru acima da reserva e produto abaixo do teto. */
    static Optional<Recipe> recipeFor(ServerWorld world, List<ColonyPos> chests, ProfessionType trade) {
        return recipeFor(world, chests, trade, item -> false);
    }

    /**
     * O mesmo, com o que a obra aberta pede primeiro — O1 e O4 (autor, 2026-10-28): o pedreiro e o carpinteiro fazem
     * antes as peças de pedra e de madeira da planta; sem pedido, a ordem de sempre.
     */
    static Optional<Recipe> recipeFor(ServerWorld world, List<ColonyPos> chests, ProfessionType trade,
                                      java.util.function.Predicate<Item> wanted) {
        return select(world, chests, trade, wanted, item -> 0, lot -> false, null);
    }

    private static Optional<Recipe> select(ServerWorld world, List<ColonyPos> chests, ProfessionType trade,
                                           java.util.function.Predicate<Item> wanted,
                                           java.util.function.ToIntFunction<Item> buildNeed,
                                           java.util.function.Predicate<Recipe> waits,
                                           @Nullable ArtisanStockLog stockLog) {
        List<Recipe> recipes = switch (trade) {
            case LUMBERJACK -> charcoalFromTheMostLogs(world, chests);
            case CARPENTER -> woodFromTheMostLogs(world, chests);
            default -> RECIPES.getOrDefault(trade, List.of());
        };
        List<Recipe> ordered = new java.util.ArrayList<>(recipes);

        ordered.sort(java.util.Comparator.comparing(recipe -> !wanted.test(recipe.product())));

        for (Recipe recipe : ordered) {
            if (waits.test(recipe)) { // Regra 644
                continue;
            }
            int keep = recipe.keep() + buildNeed.applyAsInt(recipe.raw());

            int raw = ColonyChests.countIn(world, chests, recipe.raw());
            if (KeepLedger.below("value_raw", raw, keep + recipe.in())) {
                if (stockLog != null) {
                    stockLog.candidate(raw, recipe.in(), keep, false);
                }
                continue;
            }
            boolean atTarget = ColonyChests.countIn(world, chests, recipe.product()) >= StockReserve.of(recipe.product());
            if (stockLog != null) {
                stockLog.candidate(raw, recipe.in(), keep, atTarget);
            }
            if (!atTarget) {
                return Optional.of(recipe);
            }
        }

        return Optional.empty();
    }

    /**
     * A madeira adiantada do carpinteiro — O4: da tora de que a vila tem mais, a tábua (1 dá 4), e da tábua a escada
     * (6 dão 4) e a laje (3 dão 6), da mesma espécie, quando a peça está na lista da vila (Regras 714 e 715).
     */
    private static List<Recipe> woodFromTheMostLogs(ServerWorld world, List<ColonyPos> chests) {
        Item most = null;
        int mostCount = 0;

        for (Item item : Registries.ITEM) {
            String path = Registries.ITEM.getId(item).getPath();

            if (path.endsWith("_log") && !path.startsWith("stripped_")
                    && item.getDefaultStack().isIn(ItemTags.LOGS_THAT_BURN)) {
                int count = ColonyChests.countIn(world, chests, item);

                if (count > mostCount) {
                    most = item;
                    mostCount = count;
                }
            }
        }

        if (most == null) {
            return List.of();
        }

        net.minecraft.util.Identifier log = Registries.ITEM.getId(most);
        String species = log.getPath().substring(0, log.getPath().length() - "_log".length());
        Item planks = Registries.ITEM.get(net.minecraft.util.Identifier.of(log.getNamespace(), species + "_planks"));
        Item stairs = Registries.ITEM.get(net.minecraft.util.Identifier.of(log.getNamespace(), species + "_stairs"));
        Item slab = Registries.ITEM.get(net.minecraft.util.Identifier.of(log.getNamespace(), species + "_slab"));

        if (planks == Items.AIR) {
            return List.of();
        }

        List<Recipe> recipes = new java.util.ArrayList<>(List.of(new Recipe(most, 1, planks, 4, KEEP_RAW)));

        if (stairs != Items.AIR && VillageGoods.mayCreate(stairs)) {
            recipes.add(new Recipe(planks, 6, stairs, 4, 8));
        }

        if (slab != Items.AIR && VillageGoods.mayCreate(slab)) {
            recipes.add(new Recipe(planks, 3, slab, 6, 8));
        }

        return recipes;
    }

    /** O carvão vegetal sai da tora de que a vila tem mais. */
    private static List<Recipe> charcoalFromTheMostLogs(ServerWorld world, List<ColonyPos> chests) {
        Item most = null;
        int mostCount = 0;

        for (Item item : Registries.ITEM) {
            if (item.getDefaultStack().isIn(ItemTags.LOGS_THAT_BURN)) {
                int count = ColonyChests.countIn(world, chests, item);

                if (count > mostCount) {
                    most = item;
                    mostCount = count;
                }
            }
        }

        return most == null ? List.of() : List.of(Recipe.oneToOne(most, Items.CHARCOAL));
    }

    /**
     * Faz quantas vezes a receita couber em {@link #BATCH} do cru (ou uma vez, quando ela pede mais), acima da
     * reserva, e põe o produto no
     * primeiro baú com lugar; o cru que não virou produto volta.
     *
     * @return quanto do produto saiu
     */
    static int batch(ServerWorld world, List<ColonyPos> chests, Recipe recipe) {
        return batch(world, chests, recipe, 0);
    }

    private static int batch(ServerWorld world, List<ColonyPos> chests, Recipe recipe, int buildReserve) {
        int spare = ColonyChests.countIn(world, chests, recipe.raw()) - recipe.keep() - buildReserve;
        // O lote é de BATCH do cru, ou de uma receita quando ela pede mais que isso (o composto). Abaixo da reserva sai ao
        // menos uma receita, mesmo que ela renda mais que a reserva (4 tijolos de pedra para a reserva de 1, Regra 340).
        int missing = StockReserve.of(recipe.product()) - ColonyChests.countIn(world, chests, recipe.product());
        int crafts = Math.min(Math.min(Math.max(BATCH, recipe.in()), spare) / recipe.in(),
                (missing + recipe.out() - 1) / recipe.out());

        if (crafts <= 0) {
            return 0;
        }

        int taken = ColonyChests.withdraw(world, chests, recipe.raw(), crafts * recipe.in());
        crafts = taken / recipe.in();

        int made = crafts * recipe.out();
        int left = made;

        for (ColonyPos chest : chests) {
            if (left <= 0) {
                break;
            }

            left = ChestDepositor.deposit(world, chest, recipe.product(), left);
        }

        // O que não coube volta como cru, na proporção da receita, junto com a sobra que não fez receita.
        int rawBack = taken - crafts * recipe.in() + (left * recipe.in()) / recipe.out();

        if (rawBack > 0 && !chests.isEmpty()) {
            ChestDepositor.deposit(world, chests.getFirst(), recipe.raw(), rawBack);
        }

        return made - left;
    }
}
