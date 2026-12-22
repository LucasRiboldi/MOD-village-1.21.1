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

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "action_journal_save", tickLimit = 20)
    public void theActiveSaveKeepsEveryProfessionAndTheFullWorkerIdentity(TestContext context) throws IOException {
        var server = context.getWorld().getServer();
        Path folder = server.getSavePath(net.minecraft.util.WorldSavePath.ROOT)
                .resolve("villagecolony").resolve("actions");
        Path log = java.util.Objects.requireNonNull(ActionJournal.file());
        UUID colony = UUID.randomUUID();
        var workers = new java.util.EnumMap<ProfessionType, UUID>(ProfessionType.class);

        try {
            for (ProfessionType profession : ProfessionType.values()) {
                UUID worker = UUID.randomUUID();
                workers.put(profession, worker);
                VillageColonyMod.WORKERS.register(worker, colony).assign(profession);
                ActionJournal.action(worker, "TEST_OBSERVATION", "sample", 1, context.getAbsolutePos(BlockPos.ORIGIN),
                        "save coverage");
            }
            ActionJournal.flush();
            Path saved = folder.resolve(log.getFileName());
            context.assertTrue(Files.isRegularFile(saved), "o diário também deve gravar dentro do save ativo");
            var entries = new java.util.EnumMap<ProfessionType, Integer>(ProfessionType.class);
            for (String line : Files.readAllLines(saved, StandardCharsets.UTF_8)) {
                if (!line.contains(colony.toString())) {
                    continue;
                }
                var row = com.google.gson.JsonParser.parseString(line).getAsJsonObject();
                ProfessionType profession = ProfessionType.valueOf(row.get("prof").getAsString());
                context.assertTrue(workers.get(profession).toString().equals(row.get("workerId").getAsString())
                                && row.has("at") && row.has("mod"),
                        "cada ação deve identificar o aldeão, a versão e a hora");
                entries.merge(profession, 1, Integer::sum);
            }
            context.assertTrue(entries.size() == workers.size() && entries.values().stream().allMatch(n -> n == 1),
                    "cada profissão deve gravar exatamente uma observação: " + entries);
            context.complete();
        } finally {
            workers.values().forEach(VillageColonyMod.WORKERS::remove);
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "action_journal_ready", tickLimit = 20)
    public void theCarpenterJournalTimesOnlyAnObservedReadyOrder(TestContext context) {
        var world = context.getWorld();
        var chestAt = context.getAbsolutePos(new BlockPos(2, 2, 2));
        var position = com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(chestAt);
        UUID colony = UUID.randomUUID();
        UUID worker = UUID.randomUUID();
        VillageColonyMod.COLONIES.register(com.villagecolony.core.colony.model.Colony.create(colony, position));
        VillageColonyMod.WORKERS.register(worker, colony).assign(ProfessionType.CARPENTER);
        VillageColonyMod.STORAGES.register(com.villagecolony.core.storage.model.WorkerStorage.of(worker, position));
        world.setBlockState(chestAt, net.minecraft.block.Blocks.CHEST.getDefaultState());
        try {
            var task = Task.create(colony, TaskType.CRAFT_WOOD_MATERIAL, TaskPriority.PRODUCTION,
                    ResourceType.OAK_STAIRS, 4);
            context.assertFalse(CraftInput.ready(world, task), "o pedido nasce sem madeira");
            context.assertFalse(ActionJournal.pending().stream().anyMatch(line -> line.contains("TASK_READY")
                            && line.contains(task.id().toString())), "a falta de madeira não é prontidão");

            var chest = (net.minecraft.inventory.Inventory) world.getBlockEntity(chestAt);
            chest.setStack(0, new net.minecraft.item.ItemStack(net.minecraft.item.Items.OAK_PLANKS, 16));
            CraftInput.clearAll();
            context.assertTrue(CraftInput.ready(world, task) && CraftInput.ready(world, task),
                    "a madeira deve deixar a encomenda pronta, inclusive na consulta repetida");
            task.reserveFor(worker);
            task.start();
            task.complete();

            var entries = ActionJournal.pending().stream().filter(line -> line.contains(task.id().toString()))
                    .map(line -> com.google.gson.JsonParser.parseString(line).getAsJsonObject()).toList();
            context.assertTrue(entries.stream().filter(row -> row.get("action").getAsString().equals("TASK_READY"))
                            .count() == 1, "o diário deve registrar uma vez quando a peça pode ser feita");
            context.assertTrue(entries.stream().anyMatch(row -> row.get("action").getAsString().equals("TASK_STARTED")
                            && row.has("ticks") && row.get("ticks").getAsLong() == 0),
                    "o início no mesmo tique da confirmação deve registrar espera zero");
        } finally {
            VillageColonyMod.STORAGES.remove(worker);
            VillageColonyMod.WORKERS.remove(worker);
            VillageColonyMod.COLONIES.remove(colony);
            CraftInput.clearAll();
        }
        context.complete();
    }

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
            var setAside = ShepherdWork.class.getDeclaredMethod("setAside",
                    net.minecraft.server.world.ServerWorld.class, net.minecraft.entity.passive.VillagerEntity.class,
                    jobClass, net.minecraft.entity.passive.SheepEntity.class, String.class);
            setAside.setAccessible(true);
            setAside.invoke(null, context.getWorld(), shepherd, job, sheep, "approach timeout");
            setAside.invoke(null, context.getWorld(), shepherd, job, sheep, "stationary");
            ActionJournal.flush();
            List<String> events = Files.readAllLines(journal, StandardCharsets.UTF_8);
            for (String reason : List.of("approach timeout", "stationary")) {
                context.assertTrue(events.stream().anyMatch(event ->
                                event.contains("SET_ASIDE") && event.contains(reason)
                                        && event.contains(shepherd.getUuid().toString())
                                        && event.contains(shepherd.getBlockPos().toShortString())
                                        && event.contains(sheep.getUuid().toString())
                                        && event.contains("ticks=" + ShepherdShearingTargets.WAIT)
                                        && event.contains("\"x\":" + sheep.getBlockPos().getX())
                                        && event.contains("\"y\":" + sheep.getBlockPos().getY())
                                        && event.contains("\"z\":" + sheep.getBlockPos().getZ())),
                        "a espera deve registrar ovelha, pastor, prazo e motivo: " + events);
            }
        } finally {
            ActionJournal.writeTo(before);
            shepherd.discard();
            sheep.discard();
            Files.deleteIfExists(journal);
        }
        context.complete();
    }
}
