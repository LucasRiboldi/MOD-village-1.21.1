package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.ai.pathing.PathNode;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Regra 577: uma oscilação pequena pode esconder um travamento. */
public class VillagerStuckGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "villager_stuck", tickLimit = 275)
    public void detectsBackAndForthButNotSleep(TestContext context) {
        Arena.floor(context, 8, 0, Blocks.STONE.getDefaultState());
        BlockPos start = new BlockPos(2, 1, 2);
        BlockPos step = start.east();
        BlockPos foot = new BlockPos(2, 1, 5);
        BlockPos head = foot.east();
        var bed = Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.EAST);
        context.setBlockState(foot, bed.with(BedBlock.PART, BedPart.FOOT));
        context.setBlockState(head, bed.with(BedBlock.PART, BedPart.HEAD));
        ColonyFixture fixture = ColonyFixture.colonyAt(context, start);
        VillagerEntity looping = resident(context, fixture, start);
        VillagerEntity sleeping = resident(context, fixture, head);
        sleeping.sleep(context.getAbsolutePos(head));
        Capture capture = new Capture();
        List<BlockPos> seen = new ArrayList<>();
        context.runAtEveryTick(() -> {
            if (context.getTick() % 20 == 1) {
                BlockPos next = context.getTick() % 40 == 1 ? start : step;
                Vec3d at = Vec3d.ofBottomCenter(context.getAbsolutePos(next));
                looping.setPosition(at);
                seen.add(looping.getBlockPos());
            }
        });
        context.runAtTick(255, () -> {
            try {
                context.assertTrue(seen.size() >= 10 && seen.stream().distinct().count() == 2,
                        "o aldeão não repetiu o vai e volta entre dois blocos");
                context.assertTrue(sleeping.isSleeping(), "a pausa de controle não era sono");
                context.assertTrue(capture.has(looping.getUuid(), "observed"),
                        "VC_STUCK não detectou o vai e volta");
                context.assertFalse(capture.has(sleeping.getUuid(), ""), "VC_STUCK contou sono como travamento");
                context.assertFalse(capture.has(looping.getUuid(), "reroute"), "a guarda agiu no aldeão sem ofício");
            } finally {
                capture.detach();
                sleeping.wakeUp();
                looping.discard();
                sleeping.discard();
                fixture.cleanUp();
            }
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stuck_reroute", tickLimit = 420)
    public void minerRebuildsThePathAndWalksToTheTarget(TestContext context) {
        minerRecovery(context, false);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_stuck_defer", tickLimit = 420)
    public void minerSetsAsideTheBlockedTargetAndKeepsTheTask(TestContext context) {
        minerRecovery(context, true);
    }

    private static void minerRecovery(TestContext context, boolean blocked) {
        Arena.holdWorkTime(context, 26_400);
        Arena.floor(context, 8, 1, Blocks.BEDROCK.getDefaultState());
        BlockPos start = new BlockPos(1, 2, 2);
        BlockPos step = start.south();
        BlockPos stone = new BlockPos(7, 2, 2);
        BlockPos goal = context.getAbsolutePos(stone.west());
        context.setBlockState(stone, Blocks.STONE);
        if (blocked) {
            for (int y = 2; y <= 5; y++) {
                for (int z = 0; z < 8; z++) {
                    context.setBlockState(new BlockPos(4, y, z), Blocks.BEDROCK);
                }
            }
        }
        ColonyFixture fixture = ColonyFixture.colonyAt(context, start);
        VillagerEntity miner = resident(context, fixture, start);
        UUID id = miner.getUuid();
        VillageColonyMod.WORKERS.find(id).orElseThrow().assign(ProfessionType.MINER);
        // Só o cenário bloqueado roda a busca de pedras, que pode abrir outra mina.
        if (blocked) {
            BlockPos chest = new BlockPos(1, 2, 5);
            context.setBlockState(chest, Blocks.CHEST);
            VillageColonyMod.STORAGES.register(WorkerStorage.of(id,
                    MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chest))));
        }
        var task = VillageColonyMod.TASKS.create(fixture.colony().id(), TaskType.COLLECT_STONE,
                TaskPriority.PRODUCTION, ResourceType.COBBLESTONE, 16);
        task.reserveFor(id);
        BlockPos from = context.getAbsolutePos(start);
        BlockPos turn = context.getAbsolutePos(step);
        MinerWork.Job job = new MinerWork.Job(task, from);
        job.target = context.getAbsolutePos(stone);
        job.approach = goal;
        job.judged = true;
        MinerWork.JOBS.put(id, job);
        WorkTargets.set(id, goal, 0);
        Path stale = new Path(List.of(new PathNode(from.getX(), from.getY(), from.getZ()),
                new PathNode(turn.getX(), turn.getY(), turn.getZ())), goal, false);
        miner.getNavigation().startMovingAlong(stale, 0.5);
        Capture capture = new Capture();
        boolean[] arrived = {false};
        context.runAtEveryTick(() -> {
            if (!blocked && capture.has(id, "reroute")) {
                miner.setAiDisabled(false);
                arrived[0] |= miner.getBlockPos().isWithinDistance(goal, 2);
                return;
            }
            BlockPos at = context.getTick() % 34 < 17 ? from : turn;
            miner.setPosition(Vec3d.ofBottomCenter(at));
        });
        context.runAtTick(395, () -> {
            try {
                context.assertTrue(capture.has(id, "reroute"), "VC_STUCK não mandou refazer o caminho do mineiro");
                context.assertTrue(miner.getNavigation().getCurrentPath() != stale, "o caminho antigo ficou em uso");
                context.assertTrue(task.executor().filter(id::equals).isPresent() && MinerWork.isOngoing(task),
                        "o pedido de pedra saiu do mineiro");
                if (blocked) {
                    context.assertTrue(capture.has(id, "target_wait"), "VC_STUCK não registrou a espera pelo alvo");
                    BlockPos blockedTarget = context.getAbsolutePos(stone);
                    context.assertTrue(MineMarks.isOutOfReach(context.getWorld(), blockedTarget),
                            "a pedra bloqueada não ficou em espera");
                    context.assertFalse(blockedTarget.equals(job.target), "o mineiro voltou à pedra bloqueada");
                } else {
                    context.assertTrue(arrived[0],
                            "o mineiro não chegou ao alvo seguindo o caminho refeito");
                    context.assertFalse(capture.has(id, "target_wait"), "o alvo alcançável foi posto em espera");
                }
            } finally {
                capture.detach();
                MineMarks.dug(context.getAbsolutePos(stone));
                miner.discard();
                fixture.cleanUp();
            }
            context.complete();
        });
    }

    private static VillagerEntity resident(TestContext context, ColonyFixture fixture, BlockPos at) {
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, at);
        fixture.owning(villager.getUuid());
        VillageColonyMod.WORKERS.register(villager.getUuid(), fixture.colony().id());
        villager.setAiDisabled(true);
        return villager;
    }

    private static final class Capture extends AbstractAppender {
        private final List<String> lines = new ArrayList<>();
        private final org.apache.logging.log4j.core.config.LoggerConfig config;

        Capture() {
            super("vc-stuck-gametest-" + UUID.randomUUID(), null, null, true, Property.EMPTY_ARRAY);
            var logger = (org.apache.logging.log4j.core.Logger) LogManager.getLogger(VillageColonyMod.MOD_ID);
            config = logger.get();
            start();
            config.addAppender(this, null, null);
        }

        void detach() {
            config.removeAppender(getName());
            stop();
        }

        @Override
        public void append(LogEvent event) {
            String line = event.getMessage().getFormattedMessage();
            if (line.startsWith("VC_STUCK ")) {
                lines.add(line);
            }
        }

        boolean has(UUID villager, String step) {
            return lines.stream().anyMatch(line -> line.contains("villager=" + villager)
                    && line.contains("step=" + step));
        }
    }
}
