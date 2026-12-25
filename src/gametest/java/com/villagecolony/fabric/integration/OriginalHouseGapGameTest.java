package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.FreeGround;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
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
import java.util.Optional;
import java.util.UUID;

/**
 * Regra 704 (jogo da 0.4.318: a casa nova nasceu colada na casa original, com a porta contra a parede dela, e prendeu um
 * mineiro): a folga de 3 blocos da Regra 124 vale também em volta das casas que o jogo gerou, e não em volta da rua.
 */
public class OriginalHouseGapGameTest implements FabricGameTest {

    private static final int HALF = 20;
    private static final int REACH = 24;
    private static final int AIR = 28;
    private static final ColonyPos HOUSE = new ColonyPos(5, 4, 5);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "original_house_gap", tickLimit = 60)
    public void aNewHouseKeepsThreeBlocksFromTheOriginalOne(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_600, 0, 3_900_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        meadow(world, anchor);
        colony.restoreBounds(new VillageBounds(anchor.getX() - HALF, anchor.getY() - 10, anchor.getZ() - HALF,
                anchor.getX() + HALF, anchor.getY() + 20, anchor.getZ() + HALF));
        // A casa original em x de 0 a 4; o lote de 5 colunas começa um, dois, três ou quatro blocos depois dela.
        BlockBox house = BlockBox.create(anchor, anchor.add(4, 5, 4));

        try {
            context.assertTrue(floorAt(world, colony, anchor.add(5, 0, 0)).isPresent(), "o cenário já era recusado sem a casa");
            inThePiece(world, "village/desert/streets/straight_01", house, () -> context.assertTrue(
                    floorAt(world, colony, anchor.add(5, 0, 0)).isPresent(), "a rua original também ganhou folga"));
            inThePiece(world, "village/desert/houses/desert_small_house_1", house, () -> {
                for (int gap = 0; gap < LotSpacing.GAP; gap++) {
                    context.assertTrue(floorAt(world, colony, anchor.add(5 + gap, 0, 0)).isEmpty(),
                            "Regra 704: o lote nasceu a " + gap + " blocos da casa original");
                }
                context.assertTrue(floorAt(world, colony, anchor.add(5 + LotSpacing.GAP, 0, 0)).isPresent(),
                        "o lote a 3 blocos da casa original foi recusado");

                Optional<FreeGround> map = FreeZoneMap.scanNow(world, colony);
                context.assertTrue(map.isPresent() && !map.get().isFree(anchor.getX() + 7, anchor.getZ(), 5, 5),
                        "Regra 704: a folga da casa original ficou livre no mapa");
                context.assertTrue(map.get().isFree(anchor.getX() + 8, anchor.getZ(), 5, 5),
                        "o chão a 3 blocos da casa original deixou de ser livre");
            });
        } finally {
            SweepState.NETWORK.remove(colony.id());
            BuildSiteScanner.clear(colony.id());
            ColonyFixture.create().owning(colony).cleanUp();
        }
        context.complete();
    }

    private static Optional<Integer> floorAt(ServerWorld world, Colony colony, BlockPos corner) {
        return LotLevel.flatGroundAt(world, colony.id(), corner.getX(), corner.getZ(), corner.getY() - 1, corner.getY() - 1,
                HOUSE);
    }

    private static void meadow(ServerWorld world, BlockPos anchor) {
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                world.setBlockState(anchor.add(dx, -3, dz), Blocks.STONE.getDefaultState());
                world.setBlockState(anchor.add(dx, -2, dz), Blocks.DIRT.getDefaultState());
                world.setBlockState(anchor.add(dx, -1, dz), Blocks.GRASS_BLOCK.getDefaultState());
                for (int dy = 0; dy <= AIR; dy++) {
                    world.setBlockState(anchor.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    /** Registra no mundo uma peça de vila gerada com esta caixa, sem pôr blocos, e desfaz no fim. */
    private static void inThePiece(ServerWorld world, String template, BlockBox box, Runnable body) {
        var village = world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_DESERT);
        var element = StructurePoolElement.ofSingle("minecraft:" + template).apply(StructurePool.Projection.RIGID);
        BlockPos corner = new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ());
        var piece = new PoolStructurePiece(world.getStructureTemplateManager(), element, corner, 1, BlockRotation.NONE, box,
                StructureLiquidSettings.APPLY_WATERLOGGING);
        var home = world.getChunk(corner);
        var starts = new HashMap<>(home.getStructureStarts());
        var chunks = new HashMap<net.minecraft.world.chunk.Chunk, HashMap<net.minecraft.world.gen.structure.Structure,
                it.unimi.dsi.fastutil.longs.LongSet>>();

        home.setStructureStart(village, new StructureStart(village, home.getPos(), 0, new StructurePiecesList(List.of(piece))));
        for (int x = (box.getMinX() - 16) >> 4; x <= (box.getMaxX() + 16) >> 4; x++) {
            for (int z = (box.getMinZ() - 16) >> 4; z <= (box.getMaxZ() + 16) >> 4; z++) {
                var chunk = world.getChunk(x, z);
                var references = new HashMap<>(chunk.getStructureReferences());
                references.computeIfPresent(village, (key, kept) -> new LongOpenHashSet(kept));
                chunks.put(chunk, references);
                chunk.addStructureReference(village, home.getPos().toLong());
            }
        }

        try {
            body.run();
        } finally {
            home.setStructureStarts(starts);
            chunks.forEach((chunk, references) -> chunk.setStructureReferences(references));
        }
    }
}
