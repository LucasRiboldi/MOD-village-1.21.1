package com.villagecolony.core.coordination;

import com.villagecolony.core.resource.model.ResourceTally;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.service.TaskService;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.service.WorkerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TASK-020 — o ciclo em que a colônia pensa.
 *
 * <p>O loop da ADR-002 nunca tinha sido escrito, e por isso
 * {@code ColonyResources} sabia responder "o que tenho" e
 * {@code ResourceDemand} sabia responder "o que falta" sem que houvesse
 * onde perguntar. É este ciclo que pergunta.
 */
class ColonyCycleTest {

    private static final UUID COLONY = UUID.randomUUID();

    private static final Map<ResourceType, Integer> GOAL =
            Map.of(ResourceType.OAK_LOG, 64);

    private WorkerService workers;

    private TaskService tasks;

    @BeforeEach
    void setUp() {
        workers = new WorkerService();
        tasks = new TaskService();
    }

    private void lumberjack() {
        workers.register(UUID.randomUUID(), COLONY).assign(ProfessionType.LUMBERJACK);
    }

    private void miner() {
        workers.register(UUID.randomUUID(), COLONY).assign(ProfessionType.MINER);
    }

    private void farmer() {
        workers.register(UUID.randomUUID(), COLONY).assign(ProfessionType.FARMER);
    }

    private void smelter() {
        workers.register(UUID.randomUUID(), COLONY).assign(ProfessionType.SMELTER);
    }

    private static ResourceTally owning(int logs) {
        return ResourceTally.of(Map.of(ResourceType.OAK_LOG, logs));
    }

    @Test
    void aDeficitBecomesATask() {
        lumberjack();

        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        List<Task> created = tasks.ofColony(COLONY);

        assertEquals(1, created.size());
        assertEquals(TaskType.COLLECT_WOOD, created.get(0).type());
        assertEquals(54, created.get(0).amount(), "pede o que falta, não a meta inteira");
    }

    /** Regra 781: o pedido de ferro é de 16, por maior que seja a falta; o dos outros minérios não muda. */
    @Test
    void theIronOrderIsSmall() {
        miner();

        ColonyCycle.run(COLONY, ResourceTally.empty(), Map.of(ResourceType.RAW_IRON, 64), tasks, workers);
        assertEquals(List.of(16), tasks.ofColony(COLONY).stream().map(Task::amount).toList(), "Regra 781: 64 de ferro num pedido só");

        ColonyCycle.run(COLONY, ResourceTally.of(Map.of(ResourceType.RAW_IRON, 60)),
                Map.of(ResourceType.COAL, 64, ResourceType.RAW_IRON, 64), tasks, workers);
        assertTrue(tasks.ofColony(COLONY).stream().anyMatch(task -> task.targetResource() == ResourceType.COAL && task.amount() == 64),
                "o carvão continua num pedido só");
        assertEquals(4, OrderSize.of(ResourceType.RAW_IRON, 4), "a falta menor que 16 é pedida inteira");
    }

    /** Regra 783: o arenito é pedido de 64 em 64 e, com a obra à espera dele, sai antes do ferro. */
    @Test
    void sandstoneComesBeforeIronWhileTheBuildWaitsForIt() {
        miner();
        Map<ResourceType, Integer> goal = Map.of(ResourceType.SANDSTONE, 200, ResourceType.RAW_IRON, 32);
        Map<ResourceType, Integer> both = Map.of(ResourceType.SANDSTONE, 200, ResourceType.RAW_IRON, 32);

        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers,
                worker -> false, ProductionHands.IGNORED, both);
        assertEquals(Map.of(ResourceType.SANDSTONE, TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.RAW_IRON, TaskPriority.PRODUCTION),
                tasks.ofColony(COLONY).stream().collect(java.util.stream.Collectors.toMap(Task::targetResource, Task::priority)));
        assertEquals(64, tasks.availableFor(COLONY).getFirst().amount(), "Regra 783: o pedido de arenito é de 64");

        ColonyCycle.run(COLONY, ResourceTally.of(Map.of(ResourceType.SANDSTONE, 200)), goal, tasks, workers,
                worker -> false, ProductionHands.IGNORED, both);
        assertEquals(TaskPriority.CONSTRUCTION_MATERIAL, tasks.availableFor(COLONY).getFirst().priority(),
                "com o arenito no baú, o ferro da obra volta à frente");
        assertEquals(64, OrderSize.of(ResourceType.SMOOTH_SANDSTONE, 300), "Regra 783: o arenito liso também é pedido de 64 em 64");
    }

    /** Regra 783: o pedido de arenito ao Pedreiro não ocupa o lugar do pedido ao Mineiro. */
    @Test
    void theMasonOrderDoesNotTakeThePlaceOfTheMinerOne() {
        miner();
        tasks.create(COLONY, com.villagecolony.core.task.model.TaskType.CRAFT_STONE_MATERIAL,
                TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.SANDSTONE, 8);

        ColonyCycle.run(COLONY, ResourceTally.empty(), Map.of(ResourceType.SANDSTONE, 200), tasks, workers,
                worker -> false, ProductionHands.IGNORED, Map.of(ResourceType.SANDSTONE, 200));

        assertEquals(List.of(64), tasks.ofColony(COLONY).stream()
                .filter(task -> task.type() == com.villagecolony.core.task.model.TaskType.COLLECT_STONE).map(Task::amount).toList());
    }

    /** Regra 821: com a obra à espera de arenito, um Mineiro por ciclo larga o ferro e o apanha. */
    @Test
    void theMinerDiggingIronYieldsToTheSandstoneOfTheBuild() {
        miner();
        miner();
        Map<ResourceType, Integer> goal = Map.of(ResourceType.SANDSTONE, 200, ResourceType.RAW_IRON, 64);
        Map<ResourceType, Integer> build = Map.of(ResourceType.SANDSTONE, 100);

        ColonyCycle.run(COLONY, ResourceTally.of(Map.of(ResourceType.SANDSTONE, 200)), goal, tasks, workers);
        assertEquals(2, held(ResourceType.RAW_IRON), "os dois começam no ferro");

        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers,
                worker -> true, ProductionHands.IGNORED, build);
        assertEquals(1, held(ResourceType.SANDSTONE), "Regra 821: o arenito da obra esperou o ferro acabar");
        assertEquals(1, held(ResourceType.RAW_IRON), "um de cada vez");

        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers,
                worker -> true, ProductionHands.IGNORED, build);
        assertEquals(2, held(ResourceType.SANDSTONE), "faltam 100, e dois pedidos de 64 cobrem a falta");
    }

    /** Regra 821: sem obra à espera, ninguém larga o ferro que está cavando. */
    @Test
    void theIronIsKeptWhenNoBuildWaitsForSandstone() {
        miner();
        Map<ResourceType, Integer> goal = Map.of(ResourceType.SANDSTONE, 200, ResourceType.RAW_IRON, 64);

        ColonyCycle.run(COLONY, ResourceTally.of(Map.of(ResourceType.SANDSTONE, 200)), goal, tasks, workers);
        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers);

        assertEquals(1, held(ResourceType.RAW_IRON));
    }

    /** Regra 821: o pedido de pedra parado na fila cresce com a falta; o que alguém já pegou fica como está. */
    @Test
    void aWaitingStoneOrderGrowsWithTheShortage() {
        miner();
        Map<ResourceType, Integer> goal = Map.of(ResourceType.SANDSTONE, 200);

        ColonyCycle.run(COLONY, ResourceTally.of(Map.of(ResourceType.SANDSTONE, 198)), goal, tasks, workers,
                worker -> false, ProductionHands.IGNORED, Map.of());
        assertEquals(List.of(2), openAmounts(ResourceType.SANDSTONE));

        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers,
                worker -> true, ProductionHands.IGNORED, Map.of());
        assertEquals(List.of(64), openAmounts(ResourceType.SANDSTONE), "Regra 821: a falta passou de 2 para 200 e o pedido não");
        assertEquals(1, held(ResourceType.SANDSTONE));

        ColonyCycle.run(COLONY, ResourceTally.of(Map.of(ResourceType.SANDSTONE, 190)), goal, tasks, workers);
        assertEquals(List.of(64), openAmounts(ResourceType.SANDSTONE), "o pedido em curso não muda");
    }

    private long held(ResourceType type) {
        return tasks.ofColony(COLONY).stream().filter(task -> task.targetResource() == type && task.isHeld()).count();
    }

    private List<Integer> openAmounts(ResourceType type) {
        return tasks.ofColony(COLONY).stream().filter(task -> task.targetResource() == type && task.isOpen())
                .map(Task::amount).toList();
    }

    @Test
    void constructionMaterialsTakeOneWorkerBeforeSurplusStockpiles() {
        workers.register(UUID.randomUUID(), COLONY).assign(ProfessionType.MASON);
        workers.register(UUID.randomUUID(), COLONY).assign(ProfessionType.MASON);
        Map<ResourceType, Integer> goal = Map.of(ResourceType.SMOOTH_STONE_SLAB, 64);
        Map<ResourceType, Integer> project = Map.of(ResourceType.SMOOTH_STONE_SLAB, 4);

        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers,
                worker -> true, com.villagecolony.core.coordination.ProductionHands.IGNORED, project);

        List<Task> created = tasks.ofColony(COLONY);
        assertEquals(2, created.size());
        assertEquals(1, created.stream()
                .filter(task -> task.priority() == TaskPriority.CONSTRUCTION_MATERIAL).count());
        assertEquals(1, created.stream()
                .filter(task -> task.priority() == TaskPriority.PRODUCTION).count());
    }

    @Test
    void stoneAboveTheCeilingMarksTheMinerAsSurplus() {
        miner();
        Map<ResourceType, Integer> goal = Map.of(ResourceType.OAK_LOG, 64);

        ColonyCycle.run(COLONY, ResourceTally.of(Map.of(ResourceType.COBBLESTONE, ColonyCycle.STONE_SURPLUS)), goal, tasks, workers);
        assertEquals(List.of(ProfessionType.MINER), com.villagecolony.core.worker.service.ProfessionDemand.surplusOf(COLONY),
                "Regra 233: a pedra no teto não marcou o mineiro");

        ColonyCycle.run(COLONY, ResourceTally.of(Map.of(ResourceType.COBBLESTONE, ColonyCycle.STONE_SURPLUS - 1)), goal, tasks, workers);
        assertTrue(com.villagecolony.core.worker.service.ProfessionDemand.surplusOf(COLONY).isEmpty(), "Regra 233: abaixo do teto continuou sobrando");
    }

    @Test
    void missingFoodPutsTheFarmerFirstInTheHiring() {
        farmer();
        miner();
        Map<ResourceType, Integer> goal = Map.of(ResourceType.WHEAT, 64, ResourceType.COBBLESTONE, 640);
        Map<ResourceType, Integer> project = Map.of(ResourceType.COBBLESTONE, 640);

        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers,
                worker -> true, com.villagecolony.core.coordination.ProductionHands.IGNORED, project);

        assertEquals(ProfessionType.FARMER, com.villagecolony.core.worker.service.ProfessionDemand.of(COLONY).getFirst(),
                "Regra 233: com comida em falta, o fazendeiro não veio primeiro: "
                        + com.villagecolony.core.worker.service.ProfessionDemand.of(COLONY));
    }

    @Test
    void dirtNeededByConstructionGoesToTheFarmerFirst() {
        farmer();
        Map<ResourceType, Integer> goal = Map.of(ResourceType.DIRT, 16);
        Map<ResourceType, Integer> project = Map.of(ResourceType.DIRT, 8);

        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers,
                worker -> true, com.villagecolony.core.coordination.ProductionHands.IGNORED, project);

        List<Task> created = tasks.ofColony(COLONY);

        assertEquals(1, created.size());
        assertEquals(TaskType.COLLECT_SOIL, created.get(0).type());
        assertEquals(TaskPriority.CONSTRUCTION_MATERIAL, created.get(0).priority());
    }

    @Test
    void nothingMissingCreatesNoTask() {
        ColonyCycle.run(COLONY, owning(64), GOAL, tasks, workers);

        assertEquals(0, tasks.count());
    }

    @Test
    void theTaskGoesToAWorkerInTheSameCycle() {
        lumberjack();

        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        assertEquals(TaskState.RESERVED, tasks.ofColony(COLONY).get(0).state());
    }

    /**
     * O ciclo roda a cada trinta segundos e não pode empilhar pedidos.
     *
     * <p>Sem isto, uma colônia com falta permanente acumularia uma tarefa
     * por ciclo até a fila crescer sem limite — e o §9 registra que
     * tarefa aberta é o que segura trabalhador.
     */
    @Test
    void aSecondCycleDoesNotDuplicateTheRequest() {
        lumberjack();

        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);
        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);
        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        assertEquals(1, tasks.count());
    }

    /** Falta maior no ciclo seguinte não cria segunda tarefa do mesmo tipo. */
    @Test
    void aGrowingDeficitStillKeepsOneTask() {
        lumberjack();

        ColonyCycle.run(COLONY, owning(50), GOAL, tasks, workers);
        ColonyCycle.run(COLONY, owning(2), GOAL, tasks, workers);

        assertEquals(1, tasks.count());
    }

    /**
     * Recursos diferentes em falta produzem tarefas diferentes.
     *
     * <p>E cada uma vai para quem sabe fazê-la. Até 2026-08-20 pedra
     * caía em {@code COLLECT_WOOD} junto com a madeira, porque a tarefa
     * era escolhida pela categoria do recurso e as duas são naturais —
     * a colônia mandava o lenhador buscar pedregulho. Agora a escolha é
     * pelo grupo, e sem mineiro na vila o pedido de pedra nem abre.
     */
    @Test
    void eachMissingResourceGetsItsOwnTask() {
        lumberjack();
        miner();

        Map<ResourceType, Integer> goal = Map.of(
                ResourceType.OAK_LOG, 64,
                ResourceType.COBBLESTONE, 32);

        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers);

        assertEquals(2, tasks.count());
    }

    /**
     * Carvão e ferro cru são do mineiro — 2026-08-21.
     *
     * <p>Pela mesma porta da pedra, e é o certo: os dois saem do mundo, e
     * quem os tira é quem desce a escada. Sem esta linha eles caíam em
     * {@code COLLECT_WOOD} pela categoria natural, e a colônia mandava o
     * lenhador procurar carvão em cima da árvore.
     */
    @Test
    void theOreGoesToTheMiner() {
        miner();

        ColonyCycle.run(
                COLONY,
                ResourceTally.empty(),
                Map.of(ResourceType.COAL, 4, ResourceType.RAW_IRON, 2),
                tasks,
                workers);

        List<Task> created = tasks.ofColony(COLONY);

        assertEquals(2, created.size());

        for (Task task : created) {
            assertEquals(TaskType.COLLECT_STONE, task.type());
        }
    }

    /**
     * O lingote é da fornalha, e não da bancada.
     *
     * <p>A mesma exceção nominal do vidro: os dois são processados e
     * nenhum dos dois cabe numa bancada. Sem a linha, o lingote viraria
     * pedido de fabricação e o fabricante ficaria olhando para um ferro
     * cru que ele não sabe transformar.
     */
    @Test
    void theIngotGoesToTheFurnace() {
        workers.register(UUID.randomUUID(), COLONY).assign(ProfessionType.SMELTER);

        ColonyCycle.run(
                COLONY,
                ResourceTally.empty(),
                Map.of(ResourceType.IRON_INGOT, 3),
                tasks,
                workers);

        List<Task> created = tasks.ofColony(COLONY);

        assertEquals(1, created.size());
        assertEquals(TaskType.SMELT_MATERIAL, created.get(0).type());
    }

    @Test
    void aColonyWithoutGoalsAsksForNothing() {
        ColonyCycle.run(COLONY, ResourceTally.empty(), Map.of(), tasks, workers);

        assertEquals(0, tasks.count());
    }

    /**
     * A tarefa some quando a falta acaba.
     *
     * <p>O jogador enche o baú, e o pedido perde o motivo. Deixá-lo na
     * fila mandaria um lenhador buscar madeira que a colônia já tem.
     */
    @Test
    void theTaskIsCancelledWhenTheDeficitIsGone() {
        lumberjack();

        // Sem baú, ninguém recebe a tarefa, e ela fica disponível — a única
        // que o cancelamento alcança. Até 2026-09-25 este teste deixava o
        // lenhador recebê-la no primeiro ciclo: "nada disponível" passava
        // mesmo com o cancelamento apagado, e o PIT mostrou.
        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers, worker -> false);

        Task task = tasks.ofColony(COLONY).get(0);

        assertEquals(TaskState.AVAILABLE, task.state(), "sem isto o teste não mede nada");

        ColonyCycle.run(COLONY, owning(64), GOAL, tasks, workers, worker -> false);

        assertEquals(TaskState.CANCELLED, task.state());
    }

    /**
     * Um ciclo em que ninguém recebe tarefa (sem baú), para os pedidos
     * ficarem na fila: {@code Task.reprioritize} só mexe em quem ainda
     * espera trabalhador, e é esse o caso que a reclassificação atende.
     */
    private void cycle(int logs, int logsTheProjectNeeds) {
        ColonyCycle.run(COLONY, owning(logs), GOAL, tasks, workers, worker -> false,
                com.villagecolony.core.coordination.ProductionHands.IGNORED,
                logsTheProjectNeeds == 0
                        ? Map.of()
                        : Map.of(ResourceType.OAK_LOG, logsTheProjectNeeds));
    }

    /**
     * O pedido que já estava aberto muda de prioridade com a obra.
     *
     * <p>Sem isto, a madeira pedida para estoque continuaria atrás de tudo
     * quando a casa passasse a precisar dela, e o pedido não é recriado:
     * a fila já tem um por lenhador.
     */
    @Test
    void anOpenRequestFollowsTheProjectUpAndDown() {
        lumberjack();

        cycle(10, 0);

        Task task = tasks.ofColony(COLONY).get(0);

        assertEquals(TaskPriority.PRODUCTION, task.priority());

        cycle(10, 20);

        assertEquals(1, tasks.ofColony(COLONY).size(), "promove o pedido, não abre outro");
        assertEquals(TaskPriority.CONSTRUCTION_MATERIAL, task.priority());

        cycle(10, 0);

        assertEquals(TaskPriority.PRODUCTION, task.priority(), "a obra largou a madeira");
    }

    /**
     * Só sobem as mãos que a obra precisa, contadas para cima.
     *
     * <p>Dois lenhadores, falta de 54: cada pedido é de 27. A obra que
     * precisa de 27 além do estoque ocupa uma mão; a que precisa de 28 já
     * não cabe numa, e ocupa as duas.
     */
    @Test
    void onlyTheHandsTheProjectNeedsArePromoted() {
        lumberjack();
        lumberjack();

        cycle(10, 0);

        assertEquals(2, tasks.ofColony(COLONY).size());

        cycle(10, 37);

        assertEquals(1, countOf(TaskPriority.CONSTRUCTION_MATERIAL), "27 cabem numa mão");
        assertEquals(1, countOf(TaskPriority.PRODUCTION));

        cycle(10, 38);

        assertEquals(2, countOf(TaskPriority.CONSTRUCTION_MATERIAL), "28 não cabem numa mão");
    }

    private long countOf(TaskPriority priority) {
        return tasks.ofColony(COLONY).stream().filter(task -> task.priority() == priority).count();
    }

    /** Tarefa já em execução não é cancelada no meio. */
    @Test
    void aTaskBeingExecutedSurvivesTheDeficitEnding() {
        lumberjack();

        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        Task task = tasks.ofColony(COLONY).get(0);
        task.start();

        ColonyCycle.run(COLONY, owning(64), GOAL, tasks, workers);

        assertEquals(TaskState.EXECUTING, task.state());
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(NullPointerException.class,
                () -> ColonyCycle.run(null, ResourceTally.empty(), GOAL, tasks, workers));

        assertThrows(NullPointerException.class,
                () -> ColonyCycle.run(COLONY, null, GOAL, tasks, workers));

        assertThrows(NullPointerException.class,
                () -> ColonyCycle.run(COLONY, ResourceTally.empty(), null, tasks, workers));
    }

    /**
     * Cada lenhador ganha o seu pedido.
     *
     * <p>Uma tarefa tem um executor só. Com um pedido de madeira e cinco
     * lenhadores, quatro ficariam olhando o quinto trabalhar — e desde a
     * Regra 1, que faz a tarefa durar até o baú encher, ficariam olhando
     * por muito tempo.
     */
    @Test
    void everyCapableWorkerGetsATaskOfItsOwn() {
        lumberjack();
        lumberjack();
        lumberjack();

        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        assertEquals(3, tasks.count());

        for (Task task : tasks.ofColony(COLONY)) {
            assertEquals(TaskState.RESERVED, task.state(), "sobrou tarefa sem dono");
        }
    }

    /** A falta é repartida entre os pedidos abertos. */
    @Test
    void theDeficitIsSplitBetweenTheWorkers() {
        lumberjack();
        lumberjack();

        ColonyCycle.run(COLONY, owning(4), GOAL, tasks, workers);

        for (Task task : tasks.ofColony(COLONY)) {
            assertEquals(30, task.amount(), "esperava metade dos 60 que faltam");
        }
    }

    /**
     * A divisão da falta não pode arredondar para baixo.
     *
     * <p>Playtest de 2026-10-09: a obra precisava fabricar argila, a receita
     * exigia quatro bolas, mas três fundidores abriram tarefas de uma só bola.
     * O fallback colocou uma bola no baú do fundidor, {@code makeWhatIsMissing}
     * voltou a dizer "precisa de 4 e tem 1", e o fundidor passou mais de 15%
     * do tempo ocioso.
     */
    @Test
    void aSmallSurfaceDeficitIsRoundedUpAcrossWorkers() {
        smelter();
        smelter();
        smelter();

        ColonyCycle.run(
                COLONY,
                ResourceTally.empty(),
                Map.of(ResourceType.CLAY_BALL, 4),
                tasks,
                workers);

        for (Task task : tasks.ofColony(COLONY)) {
            assertEquals(2, task.amount(), "quatro bolas em tres maos precisam cobrir a receita inteira");
        }
    }

    /**
     * O ciclo seguinte não abre uma segunda rodada.
     *
     * <p>O teto é o número de trabalhadores capazes, e quem já está
     * executando segura um dos pedidos — contá-lo como ocioso faria a
     * colônia abrir uma tarefa nova por ciclo para quem já trabalha, que
     * é o E1 de volta por outra porta.
     */
    @Test
    void aSecondCycleDoesNotAddASecondRoundOfTasks() {
        lumberjack();
        lumberjack();

        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);
        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);
        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        assertEquals(2, tasks.count());
    }

    /**
     * Um lenhador novo entra e ganha trabalho.
     *
     * <p>É o outro lado do teto: ele acompanha a colônia. Um aldeão que
     * vira lenhador no meio da partida não precisa esperar a fila
     * esvaziar.
     */
    @Test
    void aNewWorkerGetsATaskInTheNextCycle() {
        lumberjack();

        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        assertEquals(1, tasks.count());

        lumberjack();

        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        assertEquals(2, tasks.count());
    }

    /**
     * Sem ninguém que saiba fazer, não se abre pedido.
     *
     * <p>Uma tarefa que nenhuma profissão da colônia pode executar fica
     * na fila para sempre: nada a cancela, porque a falta continua, e
     * nada a conclui, porque não há executor. Era assim que a meta de
     * pedra sobrevivia.
     */
    @Test
    void nobodyCapableMeansNoRequest() {
        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        assertEquals(0, tasks.count());
    }

    /** Uma colônia não mexe na fila da outra. */
    @Test
    void oneColonyDoesNotTouchAnother() {
        UUID other = UUID.randomUUID();

        lumberjack();

        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);
        ColonyCycle.run(other, owning(64), GOAL, tasks, workers);

        assertEquals(1, tasks.ofColony(COLONY).size());
        assertEquals(0, tasks.ofColony(other).size());
    }

    // ── A tarefa de obra não pertence ao ciclo ─────────────────────────
    //
    // A sessão de 2026-08-15 mostrou que nada em produção criava tarefa
    // BUILD, e a correção pôs ConstructionPlanner para criá-la. Os dois
    // testes abaixo guardam as duas armadilhas que essa tarefa
    // encontraria aqui dentro — as duas silenciosas, e as duas fatais
    // para a obra.

    /** Uma tarefa de obra, como o ConstructionPlanner a abre. */
    private Task buildTask() {
        return tasks.create(
                COLONY,
                TaskType.BUILD,
                com.villagecolony.core.task.model.TaskPriority.CONSTRUCTION,
                ResourceType.OAK_PLANKS,
                151);
    }

    /**
     * O recurso de uma tarefa de obra é nominal. Se o ciclo a cancelasse
     * por aquele recurso não estar em falta, a casa sairia da fila porque
     * o estoque de tábua subiu — que é o contrário do que se quer, já que
     * é a tábua que a casa consome.
     */
    @Test
    void aBuildTaskIsNotCancelledWhenItsNominalResourceIsNotMissing() {
        lumberjack();

        Task build = buildTask();

        // Meta só de madeira: OAK_PLANKS não está em falta nenhuma.
        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers);

        assertEquals(
                TaskState.AVAILABLE,
                build.state(),
                "o ciclo cancelou a obra por causa do estoque de tábua");
    }

    /**
     * O pedido de peça de obra ao artesão leva alvo nominal (pedregulho, que é
     * minerado, não fabricado). Estoque de pedregulho não o cancela — ADR-036
     * item 8: com as tarefas de estoque do pedreiro na fila, ele ficava
     * disponível e era cancelado na mesma passada em que nascia.
     */
    @Test
    void aWorkPieceRequestToTheCraftsmanIsNotCancelledByItsNominalStock() {
        workers.register(UUID.randomUUID(), COLONY).assign(ProfessionType.MASON);

        Task piece = tasks.create(COLONY, TaskType.CRAFT_STONE_MATERIAL,
                com.villagecolony.core.task.model.TaskPriority.CONSTRUCTION_MATERIAL, ResourceType.COBBLESTONE, 1);

        // Meta só de madeira: o pedregulho não está em falta nenhuma.
        ColonyCycle.run(COLONY, owning(10), GOAL, tasks, workers, worker -> false);

        assertEquals(TaskState.AVAILABLE, piece.state(),
                "o ciclo cancelou o pedido da peça da obra por causa do estoque de pedregulho");
    }

    /**
     * E ela não pode ocupar a vaga de um pedido de verdade: contada como
     * pedido de tábua, faria a colônia deixar de fabricar exatamente o
     * que a obra consome.
     */
    @Test
    void aBuildTaskDoesNotCountAsAnOpenRequestForItsNominalResource() {
        workers.register(UUID.randomUUID(), COLONY).assign(ProfessionType.CARPENTER);

        buildTask();

        ColonyCycle.run(
                COLONY,
                ResourceTally.of(Map.of(ResourceType.OAK_PLANKS, 0)),
                Map.of(ResourceType.OAK_PLANKS, 32),
                tasks,
                workers);

        long crafting = tasks.ofColony(COLONY).stream()
                .filter(task -> task.type() == TaskType.CRAFT_WOOD_MATERIAL)
                .count();

        assertTrue(
                crafting > 0,
                "a obra ocupou a vaga do pedido de tábua, e a colônia não vai fabricar");
    }

    /** Vidro sem areia em baú nenhum não pede fundidor novo (regra do autor, 2026-10-11). */
    @Test
    void smeltingWithoutItsRawAsksForNoNewHands() {
        smelter();
        Map<ResourceType, Integer> goal = Map.of(ResourceType.GLASS, 6);
        Map<ResourceType, Integer> project = Map.of(ResourceType.GLASS, 6);

        ColonyCycle.run(COLONY, ResourceTally.empty(), goal, tasks, workers,
                worker -> true, com.villagecolony.core.coordination.ProductionHands.IGNORED, project);

        assertFalse(com.villagecolony.core.worker.service.ProfessionDemand.of(COLONY).contains(ProfessionType.SMELTER),
                "sem areia, a vaga de fundidor não devia ser pedida");

        ColonyCycle.run(COLONY, ResourceTally.of(Map.of(ResourceType.SAND, 4)), goal, tasks, workers,
                worker -> true, com.villagecolony.core.coordination.ProductionHands.IGNORED, project);

        assertTrue(com.villagecolony.core.worker.service.ProfessionDemand.of(COLONY).contains(ProfessionType.SMELTER),
                "com areia no baú, a falta de vidro pede mão de fundidor");
    }

    /** Regra 695: a obra que espera tábua, sem tora para fazê-la, espera o lenhador; com a tora ou a tábua no baú, não. */
    @Test
    void theBuildWithoutLogsForItsPlanksWaitsForTheLumberjack() {
        lumberjack();
        Map<ResourceType, Integer> goal = Map.of(ResourceType.OAK_LOG, 256, ResourceType.OAK_PLANKS, 64);
        Map<ResourceType, Integer> project = Map.of(ResourceType.OAK_PLANKS, 32);

        assertTrue(waitsForWood(ResourceTally.empty(), goal, project), "sem tora nem tábua, a obra não pediu o lenhador");
        assertTrue(waitsForWood(ResourceTally.of(Map.of(ResourceType.OAK_LOG, 7)), goal, project), "faltava uma tora");
        assertFalse(waitsForWood(ResourceTally.of(Map.of(ResourceType.OAK_LOG, 8)), goal, project), "8 toras dão as 32 tábuas");
        assertFalse(waitsForWood(ResourceTally.of(Map.of(ResourceType.OAK_PLANKS, 32)), goal, project), "as tábuas já estão no baú");
        assertFalse(waitsForWood(ResourceTally.empty(), goal, Map.of()), "sem obra, a madeira é só reserva");
    }

    /** Regra 695: a tora que a obra assenta bruta também é material dela, e o pedido de madeira ganha a vez da obra. */
    @Test
    void theLogsTheBuildLaysRawAreItsMaterial() {
        lumberjack();
        Map<ResourceType, Integer> project = new WorkDemand(0, ResourceType.COBBLESTONE, 0, 0, 0, 0, 0,
                Map.of(), Map.of(), 12).constructionMaterials();
        assertEquals(12, project.get(ResourceType.OAK_LOG), "a tora bruta ficou fora dos materiais da obra: " + project);

        assertTrue(waitsForWood(ResourceTally.empty(), Map.of(ResourceType.OAK_LOG, 256), project), "a obra espera 12 toras");
        assertEquals(com.villagecolony.core.task.model.TaskPriority.CONSTRUCTION_MATERIAL,
                tasks.ofColony(COLONY).iterator().next().priority(), "a madeira da obra ficou na vez da reserva");
    }

    private boolean waitsForWood(ResourceTally owned, Map<ResourceType, Integer> goal, Map<ResourceType, Integer> project) {
        ColonyCycle.run(COLONY, owned, goal, tasks, workers, worker -> true,
                com.villagecolony.core.coordination.ProductionHands.IGNORED, project);
        return com.villagecolony.core.worker.service.ProfessionDemand.of(COLONY).contains(ProfessionType.LUMBERJACK);
    }
}
