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
import com.villagecolony.fabric.integration.MineFloor;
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
 * As mãos do mineiro: cavar a pedra, fechar a tarefa, soltá-la ou desistir dela — separado de
 * {@link MinerWork} em 2026-09-24, quando ele passou de 500 linhas. Os
 * comentários vieram junto sem mudança.
 */
public final class MinerHands {

    private MinerHands() {
    }

    /** Quebra a pedra em curso, no tempo que ela pede. */
    static void mine(
            ServerWorld world, VillagerEntity villager, Job job, WorkerStorage storage) {

        BlockState state = world.getBlockState(job.target);

        // Regra 119: revalidar o apoio no ato da quebra, inclusive em tarefa já aberta.
        if (MineRoute.protects(job.target)) {
            release(villager.getUuid(), job);
            return;
        }

        // <b>A água anda</b> — 2026-09-25. Toda porta de escolha já recusa a
        // pedra que segura líquido; esta é a trava para o que chegou depois
        // da escolha. A marca afasta a pedra das próximas passagens pelo
        // mesmo caminho da pedra inalcançável.
        if (job.progress == 0 && MineFlooding.holdsBackFluid(world, job.target)) {
            VillageColonyMod.LOGGER.info(
                    "Miner {} leaves {} alone - it holds back water or lava",
                    villager.getUuid().toString().substring(0, 8),
                    job.target.toShortString());

            MineMarks.refuse(world, job.target);
            release(villager.getUuid(), job);

            return;
        }

        // O que cairia nele pelo vão de cima fica — autor, 2026-10-29 (MineSettling.looseAbove).
        if (job.progress == 0 && MineSettling.looseAbove(world, job.target)) {
            VillageColonyMod.LOGGER.info(
                    "Miner {} leaves {} alone - something loose hangs above it",
                    villager.getUuid().toString().substring(0, 8),
                    job.target.toShortString());

            MineMarks.refuse(world, job.target);
            release(villager.getUuid(), job);

            return;
        }

        if (job.required == 0) {
            job.required = BlockBreakTime.ticksFor(world, job.target, state, villager);
        }

        job.progress++;

        if (job.progress % MinerWork.SWING_INTERVAL == 1) {
            villager.swingHand(Hand.MAIN_HAND);
        }

        if (job.progress < job.required) {
            world.setBlockBreakingInfo(
                    villager.getId(), job.target, job.progress * MinerWork.BREAKING_STAGES / job.required);

            return;
        }

        world.setBlockBreakingInfo(villager.getId(), job.target, -1);

        List<ItemStack> drops = new ArrayList<>(
                Block.getDroppedStacks(state, world, job.target, null, null, ItemStack.EMPTY));
        BenchYield.mined(world, job.task.colonyId(), state, drops); // bancadas do mineiro e do pedreiro (Regra 132)

        // <b>A colônia avisa que foi ela</b> — 2026-09-16. Sem isto o
        // PlayerWorldChangeHandler via a própria picareta como edição do
        // jogador e reabria o ramal com a contagem de recusas zerada: o log
        // de 02:58 teve 19.193 linhas de "hit stone with nowhere to stand",
        // dez por segundo, e a mina nunca desceu. Ver ColonyEdits.
        ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(job.target));

        // O teto que cairia vira arenito antes de o alvo sair — autor, 2026-10-20. Na coleta de
        // areia, não: lá a areia que desce é o que ele quer (MineSettling).
        if (!wantsWhatFalls(job) && MineSettling.shoreUp(world, job.target)) {
            ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(job.target.up()));
            ActionJournal.action(villager.getUuid(), "SHORED", "ceiling", 1, job.target.up(), "falling block above");
        }

        if (!world.removeBlock(job.target, false)) {
            VillageColonyMod.LOGGER.info(
                    "Miner {} could not break {} — releasing the target",
                    villager.getUuid().toString().substring(0, 8),
                    job.target.toShortString());
            release(villager.getUuid(), job);

            return;
        }

        // A picareta pegou: a posição deixa de ser suspeita — E44. A
        // marca é por posição e o servidor vive dias; sem isto uma
        // recusa velha continuaria contando contra a pedra que veio
        // depois no mesmo lugar, quando a mina descer um nível.
        MineMarks.dug(job.target);
        TaskProgressWatch.progressed(job.task);

        // E a curva do ramal recomeça — 2026-09-11. Aqui, e não onde o
        // cursor escolhe a pedra: é este bloco saindo do mundo que prova
        // que a frente rende. Ver MineTrouble.pickaxeTook.
        MineTrouble.pickaxeTook(job.task.colonyId(), villager.getUuid());

        // <b>E se saiu água por ali, tapa antes de sair de perto</b> —
        // decisão do autor, 2026-09-03. Aqui, e não no ciclo seguinte: o
        // líquido corre por tique, e um ciclo de colônia é tempo de
        // sobra para ele descer a escada inteira. Ver MineFlooding.
        //
        // A galeria vira junto, que é a outra metade do pedido —
        // "seguir por outro caminho". Ver MineTrouble.flooded.
        if (MineFlooding.seal(world, job.target) > 0) {
            MineTrouble.flooded(job.task.colonyId(), villager.getUuid(), job.target);
        }

        // E a passagem sai com chão — ADR-025, fase 1. Caverna sob o degrau
        // é queda que a navegação Vanilla não sabe tapar. Ver MineFloor.
        MineFloor.patch(world, job.target,
                MinerWork.mineOf(job).map(Mine::plannedCells).orElse(java.util.Set.of()));

        // Todo recolhimento vai direto para o baú do próprio profissional.
        MinerHaul.Haul haul = MinerHaul.deposit(
                world,
                job.task.colonyId(),
                storage,
                drops,
                job.target,
                MinecraftTypeAdapter.toItem(job.wanted).orElse(null));

        job.collected += haul.stored();
        job.toward += haul.wanted();

        // Por bloco, em DEBUG: o diário de ações (MINED, abaixo) e o status
        // por minuto dos mineiros dizem o trabalho sem inflar o log (§11).
        VillageColonyMod.LOGGER.debug(
                "Miner {} took {} from {} — {} this task",
                villager.getUuid(),
                haul.stored(),
                job.target.toShortString(),
                job.collected);
        ActionJournal.action(villager.getUuid(), "MINED", job.task.targetResource().name(), haul.stored(), job.target, "");

        if (job.toward >= job.task.amount()) {
            finishTask(villager.getUuid(), job);

            return;
        }

        // <b>Baú cheio encerra a tarefa</b> — 2026-09-22, visto em jogo. O
        // log do autor tem quarenta e sete linhas de
        // "Miner chest ... is full — dropped 1 of minecraft:cobblestone", e o
        // mineiro seguiu cavando as mesmas duas posições da boca da mina sem
        // parar, jogando pedra no chão a cada passagem. Do lado de fora isso
        // se vê como a mina sendo cavada para sempre sem render nada.
        //
        // A pedra saiu do mundo e não entrou em lugar nenhum: continuar é
        // gastar a vez do mineiro e sujar o chão. A tarefa volta para a fila,
        // com uma pausa curta na coleta mineral. Isso evita registrar uma
        // conclusão de zero itens e deixa o trabalhador apto a apoiar uma obra
        // enquanto o armazenamento se recompõe.
        // Só o baú cheio de verdade pausa: pedra acima do teto por tipo sai da
        // galeria de propósito, e o mineiro segue atrás do minério.
        if (MinerHaul.chestIsFull(haul)) {
            VillageColonyMod.LOGGER.warn(
                    "Miner {} pauses — the stone from {} had nowhere to go,"
                            + " the chest that serves him is full; task returned to the queue",
                    villager.getUuid().toString().substring(0, 8),
                    job.target.toShortString());

            waitForStorage(villager.getUuid(), job);

            return;
        }

        // Não solta o alvo ainda. A posição é a âncora da busca de quedas:
        // quando a areia de cima chegar, o próximo ciclo limpa esta marca e
        // escolhe a nova frente já assentada.
        job.approach = null;
        job.progress = 0;
        job.required = 0;
        job.settling = 1;
        WorkTargets.clear(villager.getUuid());
    }

    /**
     * Encerra a tarefa quando o pedido foi atendido — 2026-09-09.
     *
     * <p><b>Ela não terminava.</b> Nada em produção comparava o que o
     * mineiro trouxe com o que a tarefa pediu: {@code task.amount()} era
     * lido por um lugar só no mod inteiro, o {@code MinerReport}, para
     * escrever a linha do log. O número era um enfeite, e a sessão de
     * 2026-09-06 mostrou o enfeite crescendo — <b>496 amostras com a meta
     * ultrapassada</b>, 442 delas no mesmo mineiro em
     * <i>"105 of 32 so far"</i>, cavando pedra que a colônia já tinha.
     *
     * <p>O ciclo da colônia sabia parar e não alcançava: {@code
     * ColonyCycle.cancelSatisfied} tira da fila o pedido que perdeu o
     * motivo, mas só o que <b>ainda não começou</b> — "quem já começou
     * termina", e quem já começou não tinha como terminar.
     *
     * <p>Aqui, e não a cada tique: a pergunta é feita com a pedra já
     * depositada, que é a fronteira em que o lenhador e o fabricante
     * também param — a pedra da vez não é interrompida, e é o que aquela
     * decisão do ciclo protege.
     *
     * <p>Chega com a tarefa em RESERVED no caso comum, e a transição é a
     * mesma que {@code TreeFelling.finishTask} faz pelo mesmo motivo:
     * {@code Task.complete} exige EXECUTING, e completar direto lançava
     * dentro do tick do servidor.
     */
    static void finishTask(UUID workerId, Job job) {
        if (job.task.state() == TaskState.RESERVED) {
            job.task.start();
        }

        TaskProgressWatch.progressed(job.task);
        job.task.complete();
        WorkerStrikes.worked(workerId, job.task);
        TaskChain.next(job.task);

        VillageColonyMod.LOGGER.info(
                "Miner {} filled the order — {} {} of the {} asked, and stopped",
                workerId,
                job.toward,
                job.wanted.name().toLowerCase(java.util.Locale.ROOT),
                job.task.amount());

        release(workerId, job);
    }

    /**
     * Devolve uma coleta que perdeu o destino físico sem transformá-la em
     * trabalho concluído. Não é uma greve: o descanso curto só impede que o
     * mesmo baú cheio seja tentado em todos os ciclos consecutivos.
     */
    private static void waitForStorage(UUID workerId, Job job) {
        job.task.release("no room in the chests for what it mined");
        VillageColonyMod.WORKERS.find(workerId)
                .ifPresent(worker -> worker.rest(job.task.requiredCapability()));
        MineClaims.stepAside(MineWorkSites.idOf(job.task.colonyId(), workerId), workerId);
        release(workerId, job);
    }

    /** Se a tarefa quer o bloco que cai (a coleta de areia ou de cascalho). */
    private static boolean wantsWhatFalls(Job job) {
        return MinecraftTypeAdapter.toItem(job.wanted)
                .map(item -> net.minecraft.block.Block.getBlockFromItem(item) instanceof net.minecraft.block.FallingBlock)
                .orElse(false);
    }

    /** Larga a pedra de agora e volta a procurar. */
    static void release(UUID workerId, Job job) {
        job.target = null;
        job.detour = null;
        job.approach = null;
        job.progress = 0;
        job.required = 0;
        job.settling = 0;
        job.stalled = 0;
        job.lease.reset();
        job.descent.reset();
        MineApproachPath.forget(workerId);

        // O guarda de imobilidade sobrevive a largar a pedra — E36. Ver
        // MinerSteps.startNextStone: largar não é andar, e este caminho é o mais
        // percorrido de todos, porque toda pedra cavada passa por ele.
        // Quem zera de verdade é o ramo de trabalho, logo antes do mine.

        WorkTargets.clear(workerId);
    }

    /**
     * Larga a pedra sem posição de trabalho que ele alcance — E1, 2026-10-08. Não é
     * desistência: a tarefa fica com ele e não conta para o descanso do ofício; a pedra
     * ganha a marca temporária e o cursor a pula, e a passagem seguinte escolhe outra.
     *
     * <p><b>Antes de largar, tenta o desvio</b> — P1 do plano de melhoria, 2026-10-15. O playtest da
     * 0.3.59 mostrou o mineiro encalhando a 4-5 blocos: 22× {@code NO_STANDING_POSITION}. O
     * {@code MineVein.roomBeside} (ADR-038 P6) já abre o pé ao lado no fluxo do cursor, mas não
     * quando a pedra é julgada de perto aqui. Quando faltava só o pé ({@link #worthRerouting}), cavar
     * a pedra vizinha abaixa o acesso e expõe o lugar de pé: o mineiro passa a mirar nela em vez de
     * recusar. Pé alto demais ({@code TOO_HIGH}) ou sem caminho não se resolvem cavando ao lado — aí
     * o contorno de sempre (marca + o cursor pula + a galeria vira).
     */
    static void passOver(ServerWorld world, UUID workerId, Job job, MiningTarget.Rejection why) {
        if (worthRerouting(why) && reroutedBeside(world, workerId, job)) {
            return;
        }

        VillageColonyMod.LOGGER.info(
                "Miner {} passes over the stone at {} — no work position it can reach ({})",
                workerId.toString().substring(0, 8), job.target.toShortString(), why);
        ActionJournal.action(workerId, "TARGET_REJECTED", "stone", 0, job.target, why.name());

        MineMarks.refuse(world, job.target);
        MineTrouble.couldNotReach(job.task.colonyId(), job.target);

        job.target = null;
        job.approach = null;
        job.judged = false;
        WorkTargets.clear(workerId);
    }

    /**
     * Se vale tentar cavar a pedra ao lado para abrir o pé, pelo motivo da recusa. Só
     * {@code NO_STANDING_POSITION}: cavar o vizinho abaixa o acesso e expõe um lugar de pé. Pé alto
     * demais ({@code TOO_HIGH}) não baixa cavando ao lado, e falta de caminho ({@code NO_PATH}) é
     * navegação, não geometria — os dois contornam. Lógica pura, provada em {@code MinerRerouteTest}.
     */
    static boolean worthRerouting(MiningTarget.Rejection why) {
        return why == MiningTarget.Rejection.NO_STANDING_POSITION;
    }

    /**
     * Se o desvio vale a pena para esta pedra — <b>não</b> quando ela está dentro de um beco.
     *
     * <p>Playtest 0.3.60 (15-10): numa parede/teto de caverna, {@link MineVein#roomBeside} escolhe um
     * vizinho que está na <b>mesma</b> região sem pé, e o desvio só troca {@code NO_STANDING} por
     * outro {@code NO_STANDING}/{@code TOO_HIGH} — dez desvios e zero progresso. Quando a vizinhança já
     * acumulou recusas ({@link MineMarks#isInADeadEndAt}, o beco), desviar fura a defesa do beco; deixa
     * o contorno agir (marca + o cursor pula + a galeria vira). Lógica pura, provada em
     * {@code MinerRerouteTest}.
     */
    static boolean rerouteWorthTryingAt(long now, BlockPos target) {
        return !MineMarks.isInADeadEndAt(now, target);
    }

    /**
     * Redireciona o alvo para a pedra ao lado que abre o pé, se houver — devolve {@code true} quando
     * desviou. O alvo e o approach são refeitos no padrão de {@code MinerSteps.startNextStone}.
     */
    private static boolean reroutedBeside(ServerWorld world, UUID workerId, Job job) {
        if (!rerouteWorthTryingAt(world.getTime(), job.target)) {
            return false;
        }

        Optional<Mine> mine = MinerWork.mineOf(job);

        if (mine.isEmpty()) {
            return false;
        }

        Optional<BlockPos> beside = MineVein.roomBeside(world, mine.get(), job.target);

        if (beside.isEmpty()) {
            return false;
        }

        if (!(world.getEntity(workerId) instanceof VillagerEntity miner)) {
            return false;
        }

        BlockPos stone = beside.get();
        MiningTarget.Verdict verdict = MiningTarget.judge(world, stone, miner.getBlockPos());

        if (!verdict.eligible()) {
            return false;
        }

        VillageColonyMod.LOGGER.info(
                "Miner {} reroutes to the stone beside at {} to open a footing for {}",
                workerId.toString().substring(0, 8), stone.toShortString(), job.target.toShortString());
        ActionJournal.action(workerId, "REROUTED", "stone", 0, stone, "beside");

        job.target = stone.toImmutable();
        job.approach = verdict.workPosition();
        job.judged = false;
        job.progress = 0;
        job.required = 0;
        job.stalled = 0;
        job.detour = null;
        WorkTargets.clear(workerId);

        return true;
    }

    /**
     * Devolve a tarefa quando o mineiro não chega à pedra.
     *
     * <p>O cursor da busca é esquecido junto: sem isso a passagem
     * seguinte reencontraria exatamente a mesma pedra inalcançável, que é
     * a roda que a Regra 9 fechou do lado do lenhador.
     */
    static void giveUp(ServerWorld world, UUID workerId, Job job, String why) {
        VillageColonyMod.LOGGER.info(
                "Miner {} gave up the stone at {} — {}. Task back to the queue. {}",
                workerId,
                job.target.toShortString(),
                why,
                world.getEntity(workerId) instanceof VillagerEntity villager
                        ? MinerReport.whyNotReached(world, villager, job.target)
                        : "the miner left the world");
        ActionJournal.action(workerId, "GAVE_UP", "stone", 0, job.target, why);
        // Ferro que a mina não tem descansa na colônia (IronRest, autor 2026-10-21).
        com.villagecolony.fabric.integration.IronRest.minerGaveUp(
                job.task.colonyId(), job.wanted, job.toward, job.collected, world.getTime());

        job.task.release(why);

        // Preso muito acima do nível da mina, duas vezes: a escada recomeça do topo (MineRestart, Regra 119).
        MineRestart.afterGiveUp(world, job.task.colonyId(), workerId);

        // <b>E a pedra ganha prazo</b> — E44, 2026-09-10. Segurar a
        // posição (logo abaixo) continua certo; segurar SEM PRAZO é o
        // laço que a sessão das 08:33 mediu: o mineiro gasta 2.400
        // tiques andando até ela, desiste, o outro assume o ramal e
        // recebe A MESMA pedra. Marcar vem antes de segurar de
        // propósito — quem lê a marca é a passagem seguinte, e ela
        // precisa achá-la já posta. Ver MineMarks.
        MineMarks.refuse(world, job.target);

        // E o ponto onde ele parou, se é uma descida — F-1, 2026-10-02. Ver
        // MineDescent: a pedra muda, o ponto onde a descida trava não. A mina não
        // fecha por isso (regra do autor, 2026-10-11): o ponto fica de castigo e o
        // mineiro cava outro caminho. Fechar a mina por uma descida travada fechou,
        // no playtest da 0.3.25, a mina boa por um buraco a 90 blocos dela.
        if (world.getEntity(workerId) instanceof VillagerEntity stuck
                && !StrandedEscape.isOut(world, stuck.getBlockPos())) {
            MineDescent.stoppedAt(world.getTime(), stuck.getBlockPos(), job.target);
        }

        // A posição volta para o cursor da galeria — 2026-08-27. Sem
        // isto o mod marchava pela ordem de cavar com o mundo intacto.
        MineTrouble.couldNotReach(job.task.colonyId(), job.target);

        release(workerId, job);

        // E a vez na mina, se havia uma — 2026-08-29. Um mineiro preso
        // num poço devolvia a tarefa e a pegava de volta para sempre,
        // enquanto o outro esperava do lado de fora. Ver MineClaims.
        MineClaims.stepAside(MineWorkSites.idOf(job.task.colonyId(), workerId), workerId);

        // E a pedra descansa para ele — ADR-010. A vez na mina resolve
        // dois mineiros disputando uma escada; não resolve a colônia
        // inteira sem pedra alcançável, que é quando ele precisa ir
        // ajudar noutra coisa em vez de repetir a mesma parede.
        //
        // <b>E passa pela porta única desde 2026-09-10</b>: a contagem de
        // desistências que tira o trabalhador do ofício mora no rest, e
        // chamá-lo por fora do WorkerStrikes deixaria o mineiro sem a
        // linha do relatório que as outras seis têm.
        WorkerStrikes.gaveUp(workerId, job.task);

        // O cursor da varredura de areia sai junto: sem isso a passagem
        // seguinte reencontraria exatamente a mesma areia inalcançável,
        // que é a roda que a Regra 9 fechou do lado do lenhador.
        SandGathering.forget(workerId);
    }
}
