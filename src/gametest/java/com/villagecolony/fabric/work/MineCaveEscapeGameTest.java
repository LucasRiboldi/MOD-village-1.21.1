package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.gametest.Arena;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Set;

/** Regra 681: a caverna do jogo da 0.4.310 onde três mineiros ficaram presos, copiada do mundo salvo. */
public final class MineCaveEscapeGameTest implements FabricGameTest {

    /** De baixo para cima, y 36 a 42; cada fileira é um z (72 a 80) e cada letra um x (688 a 700). */
    private static final String[][] CAVE = {
        {"#############", "#############", "#############", "#############", "#############", "#############", "#############", "############.", "############."},
        {"#############", "..###########", "....#########", "......#######", ".......######", "#......##....", "#####.###....", "#########....", "##########..."},
        {"#############", "....#########", "......#######", "..........###", ".............", ".............", "###..........", "####.........", "####........."},
        {"#############", "....#########", ".......######", "..........###", ".............", ".............", "###..........", "###..........", "###.........."},
        {"#############", "#.###########", "#.....#######", "..........###", "............#", "#............", "###..........", "##...........", "##..........."},
        {"#############", "#############", "#.###########", "#.###########", "#.###...#####", "#.###...###..", "..########...", ".#########...", "##########..."},
        {"##...###.....", "##...###.....", "##...###.....", "##...###....#", "##...#.#...#.", "##...###...#.", "##........#..", "#.........#..", "#.........###"},
    };

    private static final int HIGH = 40;

    /** Quando a água já correu. */
    private static final int WET = 60;

    /** Regra 681: na água corrente o mineiro boia, não encosta no chão e não pula; o desvio o põe no degrau. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_cave_detour", tickLimit = 300)
    public void theDetourPutsTheFloatingMinerOnTheLedge(TestContext context) {
        Scene scene = scene(context);
        BlockPos ledge = scene.base().add(6, 2, 3);
        DetourWalker[] walker = {null};

        context.runAtEveryTick(() -> {
            if (context.getTick() < WET) {
                return;
            }
            if (walker[0] == null) {
                walker[0] = DetourWalker.plan(context.getWorld(), scene.miner().getUuid(), scene.miner().getBlockPos(), ledge,
                        ledge::equals, Set.of(), false).orElseThrow();
            }
            DetourWalker.Status status = walker[0].tick(context.getWorld(), scene.miner(), null);
            if (status != DetourWalker.Status.WALKING) {
                String at = scene.miner().getPos().toString();
                scene.close();
                context.assertTrue(status == DetourWalker.Status.DONE,
                        "Regra 681: o mineiro não saiu da água da caverna: " + walker[0].why() + "; parou em " + at);
                context.complete();
            }
        });
    }

    /** Regra 681: o encalhado que boia nunca está "no chão", e a subida o ignorava até o fim do dia. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_cave_stranded", tickLimit = 700)
    public void theStrandedMinerWhoFloatsClimbsOutOfTheWater(TestContext context) {
        Scene scene = scene(context);
        BlockPos home = scene.base().add(40, 1, 3);

        context.runAtEveryTick(() -> {
            if (context.getTick() >= WET && context.getTick() % 20 == 0) {
                ClimbOut.pass(context.getWorld(), scene.miner(), scene.miner().getUuid(), home, null);
            }
            boolean up = scene.miner().getBlockY() > scene.base().getY() + 1 && !scene.miner().isTouchingWater();
            if (up || context.getTick() == 680) {
                String at = scene.miner().getPos() + " " + ClimbOut.stateOf(scene.miner().getUuid());
                ClimbOut.forget(scene.miner().getUuid());
                scene.close();
                context.assertTrue(up, "Regra 681: o encalhado não saiu da água da caverna: " + at);
                context.complete();
            }
        });
    }

    private record Scene(BlockPos base, VillagerEntity miner, ColonyFixture owned) {
        void close() {
            WorkTargets.clear(miner.getUuid());
            miner.discard();
            owned.cleanUp();
            BlockPos.iterate(base.add(-1, -1, -1), base.add(13, CAVE.length, 9))
                    .forEach(at -> miner.getWorld().setBlockState(at, Blocks.AIR.getDefaultState()));
        }
    }

    private static Scene scene(TestContext context) {
        Arena.holdWorkTime(context, 2_000);
        Arena.forceChunks(context, new BlockPos(-2, 0, -2), new BlockPos(16, 0, 16), true);
        var world = context.getWorld();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).up(HIGH);

        for (int y = -1; y <= CAVE.length; y++) {
            for (int z = -1; z <= 9; z++) {
                for (int x = -1; x <= 13; x++) {
                    boolean open = y >= 0 && y < CAVE.length && z >= 0 && z < 9 && x >= 0 && x < 13 && CAVE[y][z].charAt(x) == '.';
                    world.setBlockState(base.add(x, y, z), open ? Blocks.AIR.getDefaultState() : Blocks.STONE.getDefaultState());
                }
            }
        }

        BlockPos feet = base.add(5, 1, 3);
        world.setBlockState(feet, Blocks.WATER.getDefaultState());
        ColonyFixture owned = ColonyFixture.colonyAtWorld(feet);
        VillagerEntity miner = ColonyFixture.spawnAtWorld(context, EntityType.VILLAGER, feet);
        miner.setInvulnerable(true);
        // Boia sempre no mesmo lugar, sem encostar no chão: com a IA ligada, a sorte da corrente às vezes o solta.
        miner.setAiDisabled(true);
        miner.refreshPositionAndAngles(feet.getX() + 0.5, feet.getY() + 0.3, feet.getZ() + 0.5, 0, 0);
        VillageColonyMod.WORKERS.register(miner.getUuid(), owned.colony().id()).assign(ProfessionType.MINER);
        owned.owning(miner.getUuid());
        return new Scene(base, miner, owned);
    }
}
