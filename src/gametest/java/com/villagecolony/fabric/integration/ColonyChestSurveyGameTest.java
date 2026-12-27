package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceGroup;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/** A leitura dos baús da colônia — F13, 2026-09-30. */
public final class ColonyChestSurveyGameTest implements FabricGameTest {

    /**
     * Dentro do mesmo minuto, a fotografia completa dos baús é reusada.
     *
     * <p>Pedido do autor: ler os baús no máximo uma vez por minuto e guardar
     * a lista em memória. A fase que o log chamava de "chests" custou 85 ms
     * de mediana por ciclo no playtest das 02:45.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "chest_survey")
    public void aCompleteSurveyIsReusedWithinTheMinute(TestContext context) {
        BlockPos chestAt = new BlockPos(2, 2, 2);
        context.setBlockState(chestAt, Blocks.CHEST.getDefaultState());
        ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(chestAt));
        UUID colony = UUID.randomUUID();

        ChestDepositor.deposit(context.getWorld(), chest, Items.OAK_PLANKS, 4);

        try {
            ChestInventoryReader.ChestSurvey first = ColonyChestSurvey.advance(
                    context.getWorld(), colony, List.of(chest), ResourceGroup.PLANKS);

            ChestDepositor.deposit(context.getWorld(), chest, Items.OAK_PLANKS, 60);

            ChestInventoryReader.ChestSurvey second = ColonyChestSurvey.advance(
                    context.getWorld(), colony, List.of(chest), ResourceGroup.PLANKS);

            context.assertTrue(first.resources().amountOf(ResourceType.OAK_PLANKS) == 4,
                    "a primeira leitura não viu as quatro tábuas");
            context.assertTrue(second.resources().amountOf(ResourceType.OAK_PLANKS) == 4,
                    "a segunda leitura, no mesmo minuto, releu o baú em vez de reusar a fotografia: "
                            + second.resources().amountOf(ResourceType.OAK_PLANKS));
        } finally {
            ColonyChestSurvey.forget(colony);
        }

        context.complete();
    }

    /** Regra 705: o baú que entra é lido no próprio ciclo e soma no que já se sabia; os outros nove não são relidos. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "chest_survey")
    public void aNewChestJoinsTheCountWithoutStartingOver(TestContext context) {
        UUID colony = UUID.randomUUID();
        java.util.List<ColonyPos> chests = new java.util.ArrayList<>();

        for (int i = 0; i < 10; i++) {
            BlockPos at = new BlockPos(i % 5, 2, i / 5 * 2);
            context.setBlockState(at, Blocks.CHEST.getDefaultState());
            ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(at));
            ChestDepositor.deposit(context.getWorld(), chest, Items.OAK_PLANKS, 1);
            chests.add(chest);
        }

        try {
            List<ColonyPos> nine = List.copyOf(chests.subList(0, 9));

            ColonyChestSurvey.advance(context.getWorld(), colony, nine, ResourceGroup.PLANKS);
            ChestInventoryReader.ChestSurvey complete =
                    ColonyChestSurvey.advance(context.getWorld(), colony, nine, ResourceGroup.PLANKS);

            ChestInventoryReader.ChestSurvey whileOpen =
                    ColonyChestSurvey.advance(context.getWorld(), colony, List.copyOf(chests), ResourceGroup.PLANKS);

            context.assertTrue(complete.resources().amountOf(ResourceType.OAK_PLANKS) == 9,
                    "a primeira rodada não fechou com as nove tábuas");
            context.assertTrue(whileOpen.resources().amountOf(ResourceType.OAK_PLANKS) == 10,
                    "Regra 705: o décimo baú entrou e a conta deu "
                            + whileOpen.resources().amountOf(ResourceType.OAK_PLANKS) + " tábuas");
        } finally {
            ColonyChestSurvey.forget(colony);
        }

        context.complete();
    }

    /** Regra 705: com quarenta baús, dois ciclos fecham a contagem; antes eram cinco. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "chest_survey")
    public void fortyChestsAreCountedInTwoCycles(TestContext context) {
        UUID colony = UUID.randomUUID();
        java.util.List<ColonyPos> chests = new java.util.ArrayList<>();

        for (int i = 0; i < 40; i++) {
            BlockPos at = new BlockPos(i % 8, 1 + i / 32 * 2, i / 8 % 4 * 2);
            context.setBlockState(at, Blocks.CHEST.getDefaultState());
            ColonyPos chest = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(at));
            ChestDepositor.deposit(context.getWorld(), chest, Items.OAK_PLANKS, 1);
            chests.add(chest);
        }

        try {
            ColonyChestSurvey.advance(context.getWorld(), colony, chests, ResourceGroup.PLANKS);
            ChestInventoryReader.ChestSurvey second =
                    ColonyChestSurvey.advance(context.getWorld(), colony, chests, ResourceGroup.PLANKS);

            context.assertTrue(!second.isPending() && second.resources().amountOf(ResourceType.OAK_PLANKS) == 40,
                    "Regra 705: em dois ciclos a vila contou " + second.coverage());
        } finally {
            ColonyChestSurvey.forget(colony);
            chests.forEach(chest -> context.getWorld().removeBlock(MinecraftTypeAdapter.toBlockPos(chest), false));
        }

        context.complete();
    }

    /** Regra 705: a ordem da lista muda quando um baú ganha dono; a conta não recomeça por isso. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "chest_survey")
    public void aChestThatGetsAnOwnerDoesNotRestartTheCount(TestContext context) {
        UUID colony = UUID.randomUUID();
        java.util.List<ColonyPos> chests = new java.util.ArrayList<>();

        for (int i = 0; i < 10; i++) {
            BlockPos at = new BlockPos(i % 5, 2, i / 5 * 2);
            context.setBlockState(at, Blocks.CHEST.getDefaultState());
            chests.add(MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(at)));
        }

        try {
            ColonyChestSurvey.advance(context.getWorld(), colony, chests, ResourceGroup.PLANKS);

            for (ColonyPos chest : chests) {
                ChestDepositor.deposit(context.getWorld(), chest, Items.OAK_PLANKS, 1);
            }

            ChestInventoryReader.ChestSurvey closed = ColonyChestSurvey.advance(context.getWorld(), colony, chests,
                    java.util.Set.copyOf(chests.subList(0, 3)), ResourceGroup.PLANKS);

            // Só os dois que faltavam são lidos agora, já com a tábua dentro.
            context.assertTrue(!closed.isPending() && closed.resources().amountOf(ResourceType.OAK_PLANKS) == 2,
                    "Regra 705: o dono novo recomeçou a contagem: " + closed.coverage() + ", tábuas "
                            + closed.resources().amountOf(ResourceType.OAK_PLANKS));
        } finally {
            ColonyChestSurvey.forget(colony);
            chests.forEach(chest -> context.getWorld().removeBlock(MinecraftTypeAdapter.toBlockPos(chest), false));
        }

        context.complete();
    }
}
