package com.villagecolony.fabric.work;

import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.integration.TreeScanner;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;

/**
 * A árvore da espécie que a obra pede — T1 (autor, 2026-10-29: "o lenhador derruba a espécie que a obra pede"). O
 * {@link TreeChoice} procura primeiro só a espécie da tarefa, pelas fontes de sempre; sem ela no alcance, a árvore
 * mais perto, como antes. A obra que pede uma espécie aceita outra na parede (Regra 27, madeira intercambiável). Com a
 * obra aberta pedindo tora, vale a árvore da vila mais perto dele, e não a do centro (Regra 404).
 * A árvore ao lado dele também vence a da vez que fica {@value #DETOUR} blocos mais longe (Regras 667 e 741).
 * Antes de tudo, a árvore natural de dentro da vila (Regra 457); depois o bosque em volta da casa do lenhador (Regra 410,
 * {@link LumberjackGrove}).
 */
final class WantedTree {

    /** Quantos blocos a mais que a árvore ao lado dele a da vez pode custar (Regras 404, 667 e 741). */
    static final int DETOUR = 16;

    /** Até onde a árvore está ao lado dele, mesmo que a vila ainda não a conheça (Regra 741). */
    static final int BESIDE = 16;

    private WantedTree() {
    }

    /** A árvore pelas fontes de sempre — miolo, margem, bosque e varredura — só da espécie dada. */
    static Optional<BlockPos> find(ServerWorld world, LumberjackWork.Job job, VillagerEntity villager,
            ResourceSearches.Plan search, Optional<com.villagecolony.core.colony.model.VillageBounds> zoned,
            java.util.function.Predicate<BlockPos> usable, java.util.function.Predicate<BlockPos> species) {
        // As árvores do lote que espera a obra vêm antes de todas (Regra 511); a ordem de limpeza fica nelas e na vila.
        Optional<BlockPos> lot = LotFelling.treeFor(world, job.task.colonyId(), villager.getBlockPos());

        if (lot.isPresent() || TreeOrders.isOrder(job.task)) {
            return lot.isPresent() ? lot : com.villagecolony.VillageColonyMod.COLONIES.find(job.task.colonyId())
                    .flatMap(colony -> TreeOrders.treeFor(world, colony, villager.getBlockPos()));
        }

        java.util.function.Predicate<BlockPos> wanted = usable.and(species);
        java.util.function.Predicate<BlockPos> groveTree = log -> species.test(log)
                && TreeOrders.fits(world, job.task.colonyId(), log) && !TreeClaims.isTaken(log)
                && !TreeMarks.isRejected(world, log) && !TreeMarks.isOutOfReach(world, log);

        boolean buildAsks = buildAsksForLogs(job.task.colonyId());
        BlockPos here = villager.getBlockPos();
        Optional<BlockPos> ordered = byOrder(world, job, here, search, zoned, wanted, groveTree, buildAsks);
        Optional<BlockPos> beside = nearestToHim(world, job, here, zoned, wanted, groveTree);

        boolean centre = !buildAsks && ordered.filter(tree -> TreeOrders.isCentral(job.task.colonyId(), tree)).isPresent();

        // Regras 667 e 741: a árvore ao lado dele vence a da vez que custa uma volta longa; sem obra à espera, a do centro fica.
        return beside.filter(tree -> ordered.isEmpty() || (!centre && Math.sqrt(here.getSquaredDistance(ordered.get()))
                - Math.sqrt(here.getSquaredDistance(tree)) > DETOUR)).or(() -> ordered);
    }

    /** A árvore da vez: dentro da vila, no bosque da casa dele e então a busca de sempre (Regras 457, 410 e 198). */
    private static Optional<BlockPos> byOrder(ServerWorld world, LumberjackWork.Job job, BlockPos here,
            ResourceSearches.Plan search, Optional<com.villagecolony.core.colony.model.VillageBounds> zoned,
            java.util.function.Predicate<BlockPos> wanted, java.util.function.Predicate<BlockPos> groveTree,
            boolean buildAsks) {
        // A árvore natural de dentro da vila primeiro, a do centro e então a mais perto dele (Regra 569); com a obra pedindo tora, a mais perto dele
        // (Regras 457 e 404). O bosque da casa do lenhador não conta como dentro: é dele (Regra 410), menos no centro
        // (Regra 524).
        Optional<BlockPos> inside = zoned.flatMap(box -> insideVillage(world, job, here, box,
                wanted.and(log -> TreeOrders.isCentral(job.task.colonyId(), log) || !inHisGrove(job.task.colonyId(), log)),
                buildAsks));

        if (inside.isPresent()) {
            return inside;
        }

        // Depois, o bosque em volta da casa do lenhador; só sem árvore madura nele, a busca de sempre (Regra 410).
        Optional<BlockPos> own = LumberjackGrove.treeFor(world, job.task.colonyId(), here,
                groveTree.and(wanted));

        if (own.isPresent()) {
            return own;
        }

        Optional<BlockPos> tree = zoned.map(box -> byZone(world, job, here, box, wanted))
                .orElseGet(Optional::empty);

        if (tree.isEmpty()) {
            // O bosque é reserva: árvores no miolo agora têm prioridade para liberar a vila.
            tree = VillageGrove.matureTree(job.task.colonyId(), here, groveTree, world);
        } else if (!here.isWithinDistance(tree.get(), WalkLegs.LEG + WalkLegs.GRID)) {
            // Regra 576: use o bosque pronto e próximo antes de iniciar uma caminhada longa.
            Optional<BlockPos> nearbyGrove = VillageGrove.matureTree(job.task.colonyId(), here,
                    groveTree.and(log -> here.isWithinDistance(log, WalkLegs.LEG + WalkLegs.GRID)), world);
            if (nearbyGrove.isPresent()) {
                return nearbyGrove;
            }
        }

        if (tree.isEmpty() && zoned.isEmpty()) {
            // Primeiro a árvore conhecida mais perto dele; só sem nenhuma, a varredura — ADR-038 P3a.
            tree = com.villagecolony.fabric.integration.VillageTrees.nearest(
                    world, job.task.colonyId(), here, wanted);

            if (tree.isEmpty()) {
                tree = TreeScanner.findNearestLog(world, search.origin(), search.radius(), wanted);
                tree.ifPresent(found -> com.villagecolony.fabric.integration.VillageTrees.rememberTree(
                        job.task.colonyId(), found));
            }
        }

        return tree;
    }

    /** Se a obra aberta da colônia ainda vai pôr alguma tora como bloco — Regra 404. */
    static boolean buildAsksForLogs(java.util.UUID colonyId) {
        return com.villagecolony.VillageColonyMod.COLONIES.find(colonyId)
                .map(colony -> ConstructionDemand.materialNeededBy(
                        (com.villagecolony.core.type.ResourceId id) -> com.villagecolony.fabric.adapter.MinecraftTypeAdapter
                                .toBlock(id)
                                .map(block -> block.getDefaultState().isIn(net.minecraft.registry.tag.BlockTags.LOGS))
                                .orElse(false),
                        colony) > 0)
                .orElse(false);
    }

    /**
     * A árvore mais perto dele, dentro do alcance da vila — Regra 404: com a obra esperando tora, cada caminhada até o miolo é
     * tora que chega tarde. Vale a conhecida, a do bosque e a que está ao lado dele agora (Regra 741).
     */
    private static Optional<BlockPos> nearestToHim(ServerWorld world, LumberjackWork.Job job, BlockPos here,
            Optional<com.villagecolony.core.colony.model.VillageBounds> zoned,
            java.util.function.Predicate<BlockPos> wanted, java.util.function.Predicate<BlockPos> groveTree) {
        java.util.UUID colonyId = job.task.colonyId();
        int margin = ResourceSearches.marginOf(colonyId, com.villagecolony.core.worker.model.ProfessionType.LUMBERJACK);
        java.util.function.Predicate<BlockPos> inReach = log -> zoned
                .map(box -> com.villagecolony.core.coordination.VillageZone.of(box, log.getX(), log.getZ(), margin)
                        .withinReach())
                .orElse(true) && wanted.test(log);
        Optional<BlockPos> known = com.villagecolony.fabric.integration.VillageTrees.nearest(world, colonyId, here, inReach);
        Optional<BlockPos> grove = VillageGrove.matureTree(colonyId, here, groveTree, world);

        Optional<BlockPos> seen = TreeScanner.beside(world, here, BESIDE, inReach);

        return java.util.stream.Stream.of(known, grove, seen)
                .flatMap(Optional::stream)
                .min(java.util.Comparator.comparingDouble(log -> log.getSquaredDistance(here)));
    }

    /**
     * A árvore do interior da vila primeiro; só sem ela a busca alcança a borda — Regra 198.
     *
     * <p>Duas zonas: o centro da vila ({@link TreeOrders#CENTER_RADIUS}) e o resto da caixa; dentro da zona, a árvore conhecida
     * mais perto dele, sem cruzar a vila (Regras 189 e 569). Cada busca dá uma olhada em espiral, que parte do centro e só
     * ensina uma árvore nova: quem decide é a zona.
     */
    static Optional<BlockPos> byZone(ServerWorld world, LumberjackWork.Job job, BlockPos here,
            com.villagecolony.core.colony.model.VillageBounds box,
            java.util.function.Predicate<BlockPos> wanted) {
        java.util.UUID colonyId = job.task.colonyId();
        int margin = ResourceSearches.marginOf(colonyId, com.villagecolony.core.worker.model.ProfessionType.LUMBERJACK);
        java.util.function.Predicate<BlockPos> usable = log -> com.villagecolony.core.coordination.VillageZone
                        .of(box, log.getX(), log.getZ(), margin).withinReach()
                && !TreeClaims.isTaken(log)
                && !TreeMarks.isRejected(world, log)
                && !TreeMarks.isOutOfReach(world, log)
                && wanted.test(log);
        java.util.function.Predicate<BlockPos> central = log -> box.containsColumn(log.getX(), log.getZ())
                && usable.test(log);
        int coreRadius = Math.max(box.sizeX(), box.sizeZ()) / 2;

        TreeScanner.findNearestLog(world, job.center, coreRadius, central).ifPresent(found ->
                com.villagecolony.fabric.integration.VillageTrees.rememberTree(colonyId, found));

        Optional<BlockPos> tree = innermost(world, job, here, central);

        if (tree.isEmpty()) {
            tree = com.villagecolony.fabric.integration.VillageTrees.nearest(world, colonyId, here, usable);
        }

        if (tree.isEmpty()) {
            tree = TreeScanner.findNearestLog(world, job.center, coreRadius + margin, usable);
            tree.ifPresent(found -> com.villagecolony.fabric.integration.VillageTrees.rememberTree(colonyId, found));
        }

        return tree;
    }

    /** A árvore de dentro da caixa da vila: a do centro e então a mais perto dele, ou só a mais perto com {@code nearest}. */
    private static Optional<BlockPos> insideVillage(ServerWorld world, LumberjackWork.Job job, BlockPos here,
            com.villagecolony.core.colony.model.VillageBounds box, java.util.function.Predicate<BlockPos> wanted,
            boolean nearest) {
        java.util.function.Predicate<BlockPos> central = log -> box.containsColumn(log.getX(), log.getZ())
                && !TreeClaims.isTaken(log) && !TreeMarks.isRejected(world, log) && !TreeMarks.isOutOfReach(world, log)
                && wanted.test(log);
        int coreRadius = Math.max(box.sizeX(), box.sizeZ()) / 2;

        TreeScanner.findNearestLog(world, job.center, coreRadius, central).ifPresent(found ->
                com.villagecolony.fabric.integration.VillageTrees.rememberTree(job.task.colonyId(), found));

        return nearest
                ? com.villagecolony.fabric.integration.VillageTrees.nearest(world, job.task.colonyId(), here, central)
                : innermost(world, job, here, central);
    }

    private static boolean inHisGrove(java.util.UUID colonyId, BlockPos log) {
        return LumberjackGrove.homeOf(colonyId)
                .map(house -> LumberjackGrove.inGrove(LumberjackGrove.middleOf(house), log))
                .orElse(false);
    }

    /** A árvore do centro da vila primeiro (Regra 524); depois, a mais perto dele na vila inteira (Regra 569). */
    private static Optional<BlockPos> innermost(ServerWorld world, LumberjackWork.Job job, BlockPos here,
            java.util.function.Predicate<BlockPos> central) {
        long limit = (long) TreeOrders.CENTER_RADIUS * TreeOrders.CENTER_RADIUS;
        Optional<BlockPos> tree = com.villagecolony.fabric.integration.VillageTrees.nearest(
                world, job.task.colonyId(), here, log -> flatDistance(log, job.center) <= limit && central.test(log));

        return tree.isPresent() ? tree : com.villagecolony.fabric.integration.VillageTrees.nearest(world, job.task.colonyId(), here, central);
    }

    private static long flatDistance(BlockPos log, BlockPos center) {
        long dx = (long) log.getX() - center.getX();
        long dz = (long) log.getZ() - center.getZ();

        return dx * dx + dz * dz;
    }

    /**
     * A tora da espécie que a tarefa pede — T1 (autor, 2026-10-29: o lenhador derruba a espécie que a obra pede). Tarefa
     * que não pede tora de uma espécie aceita qualquer uma.
     */
    static java.util.function.Predicate<BlockPos> species(ServerWorld world, com.villagecolony.core.task.model.Task task) {
        ResourceType resource = task.targetResource();
        if (task.type() == TaskType.COLLECT_WOOD && resource == ResourceType.OAK_LOG) {
            resource = ConstructionSupplyDispatches.preferredLog(world, task.colonyId()).orElse(resource);
        }
        java.util.Optional<net.minecraft.block.Block> wanted = com.villagecolony.fabric.adapter.MinecraftTypeAdapter
                .toItem(resource)
                .map(net.minecraft.block.Block::getBlockFromItem)
                .filter(block -> block.getDefaultState().isIn(net.minecraft.registry.tag.BlockTags.LOGS));

        return wanted.<java.util.function.Predicate<BlockPos>>map(block -> log -> world.getBlockState(log).isOf(block))
                .orElse(log -> true);
    }

}
