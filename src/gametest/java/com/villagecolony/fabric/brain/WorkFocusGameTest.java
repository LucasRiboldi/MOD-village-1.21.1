package com.villagecolony.fabric.brain;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.EntityLookTarget;
import net.minecraft.entity.ai.brain.LivingTargetCache;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.WalkTarget;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Regra 501: no expediente, o aldeão da colônia não interage com outro aldeão, e a regra de jogo
 * {@link WorkFocus#NAME} desliga a trava. O relógio e a regra voltam ao que eram no mesmo tique.
 */
public class WorkFocusGameTest implements FabricGameTest {

    private static final int WORKING = 2_000;
    private static final int MEETING = 10_500;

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

    /** Tudo o que um aldeão pode querer com outro, de uma vez. */
    private static void wantsEverythingWith(VillagerEntity villager, VillagerEntity other) {
        var brain = villager.getBrain();

        brain.remember(MemoryModuleType.LOOK_TARGET, new EntityLookTarget(other, true));
        brain.remember(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityLookTarget(other, false), 0.5F, 2));
        brain.remember(MemoryModuleType.INTERACTION_TARGET, other);
        brain.remember(MemoryModuleType.BREED_TARGET, other);
    }

    /** Quantas das quatro vontades restam. */
    private static int wishes(VillagerEntity villager) {
        var brain = villager.getBrain();
        int left = 0;

        for (MemoryModuleType<?> memory : List.of(MemoryModuleType.LOOK_TARGET, MemoryModuleType.WALK_TARGET,
                MemoryModuleType.INTERACTION_TARGET, MemoryModuleType.BREED_TARGET)) {
            left += brain.getOptionalRegisteredMemory(memory).isPresent() ? 1 : 0;
        }

        return left;
    }

    private static int wishesAfterLock(VillagerEntity villager, VillagerEntity other) {
        wantsEverythingWith(villager, other);
        WorkFocus.beforeBrain(villager);

        return wishes(villager);
    }

    /** Roda o caso com dois aldeões da colônia e um de fora, e devolve o mundo como estava. */
    private static void withThree(TestContext context, Case test) {
        ServerWorld world = context.getWorld();
        List<Entity> spawned = new ArrayList<>();
        long before = world.getTimeOfDay();
        UUID colonyId = UUID.randomUUID();
        VillagerEntity first = villager(context, new BlockPos(1, 2, 1), spawned);
        VillagerEntity second = villager(context, new BlockPos(4, 2, 1), spawned);
        VillagerEntity stranger = villager(context, new BlockPos(6, 2, 1), spawned);
        VillageColonyMod.WORKERS.register(first.getUuid(), colonyId);
        VillageColonyMod.WORKERS.register(second.getUuid(), colonyId);
        ColonyFixture fixture = ColonyFixture.create().owning(first.getUuid()).owning(second.getUuid());

        try {
            world.setTimeOfDay(WORKING);
            test.run(world, first, second, stranger);
        } finally {
            world.getGameRules().get(WorkFocus.RULE).set(true, world.getServer());
            world.setTimeOfDay(before);
            fixture.cleanUp();
            spawned.forEach(Entity::discard);
        }

        context.complete();
    }

    private interface Case {
        void run(ServerWorld world, VillagerEntity first, VillagerEntity second, VillagerEntity stranger);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_focus_lock", tickLimit = 20)
    public void nobodyAtWorkLooksAtOrSeeksAnotherVillager(TestContext context) {
        withThree(context, (world, first, second, stranger) -> {
            context.assertTrue(wishesAfterLock(first, second) == 0,
                    "Regra 501: no expediente, o aldeão ainda quer algo com o colega: " + wishes(first) + " de 4");
            context.assertTrue(wishesAfterLock(first, stranger) == 0, "Regra 501: ele ainda quer algo com o de fora");
            context.assertTrue(wishesAfterLock(stranger, first) == 0, "Regra 501: o de fora foi atrás de quem trabalha");

            // O que não aponta para aldeão fica: o destino do trabalho e o olhar no bloco.
            BlockPos job = first.getBlockPos().east(3);
            first.getBrain().remember(MemoryModuleType.WALK_TARGET, new WalkTarget(job, 0.5F, 1));
            WorkFocus.beforeBrain(first);
            context.assertTrue(first.getBrain().getOptionalRegisteredMemory(MemoryModuleType.WALK_TARGET).isPresent(),
                    "a trava apagou o caminho do trabalho");
        });
    }

    /**
     * A trava roda no tique do aldeão: a cabeça dele não vira para o colega. Pergunta à cabeça e não às memórias de
     * conversa e namoro, que o próprio jogo apaga no mesmo tique quando o par não está à vista.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_focus_tick", tickLimit = 20)
    public void theHeadDoesNotTurnToTheOtherVillager(TestContext context) {
        withThree(context, (world, first, second, stranger) -> {
            first.setAiDisabled(false);
            first.getBrain().remember(MemoryModuleType.VISIBLE_MOBS, new LivingTargetCache(first, List.<LivingEntity>of(second)));
            first.getBrain().remember(MemoryModuleType.LOOK_TARGET, new EntityLookTarget(second, true));
            first.tick();

            context.assertFalse(first.getLookControl().isLookingAtSpecificPosition(),
                    "Regra 501: no expediente, a cabeça virou para o colega");
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_focus_outside", tickLimit = 20)
    public void theMeetingAndTheStrangersStayFree(TestContext context) {
        withThree(context, (world, first, second, stranger) -> {
            VillagerEntity another = EntityType.VILLAGER.create(world);
            context.assertTrue(wishesAfterLock(stranger, another) == 4, "ADR-004: a trava pegou dois aldeões de fora");

            first.setBaby(true);
            second.setBaby(true);
            context.assertTrue(wishesAfterLock(first, second) == 4, "a trava pegou duas crianças, que não trabalham");
            first.setBaby(false);
            second.setBaby(false);

            world.setTimeOfDay(MEETING);
            context.assertTrue(wishesAfterLock(first, second) == 4, "a trava valeu na reunião");
        });
    }

    /** O interruptor: desligado, o expediente volta ao jogo original. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_focus_switch", tickLimit = 20)
    public void theGameRuleTurnsTheLockOff(TestContext context) {
        withThree(context, (world, first, second, stranger) -> {
            context.assertTrue(WorkFocus.isOn(world), "a trava tem de vir ligada");
            context.assertFalse(WorkHours.mayPair(first, second) || WorkHours.mayCourt(first),
                    "ligada, a conversa ou o namoro passou no expediente");

            world.getGameRules().get(WorkFocus.RULE).set(false, world.getServer());
            context.assertTrue(wishesAfterLock(first, second) == 4, "desligada, a trava ainda age");
            context.assertTrue(WorkHours.mayPair(first, second) && WorkHours.mayCourt(first),
                    "desligada, a conversa ou o namoro continua proibido");
            context.assertFalse(WorkHours.mayPair(first, stranger), "Regra 429: cada povo com o seu, ligada ou não");
        });
    }
}
