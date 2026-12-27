package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.VillageTrees;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/** Regra 611 (autor 2026-12-24, jogo da 0.4.298: "cada aldeão nivelando em um ponto distinto"): um setor por trabalhador. */
public class WorkSectorsGameTest implements FabricGameTest {

    /** Dois Zeladores que nascem no mesmo lugar nivelam a 6 blocos ou mais um do outro, coluna após coluna. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_sectors_grade", tickLimit = 60)
    public void twoKeepersNeverLevelSideBySide(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_440_000,
                (x, z) -> 12 + (int) Math.round(4 * Math.sin(x / 2.5) + 3 * Math.cos(z / 2.0)));
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        List<VillagerEntity> keepers = List.of(villager(world, base.add(16, 40, 16)), villager(world, base.add(16, 40, 16)));

        context.waitAndRun(2, () -> {
            try {
                int done = 0;

                for (int pass = 0; pass < 60; pass++) {
                    for (VillagerEntity keeper : keepers) {
                        done += GradeWork.walk(world, colony, keeper) == 1 ? 1 : 0;

                        int[] mine = GradeWork.targetOf(colonyId, keeper.getUuid()).orElse(null);

                        if (mine == null) {
                            continue;
                        }

                        int[] other = GradeWork.targetOf(colonyId, keepers.get(keeper == keepers.get(0) ? 1 : 0).getUuid())
                                .orElse(null);

                        context.assertTrue(other == null || Math.max(Math.abs(mine[0] - other[0]),
                                        Math.abs(mine[1] - other[1])) >= 6,
                                "Regra 611: na passada " + pass + " os dois Zeladores nivelam lado a lado, em " + mine[0] + ","
                                        + mine[1] + " e " + (other == null ? "" : other[0] + "," + other[1]));
                        keeper.refreshPositionAndAngles(mine[0] + 0.5, GradeColumns.topOf(world, mine[0], mine[1]) + 1,
                                mine[1] + 0.5, 0, 0);
                    }
                }

                context.assertTrue(done >= 40, "os dois Zeladores nivelaram só " + done + " colunas: o teste não mede nada");
            } finally {
                keepers.forEach(VillagerEntity::discard);
                GradeWork.forget(colonyId);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    /** O segundo lenhador não corta a árvore ao lado da do primeiro: vai à de outro setor, mesmo mais longe. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_sectors_trees", tickLimit = 60)
    public void theSecondLumberjackTakesATreeOfAnotherSector(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_450_000, (x, z) -> 10);
        BlockPos near = base.add(6, 11, 14);
        BlockPos beside = base.add(9, 11, 14);
        BlockPos far = base.add(20, 11, 14);
        BlockPos stand = base.add(8, 11, 17);
        BlockPos chest = base.add(8, 11, 20);

        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        for (BlockPos tree : List.of(near, beside, far)) {
            for (int y = 0; y < 4; y++) {
                world.setBlockState(tree.up(y), Blocks.OAK_LOG.getDefaultState());
            }
            world.setBlockState(tree.up(3).north(), Blocks.OAK_LEAVES.getDefaultState());
            VillageTrees.rememberTree(colonyId, tree);
        }

        List<VillagerEntity> workers = List.of(villager(world, stand), villager(world, stand));
        List<Task> tasks = workers.stream().map(worker -> {
            Task task = VillageColonyMod.TASKS.create(colonyId, TaskType.COLLECT_WOOD, TaskPriority.PRODUCTION,
                    ResourceType.OAK_LOG, 4);
            task.reserveFor(worker.getUuid());
            return task;
        }).toList();

        context.waitAndRun(2, () -> {
            List<LumberjackWork.Job> jobs = tasks.stream().map(task -> new LumberjackWork.Job(task, stand)).toList();

            try {
                for (int i = 0; i < 2; i++) {
                    VillagerEntity worker = workers.get(i);

                    worker.setOnGround(true);
                    TreeChoice.startNextTree(world, worker, jobs.get(i), WorkerStorage.of(worker.getUuid(),
                            MinecraftTypeAdapter.toColonyPos(chest)), true);
                    context.assertTrue(jobs.get(i).plan != null, "o lenhador " + (i + 1) + " ficou sem árvore");
                }

                BlockPos first = jobs.get(0).plan.base();
                BlockPos second = jobs.get(1).plan.base();

                context.assertTrue(second.equals(far), "Regra 611: com o primeiro em " + first.subtract(base).toShortString()
                        + ", o segundo foi cortar em " + second.subtract(base).toShortString());

                // Sem outra árvore, ele corta a que há: o setor não deixa ninguém parado.
                TreeClaims.unclaim(jobs.get(1).plan);
                jobs.get(1).plan = null;
                TreeMarks.markUnreachable(world, far);
                TreeChoice.startNextTree(world, workers.get(1), jobs.get(1), WorkerStorage.of(workers.get(1).getUuid(),
                        MinecraftTypeAdapter.toColonyPos(chest)), true);
                context.assertTrue(jobs.get(1).plan != null, "Regra 611: sem árvore em outro setor, o lenhador parou");
            } finally {
                jobs.stream().filter(job -> job.plan != null).forEach(job -> TreeClaims.unclaim(job.plan));
                workers.forEach(worker -> WorkTargets.clear(worker.getUuid()));
                tasks.forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
                workers.forEach(VillagerEntity::discard);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    private static VillagerEntity villager(ServerWorld world, BlockPos at) {
        VillagerEntity villager = EntityType.VILLAGER.create(world);

        if (villager == null) {
            throw new AssertionError("o aldeão do teste não nasceu");
        }

        villager.setAiDisabled(true);
        villager.setNoGravity(true);
        villager.refreshPositionAndAngles(at, 0, 0);
        world.spawnEntity(villager);

        return villager;
    }
}
