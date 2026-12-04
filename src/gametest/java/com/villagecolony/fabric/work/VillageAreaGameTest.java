package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.event.VillageDetectionHandler;
import com.villagecolony.fabric.integration.MineGate;
import com.villagecolony.fabric.integration.MineYard;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Regra 413 (autor 03-12: "a área da vila deve incorporar no mínimo todas as estruturas que nasceram na vila, inclusive
 * as do mod"): depois da fundação, a caixa da vila contém cada construção da colônia, o arco da mina e o pátio dele.
 */
public class VillageAreaGameTest implements FabricGameTest {

    /** Chão de grama em volta do centro. */
    private static final int REACH = 72;

    /** Metade do lado da caixa medida da vila de teste: a boca da mina nasce perto da borda dela. */
    private static final int BOX_HALF = 30;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_area", tickLimit = 120)
    public void theVillageAreaHoldsEveryStructureBornWithTheVillage(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 0, 3_400_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        grassland(world, anchor);
        colony.restoreBounds(new VillageBounds(anchor.getX() - BOX_HALF, anchor.getY() - 10, anchor.getZ() - BOX_HALF,
                anchor.getX() + BOX_HALF, anchor.getY() + 20, anchor.getZ() + BOX_HALF));

        try {
            VillageDetectionHandler.runFoundationNow(world, colony);
            LumberjackHomeFoundation.ensure(world, colony);
            VillageBounds box = colony.bounds().orElseThrow();
            List<String> outside = new ArrayList<>();

            for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
                for (ColonyPos corner : List.of(building.min(), building.max())) {
                    if (!contains(box, corner.x(), corner.y(), corner.z())) {
                        outside.add(building.blueprint().path() + " em " + corner);
                    }
                }
            }

            Optional<Mine> mine = VillageColonyMod.MINES.of(colony.id());
            context.assertTrue(mine.isPresent(), "a fundação não abriu a mina");
            BlockPos mouth = MinecraftTypeAdapter.toBlockPos(mine.get().shaft().entry());
            Direction descent = MinecraftTypeAdapter.toDirection(mine.get().shaft().descent());

            for (BlockPos piece : MineGate.positions(mouth, descent)) {
                if (!contains(box, piece.getX(), piece.getY(), piece.getZ())) {
                    outside.add("peça do arco em " + piece.toShortString());
                }
            }

            BlockPos yard = MineYard.underTheArch(mouth, descent);
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos edge = yard.offset(side, MineYard.RADIUS);
                if (!contains(box, edge.getX(), edge.getY(), edge.getZ())) {
                    outside.add("beira do pátio da mina em " + edge.toShortString());
                }
            }

            context.assertTrue(outside.isEmpty(), "Regra 413: fora da área da vila " + box + ": " + outside);
            List<String> audited = com.villagecolony.fabric.integration.VillageArea.outside(world, colony);
            context.assertTrue(audited.isEmpty(), "Regra 413: a conferência VC_AREA acha fora " + audited);
        } finally {
            cleanUp(world, colony, anchor);
        }

        context.complete();
    }

    /** A boca a 1 bloco da borda sul, descendo para o sul: o pátio de raio 6 passaria 5 blocos da borda. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_area", tickLimit = 40)
    public void theMineArchAndItsYardGrowTheVillageArea(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 0, 3_500_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);
        grassland(world, anchor);
        colony.restoreBounds(new VillageBounds(anchor.getX() - BOX_HALF, anchor.getY() - 10, anchor.getZ() - BOX_HALF,
                anchor.getX() + BOX_HALF, anchor.getY() + 20, anchor.getZ() + BOX_HALF));
        BlockPos mouth = anchor.add(0, 0, BOX_HALF - 1);

        try {
            Mine mine = VillageColonyMod.MINES.open(colony.id(), com.villagecolony.core.construction.model.MineShaft
                    .from(MinecraftTypeAdapter.toColonyPos(mouth), com.villagecolony.core.type.Side.SOUTH));
            MineFurnishing.furnishAndLight(world, mine);

            VillageBounds box = colony.bounds().orElseThrow();
            List<String> outside = new ArrayList<>();
            BlockPos yard = MineYard.underTheArch(mouth, Direction.SOUTH);

            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos edge = yard.offset(side, MineYard.RADIUS);
                if (!box.containsColumn(edge.getX(), edge.getZ())) {
                    outside.add("beira do pátio da mina em " + edge.toShortString());
                }
            }

            for (BlockPos piece : MineGate.positions(mouth, Direction.SOUTH)) {
                if (!box.containsColumn(piece.getX(), piece.getZ())) {
                    outside.add("peça do arco em " + piece.toShortString());
                }
            }

            context.assertTrue(outside.isEmpty(), "Regra 413: fora da área da vila " + box + ": " + outside);
        } finally {
            VillageColonyMod.MINES.removeOfColony(colony.id());
            cleanUp(world, colony, anchor);
        }

        context.complete();
    }

    /** A conferência da Regra 413 nomeia a construção que ficou fora da caixa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_area", tickLimit = 20)
    public void theAreaCheckNamesTheBuildingOutsideTheBox(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos anchor = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(1_000_000, 0, 3_700_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(anchor));
        VillageColonyMod.COLONIES.register(colony);

        try {
            // Registrada antes da medida, a casa não faz a caixa crescer.
            VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(),
                    com.villagecolony.core.type.ResourceId.vanilla("far_house"),
                    MinecraftTypeAdapter.toColonyPos(anchor.add(50, 0, 0)),
                    MinecraftTypeAdapter.toColonyPos(anchor.add(55, 5, 5))));
            colony.restoreBounds(new VillageBounds(anchor.getX() - BOX_HALF, anchor.getY() - 10,
                    anchor.getZ() - BOX_HALF, anchor.getX() + BOX_HALF, anchor.getY() + 20, anchor.getZ() + BOX_HALF));

            List<String> outside = com.villagecolony.fabric.integration.VillageArea.outside(world, colony);
            context.assertTrue(outside.size() == 1 && outside.getFirst().contains("far_house"),
                    "Regra 413: a conferência devia nomear a casa de fora, e achou " + outside);
        } finally {
            cleanUp(world, colony, anchor);
        }

        context.complete();
    }

    private static boolean contains(VillageBounds box, int x, int y, int z) {
        return box.containsColumn(x, z) && y >= box.minY() && y <= box.maxY();
    }

    private static void grassland(ServerWorld world, BlockPos anchor) {
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                world.setBlockState(anchor.add(dx, -3, dz), Blocks.STONE.getDefaultState());
                world.setBlockState(anchor.add(dx, -2, dz), Blocks.DIRT.getDefaultState());
                world.setBlockState(anchor.add(dx, -1, dz), Blocks.GRASS_BLOCK.getDefaultState());

                for (int dy = 0; dy <= 10; dy++) {
                    world.setBlockState(anchor.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    private static void cleanUp(ServerWorld world, Colony colony, BlockPos anchor) {
        List<UUID> workerIds = VillageColonyMod.WORKERS.ofColony(colony.id()).stream().map(Worker::villagerId).toList();

        world.getEntitiesByClass(VillagerEntity.class,
                net.minecraft.util.math.Box.of(anchor.toCenterPos(), 2.0 * REACH, 40.0, 2.0 * REACH),
                villager -> true).forEach(VillagerEntity::discard);

        VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
        ColonyFixture fixture = ColonyFixture.create().owning(colony);
        workerIds.forEach(fixture::owning);
        fixture.cleanUp();
    }
}
