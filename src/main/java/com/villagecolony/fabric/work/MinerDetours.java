package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.movement.DetourMoves;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.work.MinerWork.Job;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O mineiro que não chega cava o próprio caminho — ADR-025, fase 2.
 *
 * <p>Antes, os três guardas do {@code MinerSteps} (parado, sem se aproximar,
 * andando demais) levavam direto ao {@code giveUp}: a pedra ganhava marca, o
 * mineiro largava a tarefa, e se estava preso, ficava. Agora o primeiro
 * tropeço pede um desvio ao {@code DetourPlanner}: até algum lugar de onde a
 * picareta alcance a pedra, cavando rocha e pondo pedregulho onde falta chão.
 * Só quando nem o desvio chega é que a desistência de sempre vale.
 *
 * <p>Dois desvios por pedra, no máximo: o segundo cobre o mundo que mudou
 * durante o primeiro; um terceiro seria insistir na pedra que o mundo recusa,
 * e para isso já existe a marca do E44.
 */
public final class MinerDetours {

    /** Desistências seguidas num ramal, sem pedra cavada entre elas, antes de ele acabar. */
    static final int UNREACHABLE_BEFORE_DONE = 3;

    static final int PER_TARGET = 2;

    /**
     * Os desvios por pedra em vigor — o teste do prazo (E44) os zera para medir
     * só o prazo: desde 2026-10-02 (A-5) o mineiro cria a pedra que falta, e o
     * desvio que antes falhava por falta de pedregulho agora anda.
     */
    private static int perTarget = PER_TARGET;

    /** Para a bateria: quantos desvios por pedra. */
    public static void allowDetoursPerTarget(int detours) {
        perTarget = detours;
    }

    public static void restoreDetours() {
        perTarget = PER_TARGET;
    }

    private MinerDetours() {
    }

    /**
     * Tenta um desvio até a pedra de agora.
     *
     * @return se o desvio começou — então quem chamou não desiste
     */
    static boolean tryDetour(ServerWorld world, VillagerEntity villager, Job job, String why) {
        if (job.target == null || job.detours >= perTarget) {
            return false;
        }

        job.detours++;

        BlockPos stone = job.target;
        BlockPos aim = aimFor(villager.getUuid(), stone);

        // Regra do autor de 2026-10-22: nada de piso no ar para fora da montanha (MinerTerrain), e se
        // precisar construir, desce antes de ir de lado (DetourMoves.Costs.MINER). Nos níveis do topo, nada de
        // túnel fora do desenho da mina (Regra 348).
        MineDigLimit limit = MineDigLimit.of(world, MinerWork.mineIdOf(job));
        Optional<DetourWalker> walker = DetourWalker.plan(
                world,
                villager.getUuid(),
                villager.getBlockPos(),
                aim,
                feet -> reached(feet, aim, stone),
                Set.of(stone),
                false,
                at -> limit.over(MinerTerrain.of(at)),
                false,
                DetourMoves.Costs.MINER);

        if (walker.isEmpty()) {
            VillageColonyMod.LOGGER.info(
                    "Miner {} found no detour to {} within {} blocks — {}",
                    villager.getUuid().toString().substring(0, 8),
                    aim.toShortString(),
                    com.villagecolony.core.movement.DetourPlanner.RADIUS,
                    why);

            return false;
        }

        job.detour = walker.get();
        job.stall.reset();
        job.lease.reset();
        job.descent.reset();
        job.stalled = 0;

        VillageColonyMod.LOGGER.info(
                "Miner {} takes a detour of {} steps to {} — {}",
                villager.getUuid().toString().substring(0, 8),
                walker.get().steps(),
                aim.toShortString(),
                why);

        return true;
    }

    /** O desvio e local: primeiro alcanca a perna atual, depois a pedra. */
    static BlockPos aimFor(UUID workerId, BlockPos stone) {
        return WorkTargets.of(workerId)
                .filter(target -> !target.equals(stone))
                .orElse(stone);
    }

    private static boolean reached(BlockPos feet, BlockPos aim, BlockPos stone) {
        if (!aim.equals(stone)) {
            return feet.equals(aim);
        }

        return !feet.equals(stone)
                && MinerReach.isWithinReach(
                        feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, stone);
    }

    /**
     * Um tique do desvio em curso.
     *
     * @return se o desvio usou o tique — então quem chamou não anda nem cava
     */
    static boolean tick(ServerWorld world, VillagerEntity villager, Job job, WorkerStorage storage) {
        if (job.detour == null) {
            return false;
        }

        if (!WorkHours.isWorkTime(world, villager)) {
            return true;
        }

        DetourWalker walker = job.detour;
        DetourWalker.Status status = walker.tickMining(world, villager, storage.chestPosition());

        if (status == DetourWalker.Status.WALKING) {
            return true;
        }

        job.detour = null;
        job.stall.reset();
        job.lease.reset();
        job.descent.reset();
        job.stalled = 0;

        boolean access = job.accessDetour;

        job.accessDetour = false;

        if (status == DetourWalker.Status.DONE) {
            VillageColonyMod.LOGGER.info(
                    "Miner {} is through its detour at {} — {} dug, {} placed",
                    villager.getUuid().toString().substring(0, 8),
                    villager.getBlockPos().toShortString(),
                    walker.dug(),
                    walker.placed());

            if (access) {
                MineAccess.dug(MinerWork.mineIdOf(job), villager.getBlockPos());
            }

            return false;
        }

        UUID mine = MinerWork.mineIdOf(job);
        String why = "its detour failed — " + walker.why();

        if (access) {
            MineAccess.failed(mine, "the tunnel stopped — " + walker.why());
            giveUpOnAccess(world, villager, job, aimFor(villager.getUuid(), job.target), why);
            return true;
        }

        Optional<BlockPos> down = MineEntrance.legDown(world, mine, villager.getBlockPos(), job.target);
        if (down.isPresent()) {
            giveUpOnAccess(world, villager, job, down.get(), why);
        } else {
            giveUp(world, villager.getUuid(), job, why);
        }

        return true;
    }

    /**
     * A descida que ele não alcança andando vira descida cavada (Regra 336): o alvo da descida é o próprio pé, fica
     * embaixo dele ou dentro da rocha, e ele cava o próximo degrau rumo à pedra.
     *
     * @return se a descida cavada começou
     */
    static boolean digTheWayDown(ServerWorld world, VillagerEntity villager, Job job, BlockPos leg) {
        BlockPos feet = villager.getBlockPos();

        if (!MineStepDown.cannotWalkTo(world, feet, leg)) {
            return false;
        }

        // Na escadaria circular o caminho é todo do plano e já está aberto até a frente de corte: ele anda (Regra 468).
        if (MineWorkSites.byIdOrPrimary(MinerWork.mineIdOf(job)).filter(mine -> mine.shaft().isCircle()).isPresent()) {
            return false;
        }

        MineDigLimit limit = MineDigLimit.of(world, MinerWork.mineIdOf(job));
        Optional<MineStepDown> descent = MineStepDown.start(world, feet, job.target,
                MineStepDown.heading(feet, job.target, villager.getHorizontalFacing()),
                cell -> limit.mayCut(MinecraftTypeAdapter.toColonyPos(cell)));

        if (descent.isEmpty()) {
            return false;
        }

        job.stepDown = descent.get();
        WorkTargets.clear(villager.getUuid());

        VillageColonyMod.LOGGER.info(
                "Miner {} digs the way down from {} toward the stone at {} — the walk led to {}",
                villager.getUuid().toString().substring(0, 8), feet.toShortString(), job.target.toShortString(),
                leg.toShortString());

        return true;
    }

    /**
     * Um tique da descida cavada em curso. Enquanto ele cava, os guardas de travamento esperam: cavar é sair do lugar.
     *
     * @return se a descida usou o tique
     */
    static boolean stepDown(ServerWorld world, VillagerEntity villager, Job job, WorkerStorage storage) {
        if (job.stepDown == null) {
            return false;
        }

        if (!WorkHours.isWorkTime(world, villager)) {
            return true;
        }

        MineStepDown descent = job.stepDown;
        MineStepDown.Status status = descent.tick(world, villager, storage.chestPosition());

        job.stall.reset();
        job.lease.reset();
        job.descent.reset();
        job.stalled = 0;

        if (status == MineStepDown.Status.DIGGING) {
            return true;
        }

        job.stepDown = null;

        if (status == MineStepDown.Status.DONE) {
            ActionJournal.action(villager.getUuid(), "DUG_STAIRS", "stairs", descent.steps(), villager.getBlockPos(),
                    descent.dug() + " dug, " + descent.placed() + " floor");
            VillageColonyMod.LOGGER.info("Miner {} dug {} steps down to {} — {} dug, {} floor placed",
                    villager.getUuid().toString().substring(0, 8), descent.steps(),
                    villager.getBlockPos().toShortString(), descent.dug(), descent.placed());

            return false;
        }

        giveUpOnAccess(world, villager, job, descent.feet(), "its dug way down stopped — " + descent.why());

        return true;
    }

    /**
     * Um guarda de travamento disparou: primeiro o desvio, depois a desistência
     * — ADR-025, fase 2. Ver MinerDetours.
     */
    static void stuck(ServerWorld world, VillagerEntity villager, Job job,
            Optional<BlockPos> down, String why) {
        if (tryDetour(world, villager, job, why)) {
            return;
        }

        giveUpStuck(world, villager, job, down, why);
    }

    /** Regra 573. O prazo de progresso na rota já venceu. O próximo mineiro pode assumir o ramal. */
    static void giveUpStuck(ServerWorld world, VillagerEntity villager, Job job,
            Optional<BlockPos> down, String why) {
        Optional<BlockPos> way = WorkTargets.of(villager.getUuid())
                .filter(target -> target.getY() - villager.getBlockY() >= MinerSteps.CLIMB_OUT_BELOW);
        boolean belowItsWay = way.isPresent();
        Optional<MineArm> arm = MineDigging.armOf(job.task.colonyId(), villager.getUuid());

        if (down.isPresent()) {
            giveUpOnAccess(world, villager, job, down.get(), why);
        } else {
            giveUp(world, villager.getUuid(), job, why);
        }

        // O ramal cuja pedra ninguém alcança acaba: sem isso o nível não descia nunca e a
        // mina morria com um ramal só aberto (playtest 0.3.32, 11 desistências, 0 cavado).
        if (down.isEmpty() && arm.isPresent() && !arm.get().isDone()
                && arm.get().blockedAgain(UNREACHABLE_BEFORE_DONE)) {
            VillageColonyMod.LOGGER.info("Mine {} closes a branch after {} stones nobody could reach — {}",
                    job.task.colonyId().toString().substring(0, 8), UNREACHABLE_BEFORE_DONE, why);
        }

        // Dois ou mais abaixo de para onde ia, sem desvio, e perto dele ou debaixo da terra (Regra 548): aldeão sobe um, e devolver a
        // tarefa o deixava girando no mesmo buraco a cada pega (playtest 0.3.31, "5 blocks
        // below it and unable to climb"). A fuga do encalhado o tira de lá.
        if (belowItsWay && (!StrandedWorkers.isFar(way.get(), villager.getBlockPos())
                || !StrandedEscape.isOut(world, villager.getBlockPos()))) {
            StrandedWorkers.strandBelow(villager.getUuid(), villager.getBlockPos(), way.get(),
                    "below its way and unable to climb", world.getTime());
        }
    }

    /**
     * Devolve a tarefa quando o mineiro não chega à pedra.
     *
     * <p>O cursor da busca é esquecido junto: sem isso a passagem
     * seguinte reencontraria exatamente a mesma pedra inalcançável, que é
     * a roda que a Regra 9 fechou do lado do lenhador.
     */
    static void giveUp(ServerWorld world, UUID workerId, Job job, String why) {
        giveUp(world, workerId, job, why, true);
    }

    /** Uma falha no acesso da mina pertence ao percurso deste aldeão (Regra 29). */
    static void giveUpOnAccess(ServerWorld world, VillagerEntity villager, Job job, BlockPos leg, String why) {
        UUID worker = villager.getUuid();
        UUID mine = MineWorkSites.idOf(job.task.colonyId(), worker);
        BlockPos origin = villager.getBlockPos();
        MineApproachPath.blocked(world.getTime(), worker, mine, origin);
        ActionJournal.action(worker, "SET_ASIDE", "mine_access", 0, leg, why);
        giveUp(world, worker, job, "mine access at " + leg.toShortString() + ": " + why,
                !MineEntrance.outsideTheShaft(world, mine, origin));
    }

    private static void giveUp(ServerWorld world, UUID workerId, Job job, String why, boolean reachedMine) {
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
        if (reachedMine) {
            com.villagecolony.fabric.integration.IronRest.minerGaveUp(
                    job.task.colonyId(), job.wanted, job.toward, job.collected, world.getTime());
        }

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
        if (reachedMine) {
            MineMarks.refuse(world, job.target);
        }

        // E o ponto onde ele parou, se é uma descida — F-1, 2026-10-02. Ver
        // MineDescent: a pedra muda, o ponto onde a descida trava não. A mina não
        // fecha por isso (regra do autor, 2026-10-11): o ponto fica de castigo e o
        // mineiro cava outro caminho. Fechar a mina por uma descida travada fechou,
        // no playtest da 0.3.25, a mina boa por um buraco a 90 blocos dela.
        if (reachedMine && world.getEntity(workerId) instanceof VillagerEntity stuck
                && !StrandedEscape.isOut(world, stuck.getBlockPos())) {
            MineDescent.stoppedAt(world.getTime(), stuck.getBlockPos(), job.target);
        }

        // A posição volta para o cursor da galeria — 2026-08-27. Sem
        // isto o mod marchava pela ordem de cavar com o mundo intacto.
        MineTrouble.couldNotReach(job.task.colonyId(), job.target);

        MinerHands.release(workerId, job);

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
