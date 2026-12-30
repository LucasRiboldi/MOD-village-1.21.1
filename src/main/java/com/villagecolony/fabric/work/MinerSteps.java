package com.villagecolony.fabric.work;

import com.villagecolony.fabric.work.MinerWork.Job;
import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.ColonyEdits;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.coordination.IdleReason;
import com.villagecolony.core.coordination.WorkAssignment;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.BlockBreakTime;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.MineFlooding;
import com.villagecolony.fabric.integration.OreVein;
import com.villagecolony.fabric.integration.MineMouth;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O passo do mineiro a cada tique e a escolha da próxima pedra — separado de
 * {@link MinerWork} em 2026-09-24, quando ele passou de 500 linhas. Os
 * comentários vieram junto sem mudança.
 */
final class MinerSteps {

    /** Quantos blocos abaixo do destino, sem desvio, tornam o mineiro encalhado. */
    static final int CLIMB_OUT_BELOW = 2;

    private MinerSteps() {
    }

    /** Espera por um dos ramais abertos, sem alvo de coleta alternativo. */
    static boolean waitingForBranch(UUID workerId) {
        Job job = MinerWork.JOBS.get(workerId);
        return job != null && job.target == null && MinerWork.isOngoing(job.task) && branchOccupied(workerId, job);
    }

    private static boolean branchOccupied(UUID workerId, Job job) {
        return job.task.targetResource().group() != ResourceGroup.SAND
                && MineClaims.heldByOther(MinerWork.mineIdOf(job), workerId,
                        MinerWork.mineOf(job).map(Mine::branchesOpenNow).orElse(Mine.ARMS));
    }

    /**
     * Um passo.
     *
     * @return se esta passagem gastou uma busca do orçamento do tique
     */
    static boolean step(
            ServerWorld world, UUID workerId, Job job, boolean maySearch) {

        Entity entity = world.getEntity(workerId);

        if (!(entity instanceof VillagerEntity villager)) {
            return false;
        }

        Optional<WorkerStorage> storage = VillageColonyMod.STORAGES.of(workerId);

        if (storage.isEmpty()) {
            return false;
        }

        if (!WorkHours.isWorkTime(world, villager) || MineRefuge.threatened(villager)) {
            MinerHands.pause(villager);
            return false;
        }
        MinerCaution.keepOutOfWater(villager);

        if (MineRelocation.guide(world, villager, job.task.colonyId())) {
            job.lease.reset();
            job.stalled = 0;
            return false;
        }

        if (job.target == null) {
            if (!maySearch) {
                return false;
            }

            return startNextStone(world, workerId, job, villager);
        }

        // <b>Depois de quebrar, espera a frente assentar</b> — playtest de
        // 2026-09-20. A areia que cai ocupa o lugar do alvo no tique
        // seguinte. Sem este estado, o mineiro soltava a posição assim que
        // a pedra saía, escolhia de novo a mesma frente e entrava num ciclo
        // de tentativa, queda e bloqueio. A espera também existe quando
        // não há entidade caindo: ela dá ao jogo um tique para atualizar a
        // coluna, que é a marcha mais lenta pedida para o deserto.
        if (job.settling > 0) {
            if (MineSettling.waits(world, job.target, job.settling)) {
                job.settling++;

                return false;
            }

            VillageColonyMod.LOGGER.debug(
                    "Miner {} let the mined front settle at {} after {} ticks — picking a target again",
                    villager.getUuid().toString().substring(0, 8),
                    job.target.toShortString(),
                    job.settling);

            MinerHands.release(workerId, job);

            return false;
        }

        if (job.prospecting && !MineProspecting.available(world, job)) {
            MinerHands.release(workerId, job);
            return false;
        }
        BlockState state = world.getBlockState(job.target);

        if (state.isAir()) {
            // Alguém tirou a pedra entre planejar e chegar. Procura outra.
            MinerHands.release(workerId, job);

            return false;
        }
        // O explorador só usa chão aberto. Uma obstrução nunca autoriza desvio ou escavação de acesso.
        if (job.prospecting && !villager.getBlockPos().equals(job.approach)) {
            MineProspecting.advance(world, villager, job);
            return false;
        }

        // <b>O desvio anda antes de tudo</b> — ADR-025, fase 2. Enquanto ele
        // cava e põe bloco, os guardas de travamento esperam: o desvio tem
        // prazo próprio por passo. Ver MinerDetours.
        if (MinerDetours.tick(world, villager, job, storage.get())) {
            return false;
        }

        // A descida cavada anda como o desvio: cava o degrau e pisa nele (Regra 336).
        if (MinerDetours.stepDown(world, villager, job, storage.get())) {
            return false;
        }
        if (MineWalk.followAscent(world, villager, job)) {
            return false;
        }
        if (!MinerWork.isWithinReach(villager, job.target)) {
            // Só conta tique de expediente, como no lenhador. O guarda pune
            // quem anda sem chegar; fora da hora o aldeão está PROIBIDO
            // de andar, porque a GoToWorkTargetTask nem começa. A sessão
            // de 08-26 queimou metade do orçamento com ele dormindo: o
            // contador foi de 886 a 2086 com o relatório dizendo
            // "off hours".
            job.stalled++;

            // Chegou perto: a posição de trabalho é conferida uma vez, de onde ele
            // está, antes de gastar os 400 tiques do prazo nela — E1.
            if (!job.judged && MiningTarget.isNear(villager.getBlockPos(), job.target)) {
                job.judged = true;

                MiningTarget.Verdict verdict =
                        MiningTarget.judge(world, job.target, villager.getBlockPos());

                if (!verdict.eligible()) {
                    if (verdict.rejection() == MiningTarget.Rejection.NO_PATH
                            && job.passage.clear(world, villager, job, storage.get(), job.approach)) {
                        WorkTargets.clear(workerId);
                        return false;
                    }
                    MinerHands.passOver(world, workerId, job, verdict.rejection());

                    return false;
                }

                if (verdict.workPosition() != null) {
                    job.approach = verdict.workPosition();
                }
            }

            // Fora da mina, primeiro a boca de superfície e a descida nível por
            // nível; só no nível da pedra vale a perna de sempre (MineEntrance). Trocar de ordem não renova o prazo (Regra 573).
            UUID mineId = MineWorkSites.idOf(job.task.colonyId(), workerId);
            BlockPos here = villager.getBlockPos();
            Optional<BlockPos> down = ClimbPoint.outOfTheBunker(
                    world, workerId, here, job.target, () -> MineEntrance.legDown(world, mineId, here, job.target));
            boolean approachingMine = down.isPresent() && MineEntrance.outsideTheShaft(world, mineId, here);

            // A entrada no alto não se alcança a pé: o acesso cavado desde a vila (MineAccess, 2026-10-22).
            if (approachingMine) {
                Optional<BlockPos> access = MineAccess.leg(world, mineId, villager, down.orElseThrow());
                if (access.isPresent()) {
                    if (MineAccess.atTheStart(world, mineId, here) && MineAccess.begin(world, villager, job)) {
                        return false;
                    }
                    down = access;
                }
            }

            if (down.isPresent()) {
                // A descida usa o prazo de progresso, sem o teto de caminhada no nível da pedra.
                job.stalled = 0;
            }

            guardOrWalk(world, workerId, job, villager, down, approachingMine, storage.get());

            return false;
        }

        // <b>Ele chegou e vai bater na pedra</b> — E36, 2026-09-04. É
        // aqui que o guarda de imobilidade recomeça, e não ao pegar alvo:
        // trabalhar é a prova de que ele não está congelado. Mesmo lugar
        // em que o BuilderWork e o CraftingWork sempre zeraram.
        job.stall.reset();

        // <b>Ele espera a areia assentar antes de bater</b> — pedido do
        // autor, 2026-09-19. Cavar no meio da queda é cavar no escuro: o
        // alvo desce um bloco, o buraco se reenche, e a picareta bate no
        // ar. Ver MineSettling.
        //
        // O guarda de imobilidade já foi zerado acima, e é de propósito:
        // esperar a duna assentar é trabalho, não congelamento — o mesmo
        // argumento do lenhador parado cortando árvore.
        if (MineSettling.waits(world, job.target, job.settling)) {
            job.settling++;

            return false;
        }

        if (job.settling > 0) {
            // <b>Assentou: o alvo é recalculado antes da próxima batida</b>
            // — decisão do autor entre as duas opções. O que caiu ocupou o
            // lugar, então a pedra de antes pode estar soterrada; insistir
            // nela seria bater onde não há mais nada. Soltar o alvo faz a
            // passagem seguinte escolher de novo, e o que desceu é minério
            // que chegou sozinho até a mão dele.
            VillageColonyMod.LOGGER.info(
                    "Miner {} waited {} ticks for the sand to settle at {} — picking a target again",
                    villager.getUuid().toString().substring(0, 8),
                    job.settling,
                    job.target.toShortString());

            job.settling = 0;

            job.target = null;

            job.approach = null;

            job.progress = 0;
            job.required = 0;
            return false;
        }

        if (job.prospecting && MinerWork.mineOf(job)
                .filter(mine -> MineProspecting.safe(world, mine, job.target)).isEmpty()) {
            MinerHands.release(workerId, job);
            return false;
        }
        MinerHands.mine(world, villager, job, storage.get());

        return false;
    }

    /**
     * O mineiro ainda não alcança a pedra: ou um guarda de travamento desiste da tarefa, ou ele anda
     * em direção a ela. Extraído de {@link #step} em 2026-10-15 (F3 do plano) sem mudar o fluxo.
     *
     * <p>Os guardas medem imobilidade, progresso no caminho e tempo de caminhada no nível da pedra.
     */
    private static void guardOrWalk(
            ServerWorld world, UUID workerId, Job job, VillagerEntity villager, Optional<BlockPos> down,
            boolean approachingMine, WorkerStorage storage) {

        // E se ele saiu do lugar — 2026-09-03. Ver WorkStall, que faz a pergunta do expediente sozinho.
        if (job.stall.stuck(world, villager)) {
            MinerDetours.stuck(world, villager, job, down, "it has not moved a block in "
                    + job.stall.ticks() + " ticks of work time");
        } else if (job.lease.outOfTimeOnRoute(villager, job.target,
                approachingMine ? down.orElseThrow() : null, down.isPresent())) {
            MinerDetours.stuck(world, villager, job, down, "no progress along the mine route in "
                    + job.lease.ticks() + " ticks of work time" + MineObstacle.ahead(world, villager));
        } else if (job.stalled >= MinerWork.STALL_LIMIT) {
            MinerDetours.stuck(world, villager, job, down, "it walked for "
                    + job.stalled + " ticks of work time without arriving");
        } else {
            walkToward(world, workerId, job, villager, down, approachingMine, storage);
        }
    }

    /**
     * O mineiro ainda não alcança a pedra e nenhum guarda de travamento disparou: escolhe o alvo de
     * caminhada deste tique. Extraído de {@link #step} em 2026-10-15 (F3 do plano) sem mudar o fluxo.
     *
     * <p>Primeiro reconfere a aproximação guardada — quem caiu num buraco depois de escolher o alvo
     * fica com um destino acima do degrau que ele sobe, e a navegação nunca cumpre (sessão de 09-19).
     * Na superfície, o percurso por etapas até a boca tem prioridade (Regras 119 e 302).
     * Dentro da mina, tenta o caminho direto do jogo, os lances da escada e a perna pela ordem de cavar.
     */
    private static void walkToward(
            ServerWorld world, UUID workerId, Job job, VillagerEntity villager, Optional<BlockPos> down,
            boolean approachingMine, WorkerStorage storage) {

        // E se ele desceu, a aproximação guardada não serve mais (09-19): o approach fica acima do
        // degrau, a navegação não cumpre, e o guarda de imobilidade devolve a tarefa. Recalcular custa
        // ~600 leituras que o cache evita, então só quando o cache está comprovadamente furado.
        if (job.approach.getY() - villager.getBlockPos().getY() > MinerWork.CLIMB) {
            BlockPos again = MinerApproach.approachTo(world, job.target, villager.getBlockPos());

            // Só troca por uma que ele alcance: sem nenhuma, o approachTo devolve a de antes ou a
            // própria pedra, e trocar seria rodar a busca a cada tique para chegar ao mesmo lugar.
            if (again.getY() - villager.getBlockPos().getY() <= MinerWork.CLIMB) {
                job.approach = again;
            }
        }

        if (!approachingMine && DesertQuarry.walk(world, villager, job)) {
            return; // Regra 780: a pedreira da superfície fica longe, e se vai a ela por trechos
        }
        // O jogo já acha o caminho até a pedra: direto, sem perna (MinerDirectPath). Guardado, não
        // recalculado — a busca custa ~600 leituras e isto roda todo tique enquanto ele caminha.
        if (!approachingMine && MinerDirectPath.reaches(world, villager, job.approach)) {
            job.passage.reset();
            WorkTargets.set(workerId, job.approach, MinerReach.ARRIVAL);

            return;
        }

        if (!approachingMine && job.passage.clear(world, villager, job, storage, down.orElse(job.approach))) {
            WorkTargets.clear(workerId);
            return;
        }

        if (down.isPresent()) {
            // Boca longe numa vila grande: anda por etapas até lá, por caminhos reais da navegação, em
            // vez de mirar a boca a ~95 blocos e ficar "walking to nowhere" (2026-10-14).
            BlockPos leg = approachingMine
                    ? MineApproachPath.towardMine(world, villager, down.get(), job.task.colonyId())
                    : MineApproachPath.toward(world, villager, down.get());

            // A descida que o pé não alcança é cavada (Regra 336).
            if (!MinerDetours.digTheWayDown(world, villager, job, leg)) {
                WorkTargets.set(workerId, leg, MinerReach.ARRIVAL);
            }

            return;
        }
        if (MineWalk.follow(world, villager, job) || MineReach.dropIfUnreachable(world, villager, job)) {
            return;
        }

        // E32 (2026-09-02): a perna pela ordem de cavar, para quando a navegação não traça caminho por
        // dentro da rocha. O corredor é o do ramal que ele reservou (MineDigging.armToWalk).
        Optional<MineArm> corridor =
                MineDigging.armToWalk(job.task.colonyId(), workerId, villager.getBlockPos());

        BlockPos leg = MinerLeg.legTowards(
                villager.getBlockPos(),
                job.approach,
                corridor,
                MineDigging.leadsToTheTarget(job.task.colonyId(), workerId, corridor),
                MinerApproach.footingIn(world));

        WorkTargets.set(
                workerId,
                MinerApproach.climbableWalkTarget(world, villager.getBlockPos(), leg),
                MinerReach.ARRIVAL);
    }

    /**
     * Acha o próximo bloco, reserva-o e manda o aldeão andar até lá.
     *
     * <p><b>Dois caminhos, e quem decide é o recurso da tarefa.</b> Pedra
     * está em toda parte abaixo do chão e se busca descendo a escada da
     * Regra 29; areia mora na praia e na duna, e a vinte blocos não há
     * nenhuma fora do deserto. A mesma profissão, duas geografias.
     *
     * <p>A geometria de cada um saiu daqui em 2026-08-21 — ver
     * {@link MineDigging} e {@link SandGathering}. O que ficou é o que os
     * dois compartilham, que é o trabalho em si: a picareta, o baú, o
     * guarda de travamento e a tarefa.
     * @return se esta passagem gastou uma busca do orçamento do tique
     */
    static boolean startNextStone(
            ServerWorld world, UUID workerId, Job job, VillagerEntity villager) {
        UUID colonyId = job.task.colonyId();
        boolean sand = job.task.targetResource().group() == ResourceGroup.SAND;
        // Regra 476. A frente extra usa somente a galeria alcançável e preserva a descida do titular.
        boolean barred = branchOccupied(workerId, job);
        Optional<Mine> site = sand ? Optional.empty() : MinerWork.mineOf(job);
        if (barred && world.getTime() < job.nextProspect) {
            return false;
        }
        boolean surface = DesertQuarry.serves(world, colonyId, job.wanted); // Regra 643
        var pick = surface ? Optional.<MineProspecting.Pick>empty()
                : site.flatMap(mine -> MineProspecting.choose(world, mine, villager, job));
        if (barred && !surface && pick.isEmpty()) {
            job.nextProspect = world.getTime() + 60;
        }
        int[] skipped = {0};
        MiningTarget.Verdict[] judged = {MiningTarget.Verdict.no(MiningTarget.Rejection.NONE)};

        // Alvo só com posição de trabalho válida e alcançável — E1, ver MiningTarget. A alta demais ou sem caminho
        // sai antes de virar alvo e a próxima é pedida na mesma passagem (T4, MinerPicks).
        Optional<BlockPos> found = pick.isPresent() ? Optional.of(pick.get().ore()) : MinerPicks.firstAccepted(
                () -> SandstoneRooms.forOrder(world, workerId, colonyId, job.wanted).or(() -> barred
                        ? site.flatMap(mine -> MineSideWork.whileBarred(world, workerId, colonyId, mine))
                        : sand ? SandGathering.nextTarget(world, workerId, colonyId, job.center)
                        : MineDigging.nextTarget(world, workerId, colonyId, job.center)),
                stone -> {
                    judged[0] = MiningTarget.judge(world, stone, villager.getBlockPos());

                    return !MinerPicks.skipsBeforeChoosing(judged[0]);
                },
                stone -> {
                    skipped[0]++;
                    MinerPicks.skip(world, workerId, colonyId, stone, judged[0].rejection());
                });

        if (found.isEmpty()) {
            job.nextProspect = surface ? world.getTime() + 60 : job.nextProspect;
            if (!sand && MineWorkSites.forWorker(colonyId, workerId)
                    .filter(mine -> MineWaiting.idles(world, mine)).isPresent()) {
                job.task.release("mine stair blocked by fluid");
                MinerWork.forget(workerId);
            }
            return !barred || skipped[0] > 0 || site.isPresent();
        }
        MiningTarget.Verdict verdict = pick.isPresent() ? MiningTarget.Verdict.at(pick.get().feet()) : judged[0];
        if (!sand && (MineProspecting.taken(job, found.get())
                || (verdict.workPosition() != null && MineProspecting.taken(job, verdict.workPosition())))) {
            return true;
        }
        job.target = found.get();
        job.nextProspect = barred ? 0 : job.nextProspect;
        job.prospecting = pick.isPresent();
        job.waypoint = null;
        job.shortestRoute = Integer.MAX_VALUE;
        job.nextRoute = 0;

        if (!verdict.eligible()) {
            MinerHands.passOver(world, workerId, job, verdict.rejection());

            return true;
        }

        job.judged = MiningTarget.isNear(villager.getBlockPos(), job.target);
        job.approach = verdict.workPosition() != null
                ? verdict.workPosition()
                : MinerApproach.approachTo(world, job.target, villager.getBlockPos());
        job.progress = 0;
        job.required = 0;
        job.stalled = 0;
        job.detours = 0;
        job.detour = null;
        job.stepDown = null;

        // <b>E o prazo de aproximação recomeça</b> — E44, 2026-09-10, e
        // aqui alvo novo É motivo, ao contrário do guarda de
        // imobilidade logo abaixo. A régua do MineLease é a distância
        // ATÉ ESTA PEDRA; herdá-la da anterior faria ele desistir de uma
        // pedra mais distante sem ter dado um passo por ela.
        job.lease.reset();
        job.descent.reset();
        job.passage.reset();

        // <b>E o guarda de imobilidade NÃO é zerado aqui</b> — E36,
        // 2026-09-04. A pergunta que ele faz é <i>o aldeão saiu do
        // bloco?</i>, e ela não tem nada a ver com qual é o alvo: quem
        // estava congelado continua congelado depois de a pedra à frente
        // dele sumir. Zerar por alvo novo deixava <b>imune</b> quem troca
        // de alvo com frequência, e foi o que os mineiros travados da
        // sessão de 09-04 exibiram por vinte e cinco minutos com
        // {@code stall 0/2400, still 0/300} e nenhum passo dado.
        //
        // Quem zera é o movimento — o WorkStall vê sozinho — e o ramo em
        // que ele trabalha, que é o que o construtor e o fabricante
        // sempre fizeram. O de 2.400 continua por alvo, porque é isso que
        // ele mede: andei demais até ESTE alvo.
        WorkTargets.set(workerId, job.approach, job.prospecting ? 0 : MinerReach.ARRIVAL);

        return true;
    }
}
