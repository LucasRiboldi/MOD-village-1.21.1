package com.villagecolony.fabric.work;

import com.villagecolony.core.coordination.WorkClock;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/**
 * Regra 358: o Zelador que está calçando ainda limpa a porta tapada e leva o plano de alturas adiante. Calçar não tira a
 * vez do resto do dia dele.
 */
public class GroundKeeperPavingGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_paving_cluster", tickLimit = 20)
    public void aPavingTurnFollowsTheStretchItStarted(TestContext context) {
        var world = context.getWorld();
        var keeper = context.spawnEntity(EntityType.VILLAGER, new BlockPos(3, 2, 3));
        var start = keeper.getBlockPos().down();
        var first = start.east(2);
        var next = first.east();
        var other = start.south(2);
        var colony = com.villagecolony.core.colony.model.Colony.create(UUID.randomUUID(),
                com.villagecolony.fabric.adapter.MinecraftTypeAdapter.toColonyPos(start));
        var grass = net.minecraft.block.Blocks.GRASS_BLOCK;
        var path = net.minecraft.block.Blocks.DIRT_PATH;
        var columns = java.util.List.of(first, other, next);
        for (var at : columns) world.setBlockState(at.down(), grass.getDefaultState());
        for (var at : columns) world.setBlockState(at, grass.getDefaultState());
        PathLinks.offerRepair(colony.id(), columns.stream().map(at ->
                new com.villagecolony.core.construction.model.PathStep(at.getX(), at.getY(), at.getZ(),
                        com.villagecolony.core.type.Side.EAST, 0, 0)).toList());
        PathPaving.giveTurn(colony.id(), keeper.getUuid());
        long before = world.getTimeOfDay();
        try {
            world.setTimeOfDay(Math.floorDiv(before, WorkClock.DAY) * WorkClock.DAY + 1_000);
            PathPaving.pass(world, colony);
            context.assertTrue(world.getBlockState(first).isOf(path), "o Zelador deve abrir o trecho mais perto");
            PathPaving.pass(world, colony);
            context.assertTrue(world.getBlockState(next).isOf(path) && world.getBlockState(other).isOf(grass),
                    "o Zelador deve continuar no mesmo trecho antes de trocar de rua");
        } finally {
            world.setTimeOfDay(before);
            PathPaving.takeTurn(colony.id());
            PathLinks.drop(colony.id());
            keeper.discard();
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_paving", tickLimit = 20)
    public void theKeeperWhoPavesStillLevels(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        VillagerEntity keeper = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        long before = world.getTimeOfDay();

        PathPaving.giveTurn(colonyId, keeper.getUuid());

        try {
            // O relógio é do mundo todo: volta antes do fim deste tique, e os testes vizinhos não o veem mudado.
            world.setTimeOfDay(Math.floorDiv(before, WorkClock.DAY) * WorkClock.DAY + 1_000);

            context.assertTrue(PathPaving.isPaving(keeper.getUuid()), "o teste não pôs o Zelador a calçar");
            context.assertFalse(IdleWorkers.isFree(world, keeper, null),
                    "calçando, ele já contava como livre: o teste não mede nada");
            context.assertTrue(GroundKeeper.mayWork(world, keeper),
                    "Regra 358: calçando, o Zelador perde a porta tapada e o plano de alturas");
        } finally {
            world.setTimeOfDay(before);
            PathPaving.takeTurn(colonyId);
            keeper.discard();
        }

        context.complete();
    }
}
