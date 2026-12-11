package com.villagecolony.fabric.brain;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.LivingTargetCache;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.task.FindEntityTask;
import net.minecraft.entity.ai.brain.task.Task;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Regra 464: no expediente, o aldeão da colônia não procura par para procriar, e o namoro em curso acaba. O relógio só
 * vai para o expediente (2000), como nos outros testes de relógio: a noite tirava os vizinhos do expediente.
 */
public class CourtshipGameTest implements FabricGameTest {

    private static VillagerEntity villager(TestContext context, BlockPos relative, List<Entity> spawned) {
        ServerWorld world = context.getWorld();
        BlockPos at = context.getAbsolutePos(relative);
        VillagerEntity villager = EntityType.VILLAGER.create(world);

        world.setBlockState(at.down(), Blocks.STONE.getDefaultState());
        villager.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        villager.setAiDisabled(true);
        world.spawnEntity(villager);
        spawned.add(villager);

        return villager;
    }

    /** A busca de par do jogo, com os critérios sempre verdadeiros: só a regra do mod decide. */
    private static boolean seeks(ServerWorld world, VillagerEntity seeker, VillagerEntity partner) {
        seeker.getBrain().forget(MemoryModuleType.BREED_TARGET);
        seeker.getBrain().remember(MemoryModuleType.VISIBLE_MOBS, new LivingTargetCache(seeker, List.<LivingEntity>of(partner)));
        Task<LivingEntity> find = FindEntityTask.create(EntityType.VILLAGER, 8, any -> true, any -> true,
                MemoryModuleType.BREED_TARGET, 0.5F, 2);

        find.tryStarting(world, seeker, world.getTime());

        return seeker.getBrain().getOptionalRegisteredMemory(MemoryModuleType.BREED_TARGET).isPresent();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "courtship_clock", tickLimit = 20)
    public void colonyVillagersDoNotCourtDuringWorkHours(TestContext context) {
        ServerWorld world = context.getWorld();
        List<Entity> spawned = new ArrayList<>();
        long before = world.getTimeOfDay();
        UUID colonyId = UUID.randomUUID();
        VillagerEntity first = villager(context, new BlockPos(1, 2, 1), spawned);
        VillagerEntity second = villager(context, new BlockPos(2, 2, 1), spawned);
        VillagerEntity stranger = villager(context, new BlockPos(3, 2, 1), spawned);
        VillageColonyMod.WORKERS.register(first.getUuid(), colonyId);
        VillageColonyMod.WORKERS.register(second.getUuid(), colonyId);
        ColonyFixture fixture = ColonyFixture.create().owning(first.getUuid()).owning(second.getUuid());

        try {
            world.setTimeOfDay(2_000);
            context.assertFalse(seeks(world, first, second), "Regra 464: no expediente, o aldeão procurou par");
            context.assertTrue(WorkHours.mayCourt(stranger), "ADR-004: o aldeão de fora deixou de namorar");

            first.getBrain().remember(MemoryModuleType.BREED_TARGET, second);
            second.getBrain().remember(MemoryModuleType.BREED_TARGET, first);
            context.assertTrue(WorkHours.endCourtship(first), "o par em curso não foi visto");
            context.assertTrue(first.getBrain().getOptionalRegisteredMemory(MemoryModuleType.BREED_TARGET).isEmpty()
                            && second.getBrain().getOptionalRegisteredMemory(MemoryModuleType.BREED_TARGET).isEmpty(),
                    "Regra 464: o namoro em curso continuou no expediente");

            // Fora do expediente, pela regra pura: o relógio do mundo é de todos os testes e fica no expediente.
            context.assertTrue(WorkHours.mayCourt(true, 13_000) && !WorkHours.mayCourt(true, 2_000),
                    "Regra 464: a hora do namoro da colônia está errada");
        } finally {
            world.setTimeOfDay(before);
            fixture.cleanUp();
            spawned.forEach(Entity::discard);
        }

        context.complete();
    }
}
