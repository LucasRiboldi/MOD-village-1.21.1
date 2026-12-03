package com.villagecolony.fabric.work;

import com.villagecolony.core.coordination.WorkClock;
import com.villagecolony.fabric.brain.GoToWorkTargetTask;
import com.villagecolony.fabric.brain.WorkTargets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * Regra 403: com um animal na corda, o pastor segue até o curral também de noite. No jogo da 0.4.160 o pastor pegou o
 * porco às 01:43:36, a noite chegou, a tarefa que o leva ao destino parou e a rotina da noite o levou para casa com o porco.
 */
public class ShepherdNightLeadGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_night_lead", tickLimit = 40)
    public void theLeadGoesOnAtNight(TestContext context) {
        ServerWorld world = context.getWorld();

        for (BlockPos at : BlockPos.iterate(new BlockPos(0, 1, 0), new BlockPos(8, 1, 8))) {
            context.setBlockState(at, Blocks.STONE.getDefaultState());
        }

        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        BlockPos pen = context.getAbsolutePos(new BlockPos(7, 2, 7));
        long before = world.getTimeOfDay();

        shepherd.setAiDisabled(true);

        try {
            world.setTimeOfDay(WorkClock.REST + 1_000);

            GoToWorkTargetTask ordinary = new GoToWorkTargetTask();
            WorkTargets.set(shepherd.getUuid(), pen, 2);
            context.assertFalse(ordinary.tryStarting(world, shepherd, world.getTime()),
                    "fora do expediente, o destino comum não devia mandar no andar dele");

            GoToWorkTargetTask leading = new GoToWorkTargetTask();
            WorkTargets.setLeadingAnimal(shepherd.getUuid(), pen, 2);
            context.assertTrue(leading.tryStarting(world, shepherd, world.getTime()),
                    "Regra 403: de noite, com o animal na corda, o pastor parou de ir ao curral");
            context.assertTrue(shepherd.getBrain().getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET)
                            .filter(target -> target.getLookTarget().getBlockPos().equals(pen)).isPresent(),
                    "Regra 403: o destino do curral não ficou na memória de andar");
            leading.stop(world, shepherd, world.getTime());
        } finally {
            world.setTimeOfDay(before);
            WorkTargets.clear(shepherd.getUuid());
            shepherd.discard();
        }

        context.complete();
    }
}
