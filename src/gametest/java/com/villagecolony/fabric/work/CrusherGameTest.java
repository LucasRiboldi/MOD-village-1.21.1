package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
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
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** O britador do pedreiro — P2c, 2026-10-11: pedregulho vira cascalho, cascalho vira areia, 2 para 1. */
public class CrusherGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(1, 2, 1);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "crusher", tickLimit = 20)
    public void fourCobblestoneBecomeOneSand(TestContext context) {
        UUID worker = UUID.randomUUID();
        ColonyPos chest = chestWith(context, 4);
        Colony colony = colonyWith(chest, worker);

        try {
            List<Optional<Item>> steps = new ArrayList<>();

            for (int i = 0; i < 4; i++) {
                steps.add(Crusher.crushOne(context.getWorld(), colony, chest));
            }

            List<ColonyPos> chests = List.of(chest);

            context.assertTrue(steps.equals(List.of(Optional.of(Items.GRAVEL), Optional.of(Items.GRAVEL),
                            Optional.of(Items.SAND), Optional.empty())),
                    "a ordem dos passos devia ser cascalho, cascalho, areia, nada: " + steps);
            context.assertTrue(ColonyChests.countIn(context.getWorld(), chests, Items.SAND) == 1
                            && ColonyChests.countIn(context.getWorld(), chests, Items.COBBLESTONE) == 0
                            && ColonyChests.countIn(context.getWorld(), chests, Items.GRAVEL) == 0,
                    "quatro pedregulhos deviam render uma areia e nada mais");
        } finally {
            forget(colony, worker);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "crusher", tickLimit = 20)
    public void theCobblestoneTheOpenBuildNeedsIsNotCrushed(TestContext context) {
        UUID worker = UUID.randomUUID();
        ColonyPos chest = chestWith(context, 4);
        Colony colony = colonyWith(chest, worker);
        List<BlueprintBlock> wall = new ArrayList<>();

        for (int x = 0; x < 4; x++) {
            wall.add(new BlueprintBlock(new ColonyPos(x, 0, 0), ResourceId.vanilla("cobblestone")));
        }

        ConstructionProject project = ConstructionProject.plan(colony.id(),
                Blueprint.of(ResourceId.vanilla("test_wall"), wall),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(4, 2, 4))));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        try {
            VillageColonyMod.CONSTRUCTIONS.register(project);

            Optional<Item> made = Crusher.crushOne(context.getWorld(), colony, chest);

            context.assertTrue(made.isEmpty(), "a obra pede os quatro pedregulhos; o britador moeu: " + made);
            context.assertTrue(ColonyChests.countIn(context.getWorld(), List.of(chest), Items.COBBLESTONE) == 4,
                    "o pedregulho da obra saiu do baú");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            forget(colony, worker);
        }

        context.complete();
    }

    /** A obra parada esperando vidraça, sem areia nos baús, chama o britador (regra do autor, 2026-10-11). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "crusher", tickLimit = 20)
    public void aBuildWaitingForGlassCallsTheCrusherWhenNoSandIsStored(TestContext context) {
        UUID worker = UUID.randomUUID();
        ColonyPos chest = chestWith(context, 4);
        Colony colony = colonyWith(chest, worker);
        ConstructionProject project = ConstructionProject.plan(colony.id(),
                Blueprint.of(ResourceId.vanilla("test_window"),
                        List.of(new BlueprintBlock(new ColonyPos(0, 0, 0), ResourceId.vanilla("glass_pane")))),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(4, 2, 4))));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        try {
            VillageColonyMod.CONSTRUCTIONS.register(project);

            context.assertTrue(Crusher.buildWaitsForGlass(context.getWorld(), colony),
                    "a obra espera vidraça e não há areia: o britador devia ser chamado");

            ChestDepositor.deposit(context.getWorld(), chest, Items.SAND, 1);

            context.assertFalse(Crusher.buildWaitsForGlass(context.getWorld(), colony),
                    "com areia no baú, o fundidor dá conta sem o britador");
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            forget(colony, worker);
        }

        context.complete();
    }

    /**
     * Com o britador dando conta, o fundidor sem areia solta a fornalha e não sai
     * atrás de areia na natureza — regra do autor, 2026-10-11.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "crusher", tickLimit = 20)
    public void withTheCrusherCoveringTheSmelterHelpsElsewhere(TestContext context) {
        UUID mason = UUID.randomUUID();
        UUID smelter = UUID.randomUUID();
        ColonyPos chest = chestWith(context, 8);
        Colony colony = colonyWith(chest, mason);
        Task glass = VillageColonyMod.TASKS.create(
                colony.id(), TaskType.SMELT_MATERIAL, TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.GLASS, 6);

        try {
            context.assertFalse(Crusher.covers(context.getWorld(), colony), "sem pedreiro o britador não dá conta");

            VillageColonyMod.WORKERS.find(mason).orElseThrow().assign(ProfessionType.MASON);
            context.assertTrue(Crusher.covers(context.getWorld(), colony), "com pedreiro e pedra, o britador dá conta");

            glass.reserveFor(smelter);
            context.assertTrue(SmelterGathers.handOff(context.getWorld(), smelter, glass, List.of(Items.SAND)),
                    "o fundidor devia soltar a fornalha parada");
            context.assertTrue(glass.state() == TaskState.AVAILABLE, "o vidro não voltou à fila: " + glass.state());
            context.assertTrue(VillageColonyMod.TASKS.assignedTo(smelter).isEmpty(),
                    "com o britador dando conta, o fundidor não devia ir buscar areia");
        } finally {
            VillageColonyMod.TASKS.ofColony(colony.id()).forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
            forget(colony, mason);
        }

        context.complete();
    }

    /**
     * Regra 311: a obra aberta vai gastar 10 areias (16 vidraças e 4 vidros) e os baús têm 4; sem falta registrada,
     * o pedreiro já recebe o pedido de moer a diferença.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "crusher_ahead", tickLimit = 20)
    public void theMasonCrushesTheSandBeforeTheBuildAsks(TestContext context) {
        UUID mason = UUID.randomUUID();
        ColonyPos chest = chestWith(context, 64);
        ChestDepositor.deposit(context.getWorld(), chest, Items.SAND, 4);
        Colony colony = colonyWith(chest, mason);
        VillageColonyMod.WORKERS.find(mason).orElseThrow().assign(ProfessionType.MASON);
        open(context, colony, List.of("glass_pane", 16, "glass", 4));

        try {
            context.assertTrue(Crusher.sandShortAhead(context.getWorld(), colony) == 6,
                    "Regra 311: a areia que falta para a obra devia ser 6: " + Crusher.sandShortAhead(context.getWorld(), colony));
            Crusher.askTheMason(context.getWorld(), colony);
            Optional<Task> order = sandOrder(colony);

            context.assertTrue(order.isPresent() && order.get().amount() >= 6,
                    "Regra 311: o pedreiro não recebeu o pedido de areia antes de a obra pedir: " + order);
        } finally {
            VillageColonyMod.TASKS.ofColony(colony.id()).forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            forget(colony, mason);
        }

        context.complete();
    }

    /** Regra 311: o pedido cobre o que a obra vai gastar (40 vidros, 40 areias), e não só 8. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "crusher_ahead_amount", tickLimit = 20)
    public void theOrderCoversWhatTheBuildWillUse(TestContext context) {
        UUID mason = UUID.randomUUID();
        ColonyPos chest = chestWith(context, 64);
        Colony colony = colonyWith(chest, mason);
        VillageColonyMod.WORKERS.find(mason).orElseThrow().assign(ProfessionType.MASON);
        open(context, colony, List.of("glass", 40));

        try {
            Crusher.askTheMason(context.getWorld(), colony);
            Optional<Task> order = sandOrder(colony);

            context.assertTrue(order.isPresent() && order.get().amount() == 40,
                    "Regra 311: o pedido devia ser das 40 areias que a obra vai gastar: " + order.map(Task::amount));
        } finally {
            VillageColonyMod.TASKS.ofColony(colony.id()).forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());
            forget(colony, mason);
        }

        context.complete();
    }

    /** Abre uma obra com as peças dadas em pares (nome, quantidade). */
    private static void open(TestContext context, Colony colony, List<Object> pieces) {
        List<BlueprintBlock> blocks = new ArrayList<>();

        for (int i = 0; i < pieces.size(); i += 2) {
            for (int n = 0; n < (Integer) pieces.get(i + 1); n++) {
                blocks.add(new BlueprintBlock(new ColonyPos(blocks.size(), 0, i), ResourceId.vanilla((String) pieces.get(i))));
            }
        }

        ConstructionProject project = ConstructionProject.plan(colony.id(), Blueprint.of(ResourceId.vanilla("test_glass"), blocks),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(4, 2, 4))));
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);
        VillageColonyMod.CONSTRUCTIONS.register(project);
    }

    private static Optional<Task> sandOrder(Colony colony) {
        return VillageColonyMod.TASKS.ofColony(colony.id()).stream()
                .filter(task -> task.type() == TaskType.CRAFT_STONE_MATERIAL && task.isOpen()
                        && task.targetResource() == ResourceType.SAND)
                .findFirst();
    }

    /**
     * Regra 400: a terra acima da reserva do Zelador vira areia antes do pedregulho, 2 para 1. No jogo da 0.4.160 o
     * pedreiro largou o pedido de areia 28 vezes; a terra sobra na vila.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "crusher", tickLimit = 20)
    public void spareDirtBecomesSandBeforeTheStone(TestContext context) {
        UUID worker = UUID.randomUUID();
        ColonyPos chest = chestWith(context, 4);
        Colony colony = colonyWith(chest, worker);
        List<ColonyPos> chests = List.of(chest);

        ChestDepositor.deposit(context.getWorld(), chest, Items.DIRT, Crusher.DIRT_RESERVE + 4);

        try {
            List<Optional<Item>> steps = new ArrayList<>();

            for (int i = 0; i < 6; i++) {
                steps.add(Crusher.crushOne(context.getWorld(), colony, chest));
            }

            context.assertTrue(steps.equals(List.of(Optional.of(Items.SAND), Optional.of(Items.SAND),
                            Optional.of(Items.GRAVEL), Optional.of(Items.GRAVEL), Optional.of(Items.SAND), Optional.empty())),
                    "Regra 400: a ordem devia ser areia da terra duas vezes e depois o britador: " + steps);
            context.assertTrue(ColonyChests.countIn(context.getWorld(), chests, Items.DIRT) == Crusher.DIRT_RESERVE,
                    "Regra 400: a reserva de terra do Zelador foi moída");
        } finally {
            forget(colony, worker);
        }

        context.complete();
    }

    private static ColonyPos chestWith(TestContext context, int cobblestone) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
        ChestDepositor.deposit(context.getWorld(), chest, Items.COBBLESTONE, cobblestone);

        return chest;
    }

    private static Colony colonyWith(ColonyPos chest, UUID worker) {
        Colony colony = Colony.create(UUID.randomUUID(), chest);

        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(worker, colony.id());
        VillageColonyMod.STORAGES.register(WorkerStorage.of(worker, chest));

        return colony;
    }

    private static void forget(Colony colony, UUID worker) {
        VillageColonyMod.STORAGES.remove(worker);
        VillageColonyMod.WORKERS.remove(worker);
        VillageColonyMod.COLONIES.remove(colony.id());
    }
}
