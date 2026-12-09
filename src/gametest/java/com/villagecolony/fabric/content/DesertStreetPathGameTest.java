package com.villagecolony.fabric.content;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate.StructureBlockInfo;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

import java.util.List;

/**
 * Regra 438: a vila do deserto nasce com as ruas e o piso da praça em caminho de areia — o processador do mod troca o
 * arenito liso da camada de baixo do molde, e não a borda do poço nem o que fica sobre a água.
 */
public class DesertStreetPathGameTest implements FabricGameTest {

    private static final String PROCESSOR = "villagecolony:desert_floor_path";

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_street_path", tickLimit = 5)
    public void everyDesertStreetAndSquareCarriesTheSandPath(TestContext context) {
        var world = context.getWorld();
        var pools = world.getRegistryManager().get(RegistryKeys.TEMPLATE_POOL);
        var ops = world.getRegistryManager().getOps(JsonOps.INSTANCE);
        int checked = 0;

        for (String path : List.of("village/desert/streets", "village/desert/zombie/streets", "village/desert/town_centers")) {
            StructurePool pool = pools.get(Identifier.ofVanilla(path));

            context.assertTrue(pool != null, "pool ausente: " + path);

            for (StructurePoolElement element : pool.getElementIndicesInRandomOrder(Random.create(0))) {
                String json = StructurePoolElement.CODEC.encodeStart(ops, element).getOrThrow().toString();

                if (json.contains("empty_pool_element")) {
                    continue;
                }

                checked++;
                context.assertTrue(json.contains(PROCESSOR), "Regra 438: peça do deserto sem caminho de areia: " + json);
            }
        }

        context.assertTrue(checked >= 20, "poucas peças conferidas: " + checked);
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_street_path", tickLimit = 5)
    public void theFloorBecomesSandPathButNotTheWellRim(TestContext context) {
        var world = context.getWorld();
        StructureProcessor processor = StructureProcessorType.CODEC
                .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"processor_type\":\"" + PROCESSOR + "\"}"))
                .getOrThrow(message -> new AssertionError("Regra 438: processador não registrado: " + message));
        BlockPos floor = context.getAbsolutePos(new BlockPos(1, 2, 1));
        BlockPos rim = context.getAbsolutePos(new BlockPos(2, 3, 1));
        BlockPos sand = context.getAbsolutePos(new BlockPos(3, 2, 1));
        BlockPos overWater = context.getAbsolutePos(new BlockPos(4, 2, 1));

        world.setBlockState(overWater, Blocks.WATER.getDefaultState());

        List<StructureBlockInfo> originals = List.of(
                new StructureBlockInfo(new BlockPos(0, 0, 0), Blocks.SMOOTH_SANDSTONE.getDefaultState(), null),
                new StructureBlockInfo(new BlockPos(1, 1, 0), Blocks.SMOOTH_SANDSTONE.getDefaultState(), null),
                new StructureBlockInfo(new BlockPos(2, 0, 0), Blocks.SAND.getDefaultState(), null),
                new StructureBlockInfo(new BlockPos(3, 0, 0), Blocks.SMOOTH_SANDSTONE.getDefaultState(), null));
        List<StructureBlockInfo> placed = List.of(
                new StructureBlockInfo(floor, Blocks.SMOOTH_SANDSTONE.getDefaultState(), null),
                new StructureBlockInfo(rim, Blocks.SMOOTH_SANDSTONE.getDefaultState(), null),
                new StructureBlockInfo(sand, Blocks.SAND.getDefaultState(), null),
                new StructureBlockInfo(overWater, Blocks.SMOOTH_SANDSTONE.getDefaultState(), null));

        try {
            List<StructureBlockInfo> out = processor.reprocess(world, floor, floor, originals, placed, new StructurePlacementData());

            context.assertTrue(out.get(0).state().isOf(ModContent.SAND_PATH), "Regra 438: o piso não virou caminho de areia");
            context.assertTrue(out.get(1).state().isOf(Blocks.SMOOTH_SANDSTONE), "Regra 438: a borda do poço virou caminho");
            context.assertTrue(out.get(2).state().isOf(Blocks.SAND), "Regra 438: a areia da praça mudou");
            context.assertTrue(out.get(3).state().isOf(Blocks.SMOOTH_SANDSTONE), "Regra 438: o piso sobre a água virou caminho");
        } finally {
            world.setBlockState(overWater, Blocks.AIR.getDefaultState());
        }

        context.complete();
    }

    /** O fundo do poço da praça, com a água do molde em cima, fica arenito: caminho debaixo d'água não é rua (Regra 438). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_street_path", tickLimit = 5)
    public void theWellBottomUnderTheTemplateWaterStaysSandstone(TestContext context) {
        StructureProcessor processor = StructureProcessorType.CODEC
                .parse(JsonOps.INSTANCE, JsonParser.parseString("{\"processor_type\":\"" + PROCESSOR + "\"}"))
                .getOrThrow(message -> new AssertionError("Regra 438: processador não registrado: " + message));
        BlockPos bottom = context.getAbsolutePos(new BlockPos(1, 2, 1));
        List<StructureBlockInfo> originals = List.of(
                new StructureBlockInfo(new BlockPos(0, 0, 0), Blocks.SMOOTH_SANDSTONE.getDefaultState(), null),
                new StructureBlockInfo(new BlockPos(0, 1, 0), Blocks.WATER.getDefaultState(), null));
        List<StructureBlockInfo> placed = List.of(
                new StructureBlockInfo(bottom, Blocks.SMOOTH_SANDSTONE.getDefaultState(), null),
                new StructureBlockInfo(bottom.up(), Blocks.WATER.getDefaultState(), null));

        List<StructureBlockInfo> out = processor.reprocess(context.getWorld(), bottom, bottom, originals, placed,
                new StructurePlacementData());

        context.assertTrue(out.get(0).state().isOf(Blocks.SMOOTH_SANDSTONE),
                "Regra 438: o fundo do poço virou caminho de areia debaixo d'água");
        context.complete();
    }
}
