package com.villagecolony.fabric.integration;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashMap;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.chunk.UpgradeData;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.LakeFeature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.minecraft.world.gen.stateprovider.BlockStateProvider;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureKeys;

/** Lava não nasce na área da vila, em nenhuma altura (Regra 424, ADR-075). */
public class VillageLavaGameTest implements FabricGameTest {

    /** Altura relativa da caixa de pedra do lago, livre das outras arenas altas. */
    private static final int HEIGHT = 360;

    /** A lava funda do aquífero e das cavernas de um chunk da vila vira ar; a de fora da vila fica. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_lava_caves", tickLimit = 5)
    public void theVillageCavesAreBornWithoutLava(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos deep = new BlockPos(3, -58, 5);
        ProtoChunk village = protoChunk(world, new ChunkPos(0, 0), deep);
        ProtoChunk wild = protoChunk(world, new ChunkPos(1, 0), deep.add(16, 0, 0));
        village.addStructureReference(villageStructure(world), village.getPos().toLong());

        VillageLava.clearCaves(village, world.getRegistryManager());
        VillageLava.clearCaves(wild, world.getRegistryManager());

        context.assertTrue(village.getBlockState(deep).isAir(),
                "a lava funda ficou no chunk da vila: " + village.getBlockState(deep));
        context.assertTrue(wild.getBlockState(deep.add(16, 0, 0)).isOf(Blocks.LAVA),
                "a lava de fora da vila não pode sumir");
        context.complete();
    }

    /** A lava que cai na área depois das cavernas vira a rocha da altura: ardósia no fundo, pedra em cima. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_lava_rock", tickLimit = 5)
    public void lavaThatFallsIntoTheVillageBecomesRock(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos low = new BlockPos(2, -20, 2);
        BlockPos high = new BlockPos(2, 40, 2);
        ProtoChunk chunk = protoChunk(world, new ChunkPos(0, 0), low);
        chunk.setBlockState(high, Blocks.LAVA.getDefaultState(), false);

        int replaced = VillageLava.replaceLava(chunk, VillageLava::rock);

        context.assertTrue(replaced == 2, "esperava trocar 2 lavas, trocou " + replaced);
        context.assertTrue(chunk.getBlockState(low).isOf(Blocks.DEEPSLATE),
                "a lava funda virou " + chunk.getBlockState(low));
        context.assertTrue(chunk.getBlockState(high).isOf(Blocks.STONE),
                "a lava de cima virou " + chunk.getBlockState(high));
        context.complete();
    }

    /** O lago de lava não nasce na área da vila: nada de lava e nada de cova na pedra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_lava_lake", tickLimit = 5)
    public void noLavaLakeIsBornInTheVillage(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(new BlockPos(1, HEIGHT, 1));
        BlockPos origin = corner.add(1, 5, 1);
        var chunk = world.getChunk(origin);
        var previousReferences = new HashMap<>(chunk.getStructureReferences());
        Structure village = villageStructure(world);
        previousReferences.computeIfPresent(village, (key, references) -> new LongOpenHashSet(references));
        fill(world, corner, Blocks.STONE);
        chunk.addStructureReference(village, chunk.getPos().toLong());

        try {
            boolean born = Feature.LAKE.generate(new FeatureContext<>(Optional.empty(), world,
                    world.getChunkManager().getChunkGenerator(), Random.create(424L), origin,
                    new LakeFeature.Config(BlockStateProvider.of(Blocks.LAVA.getDefaultState()),
                            BlockStateProvider.of(Blocks.STONE.getDefaultState()))));
            int broken = count(world, corner);

            context.assertTrue(!born, "o lago de lava nasceu dentro da vila");
            context.assertTrue(broken == 0, "o lago mexeu em " + broken + " blocos da pedra da vila");
        } finally {
            chunk.setStructureReferences(previousReferences);
            fill(world, corner, Blocks.AIR);
        }

        context.complete();
    }

    private static ProtoChunk protoChunk(ServerWorld world, ChunkPos pos, BlockPos lava) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.NO_UPGRADE_DATA, world,
                world.getRegistryManager().get(RegistryKeys.BIOME), null);
        chunk.setBlockState(lava, Blocks.LAVA.getDefaultState(), false);
        return chunk;
    }

    private static Structure villageStructure(ServerWorld world) {
        return world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_PLAINS);
    }

    /** A caixa de 18×10×18 que envolve tudo o que o lago lê e escreve (origem −4..+3, 16 de lado). */
    private static void fill(ServerWorld world, BlockPos corner, net.minecraft.block.Block block) {
        for (BlockPos at : BlockPos.iterate(corner, corner.add(17, 9, 17))) {
            world.setBlockState(at, block.getDefaultState(), 2);
        }
    }

    private static int count(ServerWorld world, BlockPos corner) {
        int broken = 0;

        for (BlockPos at : BlockPos.iterate(corner, corner.add(17, 9, 17))) {
            if (!world.getBlockState(at).isOf(Blocks.STONE)) {
                broken++;
            }
        }

        return broken;
    }
}
