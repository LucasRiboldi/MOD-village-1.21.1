package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.TreeHarvester;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O lenhador parado no caminho tenta um desvio antes de desistir da árvore —
 * P7b, autossuficiência, 2026-10-11 (o mesmo {@link DetourWalker} do mineiro,
 * ADR-025).
 *
 * <p>No playtest de 11-10 o lenhador passou 27% do expediente parado com
 * destino: a perna da caminhada ({@code WalkLegs}) parava num barranco ou num
 * tufo de folhas, e o guarda de imobilidade largava a árvore. O desvio abre o
 * caminho cavando, e o tronco da árvore nunca é cavado.
 */
final class LumberjackDetours {

    /** Desvios por árvore antes de o guarda decidir. */
    static final int PER_TREE = 2;

    private LumberjackDetours() {
    }

    /** Conduz ao tronco ou aciona a recuperação quando a caminhada não progride. */
    static LumberjackWork.Outcome approachTree(
            ServerWorld world, VillagerEntity villager, LumberjackWork.Job job, WorkerStorage storage) {
        if (WorkHours.isWorkTime(world, villager) && TreeChoice.noCloser(job, villager.getBlockPos())) {
            String why = TreeChoice.gotNoCloser(job.noCloser);
            return retryApproach(world, villager, job)
                    ? LumberjackWork.Outcome.WORKED
                    : recoverOrGiveUp(world, villager, job, storage, why);
        }
        // Copa baixa: a folha dos pés e da cabeça na coluna encostada sai ao chegar perto (Regra 324).
        if (TrunkStand.clear(world, villager, job.plan.base()) > 0) {
            job.stall.reset();
        }
        TreeApproach.walkTo(world, villager, job);
        return LumberjackWork.Outcome.WORKED;
    }

    /** Antes de cavar ou desistir, procura uma vez outro lado navegável junto ao tronco (Regras 232 e 277). */
    private static boolean retryApproach(ServerWorld world, VillagerEntity villager, LumberjackWork.Job job) {
        BlockPos tree = job.plan.base();
        if (job.triedAlternateStand || !villager.getBlockPos().isWithinDistance(tree, WalkLegs.LEG)) {
            return false;
        }
        job.triedAlternateStand = true;

        BlockPos previous = TreeApproach.standFor(world, job);
        Optional<BlockPos> alternate = TreeApproach.reachableSide(world, villager, tree, previous);
        if (alternate.isEmpty()) {
            return false;
        }

        job.alternateStand = alternate.get();
        job.stall.reset();
        job.stalled = 0;
        job.noCloser = 0;
        job.closest = Double.MAX_VALUE;
        TreeApproach.walkTo(world, villager, job);
        return true;
    }

    /** Regras 576, 622 e 819: sem caminho, tenta outra árvore sem devolver o pedido; na terceira falha, corta esta de longe. */
    static LumberjackWork.Outcome recoverOrGiveUp(ServerWorld world, VillagerEntity villager,
            LumberjackWork.Job job, WorkerStorage storage, String why) {
        if (TreeChoice.shouldMarkUnreachable(job) && !job.fromAfar && TreeApproach.failedEnough(world, job.plan.base())) {
            TreeApproach.fellFromAfar(villager, job); // Regra 622
            return LumberjackWork.Outcome.WORKED;
        }
        if (TreeChoice.shouldMarkUnreachable(job) && TreeChoice.canSwitchTree(job, job.plan.base())) {
            TreeHarvester.Plan blocked = job.plan;
            LumberjackWork.Outcome result = TreeChoice.tryNearbyTree(world, villager, job, storage);
            if (job.plan != blocked || result == LumberjackWork.Outcome.DONE) {
                leaveIntactTree(world, villager, blocked);
                if (job.plan == blocked) {
                    job.plan = null;
                }
                TreeApproach.pause(world, blocked.base(), TreeHarvester.trunkOf(world, blocked.base()));
                job.stall.reset();
                return result;
            }
            if (job.rest.leavesTree()) {
                leaveForAnother(world, villager, job, why);
                return LumberjackWork.Outcome.WORKED;
            }
        }
        return giveUp(world, villager, job, why);
    }

    /** Sem outra árvore ao lado, ele deixa esta de lado e procura mais longe com o mesmo pedido (Regra 819). */
    private static void leaveForAnother(ServerWorld world, VillagerEntity villager, LumberjackWork.Job job, String why) {
        BlockPos tree = job.plan.base();

        TreeMarks.markUnreachable(world, tree);
        leaveIntactTree(world, villager, job.plan);
        job.plan = null;
        job.stall.reset();
        job.stalled = 0;
        WorkTargets.clear(villager.getUuid());
        ActionJournal.action(villager.getUuid(), "SET_ASIDE", "tree", 0, tree, why);
        VillageColonyMod.LOGGER.info("Lumberjack {} {} on the tree at {} — it looks for another one rule=819",
                LumberjackReport.shortId(villager.getUuid()), why, tree.toShortString());
    }

    /** Um plano intacto sai sem acionar a finalização reservada ao corte em andamento. */
    private static void leaveIntactTree(ServerWorld world, VillagerEntity villager, TreeHarvester.Plan plan) {
        world.setBlockBreakingInfo(villager.getId(), plan.blocks().getFirst(), -1);
        TreeClaims.unclaim(plan);
    }

    /**
     * Devolve à fila a tarefa de um lenhador que parou de andar.
     *
     * <p>Mesmo desfecho do trabalhador sem baú, e pelo mesmo motivo: a
     * tarefa continua fazendo sentido, e quem não a fará é este
     * trabalhador. Solta o tronco reservado, apaga o destino para o
     * aldeão voltar à agenda Vanilla, e diz o que houve — este caminho
     * em silêncio seria indistinguível de trabalho acontecendo, que é a
     * forma que o E1 assume toda vez que reaparece.
     *
     * <p><b>E o motivo vem de quem desistiu</b> — 2026-09-09. A linha
     * imprimia {@link TreeChoice#stallLimit}, que é a <b>constante</b>: ela dizia
     * <i>"made no progress for 2400 work ticks"</i> em desistências
     * separadas por 600 tiques, e a mesma frase saía para os dois
     * guardas — o de imobilidade, que fala aos 300, e o de travamento,
     * que fala aos 2.400. Oito vezes de diferença com o mesmo texto.
     * Quase mandou procurar o defeito no guarda em vez de no castigo,
     * na sessão de 09-05.
     *
     * <p>É o molde que o mineiro já usa: {@code MinerDetours.giveUp} recebe
     * o motivo pronto de quem o chamou, com o número que aquele guarda
     * de fato contou.
     *
     * @param why o que aconteceu, com o contador de verdade — não a
     *     constante do limite
     */
    private static LumberjackWork.Outcome giveUp(
            ServerWorld world, VillagerEntity villager, LumberjackWork.Job job, String why) {

        UUID workerId = villager.getUuid();
        BlockPos target = job.plan == null ? null : job.plan.base();
        job.task.release(why);

        WorkTargets.clear(workerId);

        VillageColonyMod.LOGGER.info(
                "Worker {} {}{} — wood task returned to the queue",
                LumberjackReport.shortId(workerId),
                why,
                job.plan == null
                        ? " while looking for a tree"
                        : " on the tree at " + job.plan.base().toShortString());

        if (TreeChoice.shouldMarkUnreachable(job)) {
            // A outra metade da Regra 9, e o que fecha o G2. Soltar a
            // tarefa sem esquecer a árvore troca de trabalhador e não de
            // problema: a busca é determinística a partir do centro, essa
            // árvore continua sendo a mais próxima, e o substituto anda
            // até ela para travar no mesmo lugar.
            TreeMarks.markUnreachable(world, job.plan.base());
            leaveIntactTree(world, villager, job.plan);
            job.plan = null;
        }

        // E a madeira descansa para ele — ADR-010. Esquecer a árvore
        // manda o lenhador para a seguinte; quando é a floresta inteira
        // que não se alcança, a seguinte também não vai render, e o que
        // faz a colônia continuar produzindo é ele mudar de foco.
        //
        // <b>Pela porta única desde 2026-09-10</b> — ver WorkerStrikes.
        WorkerStrikes.gaveUp(workerId, job.task, target);

        return LumberjackWork.Outcome.DONE;
    }

    /**
     * Tenta um desvio até a perna ou o pé da árvore de agora.
     *
     * @return se o desvio começou — então quem chamou não desiste
     */
    static boolean tryDetour(ServerWorld world, VillagerEntity villager, LumberjackWork.Job job, String why) {
        if (job.plan == null) {
            return false;
        }
        if (retryApproach(world, villager, job)) {
            return true;
        }

        BlockPos tree = job.plan.base();

        if (!tree.equals(job.detourTree)) {
            job.detourTree = tree;
            job.detours = 0;
        }

        if (job.detours >= PER_TREE) {
            return false;
        }

        job.detours++;

        BlockPos stand = TreeApproach.standFor(world, job);
        BlockPos aim = WorkTargets.of(villager.getUuid())
                .filter(target -> !target.equals(tree))
                .orElse(stand);
        boolean leg = !aim.equals(stand);

        Optional<DetourWalker> walker = DetourWalker.plan(world, villager.getUuid(), villager.getBlockPos(), aim,
                feet -> leg ? feet.equals(aim) : feet.isWithinDistance(tree, LumberjackWork.REACH),
                Set.of(tree), false);

        if (walker.isEmpty()) {
            return false;
        }

        job.detour = walker.get();
        job.stall.reset();
        job.stalled = 0;

        VillageColonyMod.LOGGER.info("Lumberjack {} takes a detour of {} steps to {} — {}",
                villager.getUuid().toString().substring(0, 8), walker.get().steps(), aim.toShortString(), why);

        return true;
    }

    /**
     * Um tique do desvio em curso.
     *
     * @return se o desvio usou o tique — então quem chamou não anda nem corta
     */
    static boolean tick(ServerWorld world, VillagerEntity villager, LumberjackWork.Job job, WorkerStorage storage) {
        if (job.detour == null) {
            return false;
        }

        if (!WorkHours.isWorkTime(world, villager)) {
            return true;
        }

        DetourWalker.Status status = job.detour.tick(world, villager, storage.chestPosition());

        if (status == DetourWalker.Status.WALKING) {
            return true;
        }

        VillageColonyMod.LOGGER.info("Lumberjack {} {} its detour at {} — {} dug, {} placed",
                villager.getUuid().toString().substring(0, 8),
                status == DetourWalker.Status.DONE ? "is through" : "gave up",
                villager.getBlockPos().toShortString(), job.detour.dug(), job.detour.placed());

        job.detour = null;
        job.stall.reset();
        job.stalled = 0;

        return false;
    }
}
