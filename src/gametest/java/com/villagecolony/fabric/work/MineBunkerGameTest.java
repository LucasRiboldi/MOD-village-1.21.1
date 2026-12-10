package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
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
import java.util.List;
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

        for (BlockPos at : BlockPos.iterate(base, base.add(6, 5, MineBunker.ROWS + 1))) {
            world.setBlockState(at, Blocks.STONE.getDefaultState());
        }
        for (int y = 1; y <= 3; y++) {
            world.setBlockState(base.add(3, y, 0), Blocks.AIR.getDefaultState());
        }

        Mine mine = VillageColonyMod.MINES.open(colonyId, MineShaft.from(
                MinecraftTypeAdapter.toColonyPos(base.add(3, 4, 0)), Side.SOUTH));
        try {
            MineBunkers.open(world, bunker);
            MineBunkers.placeBed(world, bunker, 0);
            mine.graph().recordBunker(bunker);

            BlockPos door = MinecraftTypeAdapter.toBlockPos(bunker.door().get(0));
            context.assertTrue(world.getBlockState(door).getBlock() instanceof DoorBlock
                    && world.getBlockState(door.up()).getBlock() instanceof DoorBlock, "Regra 434: sem porta no bunker");
            context.assertTrue(world.getBlockState(door.east()).isOf(Blocks.STONE)
                    && world.getBlockState(door.up(2)).isOf(Blocks.STONE), "Regra 434: a porta não ficou escondida");
            context.assertTrue(world.getBlockState(MinecraftTypeAdapter.toBlockPos(bunker.torch()))
                    .isOf(Blocks.WALL_TORCH), "Regra 434: o bunker ficou sem tocha");
            context.assertTrue(world.getBlockState(MinecraftTypeAdapter.toBlockPos(bunker.room().get(4))).isAir(),
                    "Regra 434: a sala não abriu");

            VillagerEntity first = miner(world, bunker, spawned);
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
            for (BlockPos at : BlockPos.iterate(base, base.add(6, 5, MineBunker.ROWS + 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), net.minecraft.block.Block.FORCE_STATE
                        | net.minecraft.block.Block.NOTIFY_LISTENERS);
            }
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
        MineBunker upper = new MineBunker(MinecraftTypeAdapter.toColonyPos(base.add(3, 5, 0)), Side.SOUTH);
        MineBunker deeper = new MineBunker(MinecraftTypeAdapter.toColonyPos(base.add(3, 1, 0)), Side.SOUTH);

        for (BlockPos at : BlockPos.iterate(base, base.add(6, 8, MineBunker.ROWS + 1))) {
            world.setBlockState(at, Blocks.STONE.getDefaultState());
        }

        Mine mine = VillageColonyMod.MINES.open(colonyId, MineShaft.from(
                MinecraftTypeAdapter.toColonyPos(base.add(3, 8, 0)), Side.SOUTH));
        try {
            MineBunkers.open(world, upper);
            MineBunkers.placeBed(world, upper, 0);
            MineBunkers.placeBed(world, upper, 1);
            mine.graph().recordBunker(upper);
            VillagerEntity first = miner(world, upper, spawned);
            context.assertTrue(MineBunkers.bind(world, mine, first), "o mineiro não ganhou a cama de cima");
            VillageColonyMod.WORKERS.register(first.getUuid(), colonyId);

            MineBunkers.open(world, deeper);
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
            for (BlockPos at : BlockPos.iterate(base, base.add(6, 8, MineBunker.ROWS + 1))) {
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
