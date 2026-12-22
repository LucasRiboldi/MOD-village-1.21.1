package com.villagecolony.gametest;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.construction.model.ConstructionState;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.event.VillageDetectionHandler;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ChestInventoryReader;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.ColonySupply;
import com.villagecolony.fabric.work.CraftingWork;
import com.villagecolony.fabric.work.WorkMaterials;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * O fabricante trabalhando — Fase 9.
 *
 * <p>A primeira profissão que consome. Estes testes olham tanto o que ela
 * produz quanto o que ela **não** faz com o que estava no baú.
 */
public class CraftingGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(2, 2, 2);
    private static final BlockPos STAND = new BlockPos(3, 2, 2);

    /**
     * O baú de outro trabalhador da mesma colônia.
     *
     * <p>A dois blocos do baú do fabricante de propósito: encostados, o
     * Minecraft os juntaria num baú duplo, e a prova de que o material veio
     * de outro lugar morreria junto.
     */
    private static final BlockPos OTHER_CHEST = new BlockPos(4, 2, 2);

    /** Colônia, fabricante, baú e tarefa reservada. */
    private static Fixture setUp(TestContext context, int logs) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        // Outro lote pode mudar a hora e soltar o pedaço do mapa: o teste segura os dois.
        Arena.holdWorkTime(context, Schedule.WORK_TIME);
        Arena.holdGround(context);

        ServerWorld world = context.getWorld();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        if (logs > 0) {
            ChestDepositor.deposit(world, chest, Items.OAK_LOG, logs);
        }

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST)));

        VillageColonyMod.COLONIES.register(colony);

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.CARPENTER);

        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.CRAFT_WOOD_MATERIAL,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_PLANKS,
                16);

        task.reserveFor(villager.getUuid());

        CraftingWork.run(world, colony);

        return new Fixture(
                colony,
                task,
                chest,
                ColonyFixture.create().owning(colony).owning(villager.getUuid()));
    }

    private record Fixture(Colony colony, Task task, ColonyPos chest, ColonyFixture owned) {
    }

    private static int planksIn(TestContext context, ColonyPos chest) {
        return ChestInventoryReader
                .read(context.getWorld(), MinecraftTypeAdapter.toBlockPos(chest))
                .amountOfGroup(ResourceGroup.PLANKS);
    }

    private static int logsIn(TestContext context, ColonyPos chest) {
        return ChestInventoryReader
                .read(context.getWorld(), MinecraftTypeAdapter.toBlockPos(chest))
                .amountOfGroup(ResourceGroup.WOOD);
    }

    /** Tronco vira tábua, e a tábua volta para o mesmo baú. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_planks",
            tickLimit = 300)
    public void logsBecomePlanksInTheChest(TestContext context) {
        Fixture fixture = setUp(context, 4);

        context.runAtTick(90, () -> {
            int planks = planksIn(context, fixture.chest);
            int logs = logsIn(context, fixture.chest);

            try {
                context.assertTrue(planks > 0, "o baú não recebeu tábua nenhuma");

                context.assertTrue(
                        logs < 4,
                        "nenhum tronco foi consumido: ainda são " + logs);
            } finally {
                fixture.owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * <b>Baú sem lugar para a tábua não moe a tora</b> — 2026-09-05,
     * visto em jogo.
     *
     * <p>A sessão das 20:03 encerrou com <b>118 avisos</b> de
     * {@code crafted N planks that did not fit — chest is full} em quinze
     * minutos: cento e dezoito toras retiradas, moídas e jogadas fora,
     * com o estoque de tábua subindo cento e trinta e oito no mesmo
     * período. Perdeu-se perto de metade da produção do fabricante.
     *
     * <p><b>A garantia estava escrita e era falsa.</b> O javadoc do
     * {@code convertOne} dizia que <i>"o lugar aberto pela retirada é o
     * lugar onde a peça cabe"</i> — e tirar uma tora de uma pilha de
     * sessenta e quatro <b>não abre slot nenhum</b>, enquanto quatro
     * tábuas precisam de um.
     *
     * <p>Vinte e seis slots de pedregulho e um de tora é exatamente esse
     * baú: há tora de sobra e não há para onde ir.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_no_room",
            tickLimit = 300)
    public void aChestWithNoRoomForPlanksKeepsItsLogs(TestContext context) {
        Fixture fixture = setUp(context, 64);

        // Os vinte e seis slots que sobram, e nada que empilhe com tábua.
        TestChests.fillEmptySlots(context.getWorld(), fixture.chest, Items.COBBLESTONE);

        context.runAtTick(90, () -> {
            int planks = planksIn(context, fixture.chest);
            int logs = logsIn(context, fixture.chest);

            try {
                context.assertTrue(
                        planks == 0,
                        "apareceram " + planks + " tábuas num baú sem slot livre");

                context.assertTrue(
                        logs == 64,
                        "a colônia moeu tora sem ter onde pôr a tábua: sobraram " + logs
                                + " de 64, e a diferença foi destruída");
            } finally {
                fixture.owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * Nada sai do baú antes de a peça ficar pronta.
     *
     * <p>É a regra que o lenhador não tem e esta profissão precisa: o
     * tronco é retirado, transformado e devolvido no mesmo tick. Durante
     * a espera existe um contador, e não um tronco na mão de um aldeão
     * que pode morrer — ou de um servidor que vai ser desligado. Ver o E3
     * do §17 para o que acontece quando algo sai do mundo antes de ter
     * para onde ir.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_atomic",
            tickLimit = 300)
    public void nothingLeavesTheChestBeforeThePieceIsDone(TestContext context) {
        Fixture fixture = setUp(context, 4);

        context.runAtTick(8, () -> {
            context.assertTrue(
                    logsIn(context, fixture.chest) == 4,
                    "o tronco saiu do baú antes de virar tábua");

            context.assertTrue(
                    planksIn(context, fixture.chest) == 0,
                    "apareceu tábua antes do tempo da peça");
        });

        context.runAtTick(90, () -> {
            try {
                context.assertTrue(
                        planksIn(context, fixture.chest) > 0,
                        "e no fim nenhuma tábua apareceu — o teste não provou nada");
            } finally {
                fixture.owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * O tronco está no baú do lenhador, e a tábua sai assim mesmo.
     *
     * <p>É o mundo que a sessão de 2026-08-14 mostrou, e que nenhum teste
     * desta classe modelava: quem colhe deposita no <b>próprio</b> baú, e o
     * fabricante tem um baú só dele — vazio. Os outros testes desta classe
     * põem o tronco no baú do fabricante, que é um estado que o jogo nunca
     * produz sozinho.
     *
     * <p>Com o tronco do lado de lá, o fabricante encerrava a tarefa a cada
     * ciclo dizendo "no logs left in the chest" — dezessete vezes em
     * dezesseis minutos, zero tábuas, com 134 troncos guardados na colônia.
     * A meta da Regra 5 se mede na colônia inteira; o executor media um baú
     * só, e os dois discordavam sobre onde estava o estoque.
     *
     * <p>O tronco pode ser consumido de qualquer baú da colônia; a tábua
     * pertence ao fabricante e volta para o baú dele.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_colony_wide",
            tickLimit = 300)
    public void logsInAnotherWorkersChestStillBecomePlanks(TestContext context) {
        Fixture fixture = setUp(context, 0);

        context.setBlockState(OTHER_CHEST, Blocks.CHEST.getDefaultState());

        ColonyPos lumberjackChest =
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(OTHER_CHEST));

        ChestDepositor.deposit(context.getWorld(), lumberjackChest, Items.OAK_LOG, 4);

        UUID lumberjack = UUID.randomUUID();

        VillageColonyMod.WORKERS.register(lumberjack, fixture.colony.id())
                .assign(ProfessionType.LUMBERJACK);

        VillageColonyMod.STORAGES.register(WorkerStorage.of(lumberjack, lumberjackChest));

        fixture.owned.owning(lumberjack);

        context.runAtTick(90, () -> {
            int planks = planksIn(context, fixture.chest);
            int foreignPlanks = planksIn(context, lumberjackChest);
            int logs = logsIn(context, lumberjackChest);

            try {
                context.assertTrue(
                        planks > 0,
                        "o fabricante não fez tábua nenhuma com o tronco do lenhador");

                context.assertTrue(
                        logs < 4,
                        "nenhum tronco foi consumido do baú do lenhador: ainda são " + logs);

                context.assertTrue(
                        foreignPlanks == 0,
                        "as tábuas do carpinteiro foram depositadas no baú do lenhador: "
                                + foreignPlanks);
            } finally {
                fixture.owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * Regra 497 (jogo da 0.4.244: 844 toras em armazéns e casas, 161 tarefas encerradas com "no logs left in the colony
     * chests", e o lenhador sem pedido porque a conta da vila via as toras): a tora do baú que não é de ninguém serve.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_warehouse",
            tickLimit = 300)
    public void logsInAChestOfNobodyStillBecomePlanks(TestContext context) {
        context.setBlockState(OTHER_CHEST, Blocks.CHEST.getDefaultState());

        ColonyPos warehouse = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(OTHER_CHEST));

        ChestDepositor.deposit(context.getWorld(), warehouse, Items.OAK_LOG, 4);

        Fixture fixture = setUp(context, 0);

        // A vila medida: fora dela, baú ao ar livre não é da vila.
        fixture.colony.restoreBounds(new com.villagecolony.core.colony.model.VillageBounds(warehouse.x() - 4,
                warehouse.y() - 1, warehouse.z() - 4, warehouse.x() + 4, warehouse.y() + 3, warehouse.z() + 4));

        context.runAtTick(90, () -> {
            int planks = planksIn(context, fixture.chest);
            int logs = logsIn(context, warehouse);

            try {
                context.assertTrue(planks > 0 && logs < 4,
                        "Regra 497: o carpinteiro não usou a tora do armazém: " + planks + " tábuas, " + logs + " toras");
            } finally {
                fixture.owned.cleanUp();
            }

            context.complete();
        });
    }

    /** Sem tronco no baú, a tarefa se encerra em vez de girar. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_no_logs",
            tickLimit = 300)
    public void withoutLogsTheTaskEnds(TestContext context) {
        Fixture fixture = setUp(context, 0);

        boolean[] ended = {false};
        context.runAtEveryTick(() -> {
            if (ended[0]) {
                return;
            }
            if (fixture.task.state() == TaskState.COMPLETED) {
                ended[0] = true;
                fixture.owned.cleanUp();
                context.complete();
            }
        });
        context.runAtTick(290, () -> {
            if (!ended[0]) {
                fixture.owned.cleanUp();
                context.assertTrue(false, "a tarefa devia ter se encerrado, está em " + fixture.task.state());
            }
        });
    }

    /**
     * O laço inteiro da Fase 9, sem tarefa posta à mão.
     *
     * <p>Os outros testes desta classe entregam a tarefa pronta ao
     * fabricante. Este não: põe tronco no baú e roda o ciclo da colônia,
     * que é quem decide se há o que fabricar. É a torneira da Regra 5 —
     * a meta é metade do que os baús comportam em tábua — e é o caminho
     * que o jogo percorre.
     *
     * <p>A ordem importa e foi aprendida na Fase 8: a torneira só foi
     * aberta depois de existir quem executasse. Tarefa sem executor fica
     * reservada para sempre.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_from_cycle",
            tickLimit = 300)
    public void theCycleOpensTheCraftingTaskByItself(TestContext context) {
        BlockPos stand = new BlockPos(3, 2, 2);

        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);
        Arena.holdGround(context);

        ServerWorld world = context.getWorld();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        ChestDepositor.deposit(world, chest, Items.OAK_LOG, 8);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, stand);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(
                UUID.randomUUID(),
                MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST)));

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.CARPENTER);

        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

        // Só o ciclo das colônias: a detecção de vila (runCycleNow) adotava as camas das arenas vizinhas
        // como colônia nova, e ela tomava aldeões e baús perto deste teste (KF-006, 22-10).
        VillageDetectionHandler.runColonyCycleNow(world);

        int crafting = 0;

        // A de tábua; a do adiantamento do carpinteiro (ADR-039 D1) é outra meta.
        for (Task task : VillageColonyMod.TASKS.ofColony(colony.id())) {
            if (task.type() == TaskType.CRAFT_WOOD_MATERIAL && task.targetResource() == ResourceType.OAK_PLANKS) {
                crafting++;
            }
        }

        context.assertTrue(
                crafting == 1,
                "o ciclo devia ter aberto uma tarefa de tábua, abriu " + crafting);

        context.runAtTick(90, () -> {
            try {
                context.assertTrue(
                        planksIn(context, chest) > 0,
                        "a tarefa que o ciclo abriu não virou tábua nenhuma");
            } finally {
                owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * A tocha sai de carvão e tábua — 2026-08-21.
     *
     * <p><b>O degrau que faltava.</b> Até aqui a colônia só montava o que
     * pudesse montar com <b>todos</b> os ingredientes já no baú. A tocha
     * pede carvão e graveto: o carvão a mina passou a dar, e o graveto
     * cai das folhas por sorteio — quando não caía, a colônia ficava com
     * carvão, tábua e nenhuma tocha, e as três da casa de planície
     * continuavam por conta do jogador.
     *
     * <p>Aqui o baú tem carvão e tábua, e <b>nenhum graveto</b>. Se a
     * tocha aparecer, foi porque a colônia fez o graveto primeiro.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_depth",
            tickLimit = 100)
    public void theColonyMakesTheStickTheTorchNeeds(TestContext context) {
        ServerWorld world = context.getWorld();

        context.setBlockState(new BlockPos(2, 1, 2), Blocks.DIRT.getDefaultState());
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());

        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        ChestDepositor.deposit(world, chest, Items.COAL, 20);
        ChestDepositor.deposit(world, chest, Items.OAK_PLANKS, 8);

        Colony colony = Colony.create(UUID.randomUUID(), chest);

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create().owning(colony);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);
        villager.setBreedingAge(0);

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.CARPENTER);

        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

        owned.owning(villager.getUuid());

        try {
            context.assertTrue(
                    ChestInventoryReader.read(world, context.getAbsolutePos(CHEST))
                            .amountOf(ResourceType.OAK_PLANKS) == 8,
                    "o cenário do teste não montou: a tábua não entrou no baú");

            // A pergunta antes da retirada precisa concordar com ela. Uma que
            // dissesse "não" aqui poria a obra a esperar por peça que a
            // colônia sabe montar.
            context.assertTrue(
                    ColonySupply.canProvide(world, colony.id(), chest, Items.TORCH),
                    "a colônia disse que não sabe fazer tocha, com carvão e tábua no baú");

            context.assertTrue(
                    ColonySupply.take(world, colony.id(), chest, Items.TORCH),
                    "a tocha não saiu de carvão e tábua — faltou o degrau do graveto");

            int planksLeft = ChestInventoryReader.read(world, context.getAbsolutePos(CHEST))
                    .amountOf(ResourceType.OAK_PLANKS);

            context.assertTrue(
                    planksLeft < 8,
                    "a tocha apareceu e a tábua continua inteira — matéria do nada");
        } finally {
            owned.cleanUp();
        }

        context.complete();
    }

    /**
     * Sem tábua não há graveto, e sem graveto não há tocha.
     *
     * <p>A outra ponta: o degrau novo não pode virar uma colônia que diz
     * saber fazer tudo. Com carvão e mais nada, a resposta é não — e ela
     * precisa ser a mesma dos dois lados, senão a obra acorda e volta a
     * dormir todo ciclo.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_depth",
            tickLimit = 100)
    public void coalAloneIsNotATorch(TestContext context) {
        ServerWorld world = context.getWorld();

        context.setBlockState(new BlockPos(2, 1, 2), Blocks.DIRT.getDefaultState());
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());

        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        ChestDepositor.deposit(world, chest, Items.COAL, 20);

        Colony colony = Colony.create(UUID.randomUUID(), chest);

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create().owning(colony);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);
        villager.setBreedingAge(0);

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.CARPENTER);

        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

        owned.owning(villager.getUuid());

        try {
            context.assertTrue(
                    !ColonySupply.canProvide(world, colony.id(), chest, Items.TORCH),
                    "a colônia disse saber fazer tocha só com carvão");

            context.assertTrue(
                    !ColonySupply.take(world, colony.id(), chest, Items.TORCH),
                    "saiu uma tocha de carvão e nada mais");
        } finally {
            owned.cleanUp();
        }

        context.complete();
    }

    /**
     * <b>A viga descascada sai da madeira que a colônia tem</b> —
     * 2026-09-05, e é a queixa do autor: <i>"na construção da casa não
     * está sendo utilizado tronco e está ficando vazio"</i>.
     *
     * <p>A casa de planície tem dezesseis {@code stripped_oak_log} nos
     * cantos. A sessão daquela manhã riscou <b>dezessete</b> peças por
     * falta deles, tendo assentado onze no total — e não descascou uma
     * única vez em cinquenta minutos: não há uma linha de
     * <i>stripped a … into …</i> no log inteiro.
     *
     * <p>A colônia tinha <b>295 toras de cerejeira e quatro de
     * carvalho</b>, e o {@code strip} procurava {@code oak_log} pelo
     * nome. É a mesma incompatibilidade de espécie do teto, num caminho
     * que não passava pelo {@code MaterialChoice}.
     *
     * <p>Rodado contra a correção desligada: o baú fica sem descascada
     * nenhuma e as toras de cerejeira ficam intactas.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_strip",
            tickLimit = 300)
    public void theBeamIsStrippedFromTheWoodTheColonyHas(TestContext context) {
        Fixture fixture = setUpStripping(context);

        context.runAtTick(120, () -> {
            try {
                context.assertTrue(
                        ColonyChests.countIn(
                                context.getWorld(),
                                List.of(fixture.chest),
                                Items.STRIPPED_CHERRY_LOG) > 0,
                        "a obra pedia viga descascada, o baú tinha 8 toras de cerejeira, "
                                + "e nenhuma foi descascada");
            } finally {
                fixture.owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * <b>A peça que o fabricante faz para a obra fica no baú</b> —
     * 2026-09-12, visto em jogo.
     *
     * <p>A casa parou faltando só {@code minecraft:composter}. O log
     * dizia primeiro que a colônia fabricou composteiras, e depois que o
     * construtor não achava nenhuma no baú. O defeito era a carpintaria
     * usar a porta de consumo da obra: fabricava a peça, retirava ela do
     * baú no mesmo ato, e o construtor acordava para encontrar zero.
     *
     * <p>Com sete lajes no baú, uma obra que pede composteira deve deixar
     * exatamente a peça fabricada visível no estoque da colônia.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock",
            tickLimit = 300)
    public void theWorkPieceMadeByTheCarpenterStaysInTheChest(TestContext context) {
        Fixture fixture = setUpComposterWork(context);

        context.runAtTick(280, () -> {
            try {
                int composters = ColonyChests.countIn(
                        context.getWorld(), List.of(fixture.chest), Items.COMPOSTER);

                context.assertTrue(
                        composters > 0,
                        "a carpintaria fabricou a composteira da obra, mas ela não"
                                + " ficou em nenhum baú da colônia");
            } finally {
                fixture.owned.cleanUp();
            }

            context.complete();
        });
    }

    /**
     * Ter uma parte das pecas nao encerra a demanda da obra. No playtest de
     * 2026-10-03 a carpintaria fazia quatro escadas, esperava o construtor
     * consumir as quatro e so entao fazia o lote seguinte.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_stock_the_carpenter_stocks_the_whole_remaining_stair_demand",
            tickLimit = 300)
    public void theCarpenterStocksTheWholeRemainingStairDemand(TestContext context) {
        Fixture fixture = setUpStairDemand(context);

        context.runAtTick(280, () -> {
            try {
                int stairs = ColonyChests.countIn(
                        context.getWorld(), List.of(fixture.chest), Items.OAK_STAIRS);

                context.assertTrue(
                        stairs == 12,
                        "a obra pede 12 escadas, mas a carpintaria parou com " + stairs);
            } finally {
                fixture.owned.cleanUp();
            }

            context.complete();
        });
    }

    /** Colonia com quatro escadas prontas e demanda total de doze. */
    private static Fixture setUpStairDemand(TestContext context) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);
        Arena.holdGround(context);

        ServerWorld world = context.getWorld();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        ChestDepositor.deposit(world, chest, Items.OAK_PLANKS, 64);
        ChestDepositor.deposit(world, chest, Items.OAK_STAIRS, 4);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(UUID.randomUUID(), chest);
        VillageColonyMod.COLONIES.register(colony);

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.CARPENTER);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

        List<BlueprintBlock> stairs = new java.util.ArrayList<>();

        for (int index = 0; index < 12; index++) {
            stairs.add(new BlueprintBlock(
                    new ColonyPos(index, 0, 0),
                    MinecraftTypeAdapter.toResourceId(Blocks.OAK_STAIRS)));
        }

        ConstructionProject project = ConstructionProject.plan(
                colony.id(),
                Blueprint.of(ResourceId.vanilla("test_stair_demand"), stairs),
                chest);
        VillageColonyMod.CONSTRUCTIONS.register(project);
        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.CRAFT_WOOD_MATERIAL,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_PLANKS,
                16);
        task.reserveFor(villager.getUuid());
        CraftingWork.run(world, colony);

        return new Fixture(
                colony,
                task,
                chest,
                ColonyFixture.create().owning(colony).owning(villager.getUuid()));
    }

    /** Colônia com lajes e uma obra que pede composteira. */
    private static Fixture setUpComposterWork(TestContext context) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);
        Arena.holdGround(context);

        ServerWorld world = context.getWorld();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        ChestDepositor.deposit(world, chest, Items.OAK_SLAB, 7);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(UUID.randomUUID(), chest);

        VillageColonyMod.COLONIES.register(colony);

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.CARPENTER);

        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

        Blueprint plan = Blueprint.of(
                ResourceId.vanilla("village/plains/houses/test_composter"),
                List.of(new BlueprintBlock(
                        new ColonyPos(0, 0, 0),
                        MinecraftTypeAdapter.toResourceId(Blocks.COMPOSTER))));

        ConstructionProject project = ConstructionProject.plan(colony.id(), plan, chest);

        VillageColonyMod.CONSTRUCTIONS.register(project);

        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.CRAFT_WOOD_MATERIAL,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_PLANKS,
                16);

        task.reserveFor(villager.getUuid());

        CraftingWork.run(world, colony);

        return new Fixture(
                colony,
                task,
                chest,
                ColonyFixture.create().owning(colony).owning(villager.getUuid()));
    }

    /** Colônia com tora de cerejeira e uma obra que pede viga de carvalho. */
    private static Fixture setUpStripping(TestContext context) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);
        Arena.holdGround(context);

        ServerWorld world = context.getWorld();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        ChestDepositor.deposit(world, chest, Items.CHERRY_LOG, 8);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(UUID.randomUUID(), chest);

        VillageColonyMod.COLONIES.register(colony);

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(ProfessionType.CARPENTER);

        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

        // A obra fica longe do baú de propósito: quem tem de andar é o
        // construtor, e aqui não há nenhum. O que se mede é o fabricante.
        Blueprint plan = Blueprint.of(
                ResourceId.vanilla("village/plains/houses/test_beam"),
                List.of(new BlueprintBlock(
                        new ColonyPos(0, 0, 0),
                        MinecraftTypeAdapter.toResourceId(Blocks.STRIPPED_OAK_LOG))));

        ConstructionProject project = ConstructionProject.plan(colony.id(), plan, chest);

        VillageColonyMod.CONSTRUCTIONS.register(project);

        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                TaskType.CRAFT_WOOD_MATERIAL,
                TaskPriority.PRODUCTION,
                ResourceType.OAK_PLANKS,
                16);

        task.reserveFor(villager.getUuid());

        CraftingWork.run(world, colony);

        return new Fixture(
                colony,
                task,
                chest,
                ColonyFixture.create().owning(colony).owning(villager.getUuid()));
    }

    /**
     * <b>O carpinteiro deixa a alvenaria em paz</b> — 2026-09-10.
     *
     * <p>Com a divisão do fabricante, {@code produceForWork} percorre a
     * lista da obra e pula o que não é da família de quem trabalha. Este
     * teste e o irmão abaixo são a prova de que o filtro <b>reparta o
     * trabalho</b>, e não só de que ele classifica: a classificação já
     * tinha unitário em {@code CraftingWorkFamilyTest}.
     *
     * <p><b>A lacuna que eles fecham foi medida, não suposta.</b> No dia
     * da divisão, removido o {@code continue} que usa o predicado,
     * <b>701 unitários e 275 testes de jogo continuavam verdes</b> — o
     * filtro inteiro era código que nada exercitava.
     *
     * <p>O cenário é o mínimo que separa os dois: a obra pede
     * <b>só</b> tijolo de pedra, e o baú tem a pedra para fazê-lo. Um
     * carpinteiro nessa colônia não pode produzir nada. Sem o filtro ele
     * produz, e este teste cai.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_family",
            tickLimit = 300)
    public void theCarpenterLeavesTheMasonryAlone(TestContext context) {
        Fixture fixture = setUpMasonry(context, ProfessionType.CARPENTER,
                TaskType.CRAFT_WOOD_MATERIAL);

        context.runAtTick(280, () -> {
            try {
                context.assertTrue(
                        ColonyChests.countIn(
                                context.getWorld(),
                                List.of(fixture.chest()),
                                Items.STONE_BRICKS) == 0,
                        "o carpinteiro lavrou o tijolo de pedra — a divisão do"
                                + " fabricante é só de nome, e as duas oficinas"
                                + " disputam a mesma peça");
            } finally {
                fixture.owned().cleanUp();
            }

            context.complete();
        });
    }

    /**
     * <b>E o pedreiro faz a peça que o carpinteiro pulou.</b>
     *
     * <p>A outra metade, e ela importa tanto quanto: sem esta, o teste
     * acima passaria com um filtro que recusa <b>tudo</b> — nenhuma
     * oficina faria nada, a obra esperaria para sempre, e o log diria que
     * está tudo bem.
     *
     * <p>Mesmo cenário, mesma obra, mesmo baú. Muda o ofício.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_family",
            tickLimit = 300)
    public void theMasonMakesWhatTheCarpenterSkipped(TestContext context) {
        Fixture fixture = setUpMasonry(context, ProfessionType.MASON,
                TaskType.CRAFT_STONE_MATERIAL);

        context.runAtTick(280, () -> {
            try {
                context.assertTrue(
                        ColonyChests.countIn(
                                context.getWorld(),
                                List.of(fixture.chest()),
                                Items.STONE_BRICKS) > 0,
                        "a obra pedia tijolo, o baú tinha oito pedras, e o pedreiro"
                                + " não lavrou nenhum — a oficina dele é decorativa");
            } finally {
                fixture.owned().cleanUp();
            }

            context.complete();
        });
    }

    /**
     * <b>A obra pede viga, e a peneira a transforma em meta</b> —
     * 2026-09-10, o conserto do veículo.
     *
     * <p><b>O defeito que ele fecha durou quatro horas e vinte em jogo:</b>
     * 477 toras e 1.911 tábuas nos baús, a casa parada em doze blocos
     * esperando {@code stripped_oak_log}, e <b>zero descascadas</b>. Tarefa
     * de carpintaria só nascia da meta de tábua, e com 1.911 delas a meta
     * estava satisfeita para sempre.
     *
     * <p><b>Este é o degrau que os unitários não alcançam.</b>
     * {@code CraftingVehicleTest} afirma que uma meta de viga vira tarefa do
     * carpinteiro — mas ele <b>entrega a meta pronta</b>. Quem a cria é a
     * peneira daqui, lendo a demanda da obra, e a lacuna foi medida:
     * revertida a peneira para ignorar a madeira lavrada, <b>todos os
     * unitários continuavam verdes</b>.
     *
     * <p>A tábua na mesma lista é a outra metade da afirmação: ela tem meta
     * própria, com teto de armazém, e passar por aqui a contaria duas vezes.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_vehicle",
            tickLimit = 20)
    public void theWorkAsksForTheBeamAndTheSieveTurnsItIntoAGoal(TestContext context) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());

        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        Colony colony = Colony.create(UUID.randomUUID(), chest);

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create().owning(colony);

        // Uma planta com as duas peças: a viga, que ninguém mais pede, e a
        // tábua, que já tem meta própria.
        Blueprint plan = Blueprint.of(
                ResourceId.vanilla("village/plains/houses/test_vehicle"),
                List.of(
                        new BlueprintBlock(
                                new ColonyPos(0, 0, 0),
                                MinecraftTypeAdapter.toResourceId(Blocks.STRIPPED_OAK_LOG)),
                        new BlueprintBlock(
                                new ColonyPos(1, 0, 0),
                                MinecraftTypeAdapter.toResourceId(Blocks.OAK_PLANKS))));

        ConstructionProject project = ConstructionProject.plan(colony.id(), plan, chest);

        VillageColonyMod.CONSTRUCTIONS.register(project);

        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        try {
            Map<ResourceType, Integer> wanted = WorkMaterials.smeltedNeeds(colony);

            context.assertTrue(
                    wanted.containsKey(ResourceType.STRIPPED_OAK_LOG),
                    "a obra pedia viga e a peneira não a colheu — é a casa parada em doze"
                            + " blocos com 1.911 tábuas no baú: " + wanted);

            context.assertFalse(
                    wanted.containsKey(ResourceType.OAK_PLANKS),
                    "a tábua passou pela peneira, e a meta dela — com teto de armazém e a"
                            + " regra de deixar metade da madeira em tora — seria contada"
                            + " duas vezes: " + wanted);
        } finally {
            VillageColonyMod.CONSTRUCTIONS.removeOfColony(colony.id());

            owned.cleanUp();
        }

        context.complete();
    }

    /**
     * Colônia com pedra no baú e uma obra que pede tijolo.
     *
     * <p>Só alvenaria de propósito: com uma peça de madeira na lista, o
     * carpinteiro teria o que fazer e o teste mediria outra coisa.
     *
     * @param profession de quem é o aldeão da vez
     * @param type a tarefa que ele carrega, e é ela que o
     *     {@code produceForWork} lê para saber que família lavrar
     */
    private static Fixture setUpMasonry(
            TestContext context, ProfessionType profession, TaskType type) {

        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);
        Arena.holdGround(context);

        ServerWorld world = context.getWorld();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        // Oito pedras: o tijolo custa quatro, e a folga evita que o teste
        // dependa de a receita render exatamente o pedido.
        ChestDepositor.deposit(world, chest, Items.STONE, 8);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(UUID.randomUUID(), chest);

        VillageColonyMod.COLONIES.register(colony);

        Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
        worker.assign(profession);

        VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

        Blueprint plan = Blueprint.of(
                ResourceId.vanilla("village/plains/houses/test_masonry"),
                List.of(new BlueprintBlock(
                        new ColonyPos(0, 0, 0),
                        MinecraftTypeAdapter.toResourceId(Blocks.STONE_BRICKS))));

        ConstructionProject project = ConstructionProject.plan(colony.id(), plan, chest);

        VillageColonyMod.CONSTRUCTIONS.register(project);

        project.moveTo(ConstructionState.PREPARING);
        project.moveTo(ConstructionState.BUILDING);

        Task task = VillageColonyMod.TASKS.create(
                colony.id(),
                type,
                TaskPriority.PRODUCTION,
                type == TaskType.CRAFT_STONE_MATERIAL
                        ? ResourceType.STONE_BRICKS
                        : ResourceType.OAK_PLANKS,
                16);

        task.reserveFor(villager.getUuid());

        CraftingWork.run(world, colony, type);

        return new Fixture(
                colony,
                task,
                chest,
                ColonyFixture.create().owning(colony).owning(villager.getUuid()));
    }

    /**
     * A obra manda fabricar a peça que não é recurso — P1.1, 2026-09-17.
     *
     * <p><b>O defeito que este teste tranca.</b> Playtest de 2026-09-17,
     * 08:43: a biblioteca passou oito minutos em
     * {@code WAITING_RESOURCES} com <b>628 de 628</b> blocos, esperando
     * {@code cobblestone_stairs}, com <b>69 pedregulhos</b> no baú, um
     * pedreiro na vila e a receita do próprio jogo. O log do mesmo ciclo:
     * {@code no mason work: no task open for it}.
     *
     * <p>Quem abre pedido é {@code ColonyCycle.requestMissing}, iterando
     * {@code Map<ResourceType, Integer>} — e escada não é
     * {@code ResourceType}. A peça sumia do planejador de tarefas por não
     * ser um recurso que a colônia conta.
     *
     * <p><b>O cenário é o do log, reduzido ao osso:</b> pedregulho no
     * baú, pedreiro na vila, obra parada esperando a escada. Se a tarefa
     * do pedreiro nascer, o defeito morreu.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_waiting_the_work_asks_for_a_piece_that_is_not_a_resource",
            tickLimit = 100)
    public void theWorkAsksForAPieceThatIsNotAResource(TestContext context) {
        BlockPos stand = new BlockPos(3, 2, 2);

        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);
        Arena.holdGround(context);

        ServerWorld world = context.getWorld();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));

        // O que a vila do playtest tinha: pedregulho de sobra e nenhuma
        // escada.
        ChestDepositor.deposit(world, chest, Items.COBBLESTONE, 32);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, stand);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(UUID.randomUUID(), chest);

        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        try {
            Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
            worker.assign(ProfessionType.MASON);

            VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

            // A planta pede uma escada de pedregulho, que não é
            // ResourceType nenhum — é o caso exato do log.
            Blueprint plan = Blueprint.of(
                    ResourceId.vanilla("village/plains/houses/test_waiting_stairs"),
                    List.of(new BlueprintBlock(
                            new ColonyPos(0, 0, 0),
                            MinecraftTypeAdapter.toResourceId(Blocks.COBBLESTONE_STAIRS))));

            ConstructionProject project = ConstructionProject.plan(colony.id(), plan, chest);

            VillageColonyMod.CONSTRUCTIONS.register(project);

            project.moveTo(ConstructionState.PREPARING);
            project.moveTo(ConstructionState.BUILDING);
            project.moveTo(ConstructionState.WAITING_RESOURCES);

            context.assertTrue(
                    countOf(colony, TaskType.CRAFT_STONE_MATERIAL) == 0,
                    "o cenário precisa começar sem tarefa de pedreiro");

            VillageDetectionHandler.runCycleNow(world, context.getAbsolutePos(stand));

            // Conta o pedido da peça que a obra espera (tarefa nominal, alvo
            // COBBLESTONE — ver CraftsmanRequest). Outras peças de pedra que o
            // planejador pede para a paleta da vila são pedidos legítimos e
            // diferentes; desde a ADR-036 item 10 a colônia de cenário não é
            // mais julgada abandonada e planeja como em jogo.
            context.assertTrue(
                    pieceRequestsOf(colony) == 1,
                    "a obra esperava uma escada que ninguém fazia, e o ciclo abriu "
                            + pieceRequestsOf(colony) + " pedido(s) dela: "
                            + VillageColonyMod.TASKS.ofColony(colony.id()).stream()
                                    .map(task -> task.type() + "/" + task.targetResource() + "/" + task.priority())
                                    .toList());

            // E não uma por ciclo: a obra fica em espera muitos ciclos, e
            // um pedido a cada um encheria a fila com a mesma peça.
            VillageDetectionHandler.runCycleNow(world, context.getAbsolutePos(stand));

            context.assertTrue(
                    pieceRequestsOf(colony) == 1,
                    "o segundo ciclo abriu pedido repetido: " + pieceRequestsOf(colony));
        } finally {
            owned.cleanUp();
        }

        context.complete();
    }

    /**
     * A mesma peça precisa entrar na fila antes de o construtor bater nela.
     * A cadeia declarada já antecipa recursos; esta fecha a lacuna das peças
     * que só existem na planta, como escadas, portas e alçapões.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "craft_waiting_the_work_asks_for_its_uncatalogued_piece_before_waiting",
            tickLimit = 100)
    public void theWorkAsksForItsUncataloguedPieceBeforeWaiting(TestContext context) {
        context.setBlockState(CHEST, Blocks.CHEST.getDefaultState());
        Arena.holdWorkTime(context, Schedule.WORK_TIME);
        Arena.holdGround(context);

        ServerWorld world = context.getWorld();
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST));
        ChestDepositor.deposit(world, chest, Items.COBBLESTONE, 32);

        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, STAND);
        villager.setBreedingAge(0);

        Colony colony = Colony.create(UUID.randomUUID(), chest);
        VillageColonyMod.COLONIES.register(colony);

        ColonyFixture owned = ColonyFixture.create()
                .owning(colony)
                .owning(villager.getUuid());

        try {
            Worker worker = VillageColonyMod.WORKERS.register(villager.getUuid(), colony.id());
            worker.assign(ProfessionType.MASON);
            VillageColonyMod.STORAGES.register(WorkerStorage.of(villager.getUuid(), chest));

            Blueprint plan = Blueprint.of(
                    ResourceId.vanilla("village/plains/houses/test_early_stairs"),
                    List.of(new BlueprintBlock(
                            new ColonyPos(0, 0, 0),
                            MinecraftTypeAdapter.toResourceId(Blocks.COBBLESTONE_STAIRS))));
            ConstructionProject project = ConstructionProject.plan(colony.id(), plan, chest);
            VillageColonyMod.CONSTRUCTIONS.register(project);
            project.moveTo(ConstructionState.PREPARING);
            project.moveTo(ConstructionState.BUILDING);

            VillageDetectionHandler.runCycleNow(world, context.getAbsolutePos(STAND));

            context.assertTrue(
                    project.state() == ConstructionState.BUILDING,
                    "o caso precisa permanecer construindo, sem esperar material");
            context.assertTrue(
                    pieceRequestsOf(colony) == 1,
                    "a escada ainda nao foi pedida durante a construcao: "
                            + VillageColonyMod.TASKS.ofColony(colony.id()).stream()
                                    .map(task -> task.type() + "/" + task.targetResource() + "/" + task.state())
                                    .toList());
        } finally {
            owned.cleanUp();
        }

        context.complete();
    }

    /** Pedidos abertos ao pedreiro pela peça da obra (alvo nominal COBBLESTONE). */
    private static int pieceRequestsOf(Colony colony) {
        int found = 0;

        for (Task task : VillageColonyMod.TASKS.ofColony(colony.id())) {
            if (task.type() == TaskType.CRAFT_STONE_MATERIAL && task.isOpen()
                    && task.targetResource() == ResourceType.COBBLESTONE) {
                found++;
            }
        }

        return found;
    }

    private static int countOf(Colony colony, TaskType type) {
        int found = 0;

        for (Task task : VillageColonyMod.TASKS.ofColony(colony.id())) {
            if (task.type() == type && task.isOpen()) {
                found++;
            }
        }

        return found;
    }
}
