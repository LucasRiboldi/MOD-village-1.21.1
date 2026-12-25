package com.villagecolony.fabric.event;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.coordination.LastShortage;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.coordination.TaskLoopGuard;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.work.CraftingWork;
import com.villagecolony.fabric.work.ItemStock;
import com.villagecolony.fabric.work.WorkTime;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A oficina sem espera: Regras 483 a 486. */
public final class WorkshopFlowGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(2, 2, 2);

    /** Regra 483: o pedido entregue entre dois ciclos começa na hora, sem esperar o ciclo de 30 s. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_starts_between_cycles", tickLimit = 300)
    public void theWorkshopStartsAnOrderHandedBetweenCycles(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.CARPENTER, 1);
        shop.stock(Items.OAK_PLANKS, 64);
        Task task = shop.order(TaskType.CRAFT_WOOD_MATERIAL, ResourceType.OAK_STAIRS, 4);

        int handed = IdleHands.assignNow(context.getWorld(), shop.colony);

        context.runAtTick(260, () -> shop.finish(() -> {
            context.assertTrue(handed == 1, "o carpinteiro livre não recebeu o pedido: " + handed);
            context.assertTrue(shop.count(Items.OAK_STAIRS) >= 4,
                    "Regra 483: o pedido entregue entre ciclos não começou: " + task.state()
                            + ", escadas " + shop.count(Items.OAK_STAIRS));
        }));
    }

    /** Regra 484: o pedido sem material não segura o de trás, e volta quando o material chega. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_blocked_order", tickLimit = 300)
    public void anOrderWithoutMaterialWaitsAndLetsTheNextOnePass(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.MASON, 2);
        shop.stock(Items.STONE, 64);
        Task pot = shop.order(TaskType.CRAFT_STONE_MATERIAL, ResourceType.FLOWER_POT, 1);
        pot.reprioritize(TaskPriority.CONSTRUCTION_MATERIAL);
        Task bricks = shop.order(TaskType.CRAFT_STONE_MATERIAL, ResourceType.STONE_BRICKS, 4);

        IdleHands.assignNow(context.getWorld(), shop.colony);
        TaskState potBefore = pot.state();
        TaskState bricksBefore = bricks.state();
        shop.stock(Items.BRICK, 3);

        context.runAtTick(140, () -> IdleHands.assignNow(context.getWorld(), shop.colony));
        context.runAtTick(150, () -> shop.finish(() -> {
            context.assertTrue(potBefore == TaskState.AVAILABLE && bricksBefore == TaskState.RESERVED,
                    "Regra 484: sem tijolo, o vaso devia esperar e o tijolo de pedra sair: vaso " + potBefore
                            + ", tijolo de pedra " + bricksBefore);
            context.assertTrue(pot.state() != TaskState.AVAILABLE,
                    "Regra 484: o tijolo chegou e o pedido do vaso não voltou");
        }));
    }

    /** Regra 484: a ordem de estoque não gasta o ferro que o alto-forno pedido espera. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_awaited_material", tickLimit = 500)
    public void theStockOrderLeavesTheMaterialAnotherOrderAwaits(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.SMELTER, 1);
        shop.stock(Items.IRON_INGOT, 4);
        shop.order(TaskType.CRAFT_METAL_MATERIAL, ResourceType.BLAST_FURNACE, 1);
        ItemStock.openOrders(context.getWorld(), shop.colony);

        for (int tick = 1; tick < 380; tick += 20) {
            context.runAtTick(tick, () -> IdleHands.assignNow(context.getWorld(), shop.colony));
        }

        context.runAtTick(390, () -> shop.finish(() -> context.assertTrue(shop.count(Items.IRON_INGOT) == 4,
                "Regra 484: o estoque gastou o ferro que o alto-forno espera; sobraram "
                        + shop.count(Items.IRON_INGOT) + " de 4")));
    }

    /** Regra 706: a contagem do ciclo dizia que faltavam 6 lajes; o baú já tem a meta, e a oficina não faz mais. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_checks_the_chest", tickLimit = 400)
    public void theWorkshopChecksTheChestBeforeRepeatingAnOrder(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.CARPENTER, 1);
        shop.stock(Items.OAK_PLANKS, 64);
        shop.stock(Items.OAK_SLAB, 48);
        LastShortage.measured(shop.colony.id(), java.util.Map.of(ResourceType.OAK_SLAB, 48));
        Task slabs = shop.order(TaskType.CRAFT_WOOD_MATERIAL, ResourceType.OAK_SLAB, 6);
        slabs.reserveFor(shop.workers.get(0));
        CraftingWork.run(context.getWorld(), shop.colony);

        context.runAtTick(380, () -> shop.finish(() -> {
            long open = VillageColonyMod.TASKS.ofColony(shop.colony.id()).stream()
                    .filter(task -> task.targetResource() == ResourceType.OAK_SLAB && task.isOpen()).count();
            context.assertTrue(shop.count(Items.OAK_SLAB) == 48 && open == 0,
                    "Regra 706: com a meta no baú, a oficina foi a " + shop.count(Items.OAK_SLAB) + " lajes e deixou "
                            + open + " pedido(s) aberto(s)");
            context.assertFalse(TaskLoopGuard.isHeld(slabs), "Regra 706: a meta cumprida pôs o pedido em espera");
        }));
    }

    /** Regra 485: um pedido de estoque por artesão, e o seguinte nasce quando um termina. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_many_orders", tickLimit = 600)
    public void everyArtisanHasAStockOrderAndTheNextOpensAtOnce(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.MASON, 2);
        shop.stock(Items.STONE, 64);
        shop.stock(Items.COBBLESTONE, 64);

        ItemStock.openOrders(context.getWorld(), shop.colony);
        int opened = VillageColonyMod.TASKS.ofColony(shop.colony.id()).size();

        for (int tick = 1; tick < 580; tick += 20) {
            context.runAtTick(tick, () -> IdleHands.assignNow(context.getWorld(), shop.colony));
        }

        context.runAtTick(590, () -> shop.finish(() -> {
            // As peças no baú, e não as tarefas: a concluída sai do registro no ciclo.
            long made = List.of(Items.COBBLESTONE_STAIRS, Items.COBBLESTONE_WALL, Items.COBBLESTONE_SLAB,
                            Items.STONE_SLAB, Items.STONE_BRICK_SLAB, Items.STONE_BRICK_STAIRS, Items.STONE_STAIRS,
                            Items.STONE_BRICK_WALL, Items.CHISELED_STONE_BRICKS, Items.STONE_BUTTON).stream()
                    .filter(item -> shop.count(item) > 0).count();
            context.assertTrue(opened == 2, "Regra 485: dois pedreiros livres e " + opened + " pedido(s) de estoque");
            context.assertTrue(made >= 4, "Regra 485: em um ciclo a oficina fez só " + made + " tipos de peça");
        }));
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_waiting_for_a_pot", tickLimit = 410)
    public void theMasonStocksHisOwnPiecesWhileTheBuildWaitsForAPot(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.MASON, 1);
        shop.stock(Items.STONE, 64);
        shop.stock(Items.COBBLESTONE, 64);
        ConstructionProject project = ConstructionProject.plan(shop.colony.id(), Blueprint.of(
                ResourceId.vanilla("village/plains/houses/test_workshop_pot"),
                List.of(new BlueprintBlock(new ColonyPos(0, 0, 0),
                        MinecraftTypeAdapter.toResourceId(Blocks.POTTED_DANDELION)))), shop.chest);
        VillageColonyMod.CONSTRUCTIONS.register(project);
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);
        project.moveTo(ConstructionState.WAITING_RESOURCES);
        Task pot = shop.order(TaskType.CRAFT_STONE_MATERIAL, ResourceType.FLOWER_POT, 1);
        pot.reprioritize(TaskPriority.CONSTRUCTION_MATERIAL);

        ItemStock.openOrders(context.getWorld(), shop.colony);
        for (int tick = 1; tick < 380; tick += 20) {
            context.runAtTick(tick, () -> IdleHands.assignNow(context.getWorld(), shop.colony));
        }

        context.runAtTick(390, () -> shop.finish(() -> {
            context.assertTrue(pot.state() == TaskState.AVAILABLE && shop.count(Items.FLOWER_POT) == 0,
                    "sem tijolo, o pedido do vaso devia continuar em espera");
            context.assertTrue(List.of(Items.COBBLESTONE_STAIRS, Items.COBBLESTONE_WALL, Items.COBBLESTONE_SLAB,
                            Items.STONE_SLAB, Items.STONE_BRICKS, Items.STONE_STAIRS, Items.STONE_BUTTON).stream()
                    .anyMatch(piece -> shop.count(piece) > 0),
                    "a obra esperava o vaso e o pedreiro deixou todo o estoque de pedra vazio");
        }));
    }

    /** Regra 486: feita a peça da obra, o carpinteiro não serra o resto da tora. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_keeps_logs", tickLimit = 400)
    public void aFinishedBuildOrderDoesNotBurnTheLogs(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.CARPENTER, 1);
        shop.stock(Items.OAK_LOG, 16);
        Task nominal = shop.order(TaskType.CRAFT_WOOD_MATERIAL, ResourceType.COBBLESTONE, 1);
        nominal.reserveFor(shop.workers.get(0));
        CraftingWork.run(context.getWorld(), shop.colony);

        context.runAtTick(380, () -> shop.finish(() -> context.assertTrue(
                shop.count(Items.OAK_LOG) == 16 && nominal.state() == TaskState.COMPLETED,
                "Regra 486: sem peça a fazer sobraram " + shop.count(Items.OAK_LOG) + " toras de 16, pedido "
                        + nominal.state())));
    }

    /** Regra 486: o pedido de tábua para na quantidade pedida. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_planks_stop", tickLimit = 400)
    public void aPlankOrderStopsAtTheAmountAsked(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.CARPENTER, 1);
        shop.stock(Items.OAK_LOG, 16);
        Task planks = shop.order(TaskType.CRAFT_WOOD_MATERIAL, ResourceType.OAK_PLANKS, 8);
        planks.reserveFor(shop.workers.get(0));
        CraftingWork.run(context.getWorld(), shop.colony);

        context.runAtTick(380, () -> shop.finish(() -> context.assertTrue(
                shop.count(Items.OAK_PLANKS) == 8 && planks.state() == TaskState.COMPLETED,
                "Regra 486: o pedido era de 8 tábuas e saíram " + shop.count(Items.OAK_PLANKS) + ", pedido "
                        + planks.state())));
    }

    /** Regra 484: a peça de obra entregue não conta como pedido sem resultado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_build_piece_counts", tickLimit = 400)
    public void aDeliveredBuildPieceIsNotAFruitlessOrder(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.MASON, 1);
        shop.stock(Items.COBBLESTONE, 32);
        ConstructionProject project = ConstructionProject.plan(shop.colony.id(), Blueprint.of(
                ResourceId.vanilla("village/plains/houses/test_workshop_flow"),
                List.of(new BlueprintBlock(new ColonyPos(0, 0, 0),
                        MinecraftTypeAdapter.toResourceId(Blocks.COBBLESTONE_STAIRS)))), shop.chest);
        VillageColonyMod.CONSTRUCTIONS.register(project);
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        Task nominal = shop.order(TaskType.CRAFT_STONE_MATERIAL, ResourceType.COBBLESTONE, 1);
        TaskLoopGuard.fruitless(nominal);
        TaskLoopGuard.fruitless(nominal);
        nominal.reserveFor(shop.workers.get(0));
        CraftingWork.run(context.getWorld(), shop.colony);

        context.runAtTick(380, () -> shop.finish(() -> {
            context.assertTrue(shop.count(Items.COBBLESTONE_STAIRS) > 0 && nominal.state() == TaskState.COMPLETED,
                    "o pedreiro não fez a escada da obra: " + nominal.state());
            context.assertFalse(TaskLoopGuard.isHeld(nominal),
                    "Regra 484: a escada foi entregue e o pedido da obra entrou em espera");
        }));
    }

    /** Regra 487: o pedido na mão do colega não é demanda para quem está livre. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_demand", tickLimit = 200)
    public void theOrderInAColleaguesHandsIsNotDemand(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.MASON, 1);
        UUID colleague = UUID.randomUUID();
        VillageColonyMod.WORKERS.register(colleague, shop.colony.id()).assign(ProfessionType.MASON);
        shop.owned.owning(colleague);
        shop.order(TaskType.CRAFT_STONE_MATERIAL, ResourceType.STONE_BRICKS, 4).reserveFor(colleague);

        context.runAtTick(150, () -> shop.finish(() -> {
            context.assertTrue(shop.seconds("no_demand") > 0 && shop.seconds("idle") == 0,
                    "Regra 487: o único pedido está com o colega, e o livre contou como ocioso: " + shop.line());
        }));
    }

    /** Regra 487: se só há pedido sem material, o ofício está bloqueado, e isso continua na conta da Regra 51. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_blocked_demand", tickLimit = 200)
    public void onlyOrdersWithoutMaterialCountAsBlocked(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.MASON, 1);
        shop.order(TaskType.CRAFT_STONE_MATERIAL, ResourceType.STONE_BRICKS, 1);

        context.runAtTick(150, () -> shop.finish(() -> {
            context.assertTrue(shop.seconds("productive_blocked") > 0 && shop.seconds("idle") == 0
                            && shop.seconds("no_demand") == 0,
                    "Regra 487: o pedido de tijolo de pedra sem pedra devia contar como bloqueado: " + shop.line());
        }));
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_pot_demand", tickLimit = 200)
    public void aPotWaitingForClayDoesNotCountAsBlockedMasonWork(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.MASON, 1);
        shop.order(TaskType.CRAFT_STONE_MATERIAL, ResourceType.FLOWER_POT, 1);

        context.runAtTick(150, () -> shop.finish(() ->
                context.assertTrue(shop.seconds("no_demand") > 0 && shop.seconds("productive_blocked") == 0,
                        "o vaso sem argila devia esperar sem contar como bloqueio do pedreiro: " + shop.line())));
    }

    /** Regra 512: a areia que o pedreiro dá conta de moer não deixa o fundidor como bloqueado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_crusher_demand", tickLimit = 200)
    public void theSandTheMasonCrushesDoesNotBlockTheSmelter(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.SMELTER, 1);
        UUID mason = UUID.randomUUID();
        VillageColonyMod.WORKERS.register(mason, shop.colony.id()).assign(ProfessionType.MASON);
        shop.owned.owning(mason);
        shop.stock(Items.GRAVEL, 16);
        shop.order(TaskType.COLLECT_SURFACE_RESOURCE, ResourceType.SAND, 8);

        context.runAtTick(150, () -> shop.finish(() -> context.assertTrue(
                shop.seconds("productive_blocked") == 0 && shop.seconds("no_demand") > 0,
                "Regra 512: a areia do britador contou como bloqueio do fundidor: " + shop.line())));
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "workshop_smelter_ready_first", tickLimit = 520)
    public void theSmelterMakesGlassWhileTheSandstoneOrderWaits(TestContext context) {
        Shop shop = new Shop(context, ProfessionType.SMELTER, 1);
        shop.stock(Items.SAND, 8);
        shop.stock(Items.COAL, 8);
        Task sandstone = shop.order(TaskType.SMELT_MATERIAL, ResourceType.SMOOTH_SANDSTONE, 1);
        sandstone.reprioritize(TaskPriority.CONSTRUCTION_MATERIAL);
        shop.order(TaskType.SMELT_MATERIAL, ResourceType.GLASS, 1);

        for (int tick = 1; tick <= 460; tick += 20) {
            context.runAtTick(tick, () -> IdleHands.assignNow(context.getWorld(), shop.colony));
        }

        context.runAtTick(480, () -> shop.finish(() -> {
            context.assertTrue(sandstone.state() == TaskState.AVAILABLE,
                    "sem arenito, o pedido precisa ficar na fila");
            context.assertTrue(shop.count(Items.GLASS) >= 1, "com areia e carvão, o fundidor precisa entregar vidro");
        }));
    }

    /** Uma colônia com um baú e artesãos do mesmo ofício. */
    private static final class Shop {

        final TestContext context;
        final ColonyPos chest;
        final Colony colony;
        final List<UUID> workers = new java.util.ArrayList<>();
        final ColonyFixture owned;

        Shop(TestContext context, ProfessionType profession, int hands) {
            this.context = context;
            context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
            Arena.holdWorkTime(context, Schedule.WORK_TIME);
            chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
            colony = Colony.create(UUID.randomUUID(), chest);
            VillageColonyMod.COLONIES.register(colony);
            owned = ColonyFixture.create().owning(colony);

            for (int hand = 0; hand < hands; hand++) {
                VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3 + hand, 2, 3));
                villager.setBreedingAge(0);
                villager.setAiDisabled(true);
                workers.add(villager.getUuid());
                owned.owning(villager.getUuid());
                VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id()).assign(profession);
                VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));
            }
        }

        void stock(Item item, int amount) {
            ChestDepositor.deposit(context.getWorld(), chest, item, amount);
        }

        Task order(TaskType type, ResourceType target, int amount) {
            return VillageColonyMod.TASKS.create(colony.id(), type, TaskPriority.PRODUCTION, target, amount);
        }

        int count(Item item) {
            return ColonyChests.countIn(context.getWorld(), List.of(chest), item);
        }

        String line() {
            return WorkTime.currentLine(colony.id(), context.getWorld().getTime()).orElse("sem amostra");
        }

        int seconds(String state) {
            Matcher found = Pattern.compile("\\b" + state + "=(\\d+)").matcher(line());

            return found.find() ? Integer.parseInt(found.group(1)) : -1;
        }

        void finish(Runnable checks) {
            try {
                checks.run();
            } finally {
                VillageColonyMod.TASKS.ofColony(colony.id()).forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
                TaskLoopGuard.clear(colony.id());
                IdleHands.clearAll();
                owned.cleanUp();
            }

            context.complete();
        }
    }
}
