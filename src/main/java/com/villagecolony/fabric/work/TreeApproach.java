package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.brain.WorkTargets;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Regras 576 e 622: acesso verificável ao tronco, pausa breve quando a busca falha e corte de longe na terceira falha. */
final class TreeApproach {

    private static final int PAUSE_TICKS = 600;
    private static final Map<GlobalPos, Long> PAUSED_UNTIL = new HashMap<>();

    /** Quantas falhas de caminho a árvore soma antes de cair de longe (Regra 622). */
    static final int FAILURES_BEFORE_AFAR = 3;

    /** As falhas de caminho de cada árvore, pela base; saem quando ela cai. */
    private static final Map<GlobalPos, Integer> FAILURES = new HashMap<>();

    static {
        ServerMemory.register(TreeApproach.class, TreeApproach::clearAll);
    }

    private TreeApproach() {
    }

    /**
     * Manda o aldeão andar até a árvore.
     *
     * <p>Escrever o destino em {@link WorkTargets} e deixar a
     * {@code GoToWorkTargetTask} conduzir. A versão anterior chamava
     * {@code getNavigation().startMovingTo} daqui e o aldeão nunca
     * chegou: o cérebro Vanilla reescrevia o destino no mesmo tick,
     * seguindo a agenda dele. Quem manda no caminho é o Brain, então o
     * pedido passou a ser feito na língua dele.
     *
     * <p>Reposto a cada tick enquanto ele estiver a caminho. Não é
     * desperdício: a leitura de 2026-08-08 mostrou o {@code WALK_TARGET}
     * já descartado pelo Vanilla no instante em que o aldeão chegava, e
     * é a reposição — não a primeira escrita — que faz o caminho
     * acontecer. Ver §17, E4.
     */
    static void walkTo(ServerWorld world, VillagerEntity villager, LumberjackWork.Job job) {
        BlockPos tree = job.plan.base();
        BlockPos stand = standFor(world, job);

        // Árvore longe: por pernas (A7, pedido do autor de 2026-10-08). A navegação
        // Vanilla não traça caminho de 50–130 blocos e para no meio — o lenhador
        // ficou 31% bloqueado. O mineiro já anda assim.
        Optional<BlockPos> leg = WalkLegs.towards(world, villager.getBlockPos(), stand);

        if (leg.isPresent()) {
            WorkTargets.set(villager.getUuid(), leg.get(), 2);

            return;
        }

        if (stand.equals(tree)) {
            WorkTargets.set(villager.getUuid(), tree);

            return;
        }

        WorkTargets.set(villager.getUuid(), stand, 0);
    }

    static BlockPos standFor(ServerWorld world, LumberjackWork.Job job) {
        return job.alternateStand == null ? TreeChoice.approachTo(world, job.plan.base()) : job.alternateStand;
    }

    /** Confirma o lado de corte ou o primeiro trecho de uma caminhada longa. */
    static Optional<BlockPos> find(ServerWorld world, VillagerEntity villager, BlockPos tree) {
        BlockPos here = villager.getBlockPos();
        if (!here.equals(tree) && TreeChoice.touches(world, here, tree)
                && BuilderApproach.standable(world, here)) {
            return Optional.of(here);
        }

        BlockPos preferred = TreeChoice.approachTo(world, tree);
        Optional<BlockPos> leg = WalkLegs.towards(world, here, preferred);
        if (leg.isPresent() && !preferred.equals(tree) && TreeChoice.touches(world, preferred, tree)) {
            var path = villager.getNavigation().findPathTo(leg.get(), 2);
            if (leg.get().isWithinDistance(here, 2) || (path != null && path.reachesTarget())) {
                return Optional.of(preferred);
            }
        }

        return reachableSide(world, villager, tree, tree)
                .or(() -> TrunkStand.leafy(world, tree)
                        .filter(preferred::equals).filter(stand -> canClearLeaves(villager, stand)));
    }

    /** Escolhe um lado livre a partir do qual o lenhador pode tocar o tronco (Regra 277). */
    static Optional<BlockPos> reachableSide(
            ServerWorld world, VillagerEntity villager, BlockPos tree, BlockPos excluded) {
        Set<BlockPos> alternatives = new HashSet<>();
        for (BlockPos at : BlockPos.iterateOutwards(tree, 2, 1, 2)) {
            if (!at.equals(tree) && !at.equals(excluded) && world.isChunkLoaded(at)
                    && TreeChoice.touches(world, at, tree) && BuilderApproach.standable(world, at)) {
                alternatives.add(at.toImmutable());
            }
        }
        if (alternatives.contains(villager.getBlockPos())) {
            return Optional.of(villager.getBlockPos());
        }

        Path path = alternatives.isEmpty() ? null : villager.getNavigation().findPathTo(alternatives, 0);
        return path != null && path.reachesTarget() ? Optional.of(path.getTarget()) : Optional.empty();
    }

    /** Regra 324: basta chegar perto o suficiente para tirar as folhas naturais. */
    private static boolean canClearLeaves(VillagerEntity villager, BlockPos stand) {
        if (stand.isWithinDistance(villager.getBlockPos(), LumberjackWork.REACH)) {
            return true;
        }
        var path = villager.getNavigation().findPathTo(stand, 2);
        return path != null && path.reachesTarget() && path.getEnd() != null
                && stand.isWithinDistance(path.getEnd().getBlockPos(), LumberjackWork.REACH);
    }

    /** Soma uma falha de caminho; na terceira a árvore cai de longe (Regra 622). */
    static boolean failedEnough(ServerWorld world, BlockPos base) {
        return FAILURES.merge(GlobalPos.create(world.getRegistryKey(), base.toImmutable()), 1, Integer::sum)
                >= FAILURES_BEFORE_AFAR;
    }

    /** O lenhador corta de onde está, e a muda não volta ali (Regras 622 e 637). */
    static void fellFromAfar(VillagerEntity villager, LumberjackWork.Job job) {
        job.fromAfar = true;
        job.stall.reset();
        job.stalled = 0;
        WorkTargets.clear(villager.getUuid());
        com.villagecolony.fabric.integration.TreeReplanting.refuseAt((ServerWorld) villager.getWorld(), job.plan.base());
        VillageColonyMod.LOGGER.info("VC_LUMBER_TREE_AFAR tree={} worker={} distance={} failures={} rule=622",
                job.plan.base().toShortString(), LumberjackReport.shortId(villager.getUuid()),
                (int) Math.sqrt(villager.getBlockPos().getSquaredDistance(job.plan.base())), FAILURES_BEFORE_AFAR);
    }

    /** A árvore caiu: a conta de falhas dela acaba. */
    static void felled(ServerWorld world, BlockPos base) {
        FAILURES.remove(GlobalPos.create(world.getRegistryKey(), base));
    }

    /** O tronco inteiro sai da busca por 30 segundos de servidor. */
    static void pause(ServerWorld world, BlockPos base, List<BlockPos> trunk) {
        long now = world.getTime();
        PAUSED_UNTIL.values().removeIf(until -> until <= now);
        long until = now + PAUSE_TICKS;
        for (BlockPos log : trunk) {
            PAUSED_UNTIL.put(GlobalPos.create(world.getRegistryKey(), log.toImmutable()), until);
        }
        PAUSED_UNTIL.put(GlobalPos.create(world.getRegistryKey(), base), until);
        VillageColonyMod.LOGGER.info("VC_LUMBER_TREE_WAIT tree={} reason=no_path retryTicks={} rule=576",
                base.toShortString(), PAUSE_TICKS);
    }

    static boolean isPaused(ServerWorld world, BlockPos at) {
        return !PAUSED_UNTIL.isEmpty()
                && world.getTime() < PAUSED_UNTIL.getOrDefault(GlobalPos.create(world.getRegistryKey(), at), Long.MIN_VALUE);
    }

    static void clearPauses() {
        PAUSED_UNTIL.clear();
    }

    private static void clearAll() {
        PAUSED_UNTIL.clear();
        FAILURES.clear();
    }
}
