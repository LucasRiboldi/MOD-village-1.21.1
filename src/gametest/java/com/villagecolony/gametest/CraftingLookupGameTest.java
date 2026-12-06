package com.villagecolony.gametest;

import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.CraftingLookup;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

import java.util.Map;
import java.util.Optional;

/**
 * A receita vem do jogo, não do mod — Fase 9.
 *
 * <p>Estes testes não afirmam "um tronco dá quatro tábuas": afirmam que
 * o mod pergunta e recebe resposta. O número é do Vanilla, e o dia em
 * que ele mudar o mod acompanha sozinho.
 */
public class CraftingLookupGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "recipe_cut")
    public void sandstoneRecipesUseOneInputPerPiece(TestContext context) {
        var bill = CraftingLookup.billFor(context.getWorld(), Items.SMOOTH_SANDSTONE_STAIRS,
                item -> item == Items.SMOOTH_SANDSTONE);
        context.assertTrue(bill.isPresent() && bill.get().resultCount() == 1
                        && bill.get().ingredients().equals(Map.of(Items.SMOOTH_SANDSTONE, 1)),
                "o cortador deve gastar um arenito liso por escada lisa");
        for (var alternative : new Item[] {Items.SANDSTONE_STAIRS, Items.CUT_SANDSTONE}) {
            var alternativeBill = CraftingLookup.billFor(context.getWorld(), alternative, item -> item == Items.SANDSTONE);
            context.assertTrue(alternativeBill.isPresent()
                            && alternativeBill.get().ingredients().equals(
                                    Map.of(Items.SANDSTONE, alternativeBill.get().resultCount())),
                    alternative + " deve render uma peça por arenito comum, sem fundição");
        }
        context.complete();
    }

    /** Tronco vira tábua, e o jogo é quem diz quantas. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "recipe_log")
    public void aLogBecomesPlanks(TestContext context) {
        Optional<ItemStack> result = CraftingLookup.resultOfOne(
                context.getWorld(), new ItemStack(Items.OAK_LOG));

        context.assertTrue(result.isPresent(), "o jogo não conhece receita para um tronco só");

        ItemStack planks = result.get();

        context.assertTrue(
                planks.isOf(Items.OAK_PLANKS),
                "esperava tábua de carvalho, veio " + planks);

        context.assertTrue(planks.getCount() > 0, "a receita rendeu nada");

        context.complete();
    }

    /**
     * A espécie atravessa a receita.
     *
     * <p>É o que impede o fabricante de transformar bétula em carvalho —
     * e o que faz a colônia precisar contar as oito tábuas, e não só a
     * de carvalho.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "recipe_species")
    public void theSpeciesSurvivesTheRecipe(TestContext context) {
        ItemStack planks = CraftingLookup
                .resultOfOne(context.getWorld(), new ItemStack(Items.BIRCH_LOG))
                .orElseThrow();

        context.assertTrue(
                planks.isOf(Items.BIRCH_PLANKS),
                "esperava tábua de bétula, veio " + planks);

        context.complete();
    }

    /**
     * E o resultado é coisa que a colônia sabe contar.
     *
     * <p>Fabricar o que o estoque não enxerga faria a contagem mentir
     * sem avisar — o trabalho aconteceria e a colônia continuaria se
     * achando pobre.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "recipe_counted")
    public void whatComesOutIsCountedByTheColony(TestContext context) {
        for (ItemStack log : new ItemStack[] {
                new ItemStack(Items.OAK_LOG),
                new ItemStack(Items.SPRUCE_LOG),
                new ItemStack(Items.MANGROVE_LOG)}) {

            ItemStack planks = CraftingLookup.resultOfOne(context.getWorld(), log).orElseThrow();

            Optional<ResourceType> counted =
                    MinecraftTypeAdapter.toResourceType(planks.getItem());

            context.assertTrue(
                    counted.isPresent(),
                    "a colônia não conta " + planks + ", feita de " + log);

            context.assertTrue(
                    counted.get().group() == ResourceGroup.PLANKS,
                    counted.get() + " devia estar no grupo das tábuas");
        }

        context.complete();
    }

    /** O que não tem receita de um item só não vira nada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "recipe_none")
    public void somethingWithoutARecipeStaysAsItIs(TestContext context) {
        context.assertTrue(
                CraftingLookup.resultOfOne(
                        context.getWorld(), new ItemStack(Items.DIAMOND)).isEmpty(),
                "inventou receita para um diamante sozinho");

        context.complete();
    }

    /**
     * O cortador de pedra economiza o que a bancada desperdiça —
     * 2026-09-17.
     *
     * <p><b>O pedreiro sempre teve a ferramenta e o mod nunca perguntou
     * por ela:</b> {@code ChestMarker} dá {@code Items.STONECUTTER} ao
     * MASON, e {@code CraftingLookup} só consultava {@code CRAFTING} e
     * {@code SMELTING}.
     *
     * <p>A conta que justifica: a escada de pedregulho custa <b>seis por
     * quatro</b> na bancada e <b>um por um</b> no cortador. Este teste
     * afirma a conta do cortador, que é a que passou a valer quando a
     * bancada não responde.
     *
     * <p>⚠️ Não afirma qual dos dois caminhos foi tomado — afirma que a
     * colônia <b>sabe fazer</b> a peça a partir de um pedregulho só. Se
     * o Vanilla mudar a receita, este teste cai e diz por quê.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "recipe_cut")
    public void theStonecutterMakesStairsFromOneCobblestone(TestContext context) {
        Optional<CraftingLookup.Bill> bill = CraftingLookup.billFor(
                context.getWorld(),
                Items.COBBLESTONE_STAIRS,
                item -> item == Items.COBBLESTONE);

        context.assertTrue(
                bill.isPresent(),
                "com pedregulho no baú, a colônia não achou como fazer a escada");

        context.assertTrue(
                bill.get().ingredients().containsKey(Items.COBBLESTONE),
                "a receita achada não usa pedregulho: " + bill.get().ingredients());

        context.assertTrue(
                bill.get().ingredients().get(Items.COBBLESTONE) == 1,
                "o cortador gasta um pedregulho por escada, e a conta deu "
                        + bill.get().ingredients().get(Items.COBBLESTONE));

        context.complete();
    }
}
