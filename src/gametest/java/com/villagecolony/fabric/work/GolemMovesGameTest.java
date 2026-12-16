package com.villagecolony.fabric.work;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.function.BooleanSupplier;

/** Regra 500: o golem de ferro sobe 2 blocos pulando e sai da água com gelo embaixo dele, como o aldeão. */
public final class GolemMovesGameTest implements FabricGameTest {

    private static void fill(TestContext context, BlockPos from, BlockPos to, Block block) {
        BlockPos.iterate(from, to).forEach(at -> context.setBlockState(at.toImmutable(), block));
    }

    /** Chão de pedra e ar por cima. */
    private static void floor(TestContext context) {
        fill(context, new BlockPos(0, 0, 0), new BlockPos(7, 0, 7), Blocks.STONE);
        fill(context, new BlockPos(0, 1, 0), new BlockPos(7, 7, 7), Blocks.AIR);
    }

    private static void sendTo(TestContext context, IronGolemEntity golem, BlockPos target) {
        Vec3d at = Vec3d.ofBottomCenter(context.getAbsolutePos(target));

        golem.getNavigation().startMovingTo(at.x, at.y, at.z, 1.0);
    }

    private static boolean standsAt(TestContext context, IronGolemEntity golem, int height) {
        return golem.isOnGround() && !golem.isTouchingWater() && context.getRelativePos(golem.getBlockPos()).getY() >= height;
    }

    /** Espera {@code reached} até {@code limit}; o golem sai do mundo antes do veredito. */
    private static void await(TestContext context, IronGolemEntity golem, int limit, BooleanSupplier reached, String failure) {
        boolean[] done = {false};

        context.runAtEveryTick(() -> {
            if (!done[0] && reached.getAsBoolean()) {
                done[0] = true;
                golem.discard();
                context.complete();
            }
        });
        context.runAtTick(limit, () -> {
            if (!done[0]) {
                done[0] = true;
                String at = context.getRelativePos(golem.getBlockPos()).toShortString();

                golem.discard();
                context.assertTrue(false, failure + ": em " + at);
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "golem_jump", tickLimit = 400)
    public void theGolemJumpsTwoBlocks(TestContext context) {
        floor(context);
        fill(context, new BlockPos(4, 1, 0), new BlockPos(7, 2, 7), Blocks.STONE);
        IronGolemEntity golem = context.spawnEntity(EntityType.IRON_GOLEM, new BlockPos(2, 1, 4));

        context.runAtEveryTick(() -> {
            if (golem.isAlive() && golem.age % 20 == 5) {
                sendTo(context, golem, new BlockPos(6, 3, 4));
            }
        });
        await(context, golem, 380, () -> standsAt(context, golem, 3), "Regra 500: o golem não subiu o degrau de 2 blocos");
    }

    /**
     * O jogo só confere 1 bloco acima da cabeça de quem sobe. O teto a 4 blocos do chão, só sobre a coluna de trás do
     * golem, deixa a chegada livre e barra o segundo bloco do pulo. Sem o teto, o mesmo caminho existe.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "golem_jump_roof", tickLimit = 60)
    public void theGolemPlansNoJumpUnderALowRoof(TestContext context) {
        floor(context);
        fill(context, new BlockPos(0, 1, 0), new BlockPos(7, 7, 7), Blocks.STONE);
        fill(context, new BlockPos(1, 1, 1), new BlockPos(3, 4, 6), Blocks.AIR);
        fill(context, new BlockPos(3, 3, 1), new BlockPos(6, 6, 6), Blocks.AIR);
        IronGolemEntity golem = context.spawnEntity(EntityType.IRON_GOLEM, new BlockPos(2, 1, 4));

        context.waitAndRun(20, () -> {
            boolean underTheRoof = plansTheStep(context, golem);

            fill(context, new BlockPos(1, 5, 1), new BlockPos(2, 6, 6), Blocks.AIR);
            boolean underTheSky = plansTheStep(context, golem);

            golem.discard();
            context.assertTrue(underTheSky, "o cenário não serve: sem teto, o golem devia subir");
            context.assertTrue(!underTheRoof, "Regra 500: o caminho manda o golem pular com a cabeça no teto");
            context.complete();
        });
    }

    private static boolean plansTheStep(TestContext context, IronGolemEntity golem) {
        golem.getNavigation().stop();
        Path path = golem.getNavigation().findPathTo(context.getAbsolutePos(new BlockPos(5, 3, 4)), 0);

        return path != null && path.getEnd() != null
                && path.getEnd().y >= context.getAbsolutePos(new BlockPos(5, 3, 4)).getY();
    }

    /** A água parada fica 3 blocos abaixo da borda: boiando ele não sai, e do gelo ele pula 2. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "golem_ice", tickLimit = 1200)
    public void theGolemLeavesThePitOnItsOwnIce(TestContext context) {
        floor(context);
        fill(context, new BlockPos(0, 1, 0), new BlockPos(7, 5, 7), Blocks.STONE);
        fill(context, new BlockPos(2, 1, 2), new BlockPos(5, 3, 5), Blocks.WATER);
        fill(context, new BlockPos(2, 4, 2), new BlockPos(5, 5, 5), Blocks.AIR);
        IronGolemEntity golem = context.spawnEntity(EntityType.IRON_GOLEM, new BlockPos(4, 1, 4));

        await(context, golem, 1180, () -> standsAt(context, golem, 6), "Regra 500: o golem não saiu da água");
    }

    /** A cerca continua fechada para ele: o golem que o jogador prendeu fica no cercado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "golem_fence", tickLimit = 260)
    public void theFencedGolemStays(TestContext context) {
        floor(context);
        BlockPos.iterate(new BlockPos(0, 1, 0), new BlockPos(5, 1, 5)).forEach(at -> {
            if (at.getX() == 0 || at.getX() == 5 || at.getZ() == 0 || at.getZ() == 5) {
                context.setBlockState(at.toImmutable(), Blocks.OAK_FENCE);
            }
        });
        IronGolemEntity golem = context.spawnEntity(EntityType.IRON_GOLEM, new BlockPos(3, 1, 3));

        golem.setPlayerCreated(true);
        context.runAtEveryTick(() -> {
            if (golem.isAlive() && golem.age % 20 == 5) {
                sendTo(context, golem, new BlockPos(7, 1, 3));
            }
        });
        context.runAtTick(240, () -> {
            Vec3d fromTheMiddle = golem.getPos().subtract(context.getAbsolute(new Vec3d(3.0, 1.0, 3.0)));

            golem.discard();
            context.assertTrue(Math.abs(fromTheMiddle.x) < 2.0 && Math.abs(fromTheMiddle.z) < 2.0,
                    "Regra 500: o golem do jogador pulou a cerca: a " + fromTheMiddle + " do meio do cercado");
            context.complete();
        });
    }
}
