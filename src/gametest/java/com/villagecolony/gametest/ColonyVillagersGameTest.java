package com.villagecolony.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

/**
 * O aldeão levado a um pedaço do mundo não carregado some da busca por UUID, e fica nela quando {@link ColonyVillagers}
 * segura a área antes (Regra 472: o titular vai à casa do ofício, que pode ficar num pedaço assim).
 */
public class ColonyVillagersGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "colony_villagers", tickLimit = 100)
    public void aVillagerSentToAnUnloadedChunkIsLostUnlessTheAreaIsHeld(TestContext context) {
        ServerWorld world = context.getWorld();
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        BlockPos start = context.getAbsolutePos(new BlockPos(1, 1, 1));
        villager.refreshPositionAndAngles(start, 0.0F, 0.0F);
        villager.setAiDisabled(true);
        villager.setNoGravity(true);
        world.spawnEntity(villager);

        BlockPos far = start.add(2_000_000, 0, 2_000_000);
        villager.requestTeleport(far.getX() + 0.5, far.getY(), far.getZ() + 0.5);
        context.assertTrue(world.getEntity(villager.getUuid()) == null,
                "o Vanilla manteve na busca o aldeao num pedaco nao carregado; o teste nao reproduz o caso");
        villager.discard();

        // A mesma ida, com a área segura antes: o aldeão continua na busca.
        VillagerEntity held = EntityType.VILLAGER.create(world);
        held.refreshPositionAndAngles(start, 0.0F, 0.0F);
        held.setAiDisabled(true);
        held.setNoGravity(true);
        world.spawnEntity(held);
        BlockPos farther = far.add(0, 0, 4_000);
        ColonyVillagers.afterHolding(context, farther, () -> {
            held.requestTeleport(farther.getX() + 0.5, farther.getY(), farther.getZ() + 0.5);
            VillagerEntity found = ColonyVillagers.find(world, held.getUuid());
            held.discard();
            context.assertTrue(found == held, "o aldeao levado a area segura saiu da busca");
            context.complete();
        });
    }
}
