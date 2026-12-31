package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BareTrunks;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.fabric.integration.TreeScanner;
import com.villagecolony.fabric.integration.VillageTrees;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.function.Predicate;

/**
 * O tronco que sobrou de uma árvore, pendurado no ar (Regra 498) ou de pé e sem copa (Regra 504). O lenhador sem tarefa vai até ele e o
 * derruba, mesmo com madeira de sobra na vila; as toras vão para o baú dele.
 */
final class LeftTrunks {

    /** A altura do centro da varredura destes troncos: o índice da varredura é por centro, e o do lenhador fica intacto. */
    private static final int OWN_INDEX = 1;

    private LeftTrunks() {
    }

    /** Uma sobra de árvore dentro da vila: um conhecido, ou o que esta passada da varredura achar. */
    static Optional<BlockPos> find(ServerWorld world, Colony colony) {
        BlockPos center = MinecraftTypeAdapter.toBlockPos(colony.center());
        Optional<VillageBounds> box = colony.bounds();
        Predicate<BlockPos> left = log -> box.map(bounds -> bounds.containsColumn(log.getX(), log.getZ())).orElse(true)
                && !TreeClaims.isTaken(log) && !TreeMarks.isOutOfReach(world, log) && TreeHarvester.isLeftover(world, log)
                && !TreeHarvester.plan(world, log).isEmpty();
        Optional<BlockPos> known = VillageTrees.nearest(world, colony.id(), center, left);

        if (known.isPresent() || box.isEmpty()) {
            return known;
        }

        // A vila inteira de uma vez (Regra 553); a varredura em anéis só serve ao tronco pelado debaixo de outra copa.
        Optional<BlockPos> bare = BareTrunks.nearest(world, colony.id(), box.get(), center, left);

        if (bare.isPresent()) {
            return bare;
        }

        return TreeScanner.findNearestLog(world, center.up(OWN_INDEX),
                Math.max(box.get().sizeX(), box.get().sizeZ()) / 2, left);
    }

    /** O lenhador ao lado derruba o tronco inteiro e guarda as toras; devolve quantas. */
    static int fell(ServerWorld world, VillagerEntity lumberjack, BlockPos log) {
        if (!TreeHarvester.isLeftover(world, log)) {
            return 0;
        }

        TreeHarvester.Harvest harvest = TreeHarvester.fell(world, log);

        VillageColonyMod.STORAGES.of(lumberjack.getUuid())
                .ifPresent(storage -> TreeFelling.deposit(world, storage, lumberjack.getBlockPos(), harvest.drops()));

        if (!harvest.isEmpty()) {
            ActionJournal.action(lumberjack.getUuid(), "FELLED", "log", harvest.logs(), log, "a trunk left behind");
            VillageColonyMod.LOGGER.info("VC_LEFT_TRUNK worker={} at={} logs={} rule=504",
                    lumberjack.getUuid().toString().substring(0, 8), log.toShortString(), harvest.logs());
        }

        return harvest.logs();
    }
}
