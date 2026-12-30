package com.villagecolony.fabric.work;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.function.BiPredicate;

/** Regra 808: a pergunta de caminho do mod não mexe no caminho nem no destino de quem anda, a qualquer hora. */
public class PathQuestionGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_question_mine", tickLimit = 100)
    public void theMinerAsksAboutTheStone(TestContext context) {
        asks(context, (villager, other) -> MinerDirectPath.reaches(context.getWorld(), villager, other));
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_question_pen", tickLimit = 100)
    public void theShepherdAsksAboutTheSheep(TestContext context) {
        asks(context, (villager, other) -> {
            var sheep = EntityType.SHEEP.create(context.getWorld());
            sheep.refreshPositionAndAngles(other.getX() + 0.5, other.getY(), other.getZ() + 0.5, 0, 0);
            return ShepherdShearingTargets.canReach(villager, sheep);
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_question_tree", tickLimit = 100)
    public void theLumberjackAsksAboutTheTree(TestContext context) {
        asks(context, (villager, other) ->
                TreeApproach.reachableSide(context.getWorld(), villager, other.south(), other.south()).isPresent());
    }

    /** Ele anda para um lado, alguém pergunta pelo outro, um bloco muda e o jogo refaz o caminho: o destino é o mesmo. */
    private static void asks(TestContext context, BiPredicate<VillagerEntity, BlockPos> question) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(0, 1, 0));
        BlockPos goal = base.add(6, 1, 6);
        BlockPos other = base.add(1, 1, 5);

        BlockPos.iterate(base, base.add(7, 0, 7)).forEach(cell -> world.setBlockState(cell, Blocks.STONE.getDefaultState()));

        // A árvore do lenhador já está lá: posta durante a pergunta, ela mesma mandaria o jogo refazer o caminho.
        world.setBlockState(other.south(), Blocks.BIRCH_LOG.getDefaultState());

        var worker = EntityType.VILLAGER.create(world);
        worker.refreshPositionAndAngles(base.getX() + 6.5, base.getY() + 1.0, base.getZ() + 1.5, 0, 0);
        worker.setAiDisabled(false);
        world.spawnEntity(worker);

        context.forEachRemainingTick(() -> {
            if (worker.isRemoved() || !worker.isOnGround()) {
                return;
            }

            var navigation = worker.getNavigation();
            boolean started = navigation.startMovingAlong(navigation.findPathTo(goal, 0), 0.5);
            Path before = navigation.getCurrentPath();
            boolean asked = question.test(worker, other);
            Path after = navigation.getCurrentPath();

            navigation.recalculatePath(); // o que o jogo faz quando um bloco muda perto do caminho
            BlockPos target = navigation.getCurrentPath() == null ? null : navigation.getCurrentPath().getTarget();

            worker.discard();
            BlockPos.iterate(base, base.add(7, 1, 7)).forEach(cell -> world.setBlockState(cell, Blocks.AIR.getDefaultState()));
            context.assertTrue(started && asked, "o cenário: andando=" + started + " resposta=" + asked);
            context.assertTrue(before == after, "Regra 808: a pergunta parou ou trocou o caminho em uso");
            context.assertTrue(goal.equals(target), "Regra 808: ele ia para " + goal.subtract(base).toShortString()
                    + ", alguém perguntou por outro lugar, e ele foi para " + (target == null ? "-" : target.subtract(base).toShortString()));
            context.complete();
        });
    }
}
