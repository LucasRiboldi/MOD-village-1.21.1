package com.villagecolony.fabric.brain;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/** Regra 804: a pergunta "há caminho até lá?" não muda para onde o trabalhador anda. */
public class PathKeeperGameTest implements FabricGameTest {

    /**
     * O jogo guarda como destino a última busca que deu caminho, mesmo a que só perguntava, e a usa quando refaz o caminho
     * por um bloco que mudou perto.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_keeper", tickLimit = 200)
    public void theQuestionAboutAnotherPlaceDoesNotTurnHimAround(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(0, 1, 0));
        BlockPos goal = base.add(6, 1, 6);
        BlockPos other = base.add(1, 1, 6);

        world.setTimeOfDay(1_000);
        BlockPos.iterate(base, base.add(7, 0, 7)).forEach(cell -> world.setBlockState(cell, Blocks.STONE.getDefaultState()));

        var worker = EntityType.VILLAGER.create(world);
        worker.refreshPositionAndAngles(base.getX() + 6.5, base.getY() + 1.0, base.getZ() + 1.5, 0, 0);
        world.spawnEntity(worker);
        WorkTargets.set(worker.getUuid(), goal, 0);

        int[] asked = {0};
        int[] after = {0};

        context.forEachRemainingTick(() -> {
            if (worker.isRemoved()) {
                return;
            }

            Path path = worker.getNavigation().getCurrentPath();

            if (asked[0] == 0) {
                if (path != null && path.getTarget().equals(goal) && path.getCurrentNodeIndex() > 0) {
                    context.assertTrue(worker.getNavigation().findPathTo(other, 0) != null, "o cenário: não há caminho até o outro lugar");
                    worker.getNavigation().recalculatePath(); // o que o jogo faz quando um bloco muda perto do caminho
                    asked[0] = 1;
                }
                return;
            }

            // O jogo refaz o caminho até vinte tiques depois, se refez outro há pouco.
            after[0]++;

            if (after[0] == 25 || worker.getBlockPos().equals(goal)) {
                WorkTargets.clear(worker.getUuid());
                worker.discard();
                BlockPos.iterate(base, base.add(7, 0, 7)).forEach(cell -> world.setBlockState(cell, Blocks.AIR.getDefaultState()));
                context.assertTrue(path == null || path.getTarget().equals(goal), "Regra 804: ele trabalhava em " + goal.subtract(base).toShortString()
                        + ", alguém perguntou por outro lugar, e ele foi para " + (path == null ? "-" : path.getTarget().subtract(base).toShortString()));
                context.complete();
            }
        });
    }
}
