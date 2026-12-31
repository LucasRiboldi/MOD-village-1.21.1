package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.LivingTargetCache;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.ai.brain.task.VillagerBreedTask;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;

import java.util.List;
import java.util.Optional;

/** Regra 696, ADR-097: a cama livre em qualquer lugar da vila vale para o filho, e não só a até 48 blocos do casal. */
public class ChildBedsGameTest implements FabricGameTest {

    private static final int LENGTH = 100;
    private static final int WIDTH = 8;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "child_beds", tickLimit = 40)
    public void theFreeBedFarFromTheCoupleIsGoodForTheirChild(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = new BlockPos(2_600_000, 120, 2_600_000);
        // A mais perto fica no alto de um pilar: ninguém chega a ela a pé.
        BlockPos onAPillar = base.add(60, 12, 4);
        BlockPos far = base.add(90, 1, 4);

        force(world, base, true);
        for (BlockPos at : BlockPos.iterate(base, base.add(LENGTH, 0, WIDTH))) {
            world.setBlockState(at, Blocks.STONE.getDefaultState(), 18);
        }
        world.setBlockState(onAPillar.down(), Blocks.STONE.getDefaultState(), 18);
        world.setBlockState(onAPillar.south().down(), Blocks.STONE.getDefaultState(), 18);
        bed(world, onAPillar);
        bed(world, far);

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(base.add(50, 1, 4));
        fixture.colony().measure(new VillageBounds(base.getX(), base.getY(), base.getZ(),
                base.getX() + LENGTH, base.getY() + 14, base.getZ() + WIDTH));
        VillagerEntity mother = parent(world, base.add(5, 1, 4));
        VillagerEntity father = parent(world, base.add(6, 1, 4));

        context.waitAndRun(5, () -> {
            try {
                breed(world, mother, father);
                context.assertTrue(child(world, base).isEmpty(), "ADR-004: a vila que não é colônia procria como no jogo");

                for (VillagerEntity villager : List.of(mother, father)) {
                    VillageColonyMod.WORKERS.register(villager.getUuid(), fixture.colony().id());
                    fixture.owning(villager.getUuid());
                }

                // Regra 832: duas camas para duas pessoas, sem sobra, e a cama que o jogo achou volta a ficar livre.
                fixture.colony().countBeds(2);
                BlockPos near = base.add(20, 1, 4);
                bed(world, near);
                breed(world, mother, father);
                context.assertTrue(child(world, base).isEmpty(), "Regra 832: sem cama sobrando, o casal teve filho");
                context.assertTrue(mother.getBreedingAge() == ChildBeds.WAIT, "Regra 832: o casal não esperou para tentar de novo");
                context.assertTrue(world.getPointOfInterestStorage().getFreeTickets(near) == 1,
                        "Regra 832: a cama recusada continuou reservada");
                world.setBlockState(near, Blocks.AIR.getDefaultState(), 18);
                world.setBlockState(near.south(), Blocks.AIR.getDefaultState(), 18);

                fixture.colony().countBeds(3);
                breed(world, mother, father);
                Optional<VillagerEntity> child = child(world, base);
                context.assertTrue(child.isPresent(), "Regra 696: com cama livre a 85 blocos, o casal não teve filho");
                Optional<BlockPos> home = child.get().getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME)
                        .map(GlobalPos::pos);
                context.assertTrue(home.filter(far::equals).isPresent(),
                        "Regra 696: a cama do filho devia ser a que se alcança a pé, e é " + home);
                context.assertTrue(ChildBeds.farther(world, mother).isEmpty(), "Regra 696: a cama do filho não ficou reservada");
            } finally {
                world.getEntitiesByClass(VillagerEntity.class, around(base), any -> true).forEach(Entity::discard);
                fixture.cleanUp();
                for (BlockPos at : BlockPos.iterate(base, base.add(LENGTH, 14, WIDTH))) {
                    world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
                }
                force(world, base, false);
            }

            context.complete();
        });
    }

    /** O namoro do jogo até o fim, tique a tique: a tarefa sorteia quando acaba, entre 275 e 325 tiques. */
    private static void breed(ServerWorld world, VillagerEntity mother, VillagerEntity father) {
        for (VillagerEntity one : List.of(mother, father)) {
            VillagerEntity other = one == mother ? father : mother;
            one.setBreedingAge(0);
            one.getInventory().setStack(0, new ItemStack(Items.BREAD, 12));
            one.getBrain().remember(MemoryModuleType.VISIBLE_MOBS, new LivingTargetCache(one, List.<LivingEntity>of(other)));
            one.getBrain().remember(MemoryModuleType.BREED_TARGET, other);
        }

        VillagerBreedTask courtship = new VillagerBreedTask();
        long now = world.getTime();
        if (!courtship.tryStarting(world, mother, now)) {
            throw new AssertionError("o namoro do teste não começou");
        }
        for (int tick = 270; tick <= 330; tick++) {
            courtship.tick(world, mother, now + tick);
        }
    }

    private static Optional<VillagerEntity> child(ServerWorld world, BlockPos base) {
        return world.getEntitiesByClass(VillagerEntity.class, around(base), VillagerEntity::isBaby).stream().findFirst();
    }

    private static Box around(BlockPos base) {
        return new Box(base.toCenterPos(), base.add(LENGTH, 14, WIDTH).toCenterPos()).expand(4);
    }

    private static VillagerEntity parent(ServerWorld world, BlockPos at) {
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        villager.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        villager.setAiDisabled(true);
        world.spawnEntity(villager);

        return villager;
    }

    private static void bed(ServerWorld world, BlockPos head) {
        world.setBlockState(head.south(), Blocks.WHITE_BED.getDefaultState()
                .with(BedBlock.PART, BedPart.FOOT).with(BedBlock.FACING, Direction.NORTH), 18);
        world.setBlockState(head, Blocks.WHITE_BED.getDefaultState()
                .with(BedBlock.PART, BedPart.HEAD).with(BedBlock.FACING, Direction.NORTH), 18);
    }

    private static void force(ServerWorld world, BlockPos base, boolean forced) {
        for (int cx = (base.getX() >> 4) - 1; cx <= ((base.getX() + LENGTH) >> 4) + 1; cx++) {
            for (int cz = (base.getZ() >> 4) - 1; cz <= ((base.getZ() + WIDTH) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, forced);
                world.getChunk(cx, cz);
            }
        }
    }
}
