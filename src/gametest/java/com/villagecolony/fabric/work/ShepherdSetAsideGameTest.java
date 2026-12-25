package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Set;

/**
 * Regra 665: o pastor não insiste no animal que não consegue levar. No jogo da 0.4.306 a mesma galinha voltou a ele cada
 * vez que o prazo da condução venceu, e uma delas chegou no segundo em que ele foi declarado preso numa cova.
 */
public class ShepherdSetAsideGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_set_aside", tickLimit = 20)
    public void theAnimalLeftOnTheWayStaysOutForADayAfterTheThirdTime(TestContext context) {
        ServerWorld world = context.getWorld();
        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(5, 2, 5));
        BlockPos gate = context.getAbsolutePos(new BlockPos(1, 2, 1));

        shepherd.setAiDisabled(true);
        cow.setAiDisabled(true);

        try {
            for (int time = 1; time <= 3; time++) {
                var herd = new ShepherdHerding.Herd(cow.getUuid(), gate, world.getTime() - 1_000_000);
                herd.pen = new ShepherdPens.Pen(gate, gate.north(), gate.south(), Set.of(gate.north()), false);
                herd.phase = ShepherdHerding.Phase.LEAD;

                context.assertFalse(ShepherdHerding.step(world, shepherd.getUuid(), herd), "o prazo venceu e a condução seguiu");
                context.assertTrue(HerdPatience.isSetAside(world, cow),
                        "Regra 665: o animal largado no caminho voltou à coleta na hora (vez " + time + ")");

                long rest = HerdPatience.asideUntil(cow.getUuid()) - world.getTime();

                context.assertTrue(time < 3 ? rest < 24_000 : rest == 24_000,
                        "Regra 665: descanso de " + rest + " tiques na vez " + time);
            }
        } finally {
            HerdPatience.clearAll();
            cow.discard();
            shepherd.discard();
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "shepherd_set_aside_stranded", tickLimit = 20)
    public void theStrandedShepherdGetsNoAnimal(TestContext context) {
        ServerWorld world = context.getWorld();
        ColonyFixture fixture = ColonyFixture.colonyAt(context, new BlockPos(4, 1, 4));
        BlockPos from = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos to = context.getAbsolutePos(new BlockPos(10, 4, 10));
        BlockPos fence = new BlockPos(1, 1, 1);
        long hour = world.getTimeOfDay();

        fixture.colony().restoreBounds(new VillageBounds(Math.min(from.getX(), to.getX()), from.getY(),
                Math.min(from.getZ(), to.getZ()), Math.max(from.getX(), to.getX()), to.getY(),
                Math.max(from.getZ(), to.getZ())));
        context.setBlockState(fence.down(), Blocks.STONE.getDefaultState());
        context.setBlockState(fence, Blocks.OAK_FENCE.getDefaultState());

        VillagerEntity shepherd = context.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        CowEntity cow = context.spawnEntity(EntityType.COW, new BlockPos(9, 1, 9));

        shepherd.setAiDisabled(true);
        cow.setAiDisabled(true);

        context.waitAndRun(3, () -> {
            try {
                world.setTimeOfDay(1_000);
                fixture.owning(shepherd.getUuid());
                var worker = VillageColonyMod.WORKERS.register(shepherd.getUuid(), fixture.colony().id());
                worker.assign(ProfessionType.SHEPHERD);
                worker.strand();
                ShepherdHerding.plan(world, fixture.colony(), id -> false);

                context.assertFalse(ShepherdHerding.isHerding(shepherd.getUuid()),
                        "Regra 665: o pastor preso recebeu um animal para buscar");
            } finally {
                ShepherdHerding.clearAll();
                world.setTimeOfDay(hour);
                fixture.cleanUp();
                cow.discard();
                shepherd.discard();
            }

            context.complete();
        });
    }
}
