package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.PublicChests;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.TreeHarvester;
import net.minecraft.block.BlockState;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.world.chunk.WorldChunk;
import com.villagecolony.core.task.model.TaskState;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.BlockBreakTime;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Derrubar o bloco e guardar o que ele deu.
 *
 * <p>Saiu de {@code LumberjackWork} em 2026-08-20, quando ele passou de
 * mil e duzentas linhas. É o único lugar do lenhador que <b>escreve no
 * mundo</b>, e isso é o que o torna um assunto: escolher árvore, andar
 * até ela e contar o que se está fazendo não derrubam nada.
 *
 * <p>A Regra 2 mora aqui — a velocidade de um jogador com machado de
 * ferro — e a Regra 1 encosta nela: o baú confere espaço antes de o
 * bloco sair do mundo, porque um tronco derrubado sem onde caber é item
 * perdido (o E3 do §17).
 */
public final class TreeFelling {

    private TreeFelling() {
    }

    /**
     * Quantos estágios de rachadura o cliente conhece.
     *
     * <p>Vanilla desenha de 0 a 9. Sem isso a Regra 2 seria invisível:
     * o jogador veria um aldeão parado ao lado de uma árvore que some
     * sozinha meio minuto depois.
     */
    private static final int BREAKING_STAGES = 10;

    /** De quantos em quantos ticks o braço balança. */
    private static final int SWING_INTERVAL = 5;

    /**
     * Um tick de machado no bloco da vez.
     *
     * <p>O contador sobe; quando alcança o que o bloco pede, o bloco cai
     * e o que ele deu vai direto para o baú. É o único ponto do mod que
     * escreve no mundo a cada tick, e escreve um bloco por lenhador —
     * o custo por tick tem de continuar cabendo num tick.
     */
    static void chop(
            ServerWorld world, VillagerEntity villager, LumberjackWork.Job job, WorkerStorage storage) {

        BlockPos pos = job.currentBlock();
        BlockState state = stateAt(world, pos);

        if (state == null) {
            // Chunk descarregado no meio da colheita. Esperar é melhor
            // que pular: o bloco continua lá, e o aldeão também.
            return;
        }

        if (job.required == 0) {
            job.required = BlockBreakTime.ticksFor(world, pos, state, villager);
        }

        job.progress++;

        if (job.progress % SWING_INTERVAL == 1) {
            villager.swingHand(Hand.MAIN_HAND);
        }

        if (job.progress < job.required) {
            world.setBlockBreakingInfo(
                    villager.getId(), pos, job.progress * BREAKING_STAGES / job.required);

            return;
        }

        // Rachadura apagada antes de o bloco sair: um estágio deixado
        // para trás fica desenhado no ar até o cliente recarregar.
        world.setBlockBreakingInfo(villager.getId(), pos, -1);

        List<ItemStack> drops = TreeHarvester.breakOne(world, job.plan, pos);
        TaskProgressWatch.progressed(job.task);

        job.collected += countLogs(drops, job.plan);

        deposit(world, storage, pos, drops);

        job.index++;
        if (job.isBetweenTrees()) {
            TreeApproach.felled(world, job.plan.base());
        }
        job.progress = 0;
        job.required = 0;
        job.stalled = 0;

        // <b>E o guarda de imobilidade também</b> — 2026-09-12. O lenhador
        // era a única das seis profissões que não zerava aqui: o
        // construtor, o fabricante, o fazendeiro, o mineiro e o pastor
        // sempre zeraram, e a javadoc do {@code WorkStall#reset} já dizia
        // onde é o lugar — <i>"o ramo em que a profissão age sobre o
        // alvo"</i>.
        //
        // <b>A falta era grave porque cortar árvore é ficar parado.</b> O
        // guarda pergunta "o aldeão saiu do bloco?" e dispara aos 300
        // tiques; uma cerejeira de 180 blocos leva mais que isso de pé no
        // mesmo lugar. O autor viu em jogo: <i>"block 38 of 180"</i> e
        // expulso, <i>"block 6 of 61"</i> e expulso — sempre a um ou zero
        // blocos da árvore.
        //
        // E o resto não voltava: a desistência marca a árvore como
        // inalcançável, a copa decai nos 6.000 tiques de castigo, e o
        // tronco órfão vira "logs without a living canopy", que é recusa
        // definitiva. Era a madeira da colônia indo embora tora por tora,
        // e o construtor parando por falta de oak_log.
        //
        // Quebrar um bloco é a prova de que ele não está congelado.
        job.stall.reset();
    }

    /**
     * Nenhuma árvore madura ao alcance: o viveiro planta em lote (uma muda a cada cinco minutos deu 15
     * toras em 33 minutos numa vila sem árvore natural), e quem já cortou fecha a tarefa CONCLUÍDA com
     * o que rendeu — Regra 120. Quem não cortou nada espera o bosque crescer.
     */
    static LumberjackWork.Outcome noTreeInReach(
            net.minecraft.server.world.ServerWorld world, net.minecraft.entity.passive.VillagerEntity villager,
            LumberjackWork.Job job) {
        LumberjackNursery.plantBatchIfItIsTime(world, job.task.colonyId(), job.center);

        if (job.collected > 0 || TreeOrders.isOrder(job.task)) {
            closeEmptied(job, villager.getUuid());

            return LumberjackWork.Outcome.DONE;
        }

        return LumberjackWork.Outcome.SEARCHED;
    }

    /** Fecha a tarefa como concluída: nenhuma árvore madura no alcance, e ele já cortou — Regra 120. */
    static void closeEmptied(LumberjackWork.Job job, UUID workerId) {
        if (job.task.state() == com.villagecolony.core.task.model.TaskState.RESERVED) {
            job.task.start();
        }

        TaskProgressWatch.progressed(job.task);
        job.task.complete();
        WorkerStrikes.worked(workerId, job.task);
        TaskChain.next(job.task);
        WorkTargets.clear(workerId);

        VillageColonyMod.LOGGER.info(
                "Worker {} closed the wood task — no mature tree left in reach, {} logs this task",
                LumberjackReport.shortId(workerId), job.collected);
    }

    /**
     * Encerra a tarefa por baú cheio.
     *
     * <p>É o fim previsto pela Regra 1, e não uma falha. A linha diz
     * quanto a tarefa rendeu porque é a única prova em jogo de que o
     * trabalho contínuo aconteceu — sem ela, um lenhador que trabalhou
     * dez minutos e um que nunca achou árvore produzem o mesmo silêncio.
     *
     * <p>Pode chegar aqui com a tarefa ainda RESERVED, e é o caso comum
     * da Regra 1: o baú termina quase cheio, o ciclo seguinte abre um
     * pedido do tamanho do espaço que sobrou, e a primeira árvore que o
     * lenhador olha já não cabe. Ele encerra sem ter derrubado nada, e
     * {@code Task.complete} exige EXECUTING — completar direto lançava
     * dentro do tick do servidor e derrubava o mundo. A transição é a
     * mesma que {@code startNextTree} faz ao começar uma árvore.
     */
    static void finishTask(LumberjackWork.Job job, UUID workerId, WorkerStorage storage, int room) {
        if (job.task.state() == TaskState.RESERVED) {
            job.task.start();
        }

        TaskProgressWatch.progressed(job.task);
        job.task.complete();
        WorkerStrikes.worked(workerId, job.task);
        TaskChain.next(job.task);

        // Tarefa cumprida, aldeão liberado. É a cessão imediata da
        // ADR-004 §5: sem destino, a task do Brain para e ele volta à
        // rotina Vanilla no mesmo tick.
        WorkTargets.clear(workerId);

        VillageColonyMod.LOGGER.info(
                "Worker {} filled the chest — {} logs collected, {} more would fit",
                storage.workerId(),
                job.collected,
                room);
    }

    /**
     * Fecha um plano e devolve sua reserva. Quando todos os troncos já saíram,
     * recompõe a muda na borda no ritmo do viveiro.
     *
     * <p>Os troncos vêm antes da copa no plano. Portanto, terminar uma tarefa
     * entre o último tronco e a última folha ainda pode repor a árvore sem
     * plantar sob um tronco que continua de pé.
     */
    static void closePlan(ServerWorld world, UUID workerId, LumberjackWork.Job job) {
        if (job.plan != null && job.index < job.plan.logs()) {
            finishTheTrunk(world, workerId, job);
        }

        if (job.plan != null && job.index >= job.plan.logs()) {
            // O galho solto e a copa que ia apodrecer saem também (Regra 378).
            List<ItemStack> leftovers = com.villagecolony.fabric.integration.TreeLeftovers.clear(world, job.plan);
            Optional<WorkerStorage> storage = VillageColonyMod.STORAGES.of(workerId);

            if (storage.isPresent()) {
                deposit(world, storage.get(), job.plan.base(), leftovers);
            } else {
                leftovers.forEach(stack -> PublicChests.store(
                        world, job.task.colonyId(), job.plan.base(), stack.getItem(), stack.getCount()));
            }

            // A muda da árvore longe vai para o bosque perto da vila — regra do autor, 2026-10-11.
            replant(world, job);

            // O viveiro da borda é dele desde 2026-09-30 — decisão do
            // autor, que o tirou do fazendeiro. Depois de cada árvore
            // inteira, uma muda nova na borda, no ritmo do viveiro.
            LumberjackNursery.plantIfItIsTime(world, job.task.colonyId(), job.center);
        }

        // O pedaço de chunk descarregado segura o resto do tronco: a vila lembra dele (Regra 498).
        remember(job);
        TreeClaims.unclaim(job.plan);
    }

    /** Guarda a próxima tora de um tronco cortado pela metade entre as árvores conhecidas da vila (Regra 498). */
    static void remember(LumberjackWork.Job job) {
        if (job.plan != null && job.index > 0 && job.index < job.plan.logs()) {
            com.villagecolony.fabric.integration.VillageTrees.rememberTree(job.task.colonyId(), job.currentBlock());
        }
    }

    /**
     * Derruba os troncos que ficaram de pé quando a tarefa acabou no meio da árvore —
     * regra do autor, 2026-10-12: árvore pela metade não pode. O que eles dão vai para o
     * baú do lenhador e, sem lugar, para os baús públicos.
     */
    private static void finishTheTrunk(ServerWorld world, UUID workerId, LumberjackWork.Job job) {
        int felled = 0;

        while (job.index < job.plan.logs()) {
            BlockPos pos = job.currentBlock();
            BlockState state = stateAt(world, pos);

            if (state == null) {
                return;
            }

            if (state.isIn(net.minecraft.registry.tag.BlockTags.LOGS)) {
                List<ItemStack> drops = TreeHarvester.breakOne(world, job.plan, pos);
                Optional<WorkerStorage> storage = VillageColonyMod.STORAGES.of(workerId);

                if (storage.isPresent()) {
                    deposit(world, storage.get(), pos, drops);
                } else {
                    drops.forEach(stack -> PublicChests.store(
                            world, job.task.colonyId(), pos, stack.getItem(), stack.getCount()));
                }

                felled++;
            }

            job.index++;
        }

        if (felled > 0) {
            VillageColonyMod.LOGGER.info("Worker {} finished the tree it had started — {} logs left standing were felled",
                    workerId.toString().substring(0, 8), felled);
        }
    }

    /**
     * Põe no baú do lenhador tudo o que o bloco deu.
     *
     * <p>Tronco, muda, maçã, graveto: o que a tabela de loot der. A
     * colônia só conta os troncos, e os outros ficam no baú sem contagem
     * — o que não é perda, é a regra de sempre: item fora da lista
     * continua no baú, apenas não é contado.
     *
     * <p><b>Mas não contado é diferente de inofensivo, e foi o que
     * 2026-09-04 ensinou.</b> Vara e maçã não são {@code ResourceType}
     * nenhum, então nenhum trabalhador as retira e nenhuma meta as
     * enxerga — e cada uma ocupa um slot para sempre. O baú do lenhador
     * assoreia, o espaço de madeira dele só desce, e ao chegar a zero ele
     * morre em definitivo: naquela sessão foram cinquenta e nove ciclos
     * sem derrubar nada e vinte e quatro troncos destruídos aqui dentro.
     *
     * <p>A saída fica no baú pessoal, conforme ADR-001 §7. Vara e maçã
     * ainda podem assorear esse baú; dar consumidor ou descarte a esses
     * itens continua em aberto (E38). Se não houver espaço, o drop fica
     * no mundo em vez de ser transferido para outro ofício.
     */
    static void deposit(
            ServerWorld world, WorkerStorage storage,
            BlockPos position, List<ItemStack> drops) {

        for (ItemStack stack : drops) {
            int leftOver = ChestDepositor.deposit(
                    world, storage.chestPosition(), stack.getItem(), stack.getCount());

            if (leftOver == 0) {
                continue;
            }

            // Sem lugar no baú do ofício, o resto vai para os baús públicos (autor, 2026-10-12).
            int stillLeft = leftOver;
            leftOver = VillageColonyMod.WORKERS.find(storage.workerId())
                    .map(worker -> PublicChests.store(world, worker.colonyId(), position, stack.getItem(), stillLeft))
                    .orElse(leftOver);

            if (leftOver == 0) {
                continue;
            }

            world.spawnEntity(new ItemEntity(
                    world,
                    position.getX() + 0.5,
                    position.getY() + 0.5,
                    position.getZ() + 0.5,
                    new ItemStack(stack.getItem(), leftOver)));

            VillageColonyMod.LOGGER.warn(
                    "Worker {} chest had no room mid-harvest — dropped {} of {} at {}",
                    storage.workerId(),
                    leftOver,
                    stack.getItem(),
                    position);
        }
    }

    /** A muda volta para a base, a não ser que a árvore tenha saído de vez (Regras 510 e 511) ou a muda vá para o bosque. */
    static void replant(ServerWorld world, LumberjackWork.Job job) {
        if (!TreeOrders.keepsClear(job.task, job.plan.base())
                && !VillageGrove.takesTheSapling(world, job.task.colonyId(), job.plan.base())) {
            TreeHarvester.finish(world, job.plan);
        }
    }

    /** Quantos troncos havia no que este bloco deu. */
    private static int countLogs(List<ItemStack> drops, TreeHarvester.Plan plan) {
        Item log = plan.species().log().asItem();
        int logs = 0;

        for (ItemStack stack : drops) {
            if (stack.isOf(log)) {
                logs += stack.getCount();
            }
        }

        return logs;
    }

    /**
     * O estado de um bloco, ou {@code null} se o chunk não está
     * carregado.
     *
     * <p>Nunca {@code world.getBlockState} direto. Ele carrega o chunk
     * que faltar, e do tick do servidor isso significa gerar terreno
     * dentro do laço. Ver §11.
     */
    static BlockState stateAt(ServerWorld world, BlockPos pos) {
        WorldChunk chunk = world.getChunkManager()
                .getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);

        return chunk == null ? null : chunk.getBlockState(pos);
    }
}
