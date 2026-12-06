package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.IdleReason;
import com.villagecolony.core.coordination.WorkAssignment;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.data.save.ProfessionPolicySavedData;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.VillageFocus;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.CropPatch;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O fazendeiro: colhe a lavoura madura, replanta e guarda —
 * 2026-08-27.
 *
 * <p><b>Das sete profissões, era a única sem trabalho.</b> A colônia lhe
 * dava enxada, baú e placa com o nome, e nunca mais falava com ele:
 * lenhador, mineiro, pastor, fundidor, fabricante e construtor buscavam
 * e guardavam desde a Fase 10; ele ficava parado no meio deles. Faltava
 * a corrente inteira — recurso, produção, tarefa e meta —, e ela foi
 * ligada no mesmo ciclo que esta classe.
 *
 * <p><b>Replantar é a regra, e ela já existia.</b> É a Regra 7 do
 * lenhador aplicada onde ela nasceu: colher sem replantar transforma a
 * lavoura da vila num campo de terra arada vazia, e a colônia comeria
 * uma vez só. A semente sai da própria colheita — trigo dá semente,
 * cenoura e batata se replantam a si mesmas —, então não custa estoque.
 *
 * <p><b>Só o que está maduro.</b> Colher lavoura verde é o aldeão
 * trocando uma comida por nenhuma: o jogo devolve a semente e mais nada.
 * Quem sabe se está madura é o próprio bloco, e é a ele que se pergunta
 * — ver {@link CropPatch}.
 *
 * <p>Molde do {@code ShepherdWork}, e de propósito: procurar, andar,
 * agir com um guarda de travamento, guardar no baú. O que muda é o que
 * se procura.
 */
public final class FarmerWork {

    static {
        ServerMemory.register(FarmerWork.class, FarmerWork::clearAll);
    }

    /** Alcance de braço. O mesmo do pastor e do lenhador. */
    private static final int REACH = 3;

    /** O alcance do olho, o do jogador (autor, 2026-10-28). */
    static final double EYE_REACH = 4.5;

    /** Até onde ele procura lavoura em volta do centro da vila. */
    private static final int SEARCH_RADIUS = 32;

    /** O raio em vigor. Encurtado nos testes, como o do mineiro. */
    static int searchRadius = SEARCH_RADIUS;

    /**
     * Quantos tiques de expediente sem chegar antes de largar a lavoura.
     *
     * <p>Só de expediente, e é o molde do lenhador: fora da hora o aldeão
     * está proibido de andar, e punir quem não pode andar foi o que
     * queimou meia sessão do mineiro em 08-26.
     */
    private static final int STALL_LIMIT = com.villagecolony.core.coordination.WorkRescue.LIMIT;

    private static final Map<UUID, Job> JOBS = new HashMap<>();

    static final String SUBJECT = "farmer";

    /**
     * O que o fazendeiro foi fazer neste alvo — 2026-09-05.
     *
     * <p>Ele só colhia, e por isso ficava parado: a lavoura da vila é
     * pequena, e depois de colhida não há nada maduro por muito tempo —
     * 86 ciclos ociosos de 81 na sessão de 2026-09-04.
     *
     * <p><b>Arar qualquer lugar não</b> (queixa do autor): quem abre roça é a
     * obra, com a planta do próprio jogo. O fazendeiro só alarga a roça que
     * existe, na borda dela e com água perto — {@link FarmerTill}, regra do
     * autor de 2026-10-11.
     */
    enum Chore {

        /** Lavoura madura: colher e replantar do que caiu. */
        HARVEST,

        /** Canteiro arado e vazio: plantar semente do baú. */
        SOW,

        /** Lavoura verde: uma aplicação de pó de osso na volta ({@link BoneMealRound}, Regra 310). */
        FERTILIZE
    }

    static final class Job {

        final Task task;

        final BlockPos center;

        BlockPos target;

        Chore chore = Chore.HARVEST;

        int collected;
        int stalled;
        long harvestRetryAt;

        /** Até quando a roça dele fica sem ser relida — {@link OwnFarm#QUIET_TICKS}. */
        long ownFarmQuietUntil;

        /**
         * Se ele saiu do lugar, e há quanto tempo não sai — 2026-09-03.
         *
         * <p>O guarda acima conta tique de expediente <b>indo até o
         * alvo</b> e nunca pergunta se o aldeão andou. Ver {@link WorkStall}.
         */
        final WorkStall stall = new WorkStall();

        private Job(Task task, BlockPos center) {
            this.task = task;
            this.center = center;
        }
    }

    private FarmerWork() {
    }

    /**
     * Até onde o fazendeiro enxerga lavoura, a partir do centro da vila.
     *
     * <p><b>É a mesma medida que limita onde a roça pode nascer</b> —
     * 2026-09-05, e ela é publicada para que as duas concordem por
     * construção. A primeira roça da colônia nasceu a 105 blocos do
     * centro, na ponta de uma estrada nova, e o fazendeiro nunca a viu:
     * duas constantes separadas discordando é exatamente o defeito que
     * o {@code isOpenSpace} da mina já tinha tido.
     */
    public static int reach() {
        return searchRadius;
    }

    /** Encurta a busca. Só para teste de jogo, como a do mineiro. */
    public static void shortenSearchTo(int blocks) {
        searchRadius = blocks;
    }

    /** Devolve a busca ao raio de verdade. */
    public static void restoreSearch() {
        searchRadius = SEARCH_RADIUS;
    }

    static int searchRadius(ServerWorld world) {
        return ProfessionPolicySavedData.get(world.getServer()).policies()
                .policyOf(ProfessionType.FARMER).searchRadiusOr(searchRadius);
    }

    /**
     * Casa fazendeiro com tarefa de comida, e diz quantos trabalham.
     *
     * @return quantos fazendeiros têm trabalho nesta passagem
     */
    public static int run(ServerWorld world, Colony colony) {
        dropClosedJobs();

        // Cada fazendeiro com a sua roça — Regra 52.
        FarmOwners.assign(world, colony);

        int working = 0;

        for (Task task : VillageColonyMod.TASKS.ofColony(colony.id())) {
            if (task.type() != TaskType.COLLECT_FOOD || !isOngoing(task)) {
                continue;
            }

            Optional<UUID> worker = task.executor();

            if (worker.isEmpty()) {
                continue;
            }

            // A tarefa da fila toma o lugar da ronda da roça (Regra 333).
            Job current = JOBS.get(worker.get());

            if (current == null || FarmRound.isRound(current.task)) {
                FarmRound.end(worker.get(), "replaced by a queued farm request");
                JOBS.put(worker.get(), new Job(task, MinecraftTypeAdapter.toBlockPos(colony.center())));
            }

            working++;
        }

        // Sem tarefa da fila, o fazendeiro livre faz a ronda da roça (Regra 333).
        FarmRound.offer(world, colony, JOBS.keySet()).forEach((id, round) ->
                JOBS.put(id, new Job(round, MinecraftTypeAdapter.toBlockPos(colony.center()))));

        if (working == 0) {
            reportIdle(colony);
        } else {
            IdleLog.clear(colony.id(), SUBJECT);
        }

        return working;
    }

    private static void reportIdle(Colony colony) {
        int able = WorkAssignment.countCapableOf(
                colony.id(), TaskType.COLLECT_FOOD.required(), VillageColonyMod.WORKERS);

        IdleLog.record(
                colony.id(),
                SUBJECT,
                able == 0 ? IdleReason.NO_WORKER : IdleReason.NO_TASK,
                able + " able to farm");
    }

    /**
     * Um passo de cada fazendeiro, a cada tique do servidor.
     *
     * <p><b>Tarefa que já voltou para a fila não se trabalha</b> —
     * 2026-09-05, e a falta desta linha derrubou o servidor:
     *
     * <pre>
     * java.lang.IllegalStateException: Cannot release a task that is AVAILABLE
     *   at Task.release(Task.java:201)
     *   at FarmerWork.giveUp(FarmerWork.java:360)
     * </pre>
     *
     * <p>O laço é o do {@code giveUp}: o guarda de imobilidade dispara,
     * a tarefa volta para a fila, o {@link #release} zera o alvo — e
     * <b>não</b> o contador de imobilidade, que é o E36 de 2026-09-04 e
     * está certo. Na passagem seguinte o fazendeiro escolhe outra
     * lavoura, continua sem andar, e o guarda dispara de novo: segundo
     * {@code release} numa tarefa que já está AVAILABLE.
     *
     * <p>O {@code dropClosedJobs} tiraria o trabalho da lista, só que ele
     * roda uma vez por ciclo da colônia — seiscentos tiques — e o guarda
     * dispara em trezentos. Cabem dois na janela.
     *
     * <p><b>As outras seis profissões já tinham esta linha</b>, e é a
     * única razão de ter sido o fazendeiro a cair. Ver
     * {@code MinerWork.tick}, de onde a forma foi copiada.
     */
    public static void tick(ServerWorld world) {
        for (Iterator<Map.Entry<UUID, Job>> entries = JOBS.entrySet().iterator();
                entries.hasNext(); ) {

            Map.Entry<UUID, Job> entry = entries.next();
            Job job = entry.getValue();

            if (!VillageFocus.isWorking(world, job.task.colonyId())) {
                continue;
            }

            if (!isOngoing(job.task)) {
                entries.remove();

                // O destino morre com a tarefa — ver WorkTargets.clear.
                WorkTargets.clear(entry.getKey());

                continue;
            }

            step(world, entry.getKey(), job);
        }
    }

    private static void step(ServerWorld world, UUID workerId, Job job) {
        Entity entity = world.getEntity(workerId);

        if (!(entity instanceof VillagerEntity villager)) {
            return;
        }

        Optional<WorkerStorage> storage = VillageColonyMod.STORAGES.of(workerId);

        if (storage.isEmpty()) {
            return;
        }

        if (job.target == null) {
            FarmerChores.findWork(world, workerId, job, storage.get());

            // Sem colheita nem canteiro: um canteiro novo na borda da roça, senão o pó de osso na lavoura verde
            // (Regra 310), senão o compostor (P8b); sem nada, a plantação grande (Regras 241 e 267).
            if (job.target == null && !FarmerTill.till(world, villager, job, storage.get())
                    && !BoneMealRound.aim(world, villager, job)
                    && !FarmerCompost.tend(world, villager, job.task.colonyId(), storage.get())) {
                LargeFarmPlans.nothingToDo(job.task.colonyId(), world.getTime());
                FarmRound.nothingLeft(world, workerId);
            }

            return;
        }

        if (!stillWorth(world, job, storage.get())) {
            // Alguém colheu entre planejar e chegar, ou o bloco mudou: ele fica de lado um tempo (Regra 315).
            FarmerSetAside.refuse(workerId, job.target, world.getTime());
            release(workerId, job);

            return;
        }

        if (!isWithinReach(world, villager, job.target)) {
            // Ao lugar de pé ao alcance da planta (FarmerStand); de longe, por etapas (MineApproachPath).
            BlockPos stand = FarmerStand.of(world, workerId, job.target, villager.getBlockPos());
            // Chegada exata: o lugar de pé já está ao alcance, e um de folga o deixava fora dele.
            WorkTargets.set(workerId, MineApproachPath.legToward(world, villager, stand), 0);

            if (WorkHours.isWorkTime(world, villager)) {
                job.stalled++;
            }

            // Parado no mesmo bloco há quinze segundos de expediente: ver WorkStall.
            if (job.stall.stuck(world, villager) || job.stalled >= STALL_LIMIT) {
                giveUp(workerId, job, villager);
            }

            return;
        }

        // Chegou e vai colher — E36, 2026-09-04. Trabalhar é a prova de
        // que ele não está congelado; pegar alvo novo não é. Ver findWork.
        job.stall.reset();

        switch (job.chore) {
            case HARVEST -> FarmerChores.harvest(world, villager, job, storage.get());
            case SOW -> FarmerChores.sow(world, villager, job, storage.get());
            case FERTILIZE -> BoneMealRound.apply(world, villager, job, storage.get());
        }
    }

    /**
     * Se o alvo ainda vale a caminhada.
     *
     * <p>A pergunta é a do próprio trabalho, e é por isso que ela mora
     * aqui e não no {@code step}: colher pede lavoura madura, semear pede
     * canteiro vazio ou a terra comum da roça (Regra 315) <b>e</b> semente no baú, arar pede a terra ainda de
     * pé. Perguntar sempre "está maduro?" mandaria o semeador embora na
     * primeira passagem.
     */
    private static boolean stillWorth(ServerWorld world, Job job, WorkerStorage storage) {
        return switch (job.chore) {
            case HARVEST -> CropPatch.isRipe(world.getBlockState(job.target));
            case SOW -> (CropPatch.isEmptyPlot(world, job.target) || OwnFarm.isTillable(world, job.target))
                    && FarmerChores.seedChest(world, job.task.colonyId(), storage.chestPosition()).isPresent();
            case FERTILIZE -> BoneMealRound.isGreen(world.getBlockState(job.target));
        };
    }

    /** Ao alcance do braço, ou a até {@link #EYE_REACH} do olho com a linha livre até a planta. */
    static boolean isWithinReach(ServerWorld world, VillagerEntity villager, BlockPos target) {
        return reaches(villager.getBlockPos(), target) || seesWithinEyeReach(world, villager, target);
    }

    /**
     * O alcance do jogador — escolha do autor, 2026-10-28 (jogo da 0.3.99: roça dois blocos acima, a três de
     * distância, e o fazendeiro desistia 9 vezes): a até 4,5 blocos do olho até o meio da planta, sem bloco
     * sólido no caminho. No canteiro vazio a mira é o lugar da planta, um bloco acima da terra (Regra 287): o meio da
     * terra arada fica abaixo do chão vizinho, e a linha batia nele.
     */
    static boolean seesWithinEyeReach(ServerWorld world, VillagerEntity villager, BlockPos target) {
        net.minecraft.util.math.Vec3d eye = villager.getEyePos();
        BlockPos plant = CropPatch.isEmptyPlot(world, target) ? target.up() : target;
        net.minecraft.util.math.Vec3d center = net.minecraft.util.math.Vec3d.ofCenter(plant);

        if (eye.squaredDistanceTo(center) > EYE_REACH * EYE_REACH) {
            return false;
        }

        net.minecraft.util.hit.BlockHitResult hit = world.raycast(new net.minecraft.world.RaycastContext(eye, center,
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE,
                villager));

        return hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS || hit.getBlockPos().equals(plant);
    }

    /**
     * Se dos pés {@code feet} o braço alcança a planta: a até {@link #REACH} blocos, com a borda incluída —
     * o {@link FarmerStand} escolhe lugares de pé até essa borda.
     */
    static boolean reaches(BlockPos feet, BlockPos target) {
        return feet.getSquaredDistance(target) <= (double) REACH * REACH;
    }

    /** Larga a lavoura de agora e volta a procurar. */
    static void release(UUID workerId, Job job) {
        job.target = null;
        job.stalled = 0;
        MineApproachPath.forget(workerId);
        FarmerStand.forget(workerId);
        // O guarda de imobilidade sobrevive a largar a lavoura (E36): quem zera é o ramo de trabalho.
        WorkTargets.clear(workerId);
    }

    /**
     * Devolve a tarefa quando o fazendeiro não chega à lavoura; quem responde se ela pode ser devolvida é a própria
     * tarefa ({@link Task#isHeld()}). A ronda da roça não pune o fazendeiro (Regra 333).
     */
    private static void giveUp(UUID workerId, Job job, VillagerEntity villager) {
        String reason = job.stall.ticks() >= WorkStall.LIMIT ? "stationary" : "approach timeout";
        ActionJournal.action(workerId, "GAVE_UP", "crop", 0, job.target,
                reason + "; farmer at " + villager.getBlockPos().toShortString());
        VillageColonyMod.LOGGER.info(
                "Farmer {} could not reach the crop at {} — task back to the queue (it stands at {}, {} blocks away, {})",
                workerId,
                job.target.toShortString(),
                villager.getBlockPos().toShortString(),
                (int) Math.sqrt(villager.getBlockPos().getSquaredDistance(job.target)),
                reason);

        if (job.task.isHeld()) {
            job.task.release("could not reach the crop");
        }
        // A desistência conta no trabalhador: ver WorkerStrikes.
        if (!FarmRound.isRound(job.task)) {
            WorkerStrikes.gaveUp(workerId, job.task, job.target);
        }
        release(workerId, job);
    }

    private static boolean isOngoing(Task task) {
        return task.state() == TaskState.RESERVED || task.state() == TaskState.EXECUTING;
    }

    private static void dropClosedJobs() {
        JOBS.entrySet().removeIf(entry -> {
            if (isOngoing(entry.getValue().task)) {
                return false;
            }

            // O destino morre com a tarefa — ver WorkTargets.clear.
            WorkTargets.clear(entry.getKey());

            return true;
        });
    }

    /** Esquece o trabalho deste aldeão. Morte, zumbificação, dispensa. */
    public static void forget(UUID workerId) {
        JOBS.remove(workerId);

        WorkTargets.clear(workerId);
    }

    /** Esquece tudo. Chamado ao descarregar o mundo. */
    public static void clearAll() {
        JOBS.clear();

        CropPatch.clearAll();
        FieldRest.clearAll();

        restoreSearch();
    }

    /**
     * Esquece a varredura de uma colônia — o cursor e o descanso.
     *
     * <p>Existe para o teste de jogo, e é necessário: os dois estados são
     * por colônia, e o mundo do gametest é um só. Um descanso deixado
     * para trás faria o fazendeiro do teste seguinte não varrer o campo
     * que o teste acabou de plantar — e a falha apareceria no teste
     * errado.
     */
    public static void forgetColony(UUID colonyId) {
        CropPatch.forget(colonyId);
        FieldRest.forget(colonyId);
    }

    /** Quanto este fazendeiro já colheu nesta tarefa. */
    public static int collectedBy(UUID workerId) {
        Job job = JOBS.get(workerId);

        return job == null ? 0 : job.collected;
    }
}
