package com.villagecolony.fabric.brain;

import com.villagecolony.VillageColonyMod;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.ai.pathing.Path;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.UUID;
import java.util.function.BiConsumer;

/** Regra 804: a pergunta "há caminho até lá?" não muda para onde o morador da colônia anda, de dia nem de noite. */
public class PathKeeperGameTest implements FabricGameTest {

    /**
     * O jogo guarda como destino a última busca que deu caminho, mesmo a que só perguntava, e a usa quando refaz o caminho
     * por um bloco que mudou perto.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_keeper", tickLimit = 200)
    public void theQuestionAboutAnotherPlaceDoesNotTurnHimAround(TestContext context) {
        walks(context, 1_000, (worker, goal) -> WorkTargets.set(worker.getUuid(), goal, 0));
    }

    /** De noite e na folga quem escolhe o destino é o cérebro do jogo, e a pergunta por uma cama vaga fazia o mesmo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_keeper_night", tickLimit = 200)
    public void theQuestionAtNightDoesNotTurnHimAroundEither(TestContext context) {
        walks(context, 13_000, (worker, goal) -> {
            if (worker.getBrain().getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET).isEmpty()) {
                worker.getBrain().remember(MemoryModuleType.WALK_TARGET, new WalkTarget(goal, 0.5F, 0));
            }
        });
    }

    /** Ficam como estão o caminho longo da cama à noite e o de quem está saindo de um curral: quem manda ali é o mod. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_keeper_owned", tickLimit = 100)
    public void theWayTheModChoseStays(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(0, 1, 0));
        BlockPos goal = base.add(6, 1, 6);
        BlockPos other = base.add(1, 1, 6);

        world.setTimeOfDay(13_000);
        BlockPos.iterate(base, base.add(7, 0, 7)).forEach(cell -> world.setBlockState(cell, Blocks.STONE.getDefaultState()));
        var worker = EntityType.VILLAGER.create(world);
        worker.refreshPositionAndAngles(base.getX() + 6.5, base.getY() + 1.0, base.getZ() + 1.5, 0, 0);
        world.spawnEntity(worker);

        context.forEachRemainingTick(() -> {
            if (worker.isRemoved() || !worker.isOnGround()) {
                return;
            }

            VillageColonyMod.WORKERS.register(worker.getUuid(), UUID.randomUUID());
            worker.getBrain().remember(MemoryModuleType.WALK_TARGET, new WalkTarget(goal, 0.5F, 0));

            WalkOverride.hold(worker.getUuid());
            BlockPos leaving = keptAfter(worker, goal, other);
            WalkOverride.release(worker.getUuid());
            worker.getBrain().remember(MemoryModuleType.HOME, GlobalPos.create(world.getRegistryKey(), other));
            BlockPos home = keptAfter(worker, goal, other);
            worker.getBrain().forget(MemoryModuleType.HOME);
            BlockPos turned = keptAfter(worker, goal, other);

            VillageColonyMod.WORKERS.remove(worker.getUuid());
            worker.discard();
            BlockPos.iterate(base, base.add(7, 0, 7)).forEach(cell -> world.setBlockState(cell, Blocks.AIR.getDefaultState()));
            context.assertTrue(other.equals(leaving), "Regra 804: quem sai de um curral foi mandado de volta");
            context.assertTrue(other.equals(home), "Regra 804: o caminho da cama à noite foi desfeito");
            context.assertTrue(goal.equals(turned), "Regra 804: a troca de destino ficou");
            context.complete();
        });
    }

    /** Para onde ele anda depois de o caminho até {@code goal} virar um até {@code other}. */
    private static BlockPos keptAfter(VillagerEntity worker, BlockPos goal, BlockPos other) {
        var navigation = worker.getNavigation();
        navigation.stop();
        Path before = navigation.findPathTo(goal, 0);
        navigation.stop();
        navigation.startMovingAlong(navigation.findPathTo(other, 0), 0.5);
        PathKeeper.keep(worker, before);
        return navigation.getCurrentPath().getTarget();
    }

    private static void walks(TestContext context, long time, BiConsumer<VillagerEntity, BlockPos> aim) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(0, 1, 0));
        BlockPos goal = base.add(6, 1, 6);
        BlockPos other = base.add(1, 1, 6);

        world.setTimeOfDay(time);
        BlockPos.iterate(base, base.add(7, 0, 7)).forEach(cell -> world.setBlockState(cell, Blocks.STONE.getDefaultState()));

        var worker = EntityType.VILLAGER.create(world);
        worker.refreshPositionAndAngles(base.getX() + 6.5, base.getY() + 1.0, base.getZ() + 1.5, 0, 0);
        world.spawnEntity(worker);
        VillageColonyMod.WORKERS.register(worker.getUuid(), UUID.randomUUID());

        int[] asked = {0};
        int[] after = {0};

        context.forEachRemainingTick(() -> {
            if (worker.isRemoved()) {
                return;
            }

            Path path = worker.getNavigation().getCurrentPath();

            if (asked[0] == 0) {
                aim.accept(worker, goal);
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
                VillageColonyMod.WORKERS.remove(worker.getUuid());
                worker.discard();
                BlockPos.iterate(base, base.add(7, 0, 7)).forEach(cell -> world.setBlockState(cell, Blocks.AIR.getDefaultState()));
                context.assertTrue(path == null || path.getTarget().equals(goal), "Regra 804: ele ia para " + goal.subtract(base).toShortString()
                        + ", alguém perguntou por outro lugar, e ele foi para " + (path == null ? "-" : path.getTarget().subtract(base).toShortString()));
                context.complete();
            }
        });
    }
}
