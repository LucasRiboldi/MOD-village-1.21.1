package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.Schedule;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** Regra 596: os lenhadores revezam a única busca de árvore do tique. */
public class LumberjackTurnGameTest implements FabricGameTest {

    /** O código de dispersão deste UUID é 0: num mapa sem ordem de chegada, ele é sempre o primeiro da fila. */
    private static final UUID FIRST_IN_LINE = new UUID(596L, 596L);

    /** O lenhador sem árvore busca em todo tique e não acha nada; o outro, com a árvore ao lado, tem de ter a vez dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lumber_search_turn", tickLimit = 100)
    public void theLumberjackWithoutATreeLetsTheOthersSearch(TestContext context) {
        BlockPos tree = new BlockPos(5, 2, 5);

        Arena.floor(context, 8, 1, Blocks.STONE.getDefaultState());
        for (int y = 0; y < 4; y++) {
            context.setBlockState(tree.up(y), Blocks.OAK_LOG);
        }
        context.setBlockState(tree.up(4), Blocks.OAK_LEAVES);
        Arena.holdWorkTime(context, Schedule.WORK_TIME);

        // A busca deste parte de um lugar sem chunk carregado: nenhuma árvore ao alcance.
        ColonyFixture barren = lumberjack(context, FIRST_IN_LINE, new BlockPos(1, 2, 1), new BlockPos(0, 2, 1),
                context.getAbsolutePos(tree).add(2_596_000, 0, 2_596_000));
        UUID other = UUID.randomUUID();
        ColonyFixture wooded = lumberjack(context, other, new BlockPos(4, 2, 5), new BlockPos(2, 2, 5),
                context.getAbsolutePos(tree));

        context.runAtTick(60, () -> {
            try {
                LumberjackWork.Job searching = LumberjackWork.JOBS.get(FIRST_IN_LINE);
                LumberjackWork.Job felling = LumberjackWork.JOBS.get(other);

                context.assertTrue(searching != null && searching.plan == null, "o cenário perdeu o lenhador sem árvore");
                context.assertTrue(felling == null || felling.plan != null || felling.collected > 0,
                        "Regra 596: o lenhador ao lado da árvore nunca teve a vez de procurar");
                context.assertTrue(searching.rest.emptyInARow() > 0
                                && searching.rest.emptyInARow() <= 12,
                        "Regra 742: " + searching.rest.emptyInARow() + " buscas sem resultado em 60 tiques");
            } finally {
                barren.cleanUp();
                wooded.cleanUp();
            }

            context.complete();
        });
    }

    /** Um lenhador com baú, tarefa reservada e a busca partindo de {@code center}, cada um na colônia dele. */
    private static ColonyFixture lumberjack(TestContext context, UUID id, BlockPos stand, BlockPos chest, BlockPos center) {
        ServerWorld world = context.getWorld();
        VillagerEntity villager = EntityType.VILLAGER.create(world);

        villager.setUuid(id);
        villager.refreshPositionAndAngles(context.getAbsolutePos(stand), 0, 0);
        world.spawnEntity(villager);
        context.setBlockState(chest, Blocks.CHEST);

        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(center));

        VillageColonyMod.COLONIES.register(colony);
        VillageColonyMod.WORKERS.register(id, colony.id()).assign(ProfessionType.LUMBERJACK);
        VillageColonyMod.STORAGES.register(WorkerStorage.of(id, MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));

        Task task = VillageColonyMod.TASKS.create(colony.id(), TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION,
                ResourceType.OAK_LOG, 64);

        task.reserveFor(id);
        LumberjackWork.JOBS.put(id, new LumberjackWork.Job(task, center));

        return ColonyFixture.create().owning(colony).owning(id);
    }
}
