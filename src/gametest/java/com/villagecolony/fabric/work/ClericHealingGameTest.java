package com.villagecolony.fabric.work;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.GameMode;

import java.util.ArrayList;
import java.util.List;

/** Regra 499: o clérigo do jogo cura quem está a até 5 blocos dele, só por estar ali. */
public final class ClericHealingGameTest implements FabricGameTest {

    /** Duas passadas de um segundo, com folga. */
    private static final int WAIT = 45;

    private static final float HURT = 3.0f;

    private static VillagerEntity villager(TestContext context, VillagerProfession profession, BlockPos at) {
        VillagerEntity villager = context.spawnEntity(EntityType.VILLAGER, at);

        villager.setAiDisabled(true);
        villager.setNoGravity(true);
        villager.setVillagerData(villager.getVillagerData().withProfession(profession));
        return villager;
    }

    private static <E extends MobEntity> E hurt(TestContext context, EntityType<E> type, BlockPos at) {
        E mob = context.spawnEntity(type, at);

        mob.setAiDisabled(true);
        mob.setNoGravity(true);
        mob.setHealth(HURT);
        return mob;
    }

    private static PlayerEntity hungryPlayer(TestContext context, BlockPos at) {
        PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);

        player.setPosition(Vec3d.ofBottomCenter(context.getAbsolutePos(at)));
        player.setNoGravity(true);
        player.setHealth(HURT);
        player.getHungerManager().setFoodLevel(4);
        player.getHungerManager().setSaturationLevel(0.0f);
        context.assertTrue(context.getWorld().spawnEntity(player), "o jogador de teste não entrou no mundo");
        return player;
    }

    private static boolean whole(LivingEntity entity) {
        return entity.getHealth() == entity.getMaxHealth();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "cleric_golems_and_animals", tickLimit = 80)
    public void theClericMendsGolemsAndAnimalsNearby(TestContext context) {
        VillagerEntity cleric = villager(context, VillagerProfession.CLERIC, new BlockPos(1, 2, 1));
        List<LivingEntity> near = List.of(
                hurt(context, EntityType.IRON_GOLEM, new BlockPos(4, 2, 1)),
                hurt(context, EntityType.SNOW_GOLEM, new BlockPos(1, 2, 4)),
                hurt(context, EntityType.COW, new BlockPos(3, 2, 3)),
                hurt(context, EntityType.WOLF, new BlockPos(1, 5, 1)),
                hurt(context, EntityType.SQUID, new BlockPos(5, 2, 2)));
        List<LivingEntity> left = List.of(
                hurt(context, EntityType.PIG, new BlockPos(7, 2, 1)),
                hurt(context, EntityType.HOGLIN, new BlockPos(2, 2, 2)),
                hurt(context, EntityType.SHULKER, new BlockPos(1, 2, 2)),
                hurt(context, EntityType.ZOMBIE, new BlockPos(2, 2, 1)));
        List<Entity> all = new ArrayList<>(near);

        all.addAll(left);
        all.add(cleric);
        context.runAtTick(WAIT, () -> {
            String hurtNear = near.stream().filter(mob -> !whole(mob)).map(mob -> mob.getType().toString()).toList().toString();
            String healed = left.stream().filter(mob -> mob.getHealth() > HURT).map(mob -> mob.getType().toString()).toList()
                    .toString();

            all.forEach(Entity::discard);
            context.assertTrue("[]".equals(hurtNear), "Regra 499: continuam feridos ao lado do clérigo: " + hurtNear);
            context.assertTrue("[]".equals(healed), "Regra 499: longe ou monstro, e foi curado: " + healed);
            context.complete();
        });
    }

    /** O jogador longe mede o que o próprio jogo devolve, como a regeneração do modo pacífico. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "cleric_player", tickLimit = 80)
    public void theClericFeedsAndMendsThePlayerNearby(TestContext context) {
        VillagerEntity cleric = villager(context, VillagerProfession.CLERIC, new BlockPos(1, 2, 1));
        PlayerEntity near = hungryPlayer(context, new BlockPos(4, 2, 2));
        PlayerEntity far = hungryPlayer(context, new BlockPos(7, 2, 2));

        context.runAtTick(WAIT, () -> {
            float life = near.getHealth() - far.getHealth();
            int food = near.getHungerManager().getFoodLevel() - far.getHungerManager().getFoodLevel();

            near.discard();
            far.discard();
            cleric.discard();
            context.assertTrue(life >= 4.0f, "Regra 499: em dois segundos o jogador ganhou só " + life + " de vida");
            context.assertTrue(food >= 4, "Regra 499: em dois segundos o jogador ganhou só " + food + " de fome");
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "cleric_only", tickLimit = 80)
    public void anotherTradeHealsNobody(TestContext context) {
        VillagerEntity farmer = villager(context, VillagerProfession.FARMER, new BlockPos(4, 2, 4));
        LivingEntity cow = hurt(context, EntityType.COW, new BlockPos(4, 2, 5));

        context.runAtTick(WAIT, () -> {
            float health = cow.getHealth();

            cow.discard();
            farmer.discard();
            context.assertTrue(health == HURT, "Regra 499: só o clérigo cura, e a vaca foi a " + health);
            context.complete();
        });
    }
}
