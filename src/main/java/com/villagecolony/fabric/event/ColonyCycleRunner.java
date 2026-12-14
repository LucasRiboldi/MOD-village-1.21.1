package com.villagecolony.fabric.event;

import com.villagecolony.fabric.integration.VillageFocus;
import com.villagecolony.core.coordination.PlanningBudget;
import com.villagecolony.fabric.integration.SweepDeadline;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.integration.FurnaceReach;
import com.villagecolony.core.coordination.StandingWork;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.IdleReason;
import com.villagecolony.core.colony.service.ColonyAbandonment;
import com.villagecolony.core.coordination.ColonyCycle;
import com.villagecolony.core.coordination.ColonyGoals;
import com.villagecolony.core.coordination.ReservationGate;
import com.villagecolony.core.coordination.WorkDemand;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.Worker;
import org.jspecify.annotations.Nullable;
import com.villagecolony.core.worker.service.HiringLog;
import com.villagecolony.core.worker.service.ProfessionAssigner;
import com.villagecolony.core.worker.service.VacancyEnforcer;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkRest;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.fabric.integration.ChestInventoryReader;
import com.villagecolony.fabric.integration.ColonyChestSurvey;
import com.villagecolony.fabric.integration.WarehouseHealthLog;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.RoadPaving;
import com.villagecolony.fabric.integration.SiteMarker;
import com.villagecolony.fabric.integration.VillageForest;
import com.villagecolony.fabric.integration.VillagerScanner;
import com.villagecolony.fabric.work.IdleLog;
import com.villagecolony.fabric.work.MinerWork;
import com.villagecolony.fabric.work.FarmerWork;
import com.villagecolony.fabric.work.ShepherdWork;
import com.villagecolony.fabric.work.SmelterWork;
import com.villagecolony.fabric.work.SurfaceGatheringWork;
import com.villagecolony.fabric.work.CraftsmanRequest;
import com.villagecolony.fabric.work.LumberjackWork;
import com.villagecolony.fabric.work.BuilderWork;
import com.villagecolony.fabric.work.BuildSiteGate;
import com.villagecolony.fabric.work.EmptySweeps;
import com.villagecolony.fabric.work.ConstructionSupplyDispatches;
import com.villagecolony.fabric.work.LevelingShift;
import com.villagecolony.fabric.work.StockExchange;
import com.villagecolony.fabric.work.ConstructionPlanner;
import com.villagecolony.fabric.work.CraftingWork;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.poi.PointOfInterestStorage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * O ciclo de cada colônia: quais rodam (só perto de um jogador), o que cada ofício faz nele e o relatório de mãos — separado de
 * {@link VillageDetectionHandler} em 2026-09-24, quando ele passou de 500
 * linhas. Os comentários vieram junto sem mudança.
 */
final class ColonyCycleRunner {

    private ColonyCycleRunner() {
    }

    /**
     * O assunto do ciclo inteiro no {@link IdleLog}.
     *
     * <p>Os outros assuntos são profissões — "lumberjacks", "building".
     * Este é a colônia toda, e é o único que significa <b>nada
     * aconteceu, ponto</b>.
     */
    static final String CYCLE_SUBJECT = "cycle";

    /** O último estoque que cada colônia mandou para o log. */
    static final Map<UUID, String> lastStock = new HashMap<>();

    /** O tempo de planejador deste ciclo, para ajustar a cota do próximo. */
    private static long plannerNanos;

    /** Se o planejador deste ciclo tem prazo de relógio (só em jogo). */
    private static boolean plannerDeadline;

    /**
     * O ciclo de simulação da ADR-002, uma vez por colônia ativa.
     *
     * <p>Roda por último de propósito: a colônia decide sobre o que a
     * detecção acabou de ver, e não sobre a fotografia do ciclo passado.
     *
     * <p>Só colônia ACTIVE. Uma colônia dormente tem os chunks
     * descarregados, e o estoque lido dela seria zero — a colônia
     * concluiria que falta tudo e encheria a fila de pedidos que ninguém
     * pode atender.
     */
    static void runColonyCycles(ServerWorld overworld, boolean onlyNearPlayers) {
        List<Colony> active = List.copyOf(VillageColonyMod.COLONIES.all()).stream()
                .filter(Colony::canWork)
                .toList();

        // <b>A vez de planejar é repartida</b> — 2026-09-15. O log do autor
        // mediu o ciclo em 98 ms contra os 50 do tique, com 72 ms de
        // planejador e 29 colônias planejando todas aqui dentro. A
        // varredura de lote já tinha teto por colônia — 1.024 colunas por
        // passagem —, e faltava o teto global: mil colunas vezes vinte e
        // nove cabem num tique só, e coube.
        //
        // Em jogo, o ciclo inteiro só roda na vila com jogador dentro da
        // caixa, ou que o teve há até 5 minutos — ADR-003 Emenda 6, decisão
        // do autor na noite de 30-09, que desfaz a da manhã (a obra aberta
        // continuava com o jogador longe). O
        // planejador tem prazo de relógio e a cota se ajusta pelo custo do
        // ciclo; ver PlanningBudget.
        Set<UUID> watched = VillageFocus.attended(overworld, active);
        List<UUID> eligible = onlyNearPlayers
                ? VillageFocus.planners(active, watched)
                : active.stream().map(Colony::id).toList();
        Set<UUID> planners = PlannerTurns.chooseFrom(eligible, watched);

        plannerNanos = 0;
        plannerDeadline = onlyNearPlayers;

        for (Colony colony : active) {
            // Vila sem jogador dentro há mais de 5 minutos não roda o ciclo:
            // não gasta processamento — decisão do autor, 2026-09-30.
            if (onlyNearPlayers && !watched.contains(colony.id())) {
                continue;
            }

            // Erro de uma colônia perde o ciclo dela, nunca o mundo do jogador.
            try {
                runCycleOf(overworld, colony, planners.contains(colony.id()));
            } catch (RuntimeException failure) {
                VillageColonyMod.LOGGER.error("Colony {} cycle failed — skipped", colony.id(), failure);
            }
        }

        if (onlyNearPlayers) {
            PlannerTurns.observeCost(plannerNanos / 1_000_000L);
        }

        // As tarefas encerradas saem do registro depois de todas as
        // colônias terem decidido. `purgeClosed` existia desde a Fase 7 e
        // nunca tinha sido chamado: tarefa é objeto em memória, e nada as
        // removia. Era a metade do E1 que a Regra 1 não resolve sozinha.
        VillageColonyMod.TASKS.purgeClosed();

        // E as obras terminadas, pelo mesmo motivo: canteiro é objeto em
        // memória, e sem alguém que o remova o registro só cresce. A casa
        // fica em BUILDINGS.
        VillageColonyMod.CONSTRUCTIONS.purgeFinished();
    }

    /**
     * Um ciclo de uma colônia.
     *
     * <p>Baú em chunk descarregado não entra na soma e não é carregado à
     * força. O ciclo continua com o limite inferior que observou; toda retirada
     * continua física e tenta os baús carregados em ordem de distância.
     */
    static void runCycleOf(ServerWorld overworld, Colony colony, boolean mayPlan) {
        long mark = System.nanoTime();

        com.villagecolony.fabric.work.LumberjackHomeFoundation.recoverGrove(overworld, colony);
        com.villagecolony.fabric.work.LumberjackGroveSapling.plantWeekly(overworld, colony);
        VillageForest.PopulationPlanting forest = VillageForest.plantForPopulation(
                overworld, colony, VillagerScanner.livingAdultPopulation(overworld, colony));
        if (forest == VillageForest.PopulationPlanting.PLANTED) {
            VillageColonyMod.LOGGER.info(
                    "Colony {} planted its forest tree for population {}",
                    colony.id(),
                    colony.forestPopulationMilestone());
        } else if (forest == VillageForest.PopulationPlanting.WAITING_FOR_SPACE) {
            VillageColonyMod.LOGGER.debug(
                    "Colony {} forest is waiting for a safe loaded site at population {}",
                    colony.id(),
                    colony.forestPopulationMilestone() + 10);
        }

        // A rua do jogador também faz a vila crescer — 2026-10-03, RoadSpill.
        RoadPaving.growByRoads(overworld, colony.id());
        // O corredor de 1 bloco até a obra (WorkPath, Regra 70) deu lugar à rede de caminhos de 3
        // (Regra 123): a construção pronta se liga pela porta, e quem assenta é o PathPaving.

        // A reunião mede a felicidade e decide os filhos — ADR-036 20.
        com.villagecolony.fabric.work.VillageMood.meet(overworld, colony);

        mark = CycleCost.since(CycleCost.Phase.POPULATION, mark);

        // <b>Uma lista, e os três consumidores dela</b> — P0.3, 2026-09-11.
        // A varredura e as duas medidas de espaço montavam cada uma a
        // própria lista, a partir do registro de trabalhadores, e por
        // isso nenhuma delas via o baú da boca da mina. Contar num
        // conjunto e consumir de outro é a discordância de 2026-09-10.
        List<ColonyPos> chests = ColonyChests.nearestFirst(
                overworld, colony.id(), colony.center());

        Set<ColonyPos> professionChests = VillageColonyMod.STORAGES.all().stream()
                .map(WorkerStorage::chestPosition)
                .collect(Collectors.toSet());
        ChestInventoryReader.ChestSurvey survey = ColonyChestSurvey.advance(
                overworld, colony.id(), chests, professionChests, ResourceGroup.WOOD, ResourceGroup.PLANKS);

        WarehouseHealthLog.observe(colony.id(), survey);

        if (survey.isPending()) {
            VillageColonyMod.LOGGER.debug("Colony {} continues with observed chest stock: {}", colony.id(), survey.coverage());
        }

        IdleLog.clear(colony.id(), CYCLE_SUBJECT);

        // O estoque a cada ciclo, e não só quando um baú novo entra —
        // 2026-09-04. A sessão daquele dia teve o último retrato às
        // 00:08 e mais trinta e cinco minutos de escuro, justamente
        // enquanto a obra parava por falta de material. A varredura já
        // está em mãos: sai de graça.
        VillagerRegistration.logResources(colony, survey);

        // A Regra 1: a meta é o que está guardado mais o que ainda cabe.
        // O espaço é medido aqui porque é aqui que os baús existem — o
        // Core não conhece baú, só recebe o número. Ver ColonyGoals.
        int room = survey.freeSpaceForGroup(ResourceGroup.WOOD);

        // E a Regra 5, a da Fase 9: metade do que os baús comportam em
        // tábua. Medida do mesmo jeito e pelo mesmo motivo.
        int plankRoom = survey.freeSpaceForGroup(ResourceGroup.PLANKS);

        // A pedra só cabe no baú de quem a cava. A meta diária é decidida
        // depois que a obra for conhecida, para nunca competir com material dela.
        int minerStoneRoom = ColonyChests.minersRoom(overworld, colony.id());

        // Até aqui é baú: uma só fotografia produz estoque e as duas
        // medidas de espaço, sem reler os mesmos inventários no ciclo.
        mark = CycleCost.since(CycleCost.Phase.CHESTS, mark);
        long plannerStart = mark;
        PlannerPhases phases = new PlannerPhases(); // VF-001 A

        // A obra é decidida antes de a colônia pensar: o que ela pede
        // entra na conta do mesmo ciclo, e não do seguinte. Planejar
        // depois faria a colônia passar um ciclo inteiro sem saber que
        // tem uma casa para levantar.
        // E a conta do trabalhador que o registro tem e o mundo não. Só
        // mede — ver PhantomWorkerLog e a auditoria de estado órfão.
        phases.run(PlannerPhases.Sub.PROBE, () -> PhantomWorkerLog.probe(overworld, colony.id()));

        // Colônia sem vila não planeja obra — 2026-09-02. O planejamento
        // carrega a varredura de lote e o crescimento de rua, e a
        // varredura tem teto de 1.024 colunas por passagem: cada colônia
        // abandonada com chunks carregados cobrava isso por ciclo sem ter
        // o que construir. A regra é do Core; aqui mora a aplicação.
        //
        // Só o planejamento. O resto do ciclo continua rodando para ela,
        // porque a marca de abandono oscila — é o E9 — e pular o ciclo
        // inteiro faria o trabalhador dela andar aos soluços.
        // <b>E a vez dela no rodízio</b> — 2026-09-15. A guarda de abandono
        // pergunta "esta colônia tem o que construir?"; esta pergunta "é a
        // vez dela?". São duas perguntas distintas e ambas dizem não à
        // mesma chamada. Ver PlannerTurns.
        if (mayPlan && ColonyAbandonment.plansConstruction(colony)) {
            long planning = System.nanoTime();

            if (plannerDeadline) {
                SweepDeadline.within(PlanningBudget.DEADLINE_MS,
                        () -> ConstructionPlanner.plan(overworld, colony));
            } else {
                ConstructionPlanner.plan(overworld, colony);
            }

            long planned = System.nanoTime() - planning;

            plannerNanos += planned;
            phases.add(PlannerPhases.Sub.PLAN, planned);
        }

        CycleDemand.Result demand = CycleDemand.of(overworld, colony, phases);
        WorkDemand work = demand.work();

        // Regra 421 (ADR-073): o mineiro nunca para; a meta de pedra pede o que cabe nos baús dele, com ou sem obra.
        // A obra só dá prioridade ao material que pede (Regra 40).
        int stoneRoom = minerStoneRoom;
        // E a placa da obra fica sabendo do estoque — 2026-09-15. O ciclo
        // acabou de ler os baús; a placa desenha uma vez por segundo e
        // reler ali multiplicaria por trinta o custo da fase `chests`.
        // Ver SiteMarker.remember.
        SiteMarker.remember(colony.id(), survey.resources().total());
        // A obra inteira: varredura de lote, crescimento de rua, paleta e
        // a conta do que a construção pede. É a fase que o plano suspeita
        // ser a cara, e agora ela responde por si.
        mark = CycleCost.since(CycleCost.Phase.PLANNER, mark);
        phases.lineIfDue(colony.id(), mark - plannerStart).ifPresent(VillageColonyMod.LOGGER::info);
        int assigned = ColonyCycle.run(
                colony.id(),
                survey.resources().total(),
                // O trabalho contínuo por cima das metas — decisão do autor,
                // 2026-09-26. Ver StandingWork e FurnaceReach.
                FurnaceReach.withoutUnreachable(overworld, colony.id(), StandingWork.widen(
                        ColonyGoals.of(
                                colony, survey.resources().total(), room, plankRoom, stoneRoom, work),
                        survey.resources().total(),
                        new StandingWork.Rooms(
                                ColonyChests.roomOf(overworld, colony.id(),
                                        ProfessionType.SHEPHERD, ResourceGroup.WOOL),
                                ColonyChests.roomOf(overworld, colony.id(),
                                        ProfessionType.FARMER, ResourceGroup.CROPS))),
                        work),
                VillageColonyMod.TASKS,
                VillageColonyMod.WORKERS,
                VillageColonyMod.STORAGES::hasStorage,
                (resource, type, hands) -> MissingHandsLog.report(colony.id(), resource, type, hands),
                work.constructionMaterials(),
                (worker, task) -> canReserveTask(overworld, colony.id(), worker, task),
                // Quem mora mais perto do lugar do ofício pega primeiro — item 3 de 27-10.
                com.villagecolony.fabric.work.TradeSites.nearFirst(overworld, colony),
                // Inclui o pedido aberto neste ciclo antes de ele ganhar dono (Regra 40, ADR-040).
                () -> ConstructionSupplyDispatches.prioritizeForCycle(overworld, colony));

        // Só depois do ciclo sabemos que a rota produziu tarefa aberta; uma rota apenas possível
        // não pode gastar o prazo nem materializar recurso cedo demais. Regra 40, ADR-040.
        StockExchange.pass(overworld, colony);
        ConstructionSupplyDispatches.renewForCycle(overworld, colony);

        // Areia sem natureza ao alcance: o pedreiro mói pedra (P2c).
        com.villagecolony.fabric.work.Crusher.askTheMason(overworld, colony);

        // Sem o `if (assigned > 0)` que estava aqui. A linha calava
        // exatamente quando havia algo a dizer: distribuição parada é
        // `assigned == 0`, e era então que a contagem de tarefas abertas
        // — a única prova de que a fila não está vazia — desaparecia do
        // log. Na sessão de 2026-08-15 ela sumiu às 11:21 e não voltou
        // mais, e foram trinta e dois minutos sem saber se a colônia
        // tinha tarefa parada ou tarefa nenhuma.
        //
        // É o mesmo remédio do E10 e do E2: número nenhum não é silêncio
        // barato, é a pergunta seguinte ficando sem resposta.
        VillageColonyMod.LOGGER.info(
                "Colony {} assigned {} tasks ({} open)",
                colony.id(),
                assigned,
                VillageColonyMod.TASKS.availableFor(colony.id()).size());

        // A linha entra na conta da distribuição, e não na das profissões:
        // o `availableFor` que ela chama é trabalho de fila.
        mark = CycleCost.since(CycleCost.Phase.ASSIGN, mark);

        // Depois da distribuição: quem recebeu tarefa neste ciclo já
        // começa a andar nele, em vez de esperar o próximo.
        com.villagecolony.fabric.brain.BrainHeartbeat.inspect(overworld, colony);
        runOngoingWork(overworld, colony);

        // <b>A peça que a obra espera e ninguém faz</b> — P1.1,
        // 2026-09-17. Vem antes do fabricante, para a tarefa aberta agora
        // já ser atendida neste ciclo — a mesma razão de todo este bloco
        // vir depois da distribuição.
        //
        // <b>E aqui, e não no planejador.</b> O ConstructionPlanner só
        // roda para as colônias da vez no rodízio — oito por ciclo desde
        // 2026-09-15 —, e uma obra parada esperando escada não pode
        // depender de sorteio para ser destravada. Ver
        // CraftsmanRequest.askTheCraftsmanFor.
        CraftsmanRequest.askForWhatTheWorkIsWaitingOn(overworld, colony);

        com.villagecolony.fabric.work.ItemStock.openOrders(overworld, colony); // um pouco de tudo (11-10)
        CraftingWork.run(overworld, colony);

        CycleCost.since(CycleCost.Phase.WORKERS, mark);
    }

    /** Trabalhos já reservados continuam mesmo enquanto uma fotografia termina de ser lida. */
    static void runOngoingWork(ServerWorld world, Colony colony) {
        // Fora do expediente solta só quem anda para um alvo do mod. Desempregado,
        // bebê e quem já vai para a cama seguem o Vanilla — ADR-037 V1.
        for (Worker worker : VillageColonyMod.WORKERS.ofColony(colony.id())) {
            if (worker.profession().isPresent()
                    && com.villagecolony.fabric.brain.WorkTargets.of(worker.villagerId()).isPresent()
                    && world.getEntity(worker.villagerId()) instanceof VillagerEntity villager
                    && !WorkHours.isWorkTime(world, villager)) {
                WorkRest.release(villager);
                com.villagecolony.fabric.brain.WorkTargets.clear(worker.villagerId());
            }
        }

        // Todo trabalhador do mod sem ofício Vanilla, em qualquer lugar do mundo, a cada ciclo (Regra 341).
        com.villagecolony.fabric.integration.VanillaProfessionGuard.sweep(world, colony.id());

        LumberjackWork.run(world, colony);
        MinerWork.run(world, colony);
        SmelterWork.run(world, colony);
        com.villagecolony.fabric.work.SmelterAdvance.smeltForIdleSmelters(world, colony);
        com.villagecolony.fabric.work.PublicChestPlacement.ensure(world, colony);
        com.villagecolony.fabric.integration.ProfessionChestOverflow.spread(world, colony);
        SurfaceGatheringWork.run(world, colony);
        ShepherdWork.run(world, colony);
        FarmerWork.run(world, colony);
        BuilderWork.run(world, colony);
    }

    /**
     * Responde, lendo o mundo, a trava que {@link ReservationGate} aponta para a
     * tarefa — ADR-035 §4.
     *
     * <p>Atenção: a trava da obra também <b>prepara</b> a fundação quando ela se
     * qualifica ({@code BuildSiteGate.admits}); não é só
     * consulta.
     */
    static boolean canReserveTask(ServerWorld world, UUID colonyId, Task task) {
        return canReserveTask(world, colonyId, null, task);
    }

    /**
     * A mesma trava, sabendo quem vai pegar: quem começa a obra é o construtor —
     * {@link com.villagecolony.fabric.work.HelperReach#mayStart}.
     */
    static boolean canReserveTask(ServerWorld world, UUID colonyId, @Nullable Worker worker, Task task) {
        if (worker != null && (!MinerWork.accessAllows(world, worker.villagerId(), task)
                || (world.getEntity(worker.villagerId()) instanceof VillagerEntity villager
                        && LevelingShift.isActive(world, villager)))) {
            return false;
        }

        return switch (ReservationGate.of(task.type())) {
            case NONE -> !com.villagecolony.fabric.integration.IronRest.blocks(colonyId, task, world.getTime());
            case EMPTY_SWEEP -> !EmptySweeps.isWaiting(colonyId, task.targetResource(), world.getTime())
                    && !crusherCovers(world, colonyId, task);
            case BUILD_SITE -> VillageColonyMod.CONSTRUCTIONS.openOf(colonyId)
                    .map(project -> (worker == null
                            || com.villagecolony.fabric.work.HelperReach.mayStart(world, worker, project))
                            && BuildSiteGate.admits(world, project))
                    .orElse(false);
            case SMELT_INPUT -> com.villagecolony.fabric.work.SmeltInput.inChests(
                    world, colonyId, task.targetResource());
            case WOOL_ON_A_SHEEP -> !EmptySweeps.isWaiting(colonyId, task.targetResource(), world.getTime())
                    && com.villagecolony.fabric.work.WoolGate.open(world, colonyId, task.targetResource());
        };
    }

    /** Areia da natureza fica parada enquanto o britador dá conta — regra do autor, 2026-10-11. */
    private static boolean crusherCovers(ServerWorld world, UUID colonyId, Task task) {
        return task.type() == TaskType.COLLECT_SURFACE_RESOURCE && task.targetResource() == ResourceType.SAND
                && VillageColonyMod.COLONIES.find(colonyId)
                        .map(colony -> com.villagecolony.fabric.work.Crusher.covers(world, colony))
                        .orElse(false);
    }
}
