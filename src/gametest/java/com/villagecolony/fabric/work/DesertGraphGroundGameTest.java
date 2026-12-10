package com.villagecolony.fabric.work;

import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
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
import java.util.UUID;

/**
 * Regra 440: no deserto, todo chão sob a linha do grafo vira caminho de areia — até o arenito original da praça e a
 * terracota; fora do deserto, o chão original da vila continua só passagem (Regra 437).
 */
public class DesertGraphGroundGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_graph_ground", tickLimit = 5)
    public void everyGroundUnderTheDesertLineBecomesSandPath(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos square = context.getAbsolutePos(new BlockPos(3, 2, 3));
        BlockPos clay = square.east(2);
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

        try {
            setBiome(context, square, "minecraft:plains");
            lay(world, square, Blocks.SMOOTH_SANDSTONE.getDefaultState());
            WorldPathTerrain plains = new WorldPathTerrain(world, UUID.randomUUID());

            // O traçado lê a coluna antes de perguntar se ela se calça.
            context.assertTrue(plains.groundY(square.getX(), square.getZ(), square.getY()).isPresent()
                    && !plains.takesPaving(square.getX(), square.getZ()),
                    "Regra 437: fora do deserto a praça original devia ser só passagem");

            setBiome(context, square, "minecraft:desert");
            lay(world, clay, Blocks.TERRACOTTA.getDefaultState());

            WorldPathTerrain terrain = new WorldPathTerrain(world, UUID.randomUUID());

            context.assertTrue(terrain.groundY(square.getX(), square.getZ(), square.getY()).orElse(-999) == square.getY(),
                    "Regra 440: a praça do deserto não é chão da linha");
            context.assertTrue(terrain.takesPaving(square.getX(), square.getZ()),
                    "Regra 440: no deserto a praça original devia ser calçada");

            UUID colony = UUID.randomUUID();

            context.assertTrue(PathPaving.pave(world, colony, square.getX(), square.getZ(), square.getY(), square.getY(), false),
                    "Regra 440: o Zelador recusou o arenito da praça do deserto");
            context.assertTrue(world.getBlockState(square).isOf(ModContent.SAND_PATH),
                    "Regra 440: a praça virou " + world.getBlockState(square));
            context.assertTrue(PathPaving.pave(world, colony, clay.getX(), clay.getZ(), clay.getY(), clay.getY(), false)
                    && world.getBlockState(clay).isOf(ModContent.SAND_PATH),
                    "Regra 440: a terracota sob a linha não virou caminho de areia: " + world.getBlockState(clay));
        } finally {
            chunk.setStructureStarts(previousStarts);
            chunk.setStructureReferences(previousReferences);
            setBiome(context, square, "minecraft:plains");

            for (BlockPos at : BlockPos.iterate(0, 1, 0, 7, 7, 7)) {
                context.setBlockState(at.toImmutable(), Blocks.AIR);
            }
        }

        context.complete();
    }

    private static void lay(ServerWorld world, BlockPos at, BlockState state) {
        world.setBlockState(at.down(), Blocks.SANDSTONE.getDefaultState());
        world.setBlockState(at, state);
        world.setBlockState(at.up(), Blocks.AIR.getDefaultState());
        world.setBlockState(at.up(2), Blocks.AIR.getDefaultState());
    }

    private static void setBiome(TestContext context, BlockPos at, String biome) {
        BlockPos from = at.add(-4, -4, -4);
        BlockPos to = at.add(4, 4, 4);

        context.getWorld().getChunk(from);
        context.getWorld().getChunk(to);
        context.getWorld().getServer().getCommandManager().executeWithPrefix(
                context.getWorld().getServer().getCommandSource().withSilent(),
                "fillbiome " + from.getX() + " " + from.getY() + " " + from.getZ() + " "
                        + to.getX() + " " + to.getY() + " " + to.getZ() + " " + biome);
    }
}
