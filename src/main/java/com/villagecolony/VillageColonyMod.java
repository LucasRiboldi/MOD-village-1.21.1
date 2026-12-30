package com.villagecolony;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.colony.service.ColonyService;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.coordination.VillageGrowth;
import com.villagecolony.core.storage.service.StorageRegistry;
import com.villagecolony.core.construction.service.BuildingRegistry;
import com.villagecolony.core.construction.service.ConstructionService;
import com.villagecolony.core.construction.service.MineRegistry;
import com.villagecolony.core.task.service.TaskService;
import com.villagecolony.core.worker.service.WorkerService;
import com.villagecolony.fabric.work.ActivityTraceRegistry;
import com.villagecolony.fabric.command.VillageLogCommand;
import com.villagecolony.fabric.event.ServerLifecycleHandler;
import com.villagecolony.fabric.event.PlayerWorldChangeHandler;
import com.villagecolony.fabric.event.VillageDetectionHandler;
import com.villagecolony.fabric.event.VillagerLifecycleHandler;
import com.villagecolony.fabric.integration.SiteSignJanitor;
import com.villagecolony.fabric.work.VillageFluidIndex;
import com.villagecolony.fabric.integration.VillageChests;
import com.villagecolony.fabric.network.ProfessionPolicyNetworking;
import com.villagecolony.fabric.overlay.OverlaySync;
import com.villagecolony.fabric.overlay.OverlaySnapshotPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.UUID;

/**
 * Ponto de entrada do mod.
 *
 * <p>Responsabilidade: inicializar o mod e registrar eventos.
 *
 * <p>Esta classe nunca cria sistemas de colônia, controla aldeões ou
 * executa lógica de simulação. Ver docs/technical/Initial-Setup-Checklist.md §7.
 *
 * <p>O registro de cada evento vive em {@code fabric.event}. Aqui existe
 * apenas a chamada, para que adicionar um evento não signifique alterar
 * esta classe.
 */
public class VillageColonyMod implements ModInitializer {

    public static final String MOD_ID = "villagecolony";

    /**
     * Logger compartilhado do mod.
     *
     * <p>Nomeado com o mod id para que toda linha do log seja atribuída a
     * {@code (villagecolony)} e possa ser filtrada.
     */
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * Registro das colônias em memória.
     *
     * <p>Campo estático por decisão explícita da ADR-006 §5: quando um
     * ponto de acesso global é necessário, ele vive aqui e não vira uma
     * camada de managers.
     *
     * <p><b>Limite do MVP:</b> existe um único registro, preenchido a
     * partir do Overworld. Servidor com múltiplos mundos ou troca de save
     * sem reiniciar o processo não são cobertos — por isso o registro é
     * esvaziado ao parar o servidor.
     */
    public static final ColonyService COLONIES = new ColonyService();

    /**
     * Registro dos trabalhadores em memória.
     *
     * <p>Mesma justificativa de {@link #COLONIES}: ADR-006 §5 permite o
     * campo estático em vez de uma camada de managers.
     *
     * <p>Persistido junto com as colônias desde a TASK-012b: a profissão
     * atribuída é decisão do mod e não existe no mundo Vanilla, então
     * redescobrir os aldeões deixou de bastar.
     */
    public static final WorkerService WORKERS = new WorkerService();

    /**
     * Registro dos baús dos trabalhadores em memória.
     *
     * <p>Mesma justificativa de {@link #COLONIES}: ADR-006 §5 permite o
     * campo estático em vez de uma camada de managers.
     *
     * <p>Não é persistido. Ao contrário da profissão, a posição do baú
     * existe no mundo e é redescoberta pela varredura a cada sessão —
     * salvar seria manter uma segunda verdade que envelheceria assim que
     * o jogador quebrasse o baú.
     */
    public static final StorageRegistry STORAGES = new StorageRegistry();

    /**
     * Tarefas abertas da partida.
     *
     * <p>Mesma justificativa de {@link #COLONIES}: ADR-006 §5 permite o
     * campo estático em vez de uma camada de managers.
     *
     * <p>Vazio hoje, e não por engano: nada cria tarefas ainda. A geração
     * de demanda é o passo 4 do Simulation-Loop.md, que depende do loop
     * de simulação — não escrito. Ver §10 do Project-State.
     *
     * <p>Existe assim mesmo porque o caminho da morte do trabalhador já
     * passa por aqui, e ligá-lo agora custa três linhas. Deixar para
     * depois é como {@code WorkerService.remove} ficou sem chamador até
     * alguém notar que colônia nenhuma reabria vaga.
     *
     * <p>Não é persistido. Uma tarefa é intenção do momento; retomá-la
     * numa sessão em que o mundo mudou faria o aldeão ir cortar uma
     * árvore que o jogador já derrubou.
     */
    public static final TaskService TASKS = new TaskService();

    /**
     * As obras em andamento — Fase 10.
     *
     * <p>Uma por colônia de cada vez. O canteiro sai daqui quando a casa
     * fica pronta; o que fica é {@link #BUILDINGS}.
     *
     * <p>Não é persistido. Uma obra interrompida por fechar o mundo
     * volta a ser planejada na sessão seguinte, e a casa meio construída
     * do mundo é lote ocupado — o scanner recusa terreno com bloco em
     * cima. Persistir obra é trabalho da Fase 11 e não do MVP.
     */
    public static final ConstructionService CONSTRUCTIONS = new ConstructionService();

    /**
     * O que a colônia levantou — Fase 11.
     *
     * <p>Sobrevive à obra e responde "este bloco é da colônia?", que é o
     * que a proteção, a fusão de vilas e a escolha do próximo lote
     * precisam saber.
     *
     * <p>É persistido desde 2026-08-14, e era a dívida mais cara do
     * projeto até então: sem o save, a colônia reabria o mundo sem saber
     * que a casa é dela — a casa continuava de pé, porque quem guarda
     * blocos é o mundo, mas a proteção sumia.
     */
    public static final BuildingRegistry BUILDINGS = new BuildingRegistry();

    /**
     * A mina de cada colônia — Regra 29.
     *
     * <p>Uma por colônia, e persistida: a boca no fim da vila, o lado em
     * que a galeria segue e até onde a picareta chegou. Sem o save, a
     * sessão seguinte reprocurava uma boca que já tinha sido cavada e
     * revarria do primeiro degrau tudo o que já estava aberto.
     */
    public static final MineRegistry MINES = new MineRegistry();

    /**
     * O traço de atividade de cada colônia — decisão 7B, 2026-09-24.
     *
     * <p>Sem UUID de coordenada, sem texto livre: seis campos por
     * evento, no máximo 16.384 por colônia. Persistido junto do resto em
     * {@link com.villagecolony.data.save.ColonySavedData}.
     */
    public static final ActivityTraceRegistry ACTIVITY_TRACES = new ActivityTraceRegistry();

    // A vila cresce com o que a colônia constrói ou abre — ADR-003 Emenda 6,
    // decisão do autor de 2026-09-30. A rua avisa por RoadPaving.
    static {
        BUILDINGS.whenRegistered(building -> reportGrowth(
                building.colonyId(), VillageGrowth.byPiece(COLONIES, building), "a building"));
        CONSTRUCTIONS.whenOpened(project -> reportGrowth(
                project.colonyId(), VillageGrowth.byPiece(COLONIES, Building.of(project)), "a lot"));
    }

    /** Registra no log quando a vila cresceu. */
    public static void reportGrowth(UUID colonyId, Optional<VillageBounds> grown, String by) {
        grown.ifPresent(bounds -> {
            VillageFluidIndex.invalidate(colonyId);
            LOGGER.info(
                    "Colony {} grew to {} by {} — center now {}; fluid index invalidated",
                    colonyId,
                    bounds,
                    by,
                    COLONIES.find(colonyId).map(Colony::center).orElse(null));

            com.google.gson.JsonObject box = new com.google.gson.JsonObject();
            box.addProperty("box", bounds.toString());
            box.addProperty("by", by);
            com.villagecolony.fabric.work.VillageDiary.event(colonyId, "box_grew", box);
        });
    }

    @Override
    public void onInitialize() {
        com.villagecolony.fabric.integration.OldChunkReceipt.register();
        com.villagecolony.fabric.integration.HomeChestMoves.register();
        com.villagecolony.fabric.integration.HomeDisplays.register();
        com.villagecolony.fabric.content.ModContent.register();
        PayloadTypeRegistry.playS2C().register(OverlaySnapshotPayload.ID, OverlaySnapshotPayload.CODEC);
        OverlaySync.register();
        PayloadTypeRegistry.playS2C().register(com.villagecolony.fabric.overlay.RoadMapPayload.ID,
                com.villagecolony.fabric.overlay.RoadMapPayload.CODEC);
        com.villagecolony.fabric.overlay.RoadMapSync.register();
        ServerLifecycleHandler.register();
        com.villagecolony.fabric.work.ActionJournal.register();
        com.villagecolony.fabric.work.ReachMap.register();
        com.villagecolony.fabric.work.DesertGround.register();
        com.villagecolony.fabric.work.BuilderPaving.register();
        com.villagecolony.fabric.work.PathPaving.register();
        com.villagecolony.fabric.work.BenchPanel.register();
        com.villagecolony.fabric.work.BenchPassives.register();
        com.villagecolony.fabric.work.BenchUpkeep.register();
        com.villagecolony.fabric.work.ValueGoods.register();
        com.villagecolony.fabric.work.BoxBeds.register();
        com.villagecolony.fabric.work.VillageDiary.register();
        com.villagecolony.fabric.work.PenLog.register();
        com.villagecolony.fabric.work.VillageHelpers.register();
        com.villagecolony.fabric.world.ColonyDay.register(); // Regra 724
        com.villagecolony.fabric.integration.VillageWater.register(); // Regra 722
        com.villagecolony.fabric.work.GroundKeeper.register();
        com.villagecolony.fabric.work.HomeLeash.register();
        com.villagecolony.fabric.work.BuilderHome.register();
        com.villagecolony.fabric.work.TemporarySteps.register();
        com.villagecolony.fabric.work.ProfessionWatch.register();
        com.villagecolony.fabric.integration.BlockJournal.register();
        // O diário dos lotes testados (Regra 407).
        com.villagecolony.fabric.integration.LotJournal.register();
        com.villagecolony.fabric.integration.FreeZoneMap.register();
        com.villagecolony.fabric.integration.StructureLeaves.register();
        com.villagecolony.fabric.work.AnalyticsLog.register();
        com.villagecolony.fabric.work.FoodLog.register();
        com.villagecolony.fabric.work.IdleHelps.register();
        com.villagecolony.fabric.work.VillagerMoves.register();
        com.villagecolony.fabric.work.EveningGathering.register();
        com.villagecolony.fabric.work.TerrainReport.register();
        com.villagecolony.fabric.work.TerrainSnapshot.register();
        com.villagecolony.fabric.work.BlockLedger.register();
        com.villagecolony.fabric.work.KeepLedger.register();
        com.villagecolony.fabric.integration.ItemFlow.register();
        com.villagecolony.fabric.work.VillagerDay.register();
        com.villagecolony.fabric.integration.EditLedger.register();
        com.villagecolony.fabric.integration.WarmGround.register();
        com.villagecolony.fabric.work.IdleRoutine.register();
        com.villagecolony.fabric.work.LeafPassage.register();
        com.villagecolony.fabric.work.ClericHealing.register(); // Regra 499
        com.villagecolony.fabric.work.GolemMoves.register(); // Regra 500
        com.villagecolony.fabric.work.PenFoxes.register(); // Regra 679
        com.villagecolony.fabric.work.ChildBeds.register(); // Regra 696
        com.villagecolony.fabric.brain.WorkFocus.register(); // Regra 501
        com.villagecolony.fabric.work.PathSupport.register();
        com.villagecolony.fabric.work.RoadGraphRefresh.register();
        com.villagecolony.fabric.work.TerrainChronicle.register();
        com.villagecolony.fabric.integration.MineFluidGuard.register();
        PlayerWorldChangeHandler.register();
        VillageDetectionHandler.register();
        VillagerLifecycleHandler.register();
        VillageChests.register();
        SiteSignJanitor.register();
        VillageLogCommand.register();
        com.villagecolony.fabric.command.BlockCommand.register();
        // /vc lotes ligar|desligar: o sinalizador da escolha de lotes (Regra 408).
        com.villagecolony.fabric.command.LotCommand.register();
        com.villagecolony.fabric.work.MineGraphCommand.register();
        com.villagecolony.fabric.command.GraphsCommand.register();
        com.villagecolony.fabric.command.LegendCommand.register(); // Regra 463
        com.villagecolony.fabric.command.SnapshotCommand.register();
        com.villagecolony.fabric.command.BiomeCheck.register();
        com.villagecolony.fabric.command.MaeCommand.register();
        com.villagecolony.fabric.integration.MaeSites.register();
        ProfessionPolicyNetworking.register();
        com.villagecolony.fabric.work.VillageExpansionSurvey.register();

        LOGGER.info("[Village Colony] Mod initialized");
    }
}
