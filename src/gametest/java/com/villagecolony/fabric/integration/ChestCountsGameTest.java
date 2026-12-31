package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.concurrent.atomic.AtomicInteger;

/** A mesma pergunta na mesma procura é feita uma vez, e baú mexido refaz a conta — Regra 830. */
public class ChestCountsGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE)
    public void theSameQuestionIsAskedOnceASearch(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos at = context.getAbsolutePos(new BlockPos(3, 1, 3));
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(at);
        AtomicInteger asked = new AtomicInteger();
        java.util.function.Supplier<Integer> question = () -> ChestCounts.once("quanta pedra", () -> {
            asked.incrementAndGet();
            return ColonyChests.countIn(world, java.util.List.of(chest), Items.STONE);
        });

        world.setBlockState(at, Blocks.CHEST.getDefaultState());
        ChestDepositor.deposit(world, chest, Items.STONE, 5);

        ChestCounts.during(() -> {
            question.get();
            context.assertTrue(question.get() == 5 && asked.get() == 1,
                    "Regra 830: a mesma pergunta foi feita " + asked.get() + " vezes na mesma procura");
            ChestDepositor.deposit(world, chest, Items.STONE, 3);
            context.assertTrue(question.get() == 8, "Regra 830: o baú mudou e a resposta velha ficou");
        });

        asked.set(0);
        ChestDepositor.deposit(world, chest, Items.STONE, 1);
        context.assertTrue(question.get() == 9 && question.get() == 9 && asked.get() == 2,
                "Regra 830: fora da procura a resposta ficou guardada");
        world.setBlockState(at, Blocks.AIR.getDefaultState());
        context.complete();
    }
}
