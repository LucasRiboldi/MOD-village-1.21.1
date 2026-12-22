package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.construction.model.MaterialRequest;
import com.villagecolony.core.coordination.ColonyCycle;
import com.villagecolony.core.resource.model.ResourceTally;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BiomeConstructionSupply;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.PlantPatch;
import com.villagecolony.fabric.integration.SandNearWater;
import com.villagecolony.fabric.integration.SupplyRoute;
import com.villagecolony.fabric.integration.SupplySource;
import com.villagecolony.fabric.integration.VillageStyle;
import com.villagecolony.fabric.world.GeneratedVillages;
import com.villagecolony.gametest.Arena;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.biome.BiomeKeys;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * O ingrediente sem rota aparece no baú do artesão depois de quatro despachos
 * de ciclo — Regra 40, ADR-040. Ingrediente de drop (linha,
 * corante) não espera: tem rota sempre (DropIngredients).
 *
 * <p>No playtest das 02:45 a casa do pastor esperou 7 min 45 s pelo tear (a
 * linha não tem fonte na colônia) e 4 min 17 s pela vidraça. A peça pronta
 * não aparece: aparece o que falta para o artesão fazê-la.
 */
public final class BuilderMaterialsGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void theBuilderTakesTheNeededBlockFromAnotherVillageChest(TestContext context) {
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.OAK_PLANKS);

        try {
            Inventory carpenterChest = (Inventory) context.getWorld().getBlockEntity(
                    MinecraftTypeAdapter.toBlockPos(setup.carpenterChest()));
            carpenterChest.setStack(0, new ItemStack(Items.OAK_PLANKS, 2));

            context.assertTrue(BuilderMaterials.takeMaterial(
                            context.getWorld(), setup.project(), Blocks.OAK_PLANKS)
                            .filter(Items.OAK_PLANKS::equals).isPresent(),
                    "o construtor não retirou a tábua do baú remoto da vila");
            context.assertTrue(count(context, setup.carpenterChest(), Items.OAK_PLANKS) == 1,
                    "a retirada não consumiu exatamente uma tábua do baú remoto");
            context.assertTrue(count(context, setup.builderChest(), Items.OAK_PLANKS) == 0,
                    "a tábua apareceu no baú do construtor em vez de ser entregue fisicamente");
        } finally {
            setup.cleanUp();
        }

        context.complete();
    }

    /**
     * <b>A linha não consome quatro despachos</b> — 2026-09-30. Ela é
     * ingrediente de drop ({@code DropIngredients}): tem rota sempre, e
     * aparece no baú quando o carpinteiro fabrica o tear. O caminho dos quatro
     * despachos, que é o da peça sem rota, não conjura nada para o tear.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void theStringOfALoomHasARouteAndIsNotStockedByTheAttempts(TestContext context) {
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.LOOM);

        try {
            context.assertTrue(BiomeConstructionSupply.hasRouteInBiome(
                            context.getWorld(), setup.project().colonyId(), Items.STRING),
                    "a linha devia ter rota: ela aparece sozinha");

            for (int attempt = 1; attempt <= 3; attempt++) {
                BuilderMaterials.hasOrStocksConstructionMaterial(
                        context.getWorld(), setup.project(), Items.LOOM);
            }

            context.assertTrue(count(context, setup.carpenterChest(), Items.STRING) == 0,
                    "a linha foi conjurada antes da quarta espera");

            context.assertTrue(count(context, setup.builderChest(), Items.LOOM) == 0
                            && count(context, setup.carpenterChest(), Items.LOOM) == 0,
                    "o tear apareceu pronto; quem o faz e o carpinteiro");
        } finally {
            setup.cleanUp();
        }

        context.complete();
    }

    /** O diagnostico de suprimento mostra a cadeia que a obra vai depender. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void theSupplyRouteExplainsCraftingDependencies(TestContext context) {
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.OAK_PLANKS);

        try {
            SupplyRoute route = BiomeConstructionSupply.routeInBiome(
                    context.getWorld(), setup.project().colonyId(), Items.OAK_PLANKS);

            context.assertTrue(route.available(), "tabua de carvalho devia ter rota no bioma");
            context.assertTrue(route.source() == SupplySource.CRAFTING,
                    "a rota devia explicar que a tabua vem de receita: " + route);
            context.assertTrue(route.inputs().stream().anyMatch(input -> input.item().equals(Items.OAK_LOG)
                            && input.source() == SupplySource.BIOME_RESOURCE),
                    "a rota devia mostrar a tora local como dependencia: " + route);
        } finally {
            setup.cleanUp();
        }

        context.complete();
    }

    /**
     * Calcita tem rota física de mineração antes do abastecimento terminal
     * (ADR-022). Folha não entra: a regra do lenhador é não colhê-la.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void calciteKeepsAMiningRouteBeforeFallback(TestContext context) {
        Setup calcite = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.CALCITE);

        try {
            assertMiningRouteWithoutFallback(context, calcite, Items.CALCITE);
        } finally {
            calcite.cleanUp();
        }

        context.complete();
    }

    /** Longe das praias das outras arenas: sem areia, o vidro aparece para a vidraça. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void theGlassForAPaneAppearsInTheSmelterChestWithoutABeach(TestContext context) {
        BlockPos far = context.getAbsolutePos(new BlockPos(2, 2, 2)).add(-3_000, 0, 3_000);
        Setup setup = setUp(context, far, Items.GLASS_PANE);
        // A vidraça é do fundidor desde a divisão por material (CraftFamily, 2026-10-11). O ofício não troca por
        // assign (Regra 383): o teste solta o de carpinteiro antes.
        var worker = VillageColonyMod.WORKERS.find(setup.carpenter()).orElseThrow();
        worker.unassign();
        worker.assign(ProfessionType.SMELTER);

        try {
            for (int attempt = 1; attempt <= 4; attempt++) {
                BuilderMaterials.hasOrStocksConstructionMaterial(
                        context.getWorld(), setup.project(), Items.GLASS_PANE);
            }

            for (int dispatch = 1; dispatch <= com.villagecolony.fabric.integration.BiomeConstructionSupply.DISPATCHES_BEFORE_STOCKING; dispatch++) {
                ConstructionSupplyDispatches.recordCycleDispatch(
                        setup.project().id(), Items.GLASS_PANE, dispatch);
            }

            BuilderMaterials.hasOrStocksConstructionMaterial(
                    context.getWorld(), setup.project(), Items.GLASS_PANE);

            context.assertTrue(count(context, setup.carpenterChest(), Items.GLASS) == 6,
                    "o vidro da vidraça não apareceu no baú do fundidor: "
                            + count(context, setup.carpenterChest(), Items.GLASS));
            context.assertTrue(count(context, setup.carpenterChest(), Items.SAND) == 0,
                    "a areia, que é natural, apareceu do nada");
        } finally {
            setup.cleanUp();
        }

        context.complete();
    }

    /**
     * Rota no papel não basta: se a profissão não entregou depois de quatro
     * esperas, a peça que trava a obra aparece no baú do construtor.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void aProfessionRouteThatDoesNotDeliverFallsBackToTheBuilderChest(TestContext context) {
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.OAK_PLANKS);

        try {
            context.assertTrue(BiomeConstructionSupply.hasRouteInBiome(
                            context.getWorld(), setup.project().colonyId(), Items.OAK_PLANKS),
                    "a tábua deveria ter rota local para testar a rota só no papel");

            for (int attempt = 1; attempt <= 3; attempt++) {
                context.assertFalse(BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project()),
                        "a rota profissional foi contornada antes da quarta espera: " + attempt);

                MaterialRequest request = MaterialRequests.of(setup.project().id()).orElse(null);
                context.assertTrue(request != null && request.state() == MaterialRequest.State.RESOLVING
                                && request.source() == MaterialRequest.Source.PROFESSION,
                        "a falta deveria continuar priorizando a profissão antes da quarta espera: " + request);
            }

            // Consultas não gastam tentativa: só o despacho do ciclo conta — ADR-040 §2.
            for (int dispatch = 1; dispatch <= com.villagecolony.fabric.integration.BiomeConstructionSupply.DISPATCHES_BEFORE_STOCKING; dispatch++) {
                ConstructionSupplyDispatches.recordCycleDispatch(setup.project().id(), Items.OAK_PLANKS, dispatch);
            }

            context.assertTrue(BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project()),
                    "o quarto despacho da rota só no papel não abasteceu o construtor");
            context.assertTrue(count(context, setup.builderChest(), Items.OAK_PLANKS) == 1,
                    "a peça faltante não apareceu no baú do construtor");

            MaterialRequest fourth = MaterialRequests.of(setup.project().id()).orElse(null);
            context.assertTrue(fourth != null && fourth.state() == MaterialRequest.State.DELIVERED
                            && fourth.source() == MaterialRequest.Source.STOCKED,
                    "o quarto despacho deveria ficar registrado como estoque de resgate: " + fourth);
        } finally {
            setup.cleanUp();
        }

        context.complete();
    }

    /** A peça no baú fica registrada como entregue pelo baú — ADR-035 §3. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void aPieceInTheChestIsRecordedAsDeliveredByTheChest(TestContext context) {
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.OAK_PLANKS);

        try {
            for (int dispatch = 1; dispatch <= 3; dispatch++) {
                ConstructionSupplyDispatches.recordCycleDispatch(
                        setup.project().id(), Items.OAK_PLANKS, dispatch);
            }

            Inventory carpenterChest = (Inventory) context.getWorld().getBlockEntity(
                    MinecraftTypeAdapter.toBlockPos(setup.carpenterChest()));
            carpenterChest.setStack(0, new ItemStack(Items.OAK_PLANKS, 2));

            boolean has = BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project());
            MaterialRequest request = MaterialRequests.of(setup.project().id()).orElse(null);

            context.assertTrue(has && request != null
                            && request.state() == MaterialRequest.State.DELIVERED
                            && request.source() == MaterialRequest.Source.CHEST,
                    "a tábua no baú devia ficar registrada como entregue pelo baú: " + request);

            ConstructionSupplyDispatches.recordCycleDispatch(setup.project().id(), Items.OAK_PLANKS, 4);
            context.assertFalse(ConstructionSupplyDispatches.fallbackDue(setup.project().id(), Items.OAK_PLANKS),
                    "a entrega física no baú não reiniciou os despachos da obra");
        } finally {
            setup.cleanUp();
        }

        context.complete();
    }

    /**
     * Vidraça sem praia e sem britador — P2d, 2026-10-11 (substitui a regra de
     * ADR-036 item 6 para a vidraça): o vidro não tem rota, a janela vira cerca
     * de madeira, que o carpinteiro faz. O pedido segue pela profissão do começo
     * ao fim, e o vidro não aparece no baú.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void aPaneWithoutABeachAsksTheCarpenterForAFence(TestContext context) {
        BlockPos far = context.getAbsolutePos(new BlockPos(2, 2, 2)).add(-3_000, 0, -3_000);
        Setup setup = setUp(context, far, Items.GLASS_PANE);

        try {
            BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project());
            MaterialRequest first = MaterialRequests.of(setup.project().id()).orElse(null);

            BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project());
            BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project());
            BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project());

            for (int attempt = 1; attempt <= 4; attempt++) {
                ConstructionSupplyDispatches.recordCycleDispatch(
                        setup.project().id(), Items.GLASS_PANE, attempt);
            }

            BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project());
            MaterialRequest fourth = MaterialRequests.of(setup.project().id()).orElse(null);

            context.assertTrue(first != null && first.state() == MaterialRequest.State.RESOLVING
                            && first.source() == MaterialRequest.Source.PROFESSION,
                    "sem rota de vidro a janela devia pedir a cerca ao carpinteiro: " + first);
            context.assertTrue(fourth != null && fourth.state() == MaterialRequest.State.RESOLVING
                            && fourth.source() == MaterialRequest.Source.PROFESSION,
                    "as quatro tentativas de vidraça não podem criá-la do nada: " + fourth);
        } finally {
            setup.cleanUp();
        }

        context.complete();
    }

    /** A busca vazia deve abastecer o baú da profissão que procurou o recurso. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void emptySurfaceSearchStocksTheSmelterChestEvenWhenAnotherChestHasClay(TestContext context) {
        SurfaceSupplySetup setup = setUpSurfaceSupply(context, context.getAbsolutePos(new BlockPos(2, 2, 2)));

        try {
            Inventory otherChest = (Inventory) context.getWorld().getBlockEntity(
                    MinecraftTypeAdapter.toBlockPos(setup.otherChest()));
            otherChest.setStack(0, new ItemStack(Items.CLAY_BALL, 1));

            context.assertTrue(BiomeConstructionSupply.stockAfterEmptySearches(
                            context.getWorld(), setup.colony().id(), setup.colony().center(),
                            Items.CLAY_BALL, 1, ProfessionType.SMELTER),
                    "a busca vazia devia abastecer o baú do fundidor");

            context.assertTrue(count(context, setup.smelterChest(), Items.CLAY_BALL) == 1,
                    "o clay ball já existia na colônia, mas não apareceu no baú do fundidor");

            // Playtest 0.3.31: o que a vila tem é levado, e não criado de novo.
            context.assertTrue(count(context, setup.otherChest(), Items.CLAY_BALL) == 0,
                    "o clay ball surgiu no baú do fundidor em vez de vir do outro baú da vila");
        } finally {
            setup.cleanUp();
        }

        context.complete();
    }

    /** Consultar o baú não equivale a abrir quatro trabalhos na colônia. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void onlyCycleDispatchesSpendConstructionFallbackAttempts(TestContext context) {
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.HOPPER);

        try {
            for (int query = 1; query <= 4; query++) {
                context.assertFalse(BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project()),
                        "a consulta " + query + " do construtor gastou uma tentativa de despacho");
            }

            context.assertTrue(count(context, setup.builderChest(), Items.HOPPER) == 0,
                    "a terracota apareceu antes dos despachos do ciclo");

            for (int dispatch = 1; dispatch <= com.villagecolony.fabric.integration.BiomeConstructionSupply.DISPATCHES_BEFORE_STOCKING; dispatch++) {
                ConstructionSupplyDispatches.recordCycleDispatch(
                        setup.project().id(), Items.HOPPER, dispatch);
            }

            context.assertTrue(BuilderMaterials.hasMaterialForNextBlock(context.getWorld(), setup.project()),
                    "os despachos distintos não liberaram a contingência terminal");
            context.assertTrue(count(context, setup.builderChest(), Items.HOPPER) == 1,
                    "a contingência terminal não entrou no baú do construtor");
        } finally {
            setup.cleanUp();
        }

        context.complete();
    }

    /** Rota sem caminho nenhum conta todo ciclo: nenhuma tarefa vai nascer para ela (Regra 51). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials")
    public void aPieceWithNoRouteAtAllCountsEveryCycle(TestContext context) {
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.FLETCHING_TABLE);
        SupplyRoute route = BiomeConstructionSupply.routeInBiome(
                context.getWorld(), setup.colony().id(), Items.FLETCHING_TABLE);
        context.assertTrue(!route.available() && route.inputs().stream()
                        .anyMatch(input -> !input.available() && input.item() == Items.FLINT),
                "a falta de sílex precisa aparecer no diagnóstico da bancada de flecheiro");

        setup.project().moveTo(ConstructionState.PREPARING);
        setup.project().moveTo(ConstructionState.BUILDING);
        setup.project().moveTo(ConstructionState.WAITING_RESOURCES);
        VillageColonyMod.CONSTRUCTIONS.register(setup.project());
        ConstructionSupplyDispatches.renewForCycle(context.getWorld(), setup.colony());

        context.waitAndRun(1, () -> {
            try {
                ConstructionSupplyDispatches.renewForCycle(context.getWorld(), setup.colony());

                // Contou os dois ciclos e a peça surgiu (G2: ao travar, aparece no baú do construtor).
                context.assertTrue(count(context, setup.builderChest(), Items.FLETCHING_TABLE) == 1,
                        "a peça sem rota nenhuma não contou os ciclos da obra e não surgiu");
            } finally {
                setup.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * Rota de papel sem tarefa aberta é rota travada: ninguém a executa — G2, 2026-10-20. Dois
     * ciclos sem progresso e a peça aparece no baú do construtor (era: a contagem esperava uma
     * tarefa da cadeia, e a obra ficava parada; ADR-040, emenda de 2026-10-20).
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials_a_route_without_an_open_task_is_a_stall")
    public void aRouteWithoutAnOpenTaskIsAStall(TestContext context) {
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.OAK_PLANKS);

        setup.project().moveTo(ConstructionState.PREPARING);
        setup.project().moveTo(ConstructionState.BUILDING);
        setup.project().moveTo(ConstructionState.WAITING_RESOURCES);
        VillageColonyMod.CONSTRUCTIONS.register(setup.project());
        ConstructionSupplyDispatches.renewForCycle(context.getWorld(), setup.colony());

        context.assertTrue(count(context, setup.builderChest(), Items.OAK_PLANKS) == 0,
                "a tábua surgiu no primeiro ciclo, antes de a rota ter um minuto");

        context.waitAndRun(1, () -> {
            try {
                ConstructionSupplyDispatches.renewForCycle(context.getWorld(), setup.colony());

                context.assertTrue(count(context, setup.builderChest(), Items.OAK_PLANKS) == 1,
                        "a rota de papel sem tarefa não foi tratada como travada");
            } finally {
                VillageColonyMod.CONSTRUCTIONS.removeOfColony(setup.colony().id());
                VillageColonyMod.TASKS.clear();
                setup.cleanUp();
            }

            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials_bookshelf_cane")
    public void theBookshelfGivesTheFarmerTimeToGatherItsCane(TestContext context) {
        BlockPos center = context.getAbsolutePos(new BlockPos(2, 2, 2));
        Setup setup = setUp(context, center, Items.BOOKSHELF);
        BlockPos cane = new BlockPos(6, 2, 5);
        context.setBlockState(cane.down(), Blocks.SAND);
        context.setBlockState(cane.down().north(), Blocks.WATER);
        context.setBlockState(cane, Blocks.SUGAR_CANE);
        context.setBlockState(cane.up(), Blocks.SUGAR_CANE);
        var world = context.getWorld();
        Arena.biomeAround(world, center, BiomeKeys.TAIGA);
        UUID farmer = UUID.randomUUID();
        UUID colony = setup.colony().id();
        VillageColonyMod.WORKERS.register(farmer, colony).assign(ProfessionType.FARMER);
        setup.project().moveTo(ConstructionState.PREPARING);
        setup.project().moveTo(ConstructionState.BUILDING);
        setup.project().moveTo(ConstructionState.WAITING_RESOURCES);
        VillageColonyMod.CONSTRUCTIONS.register(setup.project());
        ConstructionSupplyDispatches.renewForCycle(world, setup.colony());

        context.waitAndRun(1, () -> {
            var gather = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_SOIL,
                    TaskPriority.PRODUCTION, ResourceType.SUGAR_CANE, 3);
            try {
                BlockPos caneAt = context.getAbsolutePos(cane);
                context.assertTrue(world.getBiome(center).matchesKey(BiomeKeys.TAIGA)
                                && PlantPatch.in(world, caneAt, caneAt.getY(), ResourceType.SUGAR_CANE).isPresent(),
                        "o cenário precisa de uma fonte de cana na taiga");
                ConstructionSupplyDispatches.prioritizeForCycle(world, setup.colony());
                context.assertTrue(gather.priority() == TaskPriority.CONSTRUCTION_MATERIAL,
                        "a coleta de cana não recebeu a prioridade da estante");
                gather.reserveFor(farmer);
                ConstructionSupplyDispatches.renewForCycle(world, setup.colony());
                context.assertTrue(count(context, setup.builderChest(), Items.BOOKSHELF) == 0
                                && !ConstructionSupplyDispatches.fallbackDue(setup.project().id(), Items.BOOKSHELF),
                        "a estante ganhou suprimento automático antes de o fazendeiro recém-enviado colher");
            } finally {
                VillageColonyMod.TASKS.remove(gather.id());
                VillageColonyMod.WORKERS.remove(farmer);
                VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony);
                setup.cleanUp();
                Arena.biomeAround(world, center, BiomeKeys.PLAINS);
            }
            context.complete();
        });
    }

    /** A Regra 51 considera a alternativa que o construtor pode assentar e a vila pode fabricar. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials_alternative_route")
    public void aPhysicalAlternativeReceivesConstructionPriority(TestContext context) {
        ServerWorld world = context.getWorld();
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.SPRUCE_STAIRS);
        UUID colonyId = setup.colony().id();
        var task = VillageColonyMod.TASKS.create(colonyId, TaskType.CRAFT_WOOD_MATERIAL,
                TaskPriority.PRODUCTION, ResourceType.OAK_STAIRS, 1);

        try {
            setup.project().moveTo(ConstructionState.PREPARING);
            setup.project().moveTo(ConstructionState.BUILDING);
            setup.project().moveTo(ConstructionState.WAITING_RESOURCES);
            VillageColonyMod.CONSTRUCTIONS.register(setup.project());

            context.assertFalse(BiomeConstructionSupply.routeInBiome(world, colonyId, Items.SPRUCE_STAIRS)
                    .available(), "o cenário precisa de uma peça original sem rota");
            context.assertTrue(BiomeConstructionSupply.routeInBiome(world, colonyId, Items.OAK_STAIRS)
                    .available(), "o cenário precisa de uma alternativa com rota");

            ConstructionSupplyDispatches.prioritizeForCycle(world, setup.colony());

            context.assertTrue(task.priority() == TaskPriority.CONSTRUCTION_MATERIAL,
                    "o despacho ignorou a tarefa da alternativa de madeira com rota");
            var demand = WorkMaterials.smeltedNeeds(world, setup.colony());
            context.assertTrue(demand.getOrDefault(ResourceType.OAK_STAIRS, 0) == 1
                            && !demand.containsKey(ResourceType.SPRUCE_STAIRS),
                    "a demanda da obra não pediu a alternativa de madeira com rota");

            ConstructionSupplyDispatches.recordCycleDispatch(setup.project().id(), Items.SPRUCE_STAIRS,
                    world.getTime() - 1);
            ConstructionSupplyDispatches.recordCycleDispatch(setup.project().id(), Items.SPRUCE_STAIRS,
                    world.getTime());
            context.assertTrue(ConstructionSupplyDispatches.fallbackDue(setup.project().id(), Items.SPRUCE_STAIRS),
                    "o cenário precisa de um despacho pronto para a contingência");
            ColonyChests.deposit(world, List.of(setup.carpenterChest()), Items.OAK_STAIRS, 1);
            context.assertTrue(BuilderMaterials.hasMaterialForNextBlock(world, setup.project()),
                    "a entrega de carvalho deve liberar a peça de abeto na obra");
            context.assertFalse(ConstructionSupplyDispatches.fallbackDue(setup.project().id(), Items.SPRUCE_STAIRS),
                    "a entrega da alternativa precisa zerar a espera da peça original");
            context.assertTrue(count(context, setup.builderChest(), Items.SPRUCE_STAIRS) == 0,
                    "a peça original surgiu mesmo com material aceito no baú");
        } finally {
            VillageColonyMod.TASKS.remove(task.id());
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colonyId);
            setup.cleanUp();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "deferred_wood_supply")
    public void aDeferredAcaciaPiecePrioritizesTheGenericWoodRequest(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = isolatedSavannaCenter(world);
        int chunkX = center.getX() >> 4;
        int chunkZ = center.getZ() >> 4;
        world.setChunkForced(chunkX, chunkZ, true);
        var server = world.getServer();
        var source = server.getCommandSource().withSilent();
        String biomeBox = center.add(-4, -4, -4).toShortString().replace(",", "") + " "
                + center.add(4, 4, 4).toShortString().replace(",", "");
        UUID lumberjack = UUID.randomUUID();
        BlockPos site = center.up(2);
        BlueprintBlock logs = new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("acacia_log"));
        BlueprintBlock wood = new BlueprintBlock(new ColonyPos(1, 0, 0), ResourceId.vanilla("acacia_wood"));
        BlockPos bed = center.west(2);
        world.setBlockState(bed.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(bed.north().down(), Blocks.STONE.getDefaultState());
        var bedState = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.NORTH);
        world.setBlockState(bed, bedState);
        world.setBlockState(bed.north(), bedState.with(BedBlock.PART, BedPart.HEAD));

        context.runAtTick(3, () -> {
            Setup setup = setUp(context, center, Items.ACACIA_WOOD);
            UUID colonyId = setup.colony().id();
            ConstructionProject project = ConstructionProject.plan(colonyId,
                    Blueprint.of(ResourceId.vanilla("test_acacia_wall"), List.of(logs, wood)),
                    MinecraftTypeAdapter.toColonyPos(site));
            try {
                server.getCommandManager().getDispatcher().execute(
                        "fillbiome " + biomeBox + " minecraft:savanna", source);
                context.assertTrue(world.getBiome(bed.north()).matchesKey(BiomeKeys.SAVANNA),
                        "fillbiome não cobriu a cama: " + world.getBiome(bed.north()).getKey());
                var style = VillageStyle.biomeAt(world, setup.colony().center());
                context.assertTrue(style.equals(BiomeKeys.SAVANNA),
                        "o estilo não reconheceu a cama da savana: " + style.getValue());
                VillageColonyMod.WORKERS.register(lumberjack, colonyId).assign(ProfessionType.LUMBERJACK);
                project.moveTo(ConstructionState.PREPARING);
                project.moveTo(ConstructionState.BUILDING);
                project.deferForMaterial(logs);
                project.deferForMaterial(wood);
                VillageColonyMod.CONSTRUCTIONS.register(project);

                SupplyRoute route = BiomeConstructionSupply.routeInBiome(world, colonyId, Items.ACACIA_WOOD);
                context.assertTrue(route.available() && route.source() == SupplySource.CRAFTING
                                && route.inputs().stream().anyMatch(input -> input.item() == Items.ACACIA_LOG),
                        "o cenário precisa da receita local de madeira de acácia com toras de acácia: " + route);
                ColonyCycle.run(colonyId, ResourceTally.empty(), Map.of(ResourceType.OAK_LOG, 5),
                        VillageColonyMod.TASKS, VillageColonyMod.WORKERS, worker -> true,
                        (resource, type, hands) -> { }, Map.of(), (worker, request) -> true, null,
                        () -> ConstructionSupplyDispatches.prioritizeForCycle(world, setup.colony()));
                var task = VillageColonyMod.TASKS.ofColony(colonyId).stream()
                        .filter(request -> request.type() == TaskType.COLLECT_WOOD
                                && request.targetResource() == ResourceType.OAK_LOG).findFirst().orElseThrow();
                context.assertTrue(task.priority() == TaskPriority.CONSTRUCTION_MATERIAL,
                        "a tarefa genérica criada no ciclo saiu sem prioridade para as peças de acácia adiadas");
                world.setBlockState(site, Blocks.ACACIA_LOG.getDefaultState());
                world.setBlockState(site.east(), Blocks.OAK_LOG.getDefaultState());
                var wanted = WantedTree.species(world, task);
                context.assertTrue(wanted.test(site) && !wanted.test(site.east()),
                        "o pedido genérico deve preferir a acácia da rota bloqueada na savana");
                world.setBlockState(site, Blocks.AIR.getDefaultState());
                world.setBlockState(site.east(), Blocks.AIR.getDefaultState());

                ColonyChests.deposit(world, List.of(setup.carpenterChest()), Items.ACACIA_LOG, 5);
                BuilderPlacement.reconsiderDeferredPieces(world, project);
                var buildTask = VillageColonyMod.TASKS.create(colonyId, TaskType.BUILD,
                        TaskPriority.PRODUCTION, ResourceType.OAK_PLANKS, 1);
                var job = new BuilderWork.Job(buildTask, project.id());
                for (BlueprintBlock piece : List.of(logs, wood)) {
                    BlockPos target = MinecraftTypeAdapter.toBlockPos(project.worldPositionOf(piece));
                    context.assertTrue(BuilderPlacement.placeOne(world, project, job, setup.builder(), piece, target),
                            "o construtor não assentou a peça de acácia entregue");
                }
                context.assertTrue(project.isFinished() && world.getBlockState(site).isOf(Blocks.ACACIA_LOG)
                                && world.getBlockState(site.east()).isOf(Blocks.ACACIA_WOOD)
                                && count(context, setup.carpenterChest(), Items.ACACIA_LOG) == 0,
                        "a obra precisa consumir cinco toras e deixar a tora e a madeira já fabricada no lugar");
            } catch (CommandSyntaxException failure) {
                throw new AssertionError(failure);
            } finally {
                VillageColonyMod.TASKS.ofColony(colonyId).forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
                VillageColonyMod.WORKERS.remove(lumberjack);
                VillageColonyMod.CONSTRUCTIONS.removeOfColony(colonyId);
                server.getCommandManager().executeWithPrefix(source, "fillbiome " + biomeBox + " minecraft:plains");
                world.setBlockState(site, Blocks.AIR.getDefaultState());
                world.setBlockState(site.east(), Blocks.AIR.getDefaultState());
                world.setBlockState(bed.north(), Blocks.AIR.getDefaultState());
                world.setBlockState(bed, Blocks.AIR.getDefaultState());
                world.setBlockState(bed.north().down(), Blocks.AIR.getDefaultState());
                world.setBlockState(bed.down(), Blocks.AIR.getDefaultState());
                world.setBlockState(center, Blocks.AIR.getDefaultState());
                world.setBlockState(center.east(3), Blocks.AIR.getDefaultState());
                setup.cleanUp();
                world.setChunkForced(chunkX, chunkZ, false);
            }
            context.complete();
        });
    }

    private static BlockPos isolatedSavannaCenter(ServerWorld world) {
        // VillageStyle também consulta vilas geradas e camas de outros cenários próximos.
        BlockPos start = new BlockPos(5_060_008, 40, 5_060_008);
        for (int offset = 0; offset < 16; offset++) {
            BlockPos center = start.south(offset * 2_000);
            world.getChunk(center);
            if (GeneratedVillages.structureAt(world, center.getX(), center.getZ()).isEmpty()) {
                return center;
            }
        }
        throw new AssertionError("não foi encontrado um cenário sem vila gerada para testar a acácia");
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "builder_materials_current_layer")
    public void theWorkshopFinishesTheCurrentLayerBeforeStockingTheNext(TestContext context) {
        Setup setup = setUp(context, context.getAbsolutePos(new BlockPos(2, 2, 2)), Items.OAK_STAIRS);
        var blocks = new java.util.ArrayList<BlueprintBlock>();
        blocks.add(new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("oak_stairs")));
        blocks.add(new BlueprintBlock(new ColonyPos(1, 0, 0), ResourceId.vanilla("oak_fence")));
        for (int x = 0; x < 8; x++) {
            blocks.add(new BlueprintBlock(new ColonyPos(x, 1, 0), ResourceId.vanilla("oak_stairs")));
        }
        var plan = ConstructionProject.plan(setup.colony().id(),
                Blueprint.of(ResourceId.vanilla("layered_test"), blocks), setup.builderChest());
        VillageColonyMod.CONSTRUCTIONS.register(plan);
        try {
            Inventory chest = (Inventory) context.getWorld().getBlockEntity(
                    MinecraftTypeAdapter.toBlockPos(setup.carpenterChest()));
            chest.setStack(0, new ItemStack(Items.OAK_PLANKS, 32));
            chest.setStack(1, new ItemStack(Items.STICK, 8));
            var order = Task.create(setup.colony().id(), TaskType.CRAFT_WOOD_MATERIAL, TaskPriority.CONSTRUCTION_MATERIAL,
                    ResourceType.OAK_STAIRS, 1);
            var job = new CraftingWork.Job(order);
            CraftingSteps.produceForWork(context.getWorld(), job, setup.carpenter());
            context.assertTrue(count(context, setup.carpenterChest(), Items.OAK_STAIRS) == 4,
                    "a oficina deve entregar o primeiro lote de escada");
            CraftingSteps.produceForWork(context.getWorld(), job, setup.carpenter());
            context.assertTrue(count(context, setup.carpenterChest(), Items.OAK_FENCE) == 3,
                    "a peça da camada em uso deve sair antes de outro lote para cima");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(setup.colony().id());
            setup.cleanUp();
        }
        context.complete();
    }

    private record Setup(Colony colony, UUID builder, UUID carpenter, ColonyPos builderChest,
            ColonyPos carpenterChest, ConstructionProject project, Item piece) {

        void cleanUp() {
            ConstructionSupplyDispatches.delivered(project.id(), piece);
            SandNearWater.clearAll();
            VillageColonyMod.STORAGES.remove(builder);
            VillageColonyMod.STORAGES.remove(carpenter);
            VillageColonyMod.WORKERS.remove(builder);
            VillageColonyMod.WORKERS.remove(carpenter);
            VillageColonyMod.COLONIES.remove(colony.id());
        }
    }

    private record SurfaceSupplySetup(Colony colony, UUID smelter, UUID builder,
            ColonyPos smelterChest, ColonyPos otherChest) {

        void cleanUp() {
            VillageColonyMod.STORAGES.remove(smelter);
            VillageColonyMod.STORAGES.remove(builder);
            VillageColonyMod.WORKERS.remove(smelter);
            VillageColonyMod.WORKERS.remove(builder);
            VillageColonyMod.COLONIES.remove(colony.id());
        }
    }

    private static Setup setUp(TestContext context, BlockPos at, Item piece) {
        ServerWorld world = context.getWorld();
        BlockPos builderAt = at;
        BlockPos carpenterAt = at.east(3);
        world.setBlockState(builderAt, Blocks.CHEST.getDefaultState());
        world.setBlockState(carpenterAt, Blocks.CHEST.getDefaultState());
        ColonyPos builderChest = MinecraftTypeAdapter.toColonyPos(builderAt);
        ColonyPos carpenterChest = MinecraftTypeAdapter.toColonyPos(carpenterAt);

        Colony colony = Colony.create(UUID.randomUUID(), builderChest);
        UUID builder = UUID.randomUUID();
        UUID carpenter = UUID.randomUUID();

        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(builder, colony.id()).assign(ProfessionType.BUILDER);
        VillageColonyMod.WORKERS.register(carpenter, colony.id()).assign(ProfessionType.CARPENTER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(builder, builderChest));
        VillageColonyMod.STORAGES.register(WorkerStorage.of(carpenter, carpenterChest));

        ConstructionProject project = ConstructionProject.plan(colony.id(),
                Blueprint.of(ResourceId.vanilla("village/plains/houses/materials"),
                        List.of(new BlueprintBlock(new ColonyPos(0, 0, 0),
                                MinecraftTypeAdapter.toResourceId(piece)))),
                builderChest);

        return new Setup(colony, builder, carpenter, builderChest, carpenterChest, project, piece);
    }

    private static SurfaceSupplySetup setUpSurfaceSupply(TestContext context, BlockPos at) {
        ServerWorld world = context.getWorld();
        BlockPos smelterAt = at;
        BlockPos otherAt = at.east(3);
        world.setBlockState(smelterAt, Blocks.CHEST.getDefaultState());
        world.setBlockState(otherAt, Blocks.CHEST.getDefaultState());
        ColonyPos smelterChest = MinecraftTypeAdapter.toColonyPos(smelterAt);
        ColonyPos otherChest = MinecraftTypeAdapter.toColonyPos(otherAt);

        Colony colony = Colony.create(UUID.randomUUID(), smelterChest);
        UUID smelter = UUID.randomUUID();
        UUID builder = UUID.randomUUID();

        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(smelter, colony.id()).assign(ProfessionType.SMELTER);
        VillageColonyMod.WORKERS.register(builder, colony.id()).assign(ProfessionType.BUILDER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(smelter, smelterChest));
        VillageColonyMod.STORAGES.register(WorkerStorage.of(builder, otherChest));

        return new SurfaceSupplySetup(colony, smelter, builder, smelterChest, otherChest);
    }

    private static int count(TestContext context, ColonyPos chest, Item item) {
        return ColonyChests.countIn(context.getWorld(), List.of(chest), item);
    }

    private static void assertMiningRouteWithoutFallback(TestContext context, Setup setup, Item item) {
        SupplyRoute route = BiomeConstructionSupply.routeInBiome(
                context.getWorld(), setup.project().colonyId(), item);
        context.assertTrue(route.available() && route.source() == SupplySource.BIOME_RESOURCE,
                item + " devia ter rota de mineracao: " + route);

        for (int attempt = 1; attempt <= 4; attempt++) {
            context.assertFalse(BuilderMaterials.hasOrStocksConstructionMaterial(
                            context.getWorld(), setup.project(), item),
                    item + " nao devia aparecer no bau na tentativa " + attempt);
        }

        context.assertTrue(count(context, setup.builderChest(), item) == 0,
                item + " apareceu instantaneamente apesar de existir rota fisica");
    }
}
