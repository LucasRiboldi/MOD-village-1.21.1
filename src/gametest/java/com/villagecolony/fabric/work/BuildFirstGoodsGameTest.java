package com.villagecolony.fabric.work;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ChestDepositor;
import com.villagecolony.fabric.integration.ColonyChests;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * A obra aberta vem antes dos produtos de valor — Regras 469 e 470 e a reserva de 32 (emenda da Regra 349): nas 10
 * partidas de 06-12 a 11-12 a obra pôs 624 peças de lado por falta de pedregulho com pedra nos baús, e 654 por falta de
 * tora enquanto o carpinteiro e o lenhador gastavam tora em produto de valor.
 */
public class BuildFirstGoodsGameTest implements FabricGameTest {

    private static final BlockPos CHEST = new BlockPos(1, 2, 1);

    /** Regra 469: falta pedregulho para a obra e há pedra de sobra — o pedreiro quebra a pedra em pedregulho. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_first_goods", tickLimit = 20)
    public void theMasonBreaksSpareStoneIntoTheCobbleTheBuildLacks(TestContext context) {
        ServerWorld world = context.getWorld();
        List<ColonyPos> chests = chest(context);
        ChestDepositor.deposit(world, chests.getFirst(), Items.STONE, 40);

        int made = ValueGoods.cobbleForTheBuild(world, chests, need(Map.of(Items.COBBLESTONE, 20)));

        context.assertTrue(made == ValueGoods.BATCH && count(world, chests, Items.COBBLESTONE) == ValueGoods.BATCH,
                "Regra 469: a obra pede 20 pedregulhos e há 8 pedras de sobra; saiu " + made);
        context.assertTrue(count(world, chests, Items.STONE) == 32, "Regra 469: a reserva de 32 pedras devia ficar");
        context.complete();
    }

    /** Regra 469: com o pedregulho que a obra pede já guardado, ou sem obra pedindo, a pedra fica pedra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_first_goods", tickLimit = 20)
    public void withoutABuildLackingCobbleTheStoneStays(TestContext context) {
        ServerWorld world = context.getWorld();
        List<ColonyPos> chests = chest(context);
        ChestDepositor.deposit(world, chests.getFirst(), Items.STONE, 48);
        ChestDepositor.deposit(world, chests.getFirst(), Items.COBBLESTONE, 20);

        context.assertTrue(ValueGoods.cobbleForTheBuild(world, chests, need(Map.of())) == 0,
                "Regra 469: sem obra pedindo pedregulho, o pedreiro não quebra pedra");
        context.assertTrue(ValueGoods.cobbleForTheBuild(world, chests, need(Map.of(Items.COBBLESTONE, 20))) == 0,
                "Regra 469: a obra já tem os 20 pedregulhos que pede");
        context.assertTrue(count(world, chests, Items.STONE) == 48, "a pedra devia ficar inteira");
        context.complete();
    }

    /** Regra 470: a tora que a obra aberta vai pôr fica no baú — o carpinteiro não a transforma em tábua de valor. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_first_goods", tickLimit = 20)
    public void theCarpenterKeepsTheLogsTheBuildNeeds(TestContext context) {
        ServerWorld world = context.getWorld();
        List<ColonyPos> chests = chest(context);
        ChestDepositor.deposit(world, chests.getFirst(), Items.OAK_LOG, 32 + 10);

        context.assertTrue(ValueGoods.recipeForBuild(world, chests, ProfessionType.CARPENTER, need(Map.of())).isPresent(),
                "sem obra pedindo tora, as 10 acima da reserva viram tábua");
        context.assertTrue(ValueGoods.recipeForBuild(world, chests, ProfessionType.CARPENTER,
                        need(Map.of(Items.OAK_LOG, 10))).isEmpty(),
                "Regra 470: as 10 toras acima da reserva são da obra aberta, e o carpinteiro não devia gastá-las");
        context.complete();
    }

    /** Reserva de 32 (emenda da Regra 349): com 32 pedras e nada mais, o pedreiro não faz lote de valor. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "build_first_goods", tickLimit = 20)
    public void thirtyTwoStonesAreTheReserve(TestContext context) {
        ServerWorld world = context.getWorld();
        List<ColonyPos> chests = chest(context);
        ChestDepositor.deposit(world, chests.getFirst(), Items.STONE, 32);

        context.assertTrue(ValueGoods.recipeFor(world, chests, ProfessionType.MASON).isEmpty(),
                "a reserva de cru dos produtos de valor é 32: 32 pedras não deviam virar tijolo");
        context.complete();
    }

    private static List<ColonyPos> chest(TestContext context) {
        context.setBlockState(CHEST, Blocks.CHEST);

        return List.of(MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(CHEST)));
    }

    private static ToIntFunction<Item> need(Map<Item, Integer> need) {
        return item -> need.getOrDefault(item, 0);
    }

    private static int count(ServerWorld world, List<ColonyPos> chests, Item item) {
        return ColonyChests.countIn(world, chests, item);
    }
}
