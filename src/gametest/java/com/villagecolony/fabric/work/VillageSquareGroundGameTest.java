package com.villagecolony.fabric.work;

import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructurePiecesList;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.HashMap;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * O chão original da vila é passagem da linha, mesmo quando o calçador o recusa (Regra 437): a praça de arenito liso do
 * sino no deserto tem chão para o grafo e fica fora do calçamento.
 */
public class VillageSquareGroundGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_square_ground", tickLimit = 5)
    public void theDesertSquareIsWalkedButNotPaved(TestContext context) {
        var world = context.getWorld();
        BlockPos square = context.getAbsolutePos(new BlockPos(3, 2, 3));
        var chunk = world.getChunk(square);
        var village = world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_DESERT);
        var element = StructurePoolElement.ofSingle("minecraft:village/desert/town_centers/desert_meeting_point_1")
                .apply(StructurePool.Projection.RIGID);
        var piece = new PoolStructurePiece(world.getStructureTemplateManager(), element, square, 1,
                BlockRotation.NONE, BlockBox.create(square.add(-1, -1, -1), square.add(1, 2, 1)),
                StructureLiquidSettings.APPLY_WATERLOGGING);
        var start = new StructureStart(village, chunk.getPos(), 0, new StructurePiecesList(List.of(piece)));

        var previousStarts = new HashMap<>(chunk.getStructureStarts());
        var previousReferences = new HashMap<>(chunk.getStructureReferences());
        previousReferences.computeIfPresent(village, (key, references) -> new LongOpenHashSet(references));
        chunk.setStructureStart(village, start);
        chunk.addStructureReference(village, chunk.getPos().toLong());
        world.setBlockState(square.down(), Blocks.SANDSTONE.getDefaultState());
        world.setBlockState(square, Blocks.SMOOTH_SANDSTONE.getDefaultState());

        try {
            context.assertTrue(BlockProtection.isVillageOriginal(world, square), "a fixture não registrou a praça da vila");
            context.assertFalse(BlockProtection.isVillageStreet(world, square), "a praça não é peça de rua: o teste não mede nada");

            WorldPathTerrain terrain = new WorldPathTerrain(world, UUID.randomUUID());
            OptionalInt ground = terrain.groundY(square.getX(), square.getZ(), square.getY());

            context.assertTrue(ground.orElse(Integer.MIN_VALUE) == square.getY(),
                    "Regra 437: a praça de arenito da vila não é passagem da linha: " + ground);
            context.assertFalse(terrain.takesPaving(square.getX(), square.getZ()),
                    "Regra 437: a praça original da vila não é calçada");
        } finally {
            chunk.setStructureStarts(previousStarts);
            chunk.setStructureReferences(previousReferences);

            for (BlockPos at : BlockPos.iterate(0, 1, 0, 7, 7, 7)) {
                context.setBlockState(at.toImmutable(), Blocks.AIR);
            }
        }

        context.complete();
    }

    /** Regra 663: a borda do poço, com água encostada, não é passagem da rua; a tábua da ponte continua sendo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_square_ground", tickLimit = 5)
    public void theRimOfTheWellIsNoGroundForTheStreet(TestContext context) {
        var world = context.getWorld();
        BlockPos square = context.getAbsolutePos(new BlockPos(3, 2, 3));
        var chunk = world.getChunk(square);
        var village = world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_DESERT);
        var element = StructurePoolElement.ofSingle("minecraft:village/desert/town_centers/desert_meeting_point_1")
                .apply(StructurePool.Projection.RIGID);
        var piece = new PoolStructurePiece(world.getStructureTemplateManager(), element, square, 1,
                BlockRotation.NONE, BlockBox.create(square.add(-1, -1, -1), square.add(1, 2, 1)),
                StructureLiquidSettings.APPLY_WATERLOGGING);
        var start = new StructureStart(village, chunk.getPos(), 0, new StructurePiecesList(List.of(piece)));

        var previousStarts = new HashMap<>(chunk.getStructureStarts());
        var previousReferences = new HashMap<>(chunk.getStructureReferences());
        previousReferences.computeIfPresent(village, (key, references) -> new LongOpenHashSet(references));
        chunk.setStructureStart(village, start);
        chunk.addStructureReference(village, chunk.getPos().toLong());
        world.setBlockState(square.down(), Blocks.SANDSTONE.getDefaultState());
        world.setBlockState(square, Blocks.SMOOTH_SANDSTONE.getDefaultState());

        try {
            context.assertTrue(BlockProtection.isVillageOriginal(world, square), "a fixture não registrou a praça da vila");
            context.assertFalse(BlockProtection.isVillageStreet(world, square), "a praça não é peça de rua: o teste não mede nada");

            world.setBlockState(square.east(), Blocks.WATER.getDefaultState());

            WorldPathTerrain terrain = new WorldPathTerrain(world, UUID.randomUUID());
            OptionalInt ground = terrain.groundY(square.getX(), square.getZ(), square.getY());

            context.assertTrue(ground.isEmpty(), "Regra 663: a rua passa por cima da borda do poço: " + ground);

            world.setBlockState(square, Blocks.OAK_PLANKS.getDefaultState());
            context.assertFalse(com.villagecolony.fabric.integration.WellRim.isRim(world, square),
                    "Regra 663: a tábua da ponte sobre a água não é borda de poço");
        } finally {
            chunk.setStructureStarts(previousStarts);
            chunk.setStructureReferences(previousReferences);

            for (BlockPos at : BlockPos.iterate(0, 1, 0, 7, 7, 7)) {
                context.setBlockState(at.toImmutable(), Blocks.AIR);
            }
        }

        context.complete();
    }

    /** Regra 438: a rua do deserto nascida em caminho de areia é chão da linha e já conta como calçada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_square_ground", tickLimit = 5)
    public void theDesertSandPathStreetIsGround(TestContext context) {
        var world = context.getWorld();
        BlockPos street = context.getAbsolutePos(new BlockPos(3, 2, 3));
        var chunk = world.getChunk(street);
        var village = world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_DESERT);
        var element = StructurePoolElement.ofSingle("minecraft:village/desert/streets/straight_01")
                .apply(StructurePool.Projection.TERRAIN_MATCHING);
        var piece = new PoolStructurePiece(world.getStructureTemplateManager(), element, street, 1,
                BlockRotation.NONE, BlockBox.create(street.add(-1, -1, -1), street.add(1, 2, 1)),
                StructureLiquidSettings.APPLY_WATERLOGGING);
        var start = new StructureStart(village, chunk.getPos(), 0, new StructurePiecesList(List.of(piece)));

        var previousStarts = new HashMap<>(chunk.getStructureStarts());
        var previousReferences = new HashMap<>(chunk.getStructureReferences());
        previousReferences.computeIfPresent(village, (key, references) -> new LongOpenHashSet(references));
        chunk.setStructureStart(village, start);
        chunk.addStructureReference(village, chunk.getPos().toLong());
        world.setBlockState(street.down(), Blocks.SANDSTONE.getDefaultState());
        world.setBlockState(street, com.villagecolony.fabric.content.ModContent.SAND_PATH.getDefaultState());

        try {
            context.assertTrue(BlockProtection.isVillageStreet(world, street), "a fixture não registrou a rua Vanilla");

            WorldPathTerrain terrain = new WorldPathTerrain(world, UUID.randomUUID());
            OptionalInt ground = terrain.groundY(street.getX(), street.getZ(), street.getY());

            context.assertTrue(ground.orElse(Integer.MIN_VALUE) == street.getY(),
                    "Regra 438: a rua de caminho de areia da vila não é chão da linha: " + ground);
            context.assertTrue(com.villagecolony.fabric.integration.RoadPaving.isAlreadyPaved(world, street),
                    "Regra 438: a rua de caminho de areia não conta como calçada");
        } finally {
            chunk.setStructureStarts(previousStarts);
            chunk.setStructureReferences(previousReferences);

            for (BlockPos at : BlockPos.iterate(0, 1, 0, 7, 7, 7)) {
                context.setBlockState(at.toImmutable(), Blocks.AIR);
            }
        }

        context.complete();
    }
}
