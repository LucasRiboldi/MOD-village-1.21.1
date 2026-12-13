package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MinePlan;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.MineStair;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouths;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A escadaria circular (Regras 465 e 468, ADR-079) no caminho do mineiro: a boca nova desce reta e depois em círculo,
 * um aldeão anda da boca ao patamar, a rota vai da boca ao nível de baixo pelos degraus, e o nível sem 4 blocos de
 * rocha por cima fica sem salões.
 */
public class MineCircleGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_circle")
    public void theRoundStairLeadsFromTheMouthToTheLevelBelow(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        ColonyPos mouth = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(3, 72, 3)));
        MineShaft opening = MineShaft.opening(mouth, Side.NORTH);
        MineShaft now = opening.deepened();
        BlockPos mouthAt = MinecraftTypeAdapter.toBlockPos(mouth);
        BlockPos nowAt = MinecraftTypeAdapter.toBlockPos(now.entry());
        Set<BlockPos> treads = new HashSet<>();
        for (int index = 0; index < opening.carved(); index++) {
            treads.add(MinecraftTypeAdapter.toBlockPos(opening.positionAt(index)).down());
        }
        for (int index = 0; index < now.carved(); index++) {
            treads.add(MinecraftTypeAdapter.toBlockPos(now.positionAt(index)).down());
        }
        BlockPos landing = MinecraftTypeAdapter.toBlockPos(now.deepened().entry());

        try {
            world.setBlockState(mouthAt.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(nowAt.up(30), Blocks.STONE.getDefaultState());
            Mine mine = Mine.restore(colonyId, now, 0);
            mine.graph().recordStage(opening);
            VillageColonyMod.MINES.restore(mine);
            MineEntrance.forget(colonyId);

            MineShaft side = mine.arm(1).shaft();
            ColonyPos hall = MineStairZone.hallCenter(side, side.shared(), side.armEnd());
            context.assertTrue(hall.equals(new ColonyPos(side.hallFloor().x(), side.hallFloor().y() + 1,
                    side.hallFloor().z())), "a rede devia sair do meio do salão, sem contar a passagem: " + hall);

            List<BlockPos> route = MineEntrance.route(world, colonyId, mine);
            context.assertTrue(route.size() > 5 && route.getFirst().equals(mouthAt) && route.contains(nowAt)
                    && route.getLast().equals(landing), "a rota devia ir da boca, pelo nível de baixo, ao patamar dele: "
                    + route);
            for (BlockPos leg : route.subList(1, route.size() - 1).stream().filter(at -> !at.equals(nowAt)).toList()) {
                context.assertTrue(treads.contains(leg), "Regra 468: a rota devia pisar os degraus da escadaria: " + leg);
            }

            BlockPos lastStep = MinecraftTypeAdapter.toBlockPos(opening.positionAt(opening.carved() - 1));
            context.assertTrue(MineMouths.stairCells(mouthAt, Direction.NORTH).contains(lastStep),
                    "Regra 356 com a 468: a escada que fica aberta na boca devia ser a circular da mina que nasceu nela");
        } finally {
            world.setBlockState(mouthAt.down(), Blocks.AIR.getDefaultState());
            world.setBlockState(nowAt.up(30), Blocks.AIR.getDefaultState());
            VillageColonyMod.MINES.removeOfColony(colonyId);
            MineEntrance.forget(colonyId);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_circle_walk", tickLimit = 200)
    public void aVillagerWalksFromTheMouthDownToTheLanding(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouthAt = context.getAbsolutePos(new BlockPos(3, 50, 3));
        MineShaft level = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(mouthAt), Side.SOUTH);
        Mine mine = Mine.restore(UUID.randomUUID(), level, 0);
        BlockPos landing = MinecraftTypeAdapter.toBlockPos(level.deepened().entry()).up();
        int reach = MineStair.OUTER + 1;
        BlockPos low = new BlockPos(mouthAt.getX() - reach, landing.getY() - 2, mouthAt.getZ() - 1);
        BlockPos high = new BlockPos(mouthAt.getX() + reach, mouthAt.getY() + 3,
                mouthAt.getZ() + level.run() + 2 * reach + 1);
        for (BlockPos at : BlockPos.iterate(low, high)) {
            world.setBlockState(at, Blocks.STONE.getDefaultState());
        }
        for (int index = 0; index < level.carved(); index++) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(level.positionAt(index)), Blocks.AIR.getDefaultState());
        }
        for (int height = 0; height < MineShaft.HEADROOM; height++) {
            world.setBlockState(mouthAt.up(height), Blocks.AIR.getDefaultState());
        }

        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.refreshPositionAndAngles(mouthAt.getX() + 0.5, mouthAt.getY(), mouthAt.getZ() + 0.5, 0, 0);
        world.spawnEntity(villager);

        List<BlockPos> legs = new ArrayList<>();
        legs.add(mouthAt);
        for (ColonyPos floor : level.waypoints()) {
            legs.add(MinecraftTypeAdapter.toBlockPos(floor).up());
        }

        context.waitAndRun(10, () -> {
            try {
                context.assertTrue(villager.isOnGround(), "o aldeão precisa estar pousado na boca antes da prova");
                context.assertTrue(legs.getLast().equals(landing), "o caminho a pé devia terminar no patamar");
                for (int leg = 1; leg < legs.size(); leg++) {
                    BlockPos from = legs.get(leg - 1);
                    BlockPos to = legs.get(leg);
                    villager.getNavigation().stop();
                    villager.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0, 0);
                    Path path = villager.getNavigation().findPathTo(to, 0);
                    context.assertTrue(path != null && path.reachesTarget(),
                            "Regra 468: a pé, o trecho " + leg + " de " + from.toShortString() + " a "
                                    + to.toShortString() + " devia ter caminho pelos degraus; parou em "
                                    + (path == null ? "nulo" : path.getEnd()));
                }
                List<BlockPos> route = MineEntrance.route(world, mine.colonyId(), mine);
                BlockPos from = landing;
                for (int leg = 0; leg < 100 && !from.equals(mouthAt); leg++) {
                    BlockPos to = MineCircleLegs.up(world, mine, route, from).orElseThrow(
                            () -> new IllegalStateException("faltou um trecho de subida"));
                    villager.getNavigation().stop();
                    villager.refreshPositionAndAngles(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, 0, 0);
                    Path path = villager.getNavigation().findPathTo(to, 0);
                    context.assertTrue(path != null && path.reachesTarget(),
                            "Regra 468: o aldeão devia subir de " + from.toShortString() + " a " + to.toShortString());
                    from = to;
                }
                context.assertTrue(from.equals(mouthAt), "Regra 435: a escada devia devolver o aldeão à boca");
            } finally {
                villager.discard();
                for (BlockPos at : BlockPos.iterate(low, high)) {
                    world.setBlockState(at, Blocks.AIR.getDefaultState());
                }
            }
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_circle")
    public void aLevelWithoutFourBlocksOfRockAboveGetsNoHalls(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(3, 2, 3));
        MineShaft covered = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(base.up(40)), Side.SOUTH);
        MineShaft open = MineShaft.opening(MinecraftTypeAdapter.toColonyPos(base.up(40).east(40)), Side.SOUTH);
        List<BlockPos> roof = new ArrayList<>();
        roof.addAll(roofOver(world, covered, 0));
        roof.addAll(roofOver(world, open, -1));
        Mine roofed = Mine.restore(UUID.randomUUID(), covered, 0);
        Mine bare = Mine.restore(UUID.randomUUID(), open, 0);

        try {
            MineCover.check(world, roofed);
            MineCover.check(world, bare);

            context.assertTrue(roofed.shaft().form() == MineShaft.Form.CIRCLE,
                    "Regra 465: com 4 blocos de rocha acima da altura livre o nível devia manter os salões");
            context.assertTrue(roofed.arm(2).shaft().armEnd() > roofed.arm(2).shaft().shared(),
                    "o ramal do nível coberto devia ter o salão");
            context.assertTrue(bare.shaft().form() == MineShaft.Form.CIRCLE_BARE,
                    "Regra 465: com um bloco a menos em cima o nível devia ficar sem salões");
            context.assertTrue(bare.arms().stream().allMatch(arm -> arm.shaft().armEnd() == arm.shaft().shared()),
                    "nenhum ramal do nível descoberto devia ter salão");
        } finally {
            for (BlockPos at : roof) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
        }

        context.complete();
    }

    /** Uma laje de pedra em cada coluna dos quatro salões, {@code extra} blocos acima da cobertura mínima. */
    private static List<BlockPos> roofOver(ServerWorld world, MineShaft shaft, int extra) {
        ColonyPos floor = shaft.hallFloor();
        int landing = floor.y() + 1;
        int cx = floor.x() - shaft.gallery().offsetX() * MinePlan.HALL_DISTANCE;
        int cz = floor.z() - shaft.gallery().offsetZ() * MinePlan.HALL_DISTANCE;
        int roofY = landing + MineShaft.HEADROOM + MinePlan.COVER - 1 + extra;
        List<BlockPos> placed = new ArrayList<>();
        for (Side side : Side.values()) {
            for (int[] column : MinePlan.columnsOf(side)) {
                BlockPos at = new BlockPos(cx + column[0], roofY, cz + column[1]);
                world.getChunk(at);
                world.setBlockState(at, Blocks.STONE.getDefaultState());
                placed.add(at);
            }
        }
        return placed;
    }
}
