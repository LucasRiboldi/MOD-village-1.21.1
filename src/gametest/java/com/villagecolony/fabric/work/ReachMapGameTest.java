package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.BuildSiteScanner;
import com.villagecolony.fabric.integration.SweepPersistence;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Set;
import java.util.List;
import java.util.UUID;

/**
 * M2, decisão do autor de 2026-10-08: medir o alcance a pé da vila antes do
 * nivelador. Um baú ao lado do caminho é alcançado; o de uma ilha colada ao
 * caminho, mas três blocos acima, não — o degrau é de um.
 */
public class ReachMapGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "reach_map")
    public void indexedGroundRoadWinsOverTheCentreAndRoof(TestContext context) {
        Colony colony = roofVillage(context);
        BlockPos road = context.getAbsolutePos(new BlockPos(4, 39, 3));
        context.getWorld().setBlockState(road, Blocks.DIRT_PATH.getDefaultState());
        SweepPersistence.restore(new ColonyRoads(colony.id(), colony.center(),
                List.of(ColonyRoads.column(road.getX(), road.getZ()))));
        try {
            context.assertTrue(ReachMap.startOf(context.getWorld(), colony).orElseThrow().equals(road.up()),
                    "a origem deve preferir a rua indexada no chão, não o centro nem o telhado");
        } finally {
            BuildSiteScanner.clear(colony.id());
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "reach_map")
    public void groundBelowTheRoofRemainsReachableWithoutAnIndex(TestContext context) {
        Colony colony = roofVillage(context);
        BlockPos centre = MinecraftTypeAdapter.toBlockPos(colony.center());
        Set<BlockPos> seen = ReachMap.reachableCells(context.getWorld(), colony);
        context.assertTrue(seen.contains(centre), "o chão sob o telhado ficou fora do mapa");
        context.assertFalse(seen.contains(centre.up(5)), "o telhado isolado virou origem da vila");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "reach_map")
    public void staleOrObstructedIndexedRoadDoesNotOverrideGround(TestContext context) {
        Colony colony = roofVillage(context);
        BlockPos centre = MinecraftTypeAdapter.toBlockPos(colony.center());
        BlockPos road = centre.east().down(2);
        SweepPersistence.restore(new ColonyRoads(colony.id(), colony.center(),
                List.of(ColonyRoads.column(road.getX(), road.getZ()))));
        try {
            context.getWorld().setBlockState(road, Blocks.STONE.getDefaultState());
            context.assertTrue(ReachMap.startOf(context.getWorld(), colony).orElseThrow().equals(centre),
                    "coluna indexada sem pavimento foi aceita como rua");
            context.getWorld().setBlockState(road, Blocks.DIRT_PATH.getDefaultState());
            context.getWorld().setBlockState(road.up(2), Blocks.STONE.getDefaultState());
            context.assertTrue(ReachMap.startOf(context.getWorld(), colony).orElseThrow().equals(centre),
                    "rua sem espaço para a cabeça foi aceita como origem");
        } finally {
            BuildSiteScanner.clear(colony.id());
        }
        context.complete();
    }

    /**
     * Regra 402: com o centro no sino (Regra 393), o mapa nunca parte de cima do sino. No jogo da 0.4.160 a primeira
     * leitura partiu de cima dele e alcançou 0 de 15 lugares.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "reach_map")
    public void theMapNeverStartsOnTopOfTheBell(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos bell = context.getAbsolutePos(new BlockPos(4, 2, 4));

        for (BlockPos at : BlockPos.iterate(bell.add(-3, -1, -3), bell.add(3, -1, 3))) {
            world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState());
        }
        world.setBlockState(bell, Blocks.BELL.getDefaultState());

        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(bell));
        BlockPos start = ReachMap.startOf(world, colony).orElseThrow();

        context.assertFalse(world.getBlockState(start.down()).isOf(Blocks.BELL),
                "Regra 402: o mapa partiu de cima do sino, em " + start.toShortString());
        context.assertTrue(start.getY() == bell.getY(), "o mapa não partiu do chão ao lado do sino: " + start.toShortString());
        context.complete();
    }

    /** Regra 394: sem chão perto do centro, o telhado não vira origem do mapa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "reach_map")
    public void theRoofIsNeverTheFallbackWithoutNearbyGround(TestContext context) {
        Colony colony = roofVillage(context);
        BlockPos centre = MinecraftTypeAdapter.toBlockPos(colony.center());
        context.getWorld().setBlockState(centre.down(), Blocks.AIR.getDefaultState());
        context.assertFalse(ReachMap.startOf(context.getWorld(), colony).map(centre.up(5)::equals).orElse(false),
                "sem chão próximo, o telhado virou a origem do mapa");
        context.complete();
    }

    /** Regra 394: o mapa que parte do chão não entra no telhado a céu aberto, nem por uma escada colada nele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "reach_map")
    public void aRoofReachedByStepsIsNotAReachableCell(TestContext context) {
        Colony colony = roofVillage(context);
        BlockPos centre = MinecraftTypeAdapter.toBlockPos(colony.center());
        // Uma escada de pedregulho que sobe do centro, um degrau por bloco, até um telhado de tábua a céu aberto.
        for (int step = 1; step <= 4; step++) {
            context.getWorld().setBlockState(centre.east(step).up(step - 1), Blocks.COBBLESTONE.getDefaultState());
        }
        BlockPos roof = centre.east(5).up(4);
        context.getWorld().setBlockState(roof, Blocks.OAK_PLANKS.getDefaultState());

        Set<BlockPos> seen = ReachMap.reachableCells(context.getWorld(), colony);
        context.assertTrue(seen.contains(centre), "o chão do centro ficou fora do mapa");
        context.assertFalse(seen.contains(roof.up()), "o telhado a céu aberto entrou no mapa de alcance");
        context.complete();
    }

    private static Colony roofVillage(TestContext context) {
        BlockPos centre = context.getAbsolutePos(new BlockPos(3, 41, 3));
        context.getWorld().setBlockState(centre.down(), Blocks.GRASS_BLOCK.getDefaultState());
        context.getWorld().setBlockState(centre.up(4), Blocks.ACACIA_STAIRS.getDefaultState());
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(centre));
        colony.measure(new VillageBounds(centre.getX() - 4, centre.getY() - 4, centre.getZ() - 4,
                centre.getX() + 4, centre.getY() + 8, centre.getZ() + 4));
        return colony;
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "reach_map")
    public void aChestThreeBlocksUpIsOutOfReachOnFoot(TestContext context) {
        ServerWorld world = context.getWorld();

        // Quarenta acima do piso, longe das outras arenas. O caminho é de grama: uma passarela artificial suspensa
        // a céu aberto é telhado e fica fora do mapa (Regra 394).
        for (int x = 0; x <= 6; x++) {
            world.setBlockState(context.getAbsolutePos(new BlockPos(x, 40, 3)), Blocks.GRASS_BLOCK.getDefaultState());
        }

        world.setBlockState(context.getAbsolutePos(new BlockPos(1, 43, 4)), Blocks.GLASS.getDefaultState());
        world.setBlockState(context.getAbsolutePos(new BlockPos(2, 43, 4)), Blocks.GLASS.getDefaultState());

        BlockPos nearChest = context.getAbsolutePos(new BlockPos(5, 41, 4));
        BlockPos islandChest = context.getAbsolutePos(new BlockPos(3, 44, 4));
        BlockPos start = context.getAbsolutePos(new BlockPos(0, 41, 3));
        BlockPos low = context.getAbsolutePos(new BlockPos(-2, 36, -2));
        BlockPos high = context.getAbsolutePos(new BlockPos(9, 48, 9));

        world.setBlockState(nearChest, Blocks.CHEST.getDefaultState());
        world.setBlockState(islandChest, Blocks.CHEST.getDefaultState());

        Set<BlockPos> seen = ReachMap.measure(world, start, new VillageBounds(
                low.getX(), low.getY(), low.getZ(), high.getX(), high.getY(), high.getZ()));

        context.assertTrue(ReachMap.reaches(seen, nearChest, 1), "o baú ao lado do caminho ficou fora do alcance");
        context.assertTrue(!ReachMap.reaches(seen, islandChest, 1),
                "o baú da ilha três blocos acima foi dado como alcançável: " + seen.size() + " posições");
        context.complete();
    }

    /**
     * A mina só se muda para boca que se alcança a pé desde a vila — decisão do autor de 2026-10-22.
     * No deserto a boca nova ficou numa duna cuja entrada ninguém alcançava.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "reach_map")
    public void aMineMovesOnlyToAMouthTheVillageReachesOnFoot(TestContext context) {
        ServerWorld world = context.getWorld();

        // Um piso de vidro sob o centro da caixa (a medida recentra a colônia), e uma ilha do outro
        // lado de um vão de dois blocos.
        for (int x = 0; x <= 6; x++) {
            for (int z = 2; z <= 5; z++) {
                world.setBlockState(context.getAbsolutePos(new BlockPos(x, 40, z)), Blocks.GLASS.getDefaultState());
            }
        }

        world.setBlockState(context.getAbsolutePos(new BlockPos(3, 40, 8)), Blocks.GLASS.getDefaultState());

        BlockPos centre = context.getAbsolutePos(new BlockPos(3, 41, 3));
        BlockPos low = context.getAbsolutePos(new BlockPos(-2, 36, -2));
        BlockPos high = context.getAbsolutePos(new BlockPos(9, 48, 9));
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(centre));

        colony.measure(new VillageBounds(low.getX(), low.getY(), low.getZ(), high.getX(), high.getY(), high.getZ()));
        VillageColonyMod.COLONIES.register(colony);

        try {
            BlockPos besideThePath = context.getAbsolutePos(new BlockPos(6, 41, 3));
            BlockPos onTheIsland = context.getAbsolutePos(new BlockPos(3, 41, 8));

            context.assertTrue(MineTrouble.walkableFromTheVillage(world, colony.id(), besideThePath),
                    "a boca ao lado do caminho foi recusada");
            context.assertFalse(MineTrouble.walkableFromTheVillage(world, colony.id(), onTheIsland),
                    "a boca na ilha do outro lado do vão foi aceita: a mina se mudaria para onde ninguém chega");
        } finally {
            VillageColonyMod.COLONIES.remove(colony.id());
        }

        context.complete();
    }

    /** Regra 661: o baú do alto da pilha do armazém é alcançado por quem chega ao pé dela; o da ilha solta, não. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "reach_map")
    public void theTopOfAChestStackIsReachedFromItsFoot(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos foot = context.getAbsolutePos(new BlockPos(3, 41, 3));
        Set<BlockPos> seen = Set.of(foot.north());

        try {
            for (int level = 0; level < 5; level++) {
                world.setBlockState(foot.up(level), Blocks.CHEST.getDefaultState());
            }
            context.assertTrue(ReachMap.chestReached(world, seen, foot.up(4)), "Regra 661: o quinto baú da pilha saiu fora de alcance");
            world.setBlockState(foot.up(2), Blocks.AIR.getDefaultState());
            context.assertTrue(!ReachMap.chestReached(world, seen, foot.up(4)), "o baú sem pilha até o chão contou como alcançado");
        } finally {
            for (int level = 0; level < 5; level++) {
                world.setBlockState(foot.up(level), Blocks.AIR.getDefaultState());
            }
        }
        context.complete();
    }
}
