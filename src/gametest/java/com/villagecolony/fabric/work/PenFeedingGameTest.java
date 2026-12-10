package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyChests;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** A comida do curral grande na ronda do dia: colhe, replanta e alimenta, primeiro com o trigo de dentro (Regra 461). */
public class PenFeedingGameTest implements FabricGameTest {

    private static final int SIDE = 7;

    /** Chão de grama 7×7 com terra arada em (2..5, 2); trigo maduro nas primeiras {@code mature}. */
    private static ShepherdPens.Pen pen(TestContext context, int y, int mature) {
        ServerWorld world = context.getWorld();
        Set<BlockPos> reach = new HashSet<>();

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                boolean farm = z == 2 && x >= 2 && x <= 5;
                BlockPos ground = context.getAbsolutePos(new BlockPos(x, y, z));

                world.setBlockState(ground, farm ? Blocks.FARMLAND.getDefaultState() : Blocks.GRASS_BLOCK.getDefaultState());
                world.setBlockState(ground.up(), Blocks.AIR.getDefaultState());

                if (farm && x - 2 < mature) {
                    world.setBlockState(ground.up(), ((CropBlock) Blocks.WHEAT).withAge(CropBlock.MAX_AGE));
                } else if (!farm) {
                    reach.add(ground.up());
                }
            }
        }

        BlockPos gate = context.getAbsolutePos(new BlockPos(3, y + 1, 0));

        return new ShepherdPens.Pen(gate, gate.south(), gate.north(), reach, true);
    }

    private static SheepEntity sheep(TestContext context, BlockPos relative, boolean baby, List<Entity> spawned) {
        SheepEntity sheep = EntityType.SHEEP.create(context.getWorld());
        BlockPos at = context.getAbsolutePos(relative);

        sheep.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        sheep.setAiDisabled(true);
        sheep.setBaby(baby);
        context.getWorld().spawnEntity(sheep);
        spawned.add(sheep);

        return sheep;
    }

    private static void clean(TestContext context, int y, List<Entity> spawned) {
        ServerWorld world = context.getWorld();

        spawned.forEach(Entity::discard);
        BlockPos low = context.getAbsolutePos(new BlockPos(-2, y, -2));
        BlockPos high = context.getAbsolutePos(new BlockPos(SIDE + 2, y + 3, SIDE + 2));
        world.getEntitiesByClass(ItemEntity.class, new Box(low.toCenterPos(), high.toCenterPos()).expand(2), item -> true)
                .forEach(Entity::discard);

        for (int x = -1; x <= SIDE + 1; x++) {
            for (int z = -1; z <= SIDE + 1; z++) {
                for (int dy = 2; dy >= 0; dy--) {
                    BlockPos at = context.getAbsolutePos(new BlockPos(x, y + dy, z));

                    if (world.getBlockEntity(at) instanceof ChestBlockEntity chest) {
                        chest.clear();
                    }
                    world.setBlockState(at, Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    /**
     * Regra 461: o pastor colhe os três pés maduros e replanta, semeia a terra vazia, faz o filhote crescer e põe um par
     * para procriar só com o trigo de dentro; o baú não perde trigo e recebe a semente que sobrou.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_feeding", tickLimit = 20)
    public void theShepherdHarvestsReplantsAndFeedsFromThePenFirst(TestContext context) {
        ServerWorld world = context.getWorld();
        int y = 140;
        List<Entity> spawned = new ArrayList<>();

        try {
            ShepherdPens.Pen pen = pen(context, y, 3);
            BlockPos chestAt = context.getAbsolutePos(new BlockPos(SIDE + 1, y + 1, 0));
            world.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
            ((ChestBlockEntity) world.getBlockEntity(chestAt)).setStack(0, new ItemStack(Items.WHEAT, 5));
            List<ColonyPos> chests = List.of(MinecraftTypeAdapter.toColonyPos(chestAt));

            SheepEntity first = sheep(context, new BlockPos(1, y + 1, 4), false, spawned);
            SheepEntity second = sheep(context, new BlockPos(2, y + 1, 4), false, spawned);
            SheepEntity lamb = sheep(context, new BlockPos(4, y + 1, 4), true, spawned);
            int lambAge = lamb.getBreedingAge();

            PenFeeding.Fed fed = PenFeeding.feed(world, UUID.randomUUID(), pen, chests);

            context.assertTrue(fed.harvested() == 3 && fed.sown() == 1,
                    "Regra 461: colheu " + fed.harvested() + " e semeou " + fed.sown() + " (esperado 3 e 1)");
            for (int x = 2; x <= 5; x++) {
                var state = world.getBlockState(context.getAbsolutePos(new BlockPos(x, y + 1, 2)));
                context.assertTrue(state.isOf(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).getAge(state) == 0,
                        "Regra 461: a terra arada em x=" + x + " ficou sem trigo novo: " + state);
            }
            context.assertTrue(lamb.getBreedingAge() > lambAge, "Regra 461: o filhote não cresceu");
            context.assertTrue(first.isInLove() && second.isInLove(), "Regra 461: o par abaixo da meta não procriou");
            context.assertTrue(fed.fromPen() == 3 && fed.fromChests() == 0,
                    "Regra 461: a comida não saiu primeiro do curral: curral=" + fed.fromPen() + " baú=" + fed.fromChests());
            context.assertTrue(ColonyChests.countIn(world, chests, Items.WHEAT) == 5
                            && ColonyChests.countIn(world, chests, Items.WHEAT_SEEDS) == 2,
                    "Regra 461: o baú ficou com " + ColonyChests.countIn(world, chests, Items.WHEAT) + " trigo e "
                            + ColonyChests.countIn(world, chests, Items.WHEAT_SEEDS) + " sementes (esperado 5 e 2)");
        } finally {
            clean(context, y, spawned);
        }

        context.complete();
    }

    /** Regra 461: com a espécie na meta do curral (Regra 380), nenhum adulto come. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "pen_feeding", tickLimit = 20)
    public void aFlockAtTheTargetIsNotFed(TestContext context) {
        ServerWorld world = context.getWorld();
        int y = 140;
        List<Entity> spawned = new ArrayList<>();

        try {
            ShepherdPens.Pen pen = pen(context, y, 2);

            for (int i = 0; i < ShepherdFlock.FLOCK_TARGET; i++) {
                sheep(context, new BlockPos(1 + i, y + 1, 4), false, spawned);
            }

            PenFeeding.Fed fed = PenFeeding.feed(world, UUID.randomUUID(), pen, List.of());

            context.assertTrue(fed.bred() == 0 && spawned.stream().noneMatch(sheep -> ((SheepEntity) sheep).isInLove()),
                    "Regra 461: o rebanho na meta foi posto para procriar");
            context.assertTrue(fed.harvested() == 2, "colheu " + fed.harvested() + " (esperado 2)");
        } finally {
            clean(context, y, spawned);
        }

        context.complete();
    }
}
