package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkHours;
import com.villagecolony.fabric.integration.ColonyPathing;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** ADR-080. Exercita a passagem real, inclusive a primeira após uma recarga. */
public class MineShiftGameTest implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_shift", tickLimit = 40)
    public void firstPassRepairsAndReservesFourBeds(TestContext context) {
        try (Site site = new Site(context, true)) {
            MineBunker room = site.room();
            VillagerEntity miner = site.miner(site.start.south(3));
            if (WorkHours.isDayOff(site.world, miner)) {
                site.world.setTimeOfDay(site.time + 24000);
            }
            BlockPos door = MinecraftTypeAdapter.toBlockPos(room.door().get(0));
            site.world.setBlockState(door, site.world.getBlockState(door).with(DoorBlock.OPEN, true));
            MineBunkers.clearAll();
            MineBunkers.pass(site.world);
            context.assertTrue(miner.getBrain().hasMemoryModule(MemoryModuleType.HOME), "primeira passagem sem vínculo");
            for (int i = 0; i < MineBunker.BEDS; i++) {
                BlockPos head = MinecraftTypeAdapter.toBlockPos(room.bedHead(i));
                context.assertTrue(site.world.getBlockState(head).getBlock() instanceof BedBlock, "sem cama " + i);
                context.assertTrue(site.world.getPointOfInterestStorage().getFreeTickets(head) == 0,
                        "cama disponível para reprodução " + i);
            }
            context.assertFalse(site.world.getBlockState(door).get(DoorBlock.OPEN), "porta aberta sem passagem");
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_child", tickLimit = 40)
    public void childrenStayOutsideAndAdultsCannotBreedBelow(TestContext context) {
        try (Site site = new Site(context, true)) {
            MineBunker room = site.room();
            BlockPos door = MinecraftTypeAdapter.toBlockPos(room.door().get(0));
            VillagerEntity child = site.villager(site.start.north(5));
            child.setBreedingAge(-1000);
            context.assertTrue(ColonyPathing.forWalker(site.world, child, door.getX(), door.getY(), door.getZ(),
                    PathNodeType.WALKABLE) == PathNodeType.BLOCKED, "criança entrou no bunker");
            VillagerEntity adult = site.villager(site.start.south(3));
            context.assertFalse(WorkHours.mayCourt(adult), "namoro dentro do bunker");
            VillagerEntity mate = site.villager(site.start.north(5));
            adult.getBrain().remember(MemoryModuleType.BREED_TARGET, mate);
            mate.getBrain().remember(MemoryModuleType.BREED_TARGET, adult);
            com.villagecolony.fabric.brain.MineArea.beforeBrain(mate);
            context.assertFalse(adult.getBrain().hasMemoryModule(MemoryModuleType.BREED_TARGET)
                    || mate.getBrain().hasMemoryModule(MemoryModuleType.BREED_TARGET), "par da superfície ainda ativo");
            child.refreshPositionAndAngles(site.start.south(3), 0, 0);
            context.assertFalse(com.villagecolony.fabric.brain.MineArea.blocksEntry(child, door), "criança de mundo antigo presa no bunker");
            com.villagecolony.fabric.brain.MineArea.beforeBrain(child);
            MineBunkers.pass(site.world);
            context.assertTrue(child.getBrain().hasMemoryModule(MemoryModuleType.WALK_TARGET), "sem direção de saída");
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_prospect", tickLimit = 40)
    public void secondMinerUsesTheGalleryWithoutTakingTheDescent(TestContext context) {
        try (Site site = new Site(context)) {
            site.mine.graph().recordRound(new MineRound(MinecraftTypeAdapter.toColonyPos(site.start),
                    List.of(new MineRound.Gallery(Side.SOUTH, 6)), true));
            VillagerEntity first = site.miner(site.start.south(1));
            VillagerEntity second = site.miner(site.start.south(3));
            BlockPos iron = site.start.south(5).east(2);
            site.world.setBlockState(iron, Blocks.IRON_ORE.getDefaultState());
            BlockPos support = site.start.south(3).west(2);
            site.world.setBlockState(support, Blocks.COAL_ORE.getDefaultState());
            BlockPos diamond = site.start.south(3).east(2).up();
            site.world.setBlockState(diamond, Blocks.DIAMOND_ORE.getDefaultState());
            context.assertFalse(MineProspecting.safe(site.world, site.mine, support), "apoio liberado para corte");
            MineClaims.claimArm(site.mine.id(), first.getUuid(), 1);
            MinerWork.Job job = site.job(second);
            MinerSteps.startNextStone(site.world, second.getUuid(), job, second);
            context.assertTrue(iron.equals(job.target), "segundo não escolheu o ferro exposto pedido");
            context.assertTrue(MineClaims.armAlreadyHeld(site.mine.id(), second.getUuid()).isEmpty(),
                    "segundo disputou a descida");
            VillagerEntity third = site.miner(site.start.south(4));
            MinerWork.Job other = site.job(third);
            MinerSteps.startNextStone(site.world, third.getUuid(), other, third);
            context.assertTrue(diamond.equals(other.target) && !job.approach.equals(other.approach),
                    "terceiro sem frente própria " + other.target + " proteção " + MineRoute.protects(site.mine, diamond));
            MinerHands.pause(second);
            context.assertFalse(MineProspecting.taken(other, iron), "alvo retido no descanso");

            MinerSteps.startNextStone(site.world, second.getUuid(), job, second);
            context.assertTrue(iron.equals(job.target), "o segundo mineiro pode retomar o ferro após a pausa");
            BlockPos workingAt = job.approach;
            second.refreshPositionAndAngles(workingAt, 0, 0);
            BlockPos chest = site.start.west(3).south(7);
            site.world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            var storage = com.villagecolony.core.storage.model.WorkerStorage.of(second.getUuid(),
                    MinecraftTypeAdapter.toColonyPos(chest));
            VillageColonyMod.STORAGES.register(storage);
            long day = Math.floorDiv(site.time, 24_000L) * 24_000L;
            site.world.setTimeOfDay(day + 1_000);
            try {
                for (int tick = 0; tick < 150 && job.target != null; tick++) {
                    MinerSteps.step(site.world, second.getUuid(), job, false);
                }
                var inventory = (net.minecraft.inventory.Inventory) site.world.getBlockEntity(chest);
                context.assertTrue(site.world.isAir(iron) && inventory.count(net.minecraft.item.Items.RAW_IRON) > 0,
                        "com a descida ocupada, o segundo mineiro deve extrair e guardar ferro de uma galeria livre");
                context.assertTrue(MineClaims.armAlreadyHeld(site.mine.id(), first.getUuid()).isPresent(),
                        "a produção da galeria deve respeitar a reserva da descida de outro mineiro");
            } finally {
                VillageColonyMod.STORAGES.remove(second.getUuid());
                site.world.setBlockState(chest, Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_blocked", tickLimit = 40)
    public void routeChecksTheWorldAndRefreshesAfterANewGallery(TestContext context) {
        try (Site site = new Site(context)) {
            BlockPos from = site.start.south();
            BlockPos to = site.start.south(6);
            MineWalk.inside(site.mine, from);
            site.mine.graph().recordRound(new MineRound(MinecraftTypeAdapter.toColonyPos(site.start),
                    List.of(new MineRound.Gallery(Side.SOUTH, 6)), true));
            context.assertTrue(MineWalk.toward(site.world, site.mine, from, to)
                    .filter(leg -> leg.remaining() == 5 && leg.waypoint().equals(to)).isPresent(),
                    "o mapa ignorou a galeria nova");
            for (BlockPos pos : BlockPos.iterate(site.start.south(3).west(), site.start.south(3).east().up(2))) {
                site.world.setBlockState(pos, Blocks.STONE.getDefaultState());
            }
            context.assertTrue(MineWalk.toward(site.world, site.mine, from, to).isEmpty(), "rota através da parede");
            VillagerEntity explorer = site.miner(from);
            MinerWork.Job job = site.job(explorer);
            job.target = to.east(2);
            job.approach = to;
            job.prospecting = true;
            MineProspecting.advance(site.world, explorer, job);
            context.assertTrue(job.target == null && job.detour == null && job.stepDown == null,
                    "o explorador tentou cavar a obstrução");
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_threat", tickLimit = 40)
    public void panicReleasesTheFaceAndKeepsTheDoorClear(TestContext context) {
        try (Site site = new Site(context, true)) {
            MineBunker bunker = site.room();
            BlockPos door = MinecraftTypeAdapter.toBlockPos(bunker.door().get(0));
            VillagerEntity miner = site.miner(door);
            MinerWork.Job job = site.job(miner);
            job.target = site.start.east();
            MineClaims.claimArm(site.mine.id(), miner.getUuid(), 1);
            miner.getBrain().remember(MemoryModuleType.NEAREST_HOSTILE, site.villager(site.start.north()));
            MineBunkers.pass(site.world);
            context.assertTrue(job.target == null && MineClaims.diggersIn(site.mine.id()) == 0, "reserva em pânico");
            context.assertTrue(miner.getBrain().hasMemoryModule(MemoryModuleType.WALK_TARGET), "sem rota ao abrigo");
            MineRefuge.closeDoor(site.world, bunker);
            context.assertTrue(site.world.getBlockState(door).get(DoorBlock.OPEN), "porta fechada sobre o mineiro");
            miner.refreshPositionAndAngles(site.start.south(3), 0, 0);
            MineRefuge.closeDoor(site.world, bunker);
            context.assertFalse(site.world.getBlockState(door).get(DoorBlock.OPEN), "porta aberta atrás do mineiro");
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_credit", tickLimit = 40)
    public void deliverySurvivesReassignmentOnlyForTheSameOrder(TestContext context) {
        try (Site site = new Site(context)) {
            VillagerEntity first = site.miner(site.start);
            MinerWork.Job original = site.job(first);
            BlockPos chest = site.start.west(2);
            site.world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            WorkerStorage storage = WorkerStorage.of(first.getUuid(), MinecraftTypeAdapter.toColonyPos(chest));
            MinerHaul.credit(original, MinerHaul.deposit(site.world, storage,
                    List.of(new ItemStack(Items.COAL, 6), new ItemStack(Items.RAW_IRON, 3)), site.start, Items.RAW_IRON));
            original.task.release();
            MinerWork.forget(first.getUuid());
            VillagerEntity next = site.miner(site.start.south());
            original.task.reserveFor(next.getUuid());
            MinerWork.Job retry = new MinerWork.Job(original.task, site.start);
            context.assertTrue(retry.toward == 3, "perdeu depósito ou contou sobra");
            retry.target = site.start.south(5).east(2);
            site.world.setBlockState(retry.target, Blocks.IRON_ORE.getDefaultState());
            retry.required = 1;
            MinerHands.mine(site.world, next, retry,
                    WorkerStorage.of(next.getUuid(), MinecraftTypeAdapter.toColonyPos(chest)));
            var inventory = (net.minecraft.block.entity.ChestBlockEntity) site.world.getBlockEntity(chest);
            context.assertTrue(inventory.count(Items.RAW_IRON) >= 4 && inventory.count(Items.COAL) == 6,
                    "o diário não bate com o baú");
            context.assertTrue(retry.task.state() == com.villagecolony.core.task.model.TaskState.COMPLETED,
                    "pedido não concluído");
            context.assertTrue(site.job(first).toward == 0, "depósito de outro pedido");
        }
        context.complete();
    }

    private static final class Site implements AutoCloseable {
        final ServerWorld world;
        final BlockPos start;
        final UUID id = UUID.randomUUID();
        final Mine mine;
        final long time;
        final List<VillagerEntity> villagers = new ArrayList<>();
        final List<Task> tasks = new ArrayList<>();

        Site(TestContext context) {
            this(context, false);
        }

        Site(TestContext context, boolean bunkerAlongsideShaft) {
            world = context.getWorld();
            time = world.getTimeOfDay();
            start = context.getAbsolutePos(new BlockPos(3, 2, 0));
            BlockPos mouth = (bunkerAlongsideShaft ? start.west(48) : start).up(16);
            mine = VillageColonyMod.MINES.open(id, MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth), Side.SOUTH));
            for (BlockPos at : BlockPos.iterate(start.west(3).down(), start.east(3).south(8).down())) {
                world.setBlockState(at, Blocks.STONE.getDefaultState());
            }
        }

        MineBunker room() {
            MineBunker bunker = new MineBunker(MinecraftTypeAdapter.toColonyPos(start), Side.SOUTH);
            for (BlockPos cell : BlockPos.iterate(start.west(2).south().down(), start.east(2).south(8).up(3))) {
                world.setBlockState(cell, Blocks.STONE.getDefaultState());
            }
            if (!MineBunkers.open(world, bunker)) {
                throw new AssertionError("O bunker da mina de teste deve caber na rocha");
            }
            MineBunkers.placeBed(world, bunker, 0);
            mine.graph().recordBunker(bunker);
            return bunker;
        }

        VillagerEntity villager(BlockPos at) {
            VillagerEntity entity = EntityType.VILLAGER.create(world);
            entity.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            entity.setAiDisabled(true);
            world.spawnEntity(entity);
            villagers.add(entity);
            return entity;
        }

        VillagerEntity miner(BlockPos at) {
            VillagerEntity entity = villager(at);
            VillageColonyMod.WORKERS.register(entity.getUuid(), id).assign(ProfessionType.MINER);
            return entity;
        }

        MinerWork.Job job(VillagerEntity miner) {
            Task task = VillageColonyMod.TASKS.create(id, TaskType.COLLECT_STONE,
                    TaskPriority.PRODUCTION, ResourceType.RAW_IRON, 4);
            tasks.add(task);
            task.reserveFor(miner.getUuid());
            MinerWork.Job job = new MinerWork.Job(task, start);
            MinerWork.JOBS.put(miner.getUuid(), job);
            return job;
        }

        @Override
        public void close() {
            world.setTimeOfDay(time);
            for (VillagerEntity entity : villagers) {
                MinerWork.forget(entity.getUuid());
                VillageColonyMod.WORKERS.remove(entity.getUuid());
                entity.discard();
            }
            tasks.forEach(task -> VillageColonyMod.TASKS.remove(task.id()));
            VillageColonyMod.MINES.removeOfColony(id);
            MineBunkers.clearAll();
            for (BlockPos at : BlockPos.iterate(start.west(3).down(), start.east(3).south(8).up(4))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
        }
    }
}
