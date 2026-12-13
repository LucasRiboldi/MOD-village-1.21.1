package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.core.storage.model.WorkerStorage;
import com.villagecolony.core.task.model.Task;
import com.villagecolony.core.task.model.TaskType;
import com.villagecolony.core.task.model.TaskPriority;
import com.villagecolony.core.type.ResourceType;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Regra 434, ADR-077: a sala escondida do bunker e a cama de cada mineiro. */
public class MineBunkerGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker", tickLimit = 20)
    public void theBunkerOpensBehindTheWallAndEachMinerGetsHisOwnBed(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(0, 1, 0));
        UUID colonyId = UUID.randomUUID();
        List<Entity> spawned = new ArrayList<>();
        MineBunker bunker = new MineBunker(MinecraftTypeAdapter.toColonyPos(base.add(3, 1, 0)), Side.SOUTH);

        for (BlockPos at : BlockPos.iterate(base, base.add(6, 5, MineBunker.Plan.ROOM_V1.lastRow + 1))) {
            world.setBlockState(at, Blocks.STONE.getDefaultState());
        }
        for (int y = 1; y <= 3; y++) {
            world.setBlockState(base.add(3, y, 0), Blocks.AIR.getDefaultState());
        }

        Mine mine = VillageColonyMod.MINES.open(colonyId, MineShaft.from(
                MinecraftTypeAdapter.toColonyPos(base.add(-48, 4, 0)), Side.SOUTH));
        try {
            BlockPos lateral = base.add(5, 1, 4);
            world.setBlockState(lateral, Blocks.AIR.getDefaultState());
            BlockPos occupied = MinecraftTypeAdapter.toBlockPos(bunker.bedFoot(0));
            world.setBlockState(occupied, Blocks.CHEST.getDefaultState());
            context.assertFalse(MineBunkers.open(world, bunker), "o baú impede a construção");
            context.assertTrue(world.getBlockState(occupied).isOf(Blocks.CHEST) && world.getBlockState(lateral).isAir()
                    && world.getBlockState(occupied.up()).isOf(Blocks.STONE), "a tentativa alterou parte da sala");
            world.setBlockState(occupied, Blocks.STONE.getDefaultState());
            context.assertTrue(MineBunkers.open(world, bunker), "a sala junto da caverna deve caber");
            for (ColonyPos cell : bunker.shell()) {
                BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
                context.assertTrue(world.getBlockState(at).isOpaqueFullCube(world, at), "abertura indevida em " + at);
            }
            MineBunkers.placeBed(world, bunker, 0);
            mine.graph().recordBunker(bunker);

            BlockPos door = MinecraftTypeAdapter.toBlockPos(bunker.door().get(0));
            BlockPos sideWall = door.south(3).east(2);
            context.assertTrue(BlockProtection.isColonyBuilt(sideWall),
                    "a vedação do bunker precisa ser reconhecida como estrutura da colônia");
            context.assertFalse(MineRock.canDig(world, sideWall), "Regra 434: o mineiro pode cavar a lateral");
            context.assertTrue(MineRock.canDig(world, sideWall.east()), "a rocha externa deve continuar livre");
            context.assertTrue(world.getBlockState(door).getBlock() instanceof DoorBlock
                    && world.getBlockState(door.up()).getBlock() instanceof DoorBlock, "Regra 434: sem porta no bunker");
            context.assertTrue(world.getBlockState(door.east()).isOf(Blocks.STONE)
                    && world.getBlockState(door.up(2)).isOf(Blocks.STONE), "Regra 434: a porta não ficou escondida");
            context.assertTrue(world.getBlockState(MinecraftTypeAdapter.toBlockPos(bunker.torch()))
                    .isOf(Blocks.WALL_TORCH), "Regra 434: o bunker ficou sem tocha");
            context.assertTrue(world.getBlockState(MinecraftTypeAdapter.toBlockPos(bunker.room().get(4))).isAir(),
                    "Regra 434: a sala não abriu");

            VillagerEntity first = miner(world, bunker, spawned);
            Task task = VillageColonyMod.TASKS.create(colonyId, TaskType.COLLECT_STONE,
                    TaskPriority.PRODUCTION, ResourceType.RAW_IRON, 1);
            try {
                task.reserveFor(first.getUuid());
                MinerWork.Job job = new MinerWork.Job(task, sideWall);
                world.setBlockState(sideWall, Blocks.IRON_ORE.getDefaultState());
                job.target = sideWall;
                job.required = 1;
                MinerHands.mine(world, first, job, WorkerStorage.of(first.getUuid(), bunker.wall()));
                context.assertTrue(world.getBlockState(sideWall).isOf(Blocks.IRON_ORE) && job.target == null,
                        "a picareta precisa soltar o alvo reservado sem quebrar a lateral");
            } finally {
                VillageColonyMod.TASKS.remove(task.id());
            }
            VillagerEntity second = miner(world, bunker, spawned);
            context.assertTrue(MineBunkers.bind(world, mine, first), "Regra 434: o mineiro não ganhou a cama");
            context.assertTrue(MineBunkers.bind(world, mine, second), "Regra 434: o segundo mineiro ficou sem cama");
            context.assertFalse(MineBunkers.bind(world, mine, first), "o mineiro com cama de bunker trocou de novo");

            BlockPos firstBed = home(first).orElseThrow();
            BlockPos secondBed = home(second).orElseThrow();
            context.assertTrue(firstBed.equals(MinecraftTypeAdapter.toBlockPos(bunker.bedHead(0))),
                    "o primeiro mineiro não ficou com a cama posta " + firstBed);
            context.assertTrue(secondBed.equals(MinecraftTypeAdapter.toBlockPos(bunker.bedHead(1)))
                    && world.getBlockState(secondBed).getBlock() instanceof BedBlock,
                    "Regra 434: a cama do segundo mineiro não apareceu " + secondBed);
            context.assertTrue(MineBunkers.isBunkerBed(firstBed) && !MineBunkers.isBunkerBed(base),
                    "ADR-077: a cama de bunker não foi reconhecida");
        } finally {
            VillageColonyMod.MINES.removeOfColony(colonyId);
            spawned.forEach(Entity::discard);
            for (BlockPos at : BlockPos.iterate(base, base.add(6, 5, MineBunker.Plan.ROOM_V1.lastRow + 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.FORCE_STATE
                        | net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_generation", tickLimit = 30)
    public void thirdCircularLevelBuildsTheBunkerOnAFreeWall(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colony = UUID.randomUUID();
        MineShaft sample = MineShaft.opening(new ColonyPos(0, 0, 0), Side.SOUTH).deepened().deepened();
        ColonyPos offset = sample.hallFloor();
        BlockPos base = context.getAbsolutePos(new BlockPos(3, 8, 3));
        ColonyPos mouth = MinecraftTypeAdapter.toColonyPos(base.add(-offset.x(), -offset.y(), -offset.z()));
        MineShaft first = MineShaft.opening(mouth, Side.SOUTH);
        MineShaft second = first.deepened();
        MineShaft third = second.deepened();
        Mine mine = VillageColonyMod.MINES.open(colony, third);
        mine.graph().recordStage(first);
        mine.graph().recordStage(second);
        ColonyPos center = MineStairZone.hallCenter(third, third.shared(), third.armEnd());
        Map<BlockPos, BlockState> before = new HashMap<>();
        try {
            for (Side side : Side.values()) {
                MineBunker candidate = new MineBunker(MineRounds.atWall(center, side), side);
                for (ColonyPos cell : candidate.volume()) {
                    BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
                    before.putIfAbsent(at, world.getBlockState(at));
                    world.setBlockState(at, Blocks.STONE.getDefaultState());
                }
            }
            MineBunker firstFit = java.util.Arrays.stream(Side.values())
                    .map(side -> new MineBunker(MineRounds.atWall(center, side), side))
                    .filter(candidate -> MineRounds.fits(mine, candidate)).findFirst().orElseThrow();
            BlockPos chest = MinecraftTypeAdapter.toBlockPos(firstFit.bedHead(0));
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            BlockPos feet = MinecraftTypeAdapter.toBlockPos(center);
            for (int y = -1; y < 3; y++) {
                BlockPos at = feet.up(y);
                before.putIfAbsent(at, world.getBlockState(at));
                world.setBlockState(at, (y == -1 ? Blocks.STONE : Blocks.AIR).getDefaultState());
            }
            while (mine.arm(0).cut() < third.armEnd()) {
                mine.arm(0).nextPosition();
            }
            context.assertTrue(MineEntrance.levelsDown(world, colony, mine) == 2, "o salão precisa estar no nível 3");
            context.assertTrue(MineRounds.loaded(world, feet) && MineRounds.solid(world, feet.down())
                    && MineRounds.open(world, feet) && MineRounds.open(world, feet.up()) && MineRounds.open(world, feet.up(2)),
                    "o salão precisa estar carregado e transitável em " + feet + " piso=" + world.getBlockState(feet.down()));
            MineRounds.next(world, mine, mine.arm(0));
            context.assertTrue(mine.graph().bunkers().size() == 1, "o salão real do terceiro nível ficou sem bunker");
            MineBunker built = mine.graph().bunkers().iterator().next();
            context.assertTrue(built.side() != firstFit.side() && world.getBlockState(chest).isOf(Blocks.CHEST),
                    "o gerador precisa preservar o baú e usar outra parede");
            context.assertTrue(world.getBlockState(MinecraftTypeAdapter.toBlockPos(built.door().getFirst()))
                    .isOf(Blocks.OAK_DOOR), "o salão precisa da porta");
            for (int slot = 0; slot < MineBunker.BEDS; slot++) {
                context.assertTrue(world.getBlockState(MinecraftTypeAdapter.toBlockPos(built.bedHead(slot)))
                        .isOf(Blocks.RED_BED), "falta cama no salão");
            }
        } finally {
            VillageColonyMod.MINES.removeOfColony(colony);
            before.forEach((at, state) -> world.setBlockState(at, state));
        }
        context.complete();
    }

    private static VillagerEntity miner(ServerWorld world, MineBunker bunker, List<Entity> spawned) {
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        BlockPos at = MinecraftTypeAdapter.toBlockPos(new ColonyPos(bunker.wall().x(), bunker.wall().y() + 1,
                bunker.wall().z() + 3));
        villager.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        villager.setAiDisabled(true);
        world.spawnEntity(villager);
        spawned.add(villager);
        return villager;
    }

    private static Optional<BlockPos> home(VillagerEntity villager) {
        return villager.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME).map(GlobalPos::pos);
    }

    /** Regra 435: com um bunker mais fundo, as camas do de cima vão para ele, e o mineiro se vincula ao novo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_front", tickLimit = 20)
    public void theBedsFollowTheFrontToTheDeeperBunker(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(0, 1, 0));
        UUID colonyId = UUID.randomUUID();
        List<Entity> spawned = new ArrayList<>();
        MineBunker upper = new MineBunker(MinecraftTypeAdapter.toColonyPos(base.add(3, 7, 0)), Side.SOUTH);
        MineBunker deeper = new MineBunker(MinecraftTypeAdapter.toColonyPos(base.add(3, 1, 0)), Side.SOUTH);

        for (BlockPos at : BlockPos.iterate(base, base.add(6, 11, MineBunker.Plan.ROOM_V1.lastRow + 1))) {
            world.setBlockState(at, Blocks.STONE.getDefaultState());
        }

        Mine mine = VillageColonyMod.MINES.open(colonyId, MineShaft.from(
                MinecraftTypeAdapter.toColonyPos(base.add(-48, 8, 0)), Side.SOUTH));
        try {
            context.assertTrue(MineBunkers.open(world, upper), "bunker de cima recusado");
            MineBunkers.placeBed(world, upper, 0);
            MineBunkers.placeBed(world, upper, 1);
            mine.graph().recordBunker(upper);
            VillagerEntity first = miner(world, upper, spawned);
            context.assertTrue(MineBunkers.bind(world, mine, first), "o mineiro não ganhou a cama de cima");
            VillageColonyMod.WORKERS.register(first.getUuid(), colonyId);

            context.assertTrue(MineBunkers.open(world, deeper), "bunker de baixo recusado");
            MineBunkers.placeBed(world, deeper, 0);
            int carried = MineBunkers.carryBeds(world, mine, deeper);
            mine.graph().recordBunker(deeper);

            context.assertTrue(carried == 2, "Regra 435: as camas levadas foram " + carried);
            context.assertTrue(world.getBlockState(MinecraftTypeAdapter.toBlockPos(upper.bedFoot(0))).isAir(),
                    "Regra 435: a cama ficou no bunker de cima");
            context.assertTrue(home(first).isEmpty(), "Regra 435: o mineiro ficou com a cama que saiu");
            context.assertTrue(MineBunkers.active(mine).filter(deeper::equals).isPresent(),
                    "Regra 435: o bunker que vale não é o mais fundo");
            context.assertTrue(MineBunkers.bind(world, mine, first)
                            && home(first).filter(MinecraftTypeAdapter.toBlockPos(deeper.bedHead(0))::equals).isPresent(),
                    "Regra 435: o mineiro não foi para o bunker novo " + home(first));
        } finally {
            VillageColonyMod.MINES.removeOfColony(colonyId);
            spawned.forEach(entity -> VillageColonyMod.WORKERS.remove(entity.getUuid()));
            spawned.forEach(Entity::discard);
            for (BlockPos at : BlockPos.iterate(base, base.add(6, 11, MineBunker.Plan.ROOM_V1.lastRow + 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.FORCE_STATE
                        | net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
        }

        context.complete();
    }

    /** Regra 435: um dia em sete o mineiro folga, escalonado; no resto da semana ele trabalha. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_day_off", tickLimit = 20)
    public void eachMinerHasOneDayOffAWeekAndTheOthersWork(TestContext context) {
        ServerWorld world = context.getWorld();
        long before = world.getTimeOfDay();
        UUID colonyId = UUID.randomUUID();
        List<Entity> spawned = new ArrayList<>();
        MineBunker spot = new MineBunker(MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(1, 2, 1))),
                Side.SOUTH);
        VillagerEntity first = miner(world, spot, spawned);
        VillagerEntity second = miner(world, spot, spawned);
        for (Entity miner : spawned) {
            VillageColonyMod.WORKERS.register(miner.getUuid(), colonyId)
                    .assign(com.villagecolony.core.worker.model.ProfessionType.MINER);
        }
        try {
            long week = (before / 24_000 / 7 + 1) * 7 * 24_000L;
            int[] off = new int[2];
            for (int day = 0; day < 7; day++) {
                world.setTimeOfDay(week + day * 24_000L + 2_000);
                boolean firstOff = com.villagecolony.fabric.brain.WorkHours.isDayOff(world, first);
                boolean secondOff = com.villagecolony.fabric.brain.WorkHours.isDayOff(world, second);
                context.assertFalse(firstOff && secondOff, "Regra 435: os dois mineiros folgaram no mesmo dia");
                context.assertTrue(firstOff != com.villagecolony.fabric.brain.WorkHours.isWorkTime(world, first)
                        || first.isBaby(), "Regra 435: o mineiro de folga contou como expediente");
                off[0] += firstOff ? 1 : 0;
                off[1] += secondOff ? 1 : 0;
            }
            context.assertTrue(off[0] == 1 && off[1] == 1,
                    "Regra 435: folgas na semana " + off[0] + " e " + off[1]);
        } finally {
            world.setTimeOfDay(before);
            spawned.forEach(entity -> VillageColonyMod.WORKERS.remove(entity.getUuid()));
            spawned.forEach(Entity::discard);
        }

        context.complete();
    }
}
