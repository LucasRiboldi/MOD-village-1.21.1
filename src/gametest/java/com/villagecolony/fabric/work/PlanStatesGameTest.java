package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.Blueprint;
import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.integration.StructureBlueprintReader;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.block.enums.StairShape;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Direction;

import java.util.Map;
import java.util.Optional;

/** Eixo, metade e formato saem na posição da planta (ADR-036 19). */
public class PlanStatesGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mae_plan_states", tickLimit = 20)
    public void maePredictionKeepsExplicitFacingAtTheBlueprintEdge(TestContext context) {
        var piece = new BlueprintBlock(new ColonyPos(0, 1, 0), ResourceId.vanilla("oak_fence_gate"), false,
                Optional.of(com.villagecolony.core.type.Side.WEST), Map.of());
        context.assertTrue(com.villagecolony.fabric.integration.PaletteStates.planned(piece).get(Properties.HORIZONTAL_FACING) == Direction.WEST,
                "previsão MAE substituiu facing explícito pela parede mais próxima");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mae_plan_states", tickLimit = 20)
    public void maePredictionRejectsUnknownPropertiesAndInvalidValues(TestContext context) {
        for (var states : java.util.List.of(Map.of("axis", "diagonal"), Map.of("not_a_property", "x"))) {
            var piece = planned("oak_log", states);
            boolean rejected = false;
            try {
                com.villagecolony.fabric.integration.PaletteStates.planned(piece);
            } catch (IllegalArgumentException expected) {
                rejected = expected.getMessage().startsWith("invalid_structure_property:");
            }
            context.assertTrue(rejected, "previsão MAE aceitou propriedade ou valor inválido: " + states);
        }
        context.complete();
    }

    private static BlueprintBlock planned(String block, Map<String, String> states) {
        return new BlueprintBlock(new ColonyPos(1, 0, 1), ResourceId.vanilla(block), false, Optional.empty(), states);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "plan_states", tickLimit = 20)
    public void thePlacedStateFollowsThePlan(TestContext context) {
        BlockState log = BlockShaping.withPlanStates(
                planned("oak_log", Map.of("axis", "x")), Blocks.OAK_LOG.getDefaultState());
        BlockState slab = BlockShaping.withPlanStates(
                planned("oak_slab", Map.of("type", "top")), Blocks.OAK_SLAB.getDefaultState());
        BlockState stairs = BlockShaping.withPlanStates(
                planned("sandstone_stairs", Map.of("half", "top", "shape", "outer_left")),
                Blocks.COBBLESTONE_STAIRS.getDefaultState());
        BlockState stone = BlockShaping.withPlanStates(
                planned("stone", Map.of("axis", "x")), Blocks.STONE.getDefaultState());

        context.assertTrue(log.get(Properties.AXIS) == Direction.Axis.X, "a tora deitada saiu em pé");
        context.assertTrue(slab.get(Properties.SLAB_TYPE) == SlabType.TOP, "a laje de cima saiu embaixo");
        context.assertTrue(stairs.get(Properties.BLOCK_HALF) == BlockHalf.TOP
                        && stairs.get(Properties.STAIR_SHAPE) == StairShape.OUTER_LEFT,
                "a escada de pedregulho no lugar da de arenito perdeu metade ou formato");
        context.assertTrue(stone == Blocks.STONE.getDefaultState(), "pedra não tem eixo e mudou de estado");
        context.complete();
    }

    /** O telhado da casa pequena de planície tem escada de canto: a leitura não pode perder o formato. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "plan_states", tickLimit = 20)
    public void aVanillaHouseKeepsItsStairShapesAndLogAxes(TestContext context) {
        Optional<Blueprint> house = StructureBlueprintReader.read(
                context.getWorld(), ResourceId.vanilla("village/plains/houses/plains_small_house_1"));

        context.assertTrue(house.isPresent(), "a casa do jogo não foi lida");
        context.assertTrue(house.get().blocks().stream()
                        .anyMatch(block -> "outer_left".equals(block.states().get("shape"))),
                "nenhuma escada de canto na planta: o formato se perdeu na leitura");
        context.assertTrue(house.get().blocks().stream()
                        .filter(block -> block.block().path().endsWith("_log"))
                        .allMatch(block -> block.states().containsKey("axis")),
                "tronco sem eixo na planta");
        context.complete();
    }

    /** Regra 554: o lampião do abrigo da mina fica pendurado na planta e se sustenta embaixo do telhado dele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "plan_states", tickLimit = 20)
    public void theLanternOfTheMineCampHangs(TestContext context) {
        Optional<Blueprint> camp = StructureBlueprintReader.read(
                context.getWorld(), new ResourceId("villagecolony", "colony/taiga/mine_camp"));

        context.assertTrue(camp.isPresent(), "o abrigo da mina não foi lido");

        var lanterns = camp.get().blocks().stream().filter(block -> block.block().path().equals("lantern")).toList();
        var roof = new net.minecraft.util.math.BlockPos(3, 4, 3);

        context.assertFalse(lanterns.isEmpty(), "o abrigo da mina ficou sem lampião na planta");
        context.setBlockState(roof, Blocks.SPRUCE_STAIRS.getDefaultState());

        for (BlueprintBlock lantern : lanterns) {
            BlockState state = BlockShaping.withPlanStates(lantern, Blocks.LANTERN.getDefaultState());

            context.assertTrue(state.canPlaceAt(context.getWorld(), context.getAbsolutePos(roof.down())),
                    "Regra 554: nada segura o lampião embaixo do telhado: " + state);
        }
        context.complete();
    }
}
