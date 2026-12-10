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
}
