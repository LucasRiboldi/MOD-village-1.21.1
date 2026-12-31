package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.Capability;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.PublicChests;
import com.villagecolony.fabric.integration.ItemCeiling;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.fabric.integration.TreeScanner;
import com.villagecolony.fabric.integration.VillageTrees;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A ordem de limpeza — Regra 510, ADR-085: o lenhador sem pedido derruba as árvores e os troncos de dentro da vila, menos os
 * da espécie que está no teto de 10 pilhas (Regra 684), e a tarefa fecha quando não sobra nenhuma. O bosque, o viveiro em volta do baú dele e as
 * árvores da casa do ofício ficam, menos a até {@value #CENTER_RADIUS} blocos do centro, que sai primeiro (Regra 524). As
 * mudas do que ele limpa não voltam para o lugar.
 */
final class TreeOrders {

    static {
        ServerMemory.register(TreeOrders.class, TreeOrders::clearAll);
    }

    /** Espaço de tora que os baús precisam ter para a ordem sair: o de uma árvore grande. */
    static final int ROOM = 32;

    private static final Set<UUID> ORDERS = new HashSet<>();

    private TreeOrders() {
    }

    static void clearAll() {
        ORDERS.clear();
        WITHOUT_CENTER.clear();
    }

    /** Se esta tarefa é uma ordem de limpeza: só corta no lote guardado e dentro da vila. */
    static boolean isOrder(Task task) {
        return ORDERS.contains(task.id());
    }

    /** Regra 524: o raio em volta do centro da vila onde nenhuma árvore fica. */
    static final int CENTER_RADIUS = 20;

    /** As colônias de teste sem centro limpo, para provar o replantio na árvore do meio do cenário. */
    static final Set<UUID> WITHOUT_CENTER = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Se o lugar fica a até {@value #CENTER_RADIUS} blocos do centro da colônia, na horizontal (Regra 524). */
    static boolean isCentral(UUID colonyId, BlockPos at) {
        if (WITHOUT_CENTER.contains(colonyId)) {
            return false;
        }

        return VillageColonyMod.COLONIES.find(colonyId).map(Colony::center).filter(center -> {
            long dx = (long) at.getX() - center.x();
            long dz = (long) at.getZ() - center.z();

            return dx * dx + dz * dz <= (long) CENTER_RADIUS * CENTER_RADIUS;
        }).isPresent();
    }

    /** Se a árvore desta tarefa sai de vez, sem muda no lugar: a da ordem, a do centro (Regra 524) e a de perto do lote (826). */
    static boolean keepsClear(Task task, BlockPos base) {
        return isOrder(task) || LotFelling.isNearTheLot(task.colonyId(), base) || isCentral(task.colonyId(), base);
    }

    /** Dá a ordem a cada lenhador livre, uma por ciclo da colônia, quando há árvore a limpar. */
    static void dispatch(ServerWorld world, Colony colony) {
        ORDERS.removeIf(id -> VillageColonyMod.TASKS.find(id).filter(Task::isOpen).isEmpty());

        boolean asked = VillageColonyMod.TASKS.availableFor(colony.id()).stream().anyMatch(LumberjackWork::isWoodTask);

        if (asked) {
            return; // o pedido de madeira já chama o lenhador, e ele começa pelas árvores de dentro (Regra 457)
        }

        for (VillagerEntity lumberjack : lumberjacks(world, colony)) {
            if (!VillageColonyMod.TASKS.assignedTo(lumberjack.getUuid()).isEmpty()
                    || !WorkHours.isWorkTime(world, lumberjack) || room(world, colony, lumberjack.getUuid()) < ROOM) {
                continue;
            }

            Optional<BlockPos> tree = treeFor(world, colony, lumberjack.getBlockPos());

            if (tree.isEmpty()) {
                return;
            }

            Task order = VillageColonyMod.TASKS.create(colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION,
                    ResourceType.OAK_LOG, ROOM);

            order.reserveFor(lumberjack.getUuid());
            ORDERS.add(order.id());
            VillageColonyMod.LOGGER.info("VC_TREE_ORDER colony={} worker={} tree={} reason={} rule=510",
                    colony.id().toString().substring(0, 8), lumberjack.getUuid().toString().substring(0, 8),
                    tree.get().toShortString(), LotFelling.isWaiting(world, colony.id()) ? "lot"
                            : LotAhead.isOnTheLot(colony.id(), tree.get()) ? "next_lot" : "village");

            return;
        }
    }

    /**
     * A árvore da ordem: a do lote guardado primeiro, a do lote seguinte (Regra 761), depois a do centro (Regra 524) e então a de dentro da vila mais
     * perto do lenhador.
     */
    static Optional<BlockPos> treeFor(ServerWorld world, Colony colony, BlockPos here) {
        Optional<BlockPos> lot = LotFelling.treeFor(world, colony.id(), here);

        if (lot.isPresent()) {
            return lot;
        }

        Optional<BlockPos> central = TreeScanner.findNearestLog(world, MinecraftTypeAdapter.toBlockPos(colony.center()),
                CENTER_RADIUS, log -> isCentral(colony.id(), log) && colony.bounds().filter(box -> box.containsColumn(log.getX(),
                        log.getZ())).isPresent() && free(world, colony.id(), log) && !TreeHarvester.plan(world, log).isEmpty());

        return central.isPresent() ? central : colony.bounds().flatMap(box -> insideTree(world, colony, box, here));
    }

    /** Se a vila ainda guarda a tora desta árvore: a espécie não está no teto de 10 pilhas (Regras 432 e 684). */
    static boolean fits(ServerWorld world, UUID colonyId, BlockPos log) {
        return !ItemCeiling.stops(colonyId, world.getBlockState(log).getBlock().asItem());
    }

    private static boolean free(ServerWorld world, UUID colonyId, BlockPos log) {
        return fits(world, colonyId, log) && !TreeClaims.isTaken(log) && !TreeMarks.isRejected(world, log) && !TreeMarks.isOutOfReach(world, log);
    }

    private static Optional<BlockPos> insideTree(ServerWorld world, Colony colony, VillageBounds box, BlockPos here) {
        java.util.function.Predicate<BlockPos> wanted = log -> box.containsColumn(log.getX(), log.getZ()) && free(world, colony.id(), log)
                && !isKept(colony.id(), log);

        TreeScanner.findNearestLog(world, MinecraftTypeAdapter.toBlockPos(colony.center()),
                Math.max(box.sizeX(), box.sizeZ()) / 2, wanted)
                .ifPresent(found -> VillageTrees.rememberTree(colony.id(), found));

        return VillageTrees.nearest(world, colony.id(), here, wanted.and(log -> !TreeHarvester.plan(world, log).isEmpty()));
    }

    /**
     * O que a limpeza deixa: o bosque da vila, as árvores da casa do lenhador e o viveiro em volta do baú dele. Nada fica
     * a até {@value #CENTER_RADIUS} blocos do centro (Regra 524).
     */
    static boolean isKept(UUID colonyId, BlockPos log) {
        if (isCentral(colonyId, log)) {
            return false;
        }

        boolean grove = VillageGrove.of(colonyId).stream()
                .anyMatch(ground -> Math.abs(ground.getX() - log.getX()) <= 1 && Math.abs(ground.getZ() - log.getZ()) <= 1);

        return grove
                || LumberjackGrove.homeOf(colonyId).map(LumberjackGrove::middleOf)
                        .filter(middle -> LumberjackGrove.inGrove(middle, log)).isPresent()
                || VillageColonyMod.WORKERS.ofColony(colonyId).stream()
                        .filter(worker -> worker.profession().filter(ProfessionType.LUMBERJACK::equals).isPresent())
                        .flatMap(worker -> VillageColonyMod.STORAGES.of(worker.villagerId()).stream())
                        .anyMatch(storage -> nearChest(storage.chestPosition(), log));
    }

    private static boolean nearChest(ColonyPos chest, BlockPos log) {
        return Math.max(Math.abs(chest.x() - log.getX()), Math.abs(chest.z() - log.getZ())) <= LumberjackNursery.NEAR_CHEST_MAX;
    }

    private static int room(ServerWorld world, Colony colony, UUID lumberjack) {
        return VillageColonyMod.STORAGES.of(lumberjack)
                .map(storage -> ColonyChests.freeSpaceForGroup(world, List.of(storage.chestPosition()), ResourceGroup.WOOD)
                        + ColonyChests.freeSpaceForGroup(world, PublicChests.of(world, colony.id(),
                                MinecraftTypeAdapter.toBlockPos(colony.center())), ResourceGroup.WOOD))
                .orElse(0);
    }

    /** Os lenhadores que podem trabalhar: de pé no mundo, com baú, sem encalhe e fora do descanso da desistência. */
    static List<VillagerEntity> lumberjacks(ServerWorld world, Colony colony) {
        return VillageColonyMod.WORKERS.ofColony(colony.id()).stream()
                .filter(worker -> worker.profession().filter(ProfessionType.LUMBERJACK::equals).isPresent())
                .filter(worker -> !worker.isStranded() && !worker.isResting(Capability.COLLECT_WOOD))
                .map(Worker::villagerId)
                .filter(id -> VillageColonyMod.STORAGES.of(id).isPresent())
                .map(world::getEntity)
                .filter(VillagerEntity.class::isInstance)
                .map(VillagerEntity.class::cast)
                .toList();
    }
}
