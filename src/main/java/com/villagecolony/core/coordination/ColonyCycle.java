package com.villagecolony.core.coordination;

import org.jspecify.annotations.Nullable;

import com.villagecolony.core.resource.model.ResourceTally;
import com.villagecolony.core.resource.service.ResourceDemand;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.task.service.TaskService;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.Profession;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.core.worker.service.ProfessionDemand;
import com.villagecolony.core.worker.service.ProfessionRegistry;
import com.villagecolony.core.worker.service.WorkerService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * O ciclo em que a colônia pensa — TASK-020 e ADR-002.
 *
 * <p>Três passos, nesta ordem:
 *
 * <ol>
 *   <li>comparar o que a colônia tem com o que ela quer;
 *   <li>pedir o que falta, e retirar o pedido que perdeu o motivo;
 *   <li>entregar os pedidos a quem sabe atendê-los.
 * </ol>
 *
 * <p>Existe porque {@code ColonyResources} sabia responder "o que
 * tenho" e {@code ResourceDemand} sabia responder "o que falta" sem que
 * houvesse onde perguntar. O loop da ADR-002 nunca tinha sido escrito, e
 * pendurar a pergunta na detecção faria a colônia pensar só quando
 * alguém passasse perto.
 *
 * <p>Não guarda estado nem conta ticks: recebe a fotografia do momento e
 * age sobre ela. Quem chama decide a cadência — hoje o ciclo longo de
 * {@code VillageDetector.CYCLE_TICKS}, e é ele que sabe quais colônias
 * estão ACTIVE.
 */
public final class ColonyCycle {

    /** O peso que a falta de comida soma ao fazendeiro na lista de contratação: passa qualquer falta de obra (Regra 233). */
    static final int FOOD_FIRST = 1_000_000;

    /** Pedregulho guardado a partir do qual o mineiro sobra: 8 pilhas, abaixo do teto da vila (Regras 233 e 432). */
    static final int STONE_SURPLUS = 512;

    private ColonyCycle() {
    }

    /**
     * Roda um ciclo de uma colônia.
     *
     * @param owned o que a colônia tem, tipicamente o total de
     *     {@code ColonyResources}. Contagem parcial produz pedido a
     *     mais — ver {@code ChestInventoryReader.ChestSurvey}
     * @param goal quanto ela quer ter de cada recurso
     * @return quantas tarefas foram reservadas por trabalhadores agora
     */
    public static int run(
            UUID colonyId,
            ResourceTally owned,
            Map<ResourceType, Integer> goal,
            TaskService tasks,
            WorkerService workers) {

        return run(colonyId, owned, goal, tasks, workers, worker -> true);
    }

    /**
     * O mesmo, sabendo quem tem baú.
     *
     * <p>Quem chama em jogo é o ciclo da camada Fabric, que conhece o
     * registro de baús. Sem essa consulta a distribuição entrega tarefa
     * de colher e de fabricar a trabalhador sem baú, que a devolve no
     * primeiro tick — ver {@link TaskType#needsOwnStorage()}.
     *
     * @param hasStorage responde se um trabalhador tem baú próprio
     */
    public static int run(
            UUID colonyId,
            ResourceTally owned,
            Map<ResourceType, Integer> goal,
            TaskService tasks,
            WorkerService workers,
            Predicate<UUID> hasStorage) {

        return run(colonyId, owned, goal, tasks, workers, hasStorage, ProductionHands.IGNORED);
    }

    /**
     * O mesmo, dizendo quantas mãos há para cada material que falta.
     *
     * <p><b>Quebra o silêncio de {@link #requestMissing}</b> — 2026-09-09.
     * Material que nenhuma profissão da colônia sabe fazer era pulado sem
     * uma linha, e o que se via em jogo era {@code assigned 0 tasks
     * (0 open)} sem causa. Ver {@link ProductionHands}.
     *
     * @param hands recebe cada material que falta com o número de
     *     trabalhadores capazes — zero quer dizer pedido não aberto
     */
    public static int run(
            UUID colonyId,
            ResourceTally owned,
            Map<ResourceType, Integer> goal,
            TaskService tasks,
            WorkerService workers,
            Predicate<UUID> hasStorage,
            ProductionHands hands) {

        return run(colonyId, owned, goal, tasks, workers, hasStorage, hands, Map.of());
    }

    /** O mesmo ciclo, marcando quais faltas pertencem à obra aberta. */
    public static int run(
            UUID colonyId,
            ResourceTally owned,
            Map<ResourceType, Integer> goal,
            TaskService tasks,
            WorkerService workers,
            Predicate<UUID> hasStorage,
            ProductionHands hands,
            Map<ResourceType, Integer> constructionMaterials) {

        return run(
                colonyId, owned, goal, tasks, workers, hasStorage, hands, constructionMaterials,
                (worker, task) -> true);
    }

    /** O mesmo ciclo, com uma pré-condição física fornecida pela camada chamadora. */
    public static int run(
            UUID colonyId,
            ResourceTally owned,
            Map<ResourceType, Integer> goal,
            TaskService tasks,
            WorkerService workers,
            Predicate<UUID> hasStorage,
            ProductionHands hands,
            Map<ResourceType, Integer> constructionMaterials,
            BiPredicate<Worker, Task> canReserveTask) {

        return run(colonyId, owned, goal, tasks, workers, hasStorage, hands, constructionMaterials, canReserveTask,
                null);
    }

    /**
     * O mesmo, entregando a tarefa primeiro a quem mora mais perto do lugar do ofício — item 3 das escolhas
     * do autor (27-10). A ordem vem do lado do jogo, que sabe onde fica a cama e o lugar de cada ofício.
     */
    public static int run(
            UUID colonyId,
            ResourceTally owned,
            Map<ResourceType, Integer> goal,
            TaskService tasks,
            WorkerService workers,
            Predicate<UUID> hasStorage,
            ProductionHands hands,
            Map<ResourceType, Integer> constructionMaterials,
            BiPredicate<Worker, Task> canReserveTask,
            java.util.@Nullable Comparator<Worker> nearFirst) {

        return run(colonyId, owned, goal, tasks, workers, hasStorage, hands, constructionMaterials,
                canReserveTask, nearFirst, () -> { });
    }

    /** Deixa a camada do jogo priorizar rotas físicas entre a abertura e a reserva dos pedidos (Regra 40). */
    public static int run(
            UUID colonyId,
            ResourceTally owned,
            Map<ResourceType, Integer> goal,
            TaskService tasks,
            WorkerService workers,
            Predicate<UUID> hasStorage,
            ProductionHands hands,
            Map<ResourceType, Integer> constructionMaterials,
            BiPredicate<Worker, Task> canReserveTask,
            java.util.@Nullable Comparator<Worker> nearFirst,
            Runnable prioritizeRequests) {

        Objects.requireNonNull(hands, "hands");
        Objects.requireNonNull(constructionMaterials, "constructionMaterials");
        Objects.requireNonNull(colonyId, "colonyId");
        Objects.requireNonNull(owned, "owned");
        Objects.requireNonNull(goal, "goal");
        Objects.requireNonNull(tasks, "tasks");
        Objects.requireNonNull(workers, "workers");
        Objects.requireNonNull(hasStorage, "hasStorage");
        Objects.requireNonNull(canReserveTask, "canReserveTask");

        // O teto geral do estoque: 64 fabricados, 256 crus, ou o que a obra pede.
        Map<ResourceType, Integer> missing =
                ResourceDemand.deficit(StockCeiling.cap(goal, constructionMaterials), owned);

        // Para quem concluir um pedido antes do próximo ciclo (F-2), com a meta que a oficina confere no baú (Regra 706).
        Map<ResourceType, Integer> goals = new EnumMap<>(ResourceType.class);

        missing.forEach((resource, amount) -> goals.put(resource, owned.amountOf(resource) + amount));
        LastShortage.measured(colonyId, goals);

        cancelSatisfied(colonyId, missing, tasks);
        requestMissing(colonyId, owned, missing, constructionMaterials, tasks, workers, hands);
        prioritizeRequests.run();

        return WorkAssignment.assign(colonyId, workers, tasks, hasStorage, canReserveTask, nearFirst);
    }

    /**
     * Retira da fila o pedido que perdeu o motivo.
     *
     * <p>O jogador enche o baú e a falta acaba; deixar o pedido mandaria
     * um lenhador buscar madeira que a colônia já tem.
     *
     * <p>Só cancela tarefa ainda disponível. Quem já começou termina: um
     * trabalhador a meio caminho da árvore não é interrompido porque a
     * contagem mudou, e a contagem muda o tempo todo.
     */
    private static void cancelSatisfied(
            UUID colonyId, Map<ResourceType, Integer> missing, TaskService tasks) {

        for (Task task : tasks.availableFor(colonyId)) {
            if (!task.type().isResourceRequest()) {
                // A tarefa de obra não é pedido de recurso, e o recurso
                // dela é nominal. Cancelá-la aqui tiraria da fila uma
                // casa por conta do estoque de tábua ter subido — ver
                // TaskType.isResourceRequest.
                continue;
            }

            if (isWorkPieceRequest(task)) {
                // O pedido de peça de obra ao artesão leva alvo nominal, e não
                // é o estoque daquele alvo que o satisfaz — ADR-036 item 8.
                continue;
            }

            if (!missing.containsKey(task.targetResource())) {
                task.cancel();
            }
        }
    }

    /**
     * Pedido de fabricação cujo alvo não é fabricado só pode ser o pedido
     * nominal de peça de obra ({@code CraftsmanRequest}): quem acha a peça é
     * o artesão lendo a própria obra.
     */
    public static boolean isWorkPieceRequest(Task task) {
        boolean crafting = CraftFamily.isCrafting(task.type());

        return crafting && typeFor(task.targetResource()) != task.type();
    }

    /**
     * Pede o que falta, um pedido por mão que a colônia tem.
     *
     * <p>Um por trabalhador capaz, e não um só por recurso. Uma tarefa
     * tem um executor — Simulation-Loop.md §"Uma tarefa possui apenas um
     * executor" —, então uma colônia com cinco lenhadores e um pedido de
     * madeira põe quatro deles a olhar o quinto trabalhar. Enquanto a
     * tarefa durava uma árvore isso quase não aparecia, porque ela girava
     * entre os aldeões a cada ciclo; com a Regra 1, que a faz durar até o
     * baú encher, um lenhador só trabalharia por muito tempo.
     *
     * <p>O teto é o número de trabalhadores capazes, e não o de ociosos.
     * Quem já está executando segura uma das tarefas abertas e por isso
     * já está contado; olhar só os ociosos abriria uma tarefa nova a cada
     * ciclo para quem já está trabalhando, que é o E1 de volta por outra
     * porta.
     *
     * <p>E não é um por ciclo: uma colônia com falta permanente
     * acumularia uma tarefa por ciclo até a fila crescer sem limite.
     *
     * <p>A quantidade é a falta repartida entre os pedidos abertos, com
     * teto para cima. A sobra é menor que uma mão de trabalho, e faltar
     * uma unidade é pior: em 2026-10-09 a argila da obra precisava de 4
     * bolas, três fundidores abriram pedidos de 1 por arredondamento para
     * baixo, e o fallback encheu só um quarto da receita.
     *
     * <p>O pedido que alguém já pegou não é reescrito quando a falta cresce. O de pedra que ainda está na fila é trocado
     * por um do tamanho certo ({@link OrderYield#dropOutgrown}, Regra 821).
     */
    private static void requestMissing(
            UUID colonyId,
            ResourceTally owned,
            Map<ResourceType, Integer> missing,
            Map<ResourceType, Integer> constructionMaterials,
            TaskService tasks,
            WorkerService workers,
            ProductionHands report) {

        TaskLoopGuard.reviewStock(colonyId, owned);

        // A falta da obra, por profissão — 2026-09-30. É o que a
        // contratação olha antes da lista fixa: ver ProfessionDemand.
        Map<ProfessionType, Integer> demand = new EnumMap<>(ProfessionType.class);

        for (Map.Entry<ResourceType, Integer> entry : missing.entrySet()) {
            ResourceType resource = entry.getKey();
            TaskType type = typeFor(resource);

            int hands = WorkAssignment.countCapableOf(colonyId, type.required(), workers);
            int deficit = buildDeficit(resource, constructionMaterials, owned);

            // Fundir sem o cru em baú nenhum não pede mão nova (regra do autor,
            // 2026-10-11): no playtest da 0.3.25 a colônia contratou um terceiro
            // fundidor para fazer vidro sem areia. Quem traz o cru é outro pedido.
            boolean noRaw = resource.production() == com.villagecolony.core.type.Production.SMELTED
                    && StockRules.rawOf(resource).map(raw -> owned.amountOf(raw) == 0).orElse(false);

            if (deficit > 0 && !noRaw) {
                for (Profession profession : ProfessionRegistry.withCapability(type.required())) {
                    demand.merge(profession.type(), deficit, Integer::sum);
                }
            }

            // Antes de decidir, e nos dois casos: quem escuta precisa do
            // número para saber quando calar e quando voltar a falar —
            // ver ProductionHands.
            report.counted(resource, type, hands);

            if (hands == 0) {
                // Ninguém sabe fazer. Abrir a tarefa mesmo assim a
                // deixaria na fila para sempre, sem executor possível.
                //
                // Pular continua certo; o que era errado é pular calado,
                // e quem fala agora é o relatório acima — 2026-09-09.
                continue;
            }

            int share = OrderSize.of(resource, Math.max(1, (entry.getValue() + hands - 1) / hands));
            int constructionHands = Math.min(hands, (deficit + share - 1) / share);
            OrderYield.dropOutgrown(colonyId, resource, share, tasks);
            int open = countOpenRequestsFor(colonyId, resource, tasks);

            prioritizeOpenRequests(colonyId, resource, constructionHands, tasks);

            for (int i = open; i < hands; i++) {
                TaskPriority priority = i < constructionHands
                        ? TaskPriority.CONSTRUCTION_MATERIAL
                        : TaskPriority.PRODUCTION;
                tasks.create(colonyId, type, priority, resource, share);
            }

            if (resource == ResourceType.SANDSTONE) {
                OrderYield.ironToSandstone(colonyId, constructionHands, tasks);
            }
        }

        // Comida em falta põe o fazendeiro na frente da contratação: é ela que segura os nascimentos (Regra 233).
        if (missing.entrySet().stream().anyMatch(entry -> entry.getValue() > 0
                && entry.getKey().production() == com.villagecolony.core.type.Production.FARMED)) {
            demand.merge(ProfessionType.FARMER, FOOD_FIRST, Integer::sum);
        }

        List<ProfessionType> urgentFirst = new ArrayList<>(demand.keySet());
        urgentFirst.sort(Comparator.comparing(demand::get, Comparator.reverseOrder()));
        ProfessionDemand.set(colonyId, urgentFirst);

        // Pedra acima do teto: o mineiro sobra e não ganha vaga nova (Regra 233).
        ProfessionDemand.setSurplus(colonyId, owned.amountOf(ResourceType.COBBLESTONE) >= STONE_SURPLUS
                ? List.of(ProfessionType.MINER) : List.of());
    }

    /** Quanto deste recurso a obra espera; a tora conta também pelas tábuas que faltam a ela (Regra 695). */
    private static int buildDeficit(
            ResourceType resource, Map<ResourceType, Integer> constructionMaterials, ResourceTally owned) {
        int needed = constructionMaterials.getOrDefault(resource, 0);

        // Com a obra à espera de arenito, o ferro dela vem depois: os dois são do Mineiro (Regra 783).
        if (resource == ResourceType.RAW_IRON && buildDeficit(ResourceType.SANDSTONE, constructionMaterials, owned) > 0) {
            return 0;
        }

        if (resource == ResourceType.OAK_LOG) {
            int planks = constructionMaterials.getOrDefault(ResourceType.OAK_PLANKS, 0) - owned.amountOf(ResourceType.OAK_PLANKS);
            needed += Math.ceilDiv(Math.max(0, planks), StockRules.PLANKS_PER_LOG);
        }

        return Math.max(0, needed - owned.amountOf(resource));
    }

    private static void prioritizeOpenRequests(
            UUID colonyId, ResourceType resource, int constructionHands, TaskService tasks) {
        int slot = 0;
        for (Task task : tasks.ofColony(colonyId)) {
            if (task.type().isResourceRequest()
                    && task.targetResource() == resource
                    && task.state() != TaskState.CANCELLED
                    && task.state() != TaskState.COMPLETED) {
                if (slot < constructionHands) {
                    task.reprioritize(TaskPriority.CONSTRUCTION_MATERIAL);
                } else {
                    task.reprioritize(TaskPriority.PRODUCTION);
                }
                slot++;
            }
        }
    }

    /** Quantos pedidos deste recurso ainda estão de pé. */
    private static int countOpenRequestsFor(
            UUID colonyId, ResourceType resource, TaskService tasks) {

        int open = 0;

        for (Task task : tasks.ofColony(colonyId)) {
            if (!task.type().isResourceRequest()) {
                // Idem: a de obra não é pedido, e contá-la aqui faria a
                // colônia deixar de fabricar a tábua que a obra consome.
                continue;
            }

            if (resource == ResourceType.SANDSTONE && task.type() != typeFor(resource)) {
                // O pedido de arenito ao Pedreiro é outra rota, e não ocupa o lugar do Mineiro (Regra 783).
                continue;
            }

            if (task.targetResource() == resource && task.state() != TaskState.CANCELLED
                    && task.state() != TaskState.COMPLETED) {

                open++;
            }
        }

        return open;
    }

    /**
     * Quem produz cada recurso.
     *
     * <p>É a cadeia produtiva de Resource-System.md: o que se tira do
     * mundo é coletado, o que se faz a partir de outro é fabricado, e o
     * que uma obra consome é erguido.
     *
     * <p><b>Visível ao pacote desde 2026-09-09, e por um motivo:</b> esta
     * é a resposta do projeto à pergunta <i>"qual profissão é responsável
     * por este material?"</i>, e ela não tinha guarda. O elo seguinte —
     * {@code TaskType} → {@code Capability} → profissão registrada — pode
     * ficar aberto sem que nada acuse: {@link #requestMissing} faz
     * {@code continue} <b>calado</b> quando ninguém sabe fazer, e o
     * sintoma em jogo é a linha {@code assigned 0 tasks (0 open)} sem
     * causa aparente, que já custou sessão a este projeto.
     *
     * <p>Quem a guarda é {@code ProfessionResponsibilityTest}, e ele a
     * chama <b>daqui</b> de propósito: reimplementar o switch no teste
     * validaria a cópia e não a regra, que é a armadilha de 2026-09-05.
     */
    static TaskType typeFor(ResourceType resource) {
        // Pela produção declarada, e não por uma lista de nomes —
        // 2026-08-22, ADR-009.
        //
        // Havia aqui uma exceção nominal: `if (resource == GLASS ||
        // resource == IRON_INGOT) return SMELT_MATERIAL`. Ela funcionava
        // e pedia mais um nome a cada material novo — o arenito liso
        // seria o terceiro. A regra de ouro da ADR diz que uma solução
        // dessa forma deve ser questionada, e a resposta é esta: quem
        // sabe de onde o recurso vem é o próprio recurso.
        return switch (resource.production()) {
            case HARVESTED -> TaskType.COLLECT_WOOD;
            case FARMED -> TaskType.COLLECT_FOOD;
            case MINED -> TaskType.COLLECT_STONE;
            case SURFACE_GATHERED -> TaskType.COLLECT_SURFACE_RESOURCE;
            case SOIL_GATHERED -> TaskType.COLLECT_SOIL;
            case SHEARED -> TaskType.COLLECT_WOOL;
            case CRAFTED_WOOD -> TaskType.CRAFT_WOOD_MATERIAL;
            case CRAFTED_STONE -> TaskType.CRAFT_STONE_MATERIAL;
            case SMELTED -> TaskType.SMELT_MATERIAL;
            case CRAFTED_METAL -> TaskType.CRAFT_METAL_MATERIAL;
        };
    }
}
