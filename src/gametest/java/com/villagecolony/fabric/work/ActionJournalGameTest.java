package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/**
 * O diário de ações grava uma linha JSON por passo de tarefa e por ação
 * concreta, com a profissão de quem fez — pedido do autor, 2026-10-08.
 */
public class ActionJournalGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "timeline_reason", tickLimit = 20)
    public void resumingWorkRecordsTheReasonForThePreviousStop(TestContext context) throws IOException {
        Path before = ActionJournal.file();
        Path journal = Files.createTempFile("timeline-reason", ".jsonl");
        UUID worker = UUID.randomUUID();
        UUID colony = UUID.randomUUID();
        BlockPos position = new BlockPos(1, 2, 3);
        try {
            ActionJournal.flush();
            ActionJournal.writeTo(journal);
            VillageColonyMod.WORKERS.register(worker, colony).assign(ProfessionType.MINER);
            VillagerTimeline.sample(worker, "BLOCKED", 0, position, "lava");
            for (int i = 1; i <= VillagerTimeline.SETTLE; i++) {
                VillagerTimeline.sample(worker, "WALK", i * 20L, position, "");
            }
            ActionJournal.flush();
            String contents = Files.readString(journal, StandardCharsets.UTF_8);
            context.assertTrue(contents.contains("from BLOCKED lava"), "o motivo deve pertencer à parada encerrada: " + contents);
            for (int i = 6; i <= 10; i++) {
                VillagerTimeline.sample(worker, "SLEEP", i * 20L, position, "");
            }
            StringBuilder snapshot = new StringBuilder();
            VillagerTimeline.append(colony, 200, snapshot);
            context.assertTrue(snapshot.toString().contains("BLOCKED (1 s) lava -> WALK")
                            && snapshot.toString().contains("atual: SLEEP"),
                    "o relatório deve mostrar a retomada e o sono: " + snapshot);
            context.complete();
        } finally {
            ActionJournal.writeTo(before);
            VillagerTimeline.forget(worker);
            VillageColonyMod.WORKERS.remove(worker);
            Files.deleteIfExists(journal);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "action_journal", tickLimit = 20)
    public void theJournalWritesEveryStepWithTheProfession(TestContext context) {
        Path before = ActionJournal.file();
        UUID colony = UUID.randomUUID();
        UUID villager = UUID.randomUUID();

        try {
            Path journal = Files.createTempFile("villagecolony-actions-test", ".jsonl");
            ActionJournal.flush();
            ActionJournal.writeTo(journal);

            VillageColonyMod.WORKERS.register(villager, colony).assign(ProfessionType.MINER);

            Task task = Task.create(colony, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION,
                    ResourceType.COBBLESTONE, 4);
            task.reserveFor(villager);
            task.start();
            ActionJournal.action(villager, "MINED", "COBBLESTONE", 3, new BlockPos(1, 2, 3), "say \"hi\"");
            task.complete();
            ActionJournal.flush();

            List<String> lines = Files.readAllLines(journal, StandardCharsets.UTF_8).stream()
                    .filter(line -> line.contains(villager.toString().substring(0, 8)))
                    .toList();

            context.assertTrue(lines.size() == 4, "o diário devia ter 4 linhas deste aldeão, teve " + lines);
            context.assertTrue(lines.get(0).contains("\"action\":\"TASK_TAKEN\"")
                            && lines.get(0).contains("\"prof\":\"MINER\""),
                    "a primeira linha devia ser a tarefa pega pelo mineiro: " + lines.get(0));
            context.assertTrue(lines.get(2).contains("\"action\":\"MINED\"")
                            && lines.get(2).contains("\"n\":3") && lines.get(2).contains("\"x\":1")
                            && lines.get(2).contains("say \\\"hi\\\""),
                    "a ação concreta saiu sem quantidade, posição ou aspas escapadas: " + lines.get(2));
            context.assertTrue(lines.get(3).contains("\"action\":\"TASK_DONE\"")
                            && lines.get(3).contains("\"ticks\":"),
                    "o fim da tarefa devia dizer quanto durou: " + lines.get(3));
            Files.deleteIfExists(journal);
        } catch (IOException failure) {
            throw new AssertionError("o teste não conseguiu usar o disco", failure);
        } finally {
            ActionJournal.writeTo(before);
            VillageColonyMod.WORKERS.remove(villager);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "action_journal_travel", tickLimit = 20)
    public void queueAndObservedTravelAreRecordedForEachAttempt(TestContext context) throws IOException {
        Path before = ActionJournal.file();
        Path journal = Files.createTempFile("journal-travel", ".jsonl");
        BlockPos start = context.getAbsolutePos(new BlockPos(1, 2, 1));
        var villager = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, start);
        UUID worker = villager.getUuid();
        UUID colony = UUID.randomUUID();
        Task task = null;

        try {
            ActionJournal.flush();
            ActionJournal.writeTo(journal);
            VillageColonyMod.WORKERS.register(worker, colony).assign(ProfessionType.MINER);
            task = VillageColonyMod.TASKS.create(colony, TaskType.COLLECT_STONE, TaskPriority.PRODUCTION,
                    ResourceType.COBBLESTONE, 4);
            task.reserveFor(worker);
            WorkTargets.set(worker, start.east(8));
            WorkTime.stateOf(worker, villager);
            WorkTime.stateOf(worker, villager);
            ActionJournal.flush();
            String queued = Files.readString(journal);
            context.assertTrue(queued.indexOf("TASK_QUEUED") >= 0
                            && queued.indexOf("TASK_QUEUED") < queued.indexOf("TASK_TAKEN")
                            && queued.lines().findFirst().orElseThrow().contains(colony.toString().substring(0, 8)),
                    "a fila deve identificar a colônia antes de alguém pegar a tarefa: " + queued);
            context.assertTrue(!queued.contains("TASK_TRAVEL_STARTED"), "destino sozinho não prova deslocamento");

            villager.refreshPositionAndAngles(start.east(), 0, 0);
            WorkTime.stateOf(worker, villager);
            villager.refreshPositionAndAngles(start.east(2), 0, 0);
            WorkTime.stateOf(worker, villager);
            task.release("first approach blocked");
            task.reserveFor(worker);
            villager.refreshPositionAndAngles(start.east(3), 0, 0);
            WorkTime.stateOf(worker, villager);
            task.release("second approach blocked");

            ActionJournal.flush();
            List<String> travel = Files.readAllLines(journal).stream()
                    .filter(line -> line.contains("TASK_TRAVEL_STARTED")).toList();
            String id = task.id().toString().substring(0, 8);
            context.assertTrue(travel.size() == 2 && travel.stream().allMatch(line -> line.contains(id)),
                    "o primeiro movimento deve sair uma vez a cada tentativa: " + travel);
            context.complete();
        } finally {
            ActionJournal.flush();
            ActionJournal.writeTo(before);
            WorkTargets.clear(worker);
            if (task != null) {
                VillageColonyMod.TASKS.remove(task.id());
            }
            VillageColonyMod.WORKERS.remove(worker);
            villager.discard();
            Files.deleteIfExists(journal);
        }
    }

    /** A soltura diz por quê; sem motivo, cai no estado de onde saiu — AUD-25. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "action_journal", tickLimit = 20)
    public void aReleaseWritesItsReason(TestContext context) {
        Path before = ActionJournal.file();
        UUID colony = UUID.randomUUID();
        UUID villager = UUID.randomUUID();

        try {
            Path journal = Files.createTempFile("villagecolony-actions-test", ".jsonl");
            ActionJournal.flush();
            ActionJournal.writeTo(journal);

            VillageColonyMod.WORKERS.register(villager, colony).assign(ProfessionType.SMELTER);

            Task task = Task.create(colony, TaskType.SMELT_MATERIAL, TaskPriority.PRODUCTION,
                    ResourceType.GLASS, 4);
            task.reserveFor(villager);
            task.release("none of 3 colony chests had minecraft:sand to smelt");
            task.reserveFor(villager);
            task.release();
            ActionJournal.flush();

            List<String> released = Files.readAllLines(journal, StandardCharsets.UTF_8).stream()
                    .filter(line -> line.contains(villager.toString().substring(0, 8)))
                    .filter(line -> line.contains("\"action\":\"TASK_RELEASED\""))
                    .toList();

            context.assertTrue(released.size() == 2, "o diário devia ter 2 solturas, teve " + released);
            context.assertTrue(released.get(0).contains("\"detail\":\"none of 3 colony chests had minecraft:sand to smelt\""),
                    "a soltura com motivo saiu sem ele: " + released.get(0));
            context.assertTrue(released.get(1).contains("\"detail\":\"RESERVED\""),
                    "a soltura sem motivo devia dizer o estado de onde saiu: " + released.get(1));
            Files.deleteIfExists(journal);
        } catch (IOException failure) {
            throw new AssertionError("o teste não conseguiu usar o disco", failure);
        } finally {
            ActionJournal.writeTo(before);
            VillageColonyMod.WORKERS.remove(villager);
        }

        context.complete();
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "farmer_refusal_journal", tickLimit = 20)
    public void farmerRefusalRecordsCropWorkerAndReason(TestContext context) throws Exception {
        Path before = ActionJournal.file();
        Path journal = Files.createTempFile("farmer-refusal", ".jsonl");
        var farmer = com.villagecolony.gametest.ColonyFixture.spawnAtWorld(context,
                net.minecraft.entity.EntityType.VILLAGER, context.getAbsolutePos(new BlockPos(1, 2, 1)));
        BlockPos crop = context.getAbsolutePos(new BlockPos(8, 2, 8));

        try {
            ActionJournal.flush();
            ActionJournal.writeTo(journal);
            Task task = Task.create(UUID.randomUUID(), TaskType.COLLECT_FOOD, TaskPriority.PRODUCTION, ResourceType.WHEAT, 1);
            var constructor = FarmerWork.Job.class.getDeclaredConstructor(Task.class, BlockPos.class);
            constructor.setAccessible(true);
            var job = constructor.newInstance(task, crop);
            job.target = crop;
            var giveUp = FarmerWork.class.getDeclaredMethod("giveUp", UUID.class, FarmerWork.Job.class,
                    net.minecraft.entity.passive.VillagerEntity.class);
            giveUp.setAccessible(true);
            giveUp.invoke(null, farmer.getUuid(), job, farmer);
            ActionJournal.flush();
            String content = Files.readString(journal, StandardCharsets.UTF_8);
            context.assertTrue(content.contains("GAVE_UP") && content.contains("approach timeout")
                            && content.contains(farmer.getBlockPos().toShortString())
                            && content.contains("\"x\":" + crop.getX())
                            && content.contains("\"y\":" + crop.getY())
                            && content.contains("\"z\":" + crop.getZ()),
                    "a recusa deve registrar canteiro, posição do aldeão e motivo: " + content);
            job.target = crop;
            var still = WorkStall.class.getDeclaredField("still");
            still.setAccessible(true);
            still.setInt(job.stall, WorkStall.LIMIT);
            giveUp.invoke(null, farmer.getUuid(), job, farmer);
            ActionJournal.flush();
            context.assertTrue(Files.readString(journal, StandardCharsets.UTF_8).contains("stationary"),
                    "a recusa por imobilidade deve informar o motivo");
        } finally {
            ActionJournal.writeTo(before);
            farmer.discard();
            Files.deleteIfExists(journal);
        }
        context.complete();
    }
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_refusal_journal", tickLimit = 20)
    public void shepherdRefusalRecordsSheepWorkerAndReason(TestContext context) throws Exception {
        Path before = ActionJournal.file();
        Path journal = Files.createTempFile("shepherd-refusal", ".jsonl");
        var shepherd = com.villagecolony.gametest.ColonyFixture.spawnAtWorld(context,
                net.minecraft.entity.EntityType.VILLAGER, context.getAbsolutePos(new BlockPos(1, 2, 1)));
        var sheep = com.villagecolony.gametest.ColonyFixture.spawnAtWorld(context,
                net.minecraft.entity.EntityType.SHEEP, context.getAbsolutePos(new BlockPos(8, 2, 8)));
        try {
            ActionJournal.flush();
            ActionJournal.writeTo(journal);
            Task task = Task.create(UUID.randomUUID(), TaskType.COLLECT_WOOL, TaskPriority.PRODUCTION, ResourceType.WHITE_WOOL, 1);
            task.reserveFor(shepherd.getUuid());
            task.start();
            Class<?> jobClass = Class.forName("com.villagecolony.fabric.work.ShepherdWork$Job");
            var constructor = jobClass.getDeclaredConstructor(Task.class, net.minecraft.util.math.Box.class);
            constructor.setAccessible(true);
            Object job = constructor.newInstance(task, sheep.getBoundingBox());
            var target = jobClass.getDeclaredField("sheep");
            target.setAccessible(true);
            target.set(job, sheep.getUuid());
            var giveUp = java.util.Arrays.stream(ShepherdWork.class.getDeclaredMethods())
                    .filter(method -> method.getName().equals("giveUp")).findFirst().orElseThrow();
            giveUp.setAccessible(true);
            if (giveUp.getParameterCount() == 2) {
                giveUp.invoke(null, shepherd.getUuid(), job);
            } else {
                giveUp.invoke(null, shepherd.getUuid(), job, shepherd, sheep);
            }
            ActionJournal.flush();
            String content = Files.readString(journal, StandardCharsets.UTF_8);
            context.assertTrue(content.contains("GAVE_UP") && content.contains("approach timeout")
                            && content.contains(shepherd.getBlockPos().toShortString())
                            && content.contains("\"x\":" + sheep.getBlockPos().getX())
                            && content.contains("\"y\":" + sheep.getBlockPos().getY())
                            && content.contains("\"z\":" + sheep.getBlockPos().getZ()),
                    "a recusa deve registrar ovelha, pastor e motivo: " + content);
            Task second = Task.create(UUID.randomUUID(), TaskType.COLLECT_WOOL, TaskPriority.PRODUCTION, ResourceType.WHITE_WOOL, 1);
            second.reserveFor(shepherd.getUuid());
            second.start();
            Object stalledJob = constructor.newInstance(second, sheep.getBoundingBox());
            target.set(stalledJob, sheep.getUuid());
            var stall = jobClass.getDeclaredField("stall");
            stall.setAccessible(true);
            var still = WorkStall.class.getDeclaredField("still");
            still.setAccessible(true);
            still.setInt(stall.get(stalledJob), WorkStall.LIMIT);
            giveUp.invoke(null, shepherd.getUuid(), stalledJob, shepherd, sheep);
            ActionJournal.flush();
            context.assertTrue(Files.readString(journal, StandardCharsets.UTF_8).contains("stationary"),
                    "a recusa por imobilidade deve informar o motivo");
        } finally {
            ActionJournal.writeTo(before);
            shepherd.discard();
            sheep.discard();
            Files.deleteIfExists(journal);
        }
        context.complete();
    }
}
