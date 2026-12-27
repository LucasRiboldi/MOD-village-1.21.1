package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.coordination.AdvanceStock;
import com.villagecolony.core.coordination.MasonStock;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** As filas de adiantamento seguem as peças das plantas do bioma (ADR-039 item 4). */
public class BiomePiecesGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours", tickLimit = 20)
    public void aTaigaHouseAsksForSprucePieces(TestContext context) {
        List<BlueprintBlock> blocks = new ArrayList<>();
        add(blocks, "spruce_stairs", 3);
        add(blocks, "spruce_slab", 1);
        add(blocks, "spruce_planks", 9);
        add(blocks, "stone_bricks", 2);
        add(blocks, "smooth_stone", 1);

        Map<String, List<ResourceType>> lanes =
                BiomePieces.lanesFrom(List.of(Blueprint.of(ResourceId.vanilla("test_taiga_house"), blocks)));

        context.assertTrue(List.of(ResourceType.SPRUCE_STAIRS, ResourceType.SPRUCE_SLAB).equals(lanes.get("carpenter")),
                "o carpinteiro da taiga devia adiantar pinheiro, mais usado primeiro: " + lanes.get("carpenter"));
        context.assertTrue(List.of(ResourceType.STONE_BRICKS).equals(lanes.get("mason")),
                "o pedreiro devia adiantar o tijolo da planta: " + lanes.get("mason"));
        context.assertTrue(List.of(ResourceType.SMOOTH_STONE).equals(lanes.get("smelter")),
                "o fundidor devia adiantar a pedra lisa da planta: " + lanes.get("smelter"));
        context.complete();
    }

    /**
     * O teto do adiantamento é a maior casa do estilo mais o que a obra aberta
     * ainda pede (P1, 2026-10-11): a próxima casa é sorteada, e a maior cobre
     * qualquer uma.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours", tickLimit = 20)
    public void theCeilingIsTheLargestHousePlusTheOpenBuild(TestContext context) {
        List<BlueprintBlock> small = new ArrayList<>();
        add(small, "oak_stairs", 4);
        add(small, "cobblestone_slab", 6);

        List<BlueprintBlock> large = new ArrayList<>();
        add(large, "oak_stairs", 10);

        Map<ResourceType, Integer> largest = BiomePieces.largestUse(List.of(
                Blueprint.of(ResourceId.vanilla("test_small"), small),
                Blueprint.of(ResourceId.vanilla("test_large"), large)));

        Map<ResourceType, Integer> ceilings = BiomePieces.ceilings(largest,
                Map.of(ResourceId.vanilla("oak_stairs"), 3, ResourceId.vanilla("glass_pane"), 2));

        context.assertTrue(Integer.valueOf(13 + BiomePieces.RESERVE).equals(ceilings.get(ResourceType.OAK_STAIRS)),
                "escada: a maior casa (10), a reserva e a obra aberta (3), e não a soma das casas: " + ceilings);
        context.assertTrue(Integer.valueOf(6 + BiomePieces.RESERVE).equals(ceilings.get(ResourceType.COBBLESTONE_SLAB)),
                "laje: só a casa que a usa, mais a reserva: " + ceilings);
        context.complete();
    }

    /**
     * Regra 462: as peças de ofício da planta entram na fila de quem as faz — tocha e defumador no carpinteiro;
     * fornalha, alto-forno e cortador de pedra no fundidor —, com o teto da reserva da Regra 340.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours", tickLimit = 20)
    public void tradeStationsEnterTheCarpenterAndSmelterLanes(TestContext context) {
        List<BlueprintBlock> blocks = new ArrayList<>();
        add(blocks, "torch", 4);
        add(blocks, "oak_stairs", 2);
        add(blocks, "smoker", 1);
        add(blocks, "furnace", 2);
        add(blocks, "stonecutter", 1);
        add(blocks, "blast_furnace", 1);

        Map<String, List<ResourceType>> lanes =
                BiomePieces.lanesFrom(List.of(Blueprint.of(ResourceId.vanilla("test_trade_house"), blocks)));
        List<ResourceType> carpenter = lanes.getOrDefault("carpenter", List.of());
        List<ResourceType> smelter = lanes.getOrDefault("smelter", List.of());

        context.assertTrue(carpenter.containsAll(List.of(ResourceType.TORCH, ResourceType.SMOKER))
                        && !carpenter.contains(ResourceType.STONECUTTER),
                "Regra 462: a fila do carpinteiro devia ter tocha e defumador: " + carpenter);
        context.assertTrue(smelter.containsAll(List.of(ResourceType.FURNACE, ResourceType.STONECUTTER,
                        ResourceType.BLAST_FURNACE)),
                "Regra 462: a fila do fundidor devia ter fornalha, cortador de pedra e alto-forno: " + smelter);
        context.assertTrue(com.villagecolony.core.coordination.StockCeiling.base(ResourceType.STONECUTTER) == 2
                        && com.villagecolony.core.coordination.StockCeiling.base(ResourceType.TORCH) == 48,
                "Regra 462: o teto da peça de ofício não é a reserva da Regra 340");
        context.complete();
    }

    /**
     * Regra 739: as plantas são lidas em pedaços, depois do primeiro ciclo; até lá não há teto publicado, e o ofício segue com
     * as peças fixas em vez de ficar sem pedido.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours", tickLimit = 20)
    public void beforeThePlansAreReadTheFixedPiecesAreStillAsked(TestContext context) {
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(BlockPos.ORIGIN)));
        Map<ResourceType, Integer> goals = new HashMap<>();

        BiomePieces.refresh(context.getWorld(), colony);

        Optional<ResourceType> asked = AdvanceStock.addTo(goals, colony.id(), "mason",
                MasonStock.piecesFor(ResourceType.COBBLESTONE), type -> 0);

        context.assertTrue(asked.isPresent() && goals.getOrDefault(asked.get(), 0) > 0,
                "sem as plantas lidas, o pedreiro ficou sem peça para adiantar: " + goals);
        context.complete();
    }

    private static void add(List<BlueprintBlock> blocks, String block, int count) {
        for (int i = 0; i < count; i++) {
            blocks.add(new BlueprintBlock(new ColonyPos(blocks.size(), 0, 0), ResourceId.vanilla(block), false, Optional.empty()));
        }
    }

    /**
     * As filas leem todas as estruturas que a vila ergue, e não só as casas: armazém, casa do mineiro, curral grande e
     * plantação grande (Regra 258).
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "work_hours", tickLimit = 20)
    public void theAdvanceReadsEveryStructureOfTheVillage(TestContext context) {
        List<ResourceId> read = BiomePieces.structuresOf("plains");

        for (String path : List.of("colony/plains/storage_small", "colony/plains/miner_house", "colony/large_animal_pen",
                "colony/large_farm")) {
            context.assertTrue(read.contains(new ResourceId("villagecolony", path)), "o adiantamento não lê " + path + ": " + read);
        }

        context.assertTrue(read.stream().anyMatch(id -> id.path().startsWith("village/plains/houses/")),
                "as casas do jogo saíram da leitura");
        context.complete();
    }
}
