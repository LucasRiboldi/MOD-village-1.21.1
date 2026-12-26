package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.VillageFocus;
import com.villagecolony.fabric.integration.BlockBreakTime;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.fabric.integration.TreeScanner;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O lenhador trabalhando — TASK-024, TASK-025 e as duas regras de
 * 2026-08-08.
 *
 * <p>Regra 1: ele colhe até os baús da colônia encherem. A tarefa não
 * termina numa árvore; termina quando não cabe mais madeira. Enquanto
 * couber, ele derruba uma árvore atrás da outra dentro da mesma tarefa.
 *
 * <p>Regra 2: ele quebra um bloco de cada vez, no tempo que um jogador
 * com machado de ferro levaria. A árvore que caía dentro de um tick agora
 * leva o que tem de levar — dez ticks por tronco, e o que a fórmula do
 * jogo disser por folha. Ver {@link BlockBreakTime}.
 *
 * <p>São as duas faces da mesma mudança: quanto colher, e em quanto
 * tempo. Juntas elas tiram o lenhador do regime de "uma árvore inteira
 * por ciclo, para sempre" e o põem em trabalho contínuo com um teto real.
 *
 * <p><b>Dois relógios.</b> {@link #run} roda no ciclo longo da colônia e
 * só faz o despacho: abrir trabalho para tarefa nova, fechar o de tarefa
 * encerrada. {@link #tick} roda a cada tick do servidor e é onde o
 * trabalho acontece. Separar os dois é o que mantém o custo por tick
 * pequeno — o tick avança um contador e, quando ele estoura, quebra um
 * bloco; a varredura por árvore, que é a parte cara, tem orçamento
 * próprio e nunca acontece duas vezes no mesmo tick.
 *
 * <p>As demais regras decididas em 2026-08-08 continuam valendo:
 * qualquer árvore da tabela de {@code TreeSpecies}, tronco e copa, muda
 * da própria espécie na base, nada cai no chão, e árvore que não caiba
 * no baú fica de pé.
 *
 * <p><b>O que saiu daqui em 2026-08-20</b>, quando este arquivo tinha
 * mil e duzentas linhas contra o teto de quinhentas. Eram cinco
 * perguntas independentes morando juntas:
 *
 * <pre>
 * {@link TreeChoice}         qual árvore agora, e quando desistir dela
 * {@link TreeFelling}        derrubar o bloco e guardar o que ele deu
 * {@link TreeMarks}          o que sai da escolha, e por quanto tempo
 * {@link TreeClaims}         as árvores que já têm dono
 * {@link LumberjackReport}   a linha que o lenhador deixa no log
 * </pre>
 *
 * <p>O que ficou é o laço: despachar por ciclo, andar por tique, decidir
 * a cada passo. {@code Job} fica aqui porque é o estado que o laço
 * carrega — os outros cinco o leem, e por isso ele é do pacote.
 */
public final class LumberjackWork {

    static {
        ServerMemory.register(LumberjackWork.class, LumberjackWork::clearAll);
    }

    /** Até onde o lenhador procura árvore, a partir do centro. */
    public static final int SEARCH_RADIUS = 64;

    /**
     * O raio em vigor. É {@link #SEARCH_RADIUS}, menos nos testes — o mesmo
     * trato do {@code MineDigging.shortenMineDistanceTo}: a bateria acumula
     * árvores no mundo, e um cenário "sem árvore ao alcance" precisa de um
     * alcance em que ele seja verdade. Só a bateria mexe, sempre devolvendo.
     */
    static int searchRadius = SEARCH_RADIUS;

    /** Encurta a busca. Só os testes precisam disso. */
    public static void shortenSearchRadiusTo(int blocks) {
        if (blocks <= 0) {
            throw new IllegalArgumentException("search radius must be positive: " + blocks);
        }

        searchRadius = blocks;
    }

    /** Devolve a busca ao raio de jogo. */
    public static void restoreSearchRadius() {
        searchRadius = SEARCH_RADIUS;
    }

    /**
     * Até que distância da base se procura um lugar de pé para ele parar e cortar. Cortar mesmo exige encostar no
     * tronco ({@link TreeChoice#touches}, Regra 277).
     */
    static final int REACH = 4;

    /**
     * Quantas buscas por árvore cabem num tique, no servidor inteiro: {@code TreeScanner} olha até mil colunas, e é o
     * mais caro deste arquivo. Quem gastou a busca vai para o fim da fila (Regra 596).
     */
    private static final int SEARCHES_PER_TICK = 1;

    /**
     * O trabalho em curso de cada lenhador, na ordem da vez de buscar árvore (Regra 596). Em memória, como a própria
     * tarefa: ao reiniciar o servidor a colônia reabre o trabalho.
     */
    static final Map<UUID, Job> JOBS = new LinkedHashMap<>();

    /** Como esta profissão aparece na linha de {@link IdleLog}. */
    static final String SUBJECT = "lumberjack";

    private LumberjackWork() {
    }

    /** Uma árvore em curso, e onde ela está. */
    static final class Job {

        final Task task;

        /**
         * De onde parte a busca por árvore.
         *
         * <p>Guardado no despacho, quando a colônia está em mãos. O tick
         * não consulta o registro de colônias: ele roda sessenta vezes
         * por segundo, e o centro não muda entre um ciclo e outro.
         */
        final BlockPos center;

        /** A árvore de agora. Nulo entre uma árvore e a próxima. */
        TreeHarvester.Plan plan;

        /** Qual bloco do plano está sendo quebrado. */
        int index;

        /** Ticks já gastos neste bloco. */
        int progress;

        /** Ticks que este bloco pede. Zero enquanto não foi perguntado. */
        int required;

        /** Quantos troncos esta tarefa já rendeu, para a linha de log. */
        int collected;

        /** Tiques de expediente desde o último bloco caído ou árvore nova — {@link TreeChoice#STALL_LIMIT}. */
        int stalled;

        /** O mais perto que chegou da árvore, e há quantos tiques não chega mais — {@link TreeChoice#NO_CLOSER}. */
        double closest = Double.MAX_VALUE;

        int noCloser;

        /**
         * Se ele saiu do lugar, e há quanto tempo não sai — 2026-09-03.
         *
         * <p>O guarda acima conta tique de expediente <b>indo até o
         * alvo</b> e nunca pergunta se o aldeão andou. Ver {@link WorkStall}.
         */
        final WorkStall stall = new WorkStall();
        final TreeSearchRest rest = new TreeSearchRest(); // Regra 742

        /** O desvio em curso, e quantos esta árvore já teve — P7b. Ver {@link LumberjackDetours}. */
        DetourWalker detour;

        int detours;

        BlockPos detourTree;
        BlockPos alternateStand;
        boolean triedAlternateStand;
        boolean fromAfar; // corta de onde está (Regra 622)

        Job(Task task, BlockPos center) {
            this.task = task;
            this.center = center;
        }

        boolean isBetweenTrees() {
            return plan == null || index >= plan.blocks().size();
        }

        BlockPos currentBlock() {
            return plan.blocks().get(index);
        }
    }

    /**
     * Despacho, uma vez por ciclo da colônia.
     *
     * <p>Abre trabalho para toda tarefa de madeira já reservada que
     * ainda não tenha, e fecha o de tarefa encerrada. Não derruba nada:
     * quem derruba é {@link #tick}.
     *
     * @return quantos lenhadores desta colônia estão com trabalho aberto
     */
    public static int run(ServerWorld world, Colony colony) {
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        int open = 0;

        TreeOrders.dispatch(world, colony);

        for (Task task : VillageColonyMod.TASKS.ofColony(colony.id())) {
            if (!isWoodTask(task) || !isOngoing(task)) {
                continue;
            }

            Optional<UUID> executor = task.executor();

            if (executor.isEmpty()) {
                continue;
            }

            JOBS.computeIfAbsent(executor.get(), worker -> new Job(task, center));

            open++;
        }

        dropClosedJobs(world);

        if (open == 0) {
            // Sem árvore a cortar, o lenhador recompõe o viveiro da borda.
            if (LumberjackNursery.hasLumberjack(colony.id())) {
                LumberjackNursery.plantBatchIfItIsTime(world, colony.id(), center);
            }
            LumberjackReport.reportIdle(colony);
        } else {
            VillageGrove.tend(world, colony.id());
            IdleLog.clear(colony.id(), SUBJECT);
        }

        // Lenhador sem tarefa planta muda em volta da vila (OutskirtsPlanting).
        OutskirtsPlanting.plantForIdleLumberjacks(world, colony);

        LumberjackReport.report(world, colony);
        LumberjackReport.reportDemand(world, colony);

        return open;
    }

    /**
     * Um passo de trabalho, a cada tick do servidor.
     *
     * <p>Cada lenhador avança o contador do bloco que está quebrando, e
     * quebra quando o contador estoura. Quem ainda está longe da árvore
     * apenas anda — o destino já foi escrito, e a task do Brain conduz.
     */
    public static void tick(ServerWorld world) {
        if (JOBS.isEmpty()) {
            return;
        }

        int searches = SEARCHES_PER_TICK;
        UUID searched = null;

        for (Iterator<Map.Entry<UUID, Job>> entries = JOBS.entrySet().iterator();
                entries.hasNext(); ) {

            Map.Entry<UUID, Job> entry = entries.next();
            UUID workerId = entry.getKey();
            Job job = entry.getValue();

            if (!VillageFocus.isWorking(world, job.task.colonyId())) {
                continue;
            }

            if (!isOngoing(job.task)) {
                TreeFelling.closePlan(world, workerId, job);
                entries.remove();

                // O destino morre com a tarefa — ver WorkTargets.clear.
                WorkTargets.clear(workerId);

                continue;
            }

            Outcome outcome = step(world, workerId, job, searches > 0);

            if (outcome == Outcome.SEARCHED) {
                searches--;
                searched = workerId;
            }

            if (outcome == Outcome.DONE) {
                TreeFelling.closePlan(world, workerId, job);
                entries.remove();
            }
        }

        // Quem buscou e não achou cede a vez: sem isto ele gasta a busca de todo tique (Regra 596).
        Job waiting = searched == null ? null : JOBS.remove(searched);

        if (waiting != null) {
            JOBS.put(searched, waiting);
        }
    }

    /** O que um passo consumiu, para o tick saber o que fazer com ele. */
    enum Outcome {

        /** Nada de especial: andou, quebrou, ou esperou. */
        WORKED,

        /** Gastou a busca por árvore deste tick. */
        SEARCHED,

        /** O trabalho acabou e o registro pode esquecê-lo. */
        DONE
    }

    /**
     * Leva um lenhador um tick adiante.
     *
     * <p>Cada saída sem trabalho tem motivo próprio e nenhuma é erro:
     * trabalhador que morreu, aldeão fora de chunk carregado, baú
     * perdido, nenhuma árvore ao alcance. O trabalho fica onde está e o
     * tick seguinte tenta de novo.
     */
    private static Outcome step(ServerWorld world, UUID workerId, Job job, boolean maySearch) {
        Optional<WorkerStorage> storage = VillageColonyMod.STORAGES.of(workerId);

        if (storage.isEmpty()) {
            // Sem baú não há onde guardar. Soltar a tarefa devolve o
            // trabalho a quem tenha baú, em vez de travar a fila.
            job.task.release("no chest of its own");

            // E devolve o aldeão à agenda Vanilla: sem tarefa não há
            // por que ele continuar andando até a árvore.
            WorkTargets.clear(workerId);

            // Precisa aparecer. Este caminho solta a tarefa em silêncio
            // e ela volta para a fila, é reservada de novo no ciclo
            // seguinte e solta outra vez — um ciclo perpétuo que, do
            // lado de fora, parecia trabalho acontecendo. Ver a entrada
            // de 2026-08-12.
            VillageColonyMod.LOGGER.info(
                    "Worker {} has no chest — wood task returned to the queue",
                    workerId);

            return Outcome.DONE;
        }

        if (!(world.getEntity(workerId) instanceof VillagerEntity villager)) {
            // Aldeão fora de chunk carregado, que é o caso comum de
            // colônia longe do jogador. A tarefa espera por ele, e o
            // relógio de travamento não corre: colônia dormindo não é
            // trabalhador preso.
            return Outcome.WORKED;
        }

        // <b>Procurar árvore não é estar travado</b> — sessão de jogo de
        // 2026-09-26. Na vila de planície sem árvore natural, o guarda de
        // imobilidade devolvia a tarefa a cada 300 tiques "while looking for
        // a tree", até o lenhador largar o ofício. Quem espera a muda crescer
        // fica parado de propósito. Os guardas medem a caminhada até uma
        // árvore escolhida; sem árvore, não há caminhada a medir.
        if (job.isBetweenTrees()) {
            job.stall.reset();
            job.stalled = 0;

            return TreeChoice.startNextTree(world, villager, job, storage.get(), maySearch);
        }

        // Parado no mesmo bloco há quinze segundos de expediente —
        // 2026-09-03. O guarda de baixo cobra dois minutos para notar o
        // mesmo. Ver WorkStall.
        if (LumberjackDetours.tick(world, villager, job, storage.get())) {
            return Outcome.WORKED;
        }

        if (job.stall.stuck(world, villager)) {
            String why = TreeChoice.reasonFor(true, job.stall.ticks(), job.stalled);

            // Um desvio antes de largar a árvore (P7b).
            return LumberjackDetours.tryDetour(world, villager, job, why)
                    ? Outcome.WORKED
                    : LumberjackDetours.recoverOrGiveUp(world, villager, job, storage.get(), why);
        }

        if (WorkHours.isWorkTime(world, villager) && ++job.stalled > TreeChoice.stallLimit) {
            return LumberjackDetours.recoverOrGiveUp(world, villager, job, storage.get(),
                    TreeChoice.reasonFor(false, job.stall.ticks(), job.stalled));
        }

        if (!job.fromAfar && !TreeChoice.touches(world, villager.getBlockPos(), job.plan.base())) {
            return LumberjackDetours.approachTree(world, villager, job, storage.get());
        }

        TreeFelling.chop(world, villager, job, storage.get());

        return Outcome.WORKED;
    }

    /**
     * Só tarefa de madeira.
     *
     * <p>O filtro por {@link TaskType} sozinho não bastava:
     * {@code ColonyCycle.typeFor} manda todo recurso NATURAL para
     * {@code COLLECT_WOOD}, então uma meta de pedra fazia o lenhador
     * derrubar árvore para atendê-la. O recurso é que decide.
     */
    static boolean isWoodTask(Task task) {
        return task.type() == TaskType.COLLECT_WOOD
                && task.targetResource().group() == ResourceGroup.WOOD;
    }

    static boolean isOngoing(Task task) {
        return task.state() == TaskState.RESERVED || task.state() == TaskState.EXECUTING;
    }

    /** Esquece o trabalho de quem já não tem tarefa aberta. */
    private static void dropClosedJobs(ServerWorld world) {
        JOBS.entrySet().removeIf(entry -> {
            if (isOngoing(entry.getValue().task)) {
                return false;
            }

            // Árvore pela metade não pode, venha o fim da tarefa de onde vier (Regra 498).
            if (entry.getValue().index > 0) {
                TreeFelling.closePlan(world, entry.getKey(), entry.getValue());
            } else {
                TreeClaims.unclaim(entry.getValue().plan);
            }

                // O destino morre com a tarefa — ver WorkTargets.clear.
                WorkTargets.clear(entry.getKey());

            return true;
        });
    }

    /**
     * Esquece o trabalho de um trabalhador que deixou de existir.
     *
     * <p>Chamado quando o aldeão morre ou vira zumbi. Sem isto o
     * registro guardaria um plano de árvore para um UUID que ninguém
     * mais vai encontrar.
     */
    public static void forget(UUID workerId) {
        Job job = JOBS.remove(workerId);

        if (job != null) {
            TreeFelling.remember(job);
            TreeClaims.unclaim(job.plan);
        }
    }

    /** Esvazia o registro, junto com o resto do estado em memória. */
    public static void clearAll() {
        JOBS.clear();
        TreeClaims.clearAll();

        TreeMarks.clearAll();
    }

    /** Quantos lenhadores estão com trabalho aberto agora. */
    public static int activeJobs() {
        return JOBS.size();
    }

    /**
     * As posições em curso de uma colônia, para os testes de jogo.
     *
     * <p>Somente leitura, e <b>por colônia</b>. A versão global durou
     * até 2026-08-19, quando três testes de lenhador passaram a falhar
     * um a cada três execuções: {@code JOBS} é estático e a bateria roda
     * testes concorrentes — um teste que atravessa noventa tiques
     * continua vivo enquanto o batch seguinte começa. Quem perguntava
     * "quantos lenhadores estão com árvore" recebia os do servidor
     * inteiro e afirmava sobre o vizinho. É a mesma regra que
     * {@code ColonyFixture} já escrevia do outro lado: nenhum teste
     * afirma sobre o que não criou.
     */
    public static List<BlockPos> blocksInProgress(UUID colonyId) {
        List<BlockPos> positions = new ArrayList<>();

        for (Job job : JOBS.values()) {
            if (!job.isBetweenTrees() && job.task.belongsTo(colonyId)) {
                positions.add(job.currentBlock());
            }
        }

        return positions;
    }
}
