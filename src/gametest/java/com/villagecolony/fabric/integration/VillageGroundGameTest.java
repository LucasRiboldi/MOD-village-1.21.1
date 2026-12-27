package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.VillageBlend;
import com.villagecolony.core.construction.model.VillageCore;
import com.villagecolony.core.construction.model.VillageShore;
import com.villagecolony.core.construction.model.VillageSurface;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.chunk.UpgradeData;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * A árvore em pé sobre o chão cortado sai inteira — autor, 2026-10-29, depois do jogo da 0.3.108 ("deixou partes
 * voando"; escolha: tirar inteira, tronco e folhas). A árvore vizinha, que não encosta nela, fica.
 */
public class VillageGroundGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_safety", tickLimit = 5)
    public void aBuriedChestRejectsTheWholeTerrainCut(TestContext context) {
        BlockPos at = context.getAbsolutePos(new BlockPos(2, 3, 2));
        context.setBlockState(new BlockPos(2, 1, 2), Blocks.DIRT);
        context.setBlockState(new BlockPos(2, 2, 2), Blocks.CHEST);
        context.setBlockState(new BlockPos(2, 3, 2), Blocks.GRASS_BLOCK);
        context.assertFalse(VillageGround.safeColumn(context.getWorld().getChunk(at), at.getX(), at.getZ(),
                at.getY(), at.getY() - 2, false), "o corte aceitou baú enterrado");
        context.complete();
    }

    private static void tree(ServerWorld world, BlockPos base, int height) {
        for (int dy = 0; dy < height; dy++) {
            world.setBlockState(base.up(dy), Blocks.OAK_LOG.getDefaultState(), Block.FORCE_STATE);
        }

        for (BlockPos leaf : BlockPos.iterate(base.add(-2, height - 2, -2), base.add(2, height, 2))) {
            if (world.getBlockState(leaf).isAir()) {
                world.setBlockState(leaf.toImmutable(), Blocks.OAK_LEAVES.getDefaultState(), Block.FORCE_STATE);
            }
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground", tickLimit = 5)
    public void aTreeOnCutGroundIsRemovedWhole(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos cut = context.getAbsolutePos(new BlockPos(2, 2, 2));
        BlockPos neighbour = context.getAbsolutePos(new BlockPos(9, 2, 2));

        tree(world, cut, 5);
        tree(world, neighbour, 5);

        try {
            int removed = VillageGround.removeTree(world, cut);

            context.assertTrue(removed == 5 + 5 * 5 * 3 - 2, "saíram " + removed + " blocos, não a árvore inteira");

            for (BlockPos at : BlockPos.iterate(cut.add(-2, 0, -2), cut.add(2, 5, 2))) {
                context.assertTrue(world.getBlockState(at).isAir(), "sobrou " + world.getBlockState(at).getBlock()
                        + " em " + at.toShortString());
            }

            context.assertTrue(world.getBlockState(neighbour).isOf(Blocks.OAK_LOG), "a árvore vizinha saiu junto");
            context.assertTrue(world.getBlockState(neighbour.add(0, 4, 0)).isOf(Blocks.OAK_LOG),
                    "o alto da árvore vizinha saiu junto");
        } finally {
            for (BlockPos at : BlockPos.iterate(cut.add(-2, 0, -2), neighbour.add(2, 5, 2))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.FORCE_STATE);
            }
        }

        context.complete();
    }

    /** O que não é árvore — o chão, a casa — nunca sai pela busca da árvore. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground", tickLimit = 5)
    public void onlyLogsAndLeavesLeave(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos cut = context.getAbsolutePos(new BlockPos(2, 2, 2));

        tree(world, cut, 4);
        world.setBlockState(cut.add(1, 0, 0), Blocks.OAK_PLANKS.getDefaultState(), Block.FORCE_STATE);
        world.setBlockState(cut.down(), Blocks.DIRT.getDefaultState(), Block.FORCE_STATE);

        try {
            VillageGround.removeTree(world, cut);

            context.assertTrue(world.getBlockState(cut.add(1, 0, 0)).isOf(Blocks.OAK_PLANKS), "a tábua encostada saiu");
            context.assertTrue(world.getBlockState(cut.down()).isOf(Blocks.DIRT), "o chão embaixo do tronco saiu");
            context.assertTrue(world.getBlockState(cut.up(2)).isAir(), "o tronco ficou");
        } finally {
            for (BlockPos at : BlockPos.iterate(cut.add(-2, -1, -2), cut.add(2, 4, 2))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.FORCE_STATE);
            }
        }

        context.complete();
    }

    /** Flor e muda no topo não seguram a coluna: o corte as leva junto (Regra 251). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void aFlowerOnTheTopDoesNotHoldTheColumnUp(TestContext context) {
        ServerWorld world = context.getWorld();
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(90_001, 90_001), UpgradeData.NO_UPGRADE_DATA, world,
                world.getRegistryManager().get(RegistryKeys.BIOME), null);
        int x = chunk.getPos().getStartX();
        int z = chunk.getPos().getStartZ();
        net.minecraft.block.Block[] plants = {Blocks.POPPY, Blocks.OAK_SAPLING, Blocks.CORNFLOWER};

        for (int dx = 0; dx < plants.length; dx++) {
            for (int y = 60; y < 70; y++) {
                chunk.setBlockState(new BlockPos(x + dx, y, z), Blocks.DIRT.getDefaultState(), false);
            }

            chunk.setBlockState(new BlockPos(x + dx, 70, z), Blocks.GRASS_BLOCK.getDefaultState(), false);
            chunk.setBlockState(new BlockPos(x + dx, 71, z), plants[dx].getDefaultState(), false);

            int top = VillageGround.topOf(chunk, x + dx, z, 80);

            context.assertTrue(top == 70, plants[dx] + " segurou o topo em " + top + ", não em 70");
        }

        context.complete();
    }

    /** O acessório da vila é enfeite: não recebe entrada (Regra 252). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void anAccessoryPieceIsAnOrnament(TestContext context) {
        context.assertTrue(com.villagecolony.fabric.world.GeneratedVillages.isOrnament(
                "village/plains/houses/plains_accessory_1"), "o acessório da planície não é enfeite");
        context.assertFalse(com.villagecolony.fabric.world.GeneratedVillages.isStructure(
                "village/plains/houses/plains_accessory_1"), "o acessório da planície recebe entrada");
        context.assertTrue(com.villagecolony.fabric.world.GeneratedVillages.isStructure(
                "village/plains/houses/plains_small_house_4"), "a casa deixou de receber entrada");
        context.complete();
    }

    /**
     * A rua do Vanilla segue {@code WORLD_SURFACE_WG}, que o chunk em geração não acompanha: a coluna cortada ou
     * aterrada leva a altura junto, ou a rua nasce na altura antiga, no ar ou enterrada (Regra 250).
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void theStreetHeightFollowsTheShapedGround(TestContext context) {
        ServerWorld world = context.getWorld();
        // Um chunk solto, só em memória, no status em que as features da vila rodam.
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(90_000, 90_000), UpgradeData.NO_UPGRADE_DATA, world,
                world.getRegistryManager().get(RegistryKeys.BIOME), null);
        int x = chunk.getPos().getStartX();
        int z = chunk.getPos().getStartZ();

        for (int dx = 0; dx < 2; dx++) {
            for (int y = 60; y < 70; y++) {
                chunk.setBlockState(new BlockPos(x + dx, y, z), Blocks.DIRT.getDefaultState(), false);
            }

            chunk.setBlockState(new BlockPos(x + dx, 70, z), Blocks.GRASS_BLOCK.getDefaultState(), false);
        }

        Heightmap.populateHeightmaps(chunk, EnumSet.of(Heightmap.Type.WORLD_SURFACE_WG, Heightmap.Type.OCEAN_FLOOR_WG));
        chunk.setStatus(ChunkStatus.CARVERS);

        VillageGround.column(world, chunk, x, z, 70, 66, false);
        VillageGround.column(world, chunk, x + 1, z, 70, 73, false);

        for (Heightmap.Type type : List.of(Heightmap.Type.WORLD_SURFACE_WG, Heightmap.Type.OCEAN_FLOOR_WG)) {
            context.assertTrue(chunk.sampleHeightmap(type, 0, 0) == 66,
                    type + " da coluna cortada ficou em " + chunk.sampleHeightmap(type, 0, 0) + ", não em 66");
            context.assertTrue(chunk.sampleHeightmap(type, 1, 0) == 73,
                    type + " da coluna aterrada ficou em " + chunk.sampleHeightmap(type, 1, 0) + ", não em 73");
        }

        context.complete();
    }

    /**
     * Regra 288: sob uma peça da vila, a coluna com água vira chão até a superfície, com o solo seco do próprio
     * chunk por cima — também quando a conta da vila a quer mais baixa que a água.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void theWaterInsideTheVillageBecomesGround(TestContext context) {
        ServerWorld world = context.getWorld();
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(90_002, 90_002), UpgradeData.NO_UPGRADE_DATA, world,
                world.getRegistryManager().get(RegistryKeys.BIOME), null);
        int x = chunk.getPos().getStartX();
        int z = chunk.getPos().getStartZ();

        // Duas colunas de lago (leito de areia em 59, água de 60 a 62) e uma seca, de grama, ao lado.
        for (int dx = 0; dx < 2; dx++) {
            for (int y = 50; y < 59; y++) {
                chunk.setBlockState(new BlockPos(x + dx, y, z), Blocks.STONE.getDefaultState(), false);
            }

            chunk.setBlockState(new BlockPos(x + dx, 59, z), Blocks.SAND.getDefaultState(), false);

            for (int y = 60; y <= 62; y++) {
                chunk.setBlockState(new BlockPos(x + dx, y, z), Blocks.WATER.getDefaultState(), false);
            }
        }

        for (int y = 50; y < 62; y++) {
            chunk.setBlockState(new BlockPos(x + 3, y, z), Blocks.DIRT.getDefaultState(), false);
        }

        chunk.setBlockState(new BlockPos(x + 3, 62, z), Blocks.GRASS_BLOCK.getDefaultState(), false);
        Heightmap.populateHeightmaps(chunk, EnumSet.of(Heightmap.Type.WORLD_SURFACE_WG, Heightmap.Type.OCEAN_FLOOR_WG));
        chunk.setStatus(ChunkStatus.CARVERS);

        VillageGround.column(world, chunk, x, z, VillageGround.topOf(chunk, x, z, 80), 62, true);
        VillageGround.column(world, chunk, x + 1, z, VillageGround.topOf(chunk, x + 1, z, 80), 58, true);

        for (int dx = 0; dx < 2; dx++) {
            for (int y = 60; y <= 62; y++) {
                context.assertTrue(chunk.getFluidState(new BlockPos(x + dx, y, z)).isEmpty(),
                        "a água ficou na coluna " + dx + " em y=" + y);
            }

            context.assertTrue(chunk.getBlockState(new BlockPos(x + dx, 62, z)).isOf(Blocks.GRASS_BLOCK),
                    "o topo da coluna " + dx + " não é o solo seco do chunk");
            context.assertTrue(chunk.getBlockState(new BlockPos(x + dx, 61, z)).isOf(Blocks.DIRT),
                    "o meio da coluna " + dx + " não é o subsolo do chunk");
            context.assertTrue(chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE_WG, dx, 0) == 62,
                    "a altura de geração da coluna " + dx + " não acompanhou o chão novo");
        }

        context.complete();
    }

    /**
     * Regra 288: a peça fixa (casa, lampião) sobre água ganha base até o piso dela.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void aPieceOverWaterGetsAFoundation(TestContext context) {
        VillageSurface.Kind free = VillageSurface.Kind.FREE;
        VillageSurface.Kind piece = VillageSurface.Kind.FIXED;
        VillageSurface.Kind[][] kinds = {{free, free, free}, {free, piece, free}, {free, free, free}};
        int[][] natural = {{62, 62, 62}, {62, 63, 62}, {62, 62, 62}};
        VillageBlend.Area core = new VillageBlend.Area(0, 0, 2, 2);
        VillageShore shore = new VillageShore(List.of(core), 3, 3, 0, 0, core);
        VillageGround.Plan plan = new VillageGround.Plan(0, 0, kinds, shore,
                VillageBlend.shape(natural, kinds, core, core), Map.of(), Map.of());

        context.assertTrue(plan.founds(1, 1), "a peça sobre a água fica sem base");
        context.assertFalse(plan.founds(0, 0), "o chão livre virou base de peça");
        context.assertTrue(plan.targetFor(1, 1, 62) == 63, "a base não sobe até o piso da peça");
        context.assertTrue(VillageCore.waterKind(true, true) == VillageSurface.Kind.FREE,
                "o lago dentro da vila ficou água");
        context.assertTrue(VillageCore.waterKind(true, false) == VillageSurface.Kind.WATER,
                "o lago fora da vila virou chão");
        context.assertTrue(VillageCore.waterKind(false, false) == VillageSurface.Kind.FREE,
                "o chão seco fora da vila deixou de ser moldado");
        context.complete();
    }

    /** Regra 730: com a folga maior das casas, a mistura ainda termina rente ao terreno na borda da área calculada. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void theBlendEndsAtTheNaturalGroundOnTheEdgeOfTheArea(TestContext context) {
        int far = VillageGround.REACH;
        int size = 2 * far + 8;
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

        for (int x = 0; x < size; x++) {
            java.util.Arrays.fill(natural[x], x < far + 8 ? 70 : 120);
            java.util.Arrays.fill(kinds[x], VillageSurface.Kind.FREE);
        }

        VillageBlend.Area house = new VillageBlend.Area(far - VillagePieces.HOUSE_PAD, far - VillagePieces.HOUSE_PAD,
                far + 7 + VillagePieces.HOUSE_PAD, far + 7 + VillagePieces.HOUSE_PAD);
        int[][] offsets = VillageBlend.offsets(natural, kinds, house,
                VillageGround.reachOf(new ChunkPos(0, 0), -size / 2, -size / 2, size, size));

        for (int at = 0; at < size; at++) {
            for (int edge : new int[] {offsets[at][0], offsets[at][size - 1], offsets[0][at], offsets[size - 1][at]}) {
                context.assertTrue(Math.abs(edge) <= 1, "Regra 730: na borda da área o chão ficou " + edge + " do terreno, em " + at);
            }
        }

        context.complete();
    }

    /** Regra 730: a flor sobre o chão não impede o aterro; sem ele a coluna vira um buraco no patamar da casa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void aFlowerDoesNotLeaveAHoleInTheYard(TestContext context) {
        ServerWorld world = context.getWorld();
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(90_008, 90_008), UpgradeData.NO_UPGRADE_DATA, world,
                world.getRegistryManager().get(RegistryKeys.BIOME), null);
        int x = chunk.getPos().getStartX();
        int z = chunk.getPos().getStartZ();

        for (int y = 50; y < 65; y++) {
            chunk.setBlockState(new BlockPos(x, y, z), Blocks.DIRT.getDefaultState(), false);
        }

        chunk.setBlockState(new BlockPos(x, 65, z), Blocks.GRASS_BLOCK.getDefaultState(), false);
        chunk.setBlockState(new BlockPos(x, 66, z), Blocks.POPPY.getDefaultState(), false);
        Heightmap.populateHeightmaps(chunk, EnumSet.of(Heightmap.Type.WORLD_SURFACE_WG, Heightmap.Type.OCEAN_FLOOR_WG));
        chunk.setStatus(ChunkStatus.CARVERS);

        VillageGround.column(world, chunk, x, z, VillageGround.topOf(chunk, x, z, 80), 68, true);

        context.assertTrue(chunk.getBlockState(new BlockPos(x, 68, z)).isOf(Blocks.GRASS_BLOCK),
                "Regra 730: a coluna com flor não subiu: " + chunk.getBlockState(new BlockPos(x, 68, z)));
        context.assertTrue(chunk.getBlockState(new BlockPos(x, 66, z)).isOf(Blocks.DIRT),
                "a flor ficou enterrada: " + chunk.getBlockState(new BlockPos(x, 66, z)));
        context.complete();
    }

    /** Regra 730: a coluna do patamar que na verdade é lago, longe da casa, continua lago; a colada na casa vira chão. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void theYardOfAHouseStopsAtTheLake(TestContext context) {
        ServerWorld world = context.getWorld();
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(90_006, 90_006), UpgradeData.NO_UPGRADE_DATA, world,
                world.getRegistryManager().get(RegistryKeys.BIOME), null);
        int x = chunk.getPos().getStartX();
        int z = chunk.getPos().getStartZ();
        int width = 16;
        VillageBlend.Area house = new VillageBlend.Area(0, 0, 1, 0);
        VillageBlend.Area bounds = new VillageBlend.Area(0, 0, width - 1, 0);
        VillageShore shore = new VillageShore(List.of(house), width, 1, x, z, bounds);
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[width][1];
        int[][] natural = new int[width][1];
        Map<Long, Integer> aprons = new java.util.HashMap<>();

        for (int dx = 0; dx < width; dx++) {
            natural[dx][0] = 62;
            kinds[dx][0] = dx <= 9 ? VillageSurface.Kind.FIXED : VillageSurface.Kind.FREE;

            if (dx >= 2 && dx <= 9) {
                aprons.put(com.villagecolony.core.construction.model.ColonyRoads.column(x + dx, z), 62);
            }

            chunk.setBlockState(new BlockPos(x + dx, 52, z), Blocks.STONE.getDefaultState(), false);

            for (int y = 53; y <= 62; y++) {
                chunk.setBlockState(new BlockPos(x + dx, y, z), Blocks.WATER.getDefaultState(), false);
            }
        }

        Heightmap.populateHeightmaps(chunk, EnumSet.of(Heightmap.Type.WORLD_SURFACE_WG, Heightmap.Type.OCEAN_FLOOR_WG));
        chunk.setStatus(ChunkStatus.CARVERS);
        VillageGround.Plan plan = new VillageGround.Plan(x, z, kinds, shore,
                VillageBlend.shape(natural, kinds, house, bounds), Map.of(), aprons);

        for (int dx = 2; dx <= 9; dx++) {
            VillageGround.shapeColumn(world, chunk, x + dx, z, plan, VillageSoil.GRASS);
        }

        context.assertTrue(chunk.getFluidState(new BlockPos(x + 2, 62, z)).isEmpty(), "a coluna colada na casa ficou água");
        context.assertFalse(chunk.getFluidState(new BlockPos(x + 9, 62, z)).isEmpty(),
                "Regra 730: o lago a oito blocos da casa virou chão");
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void theShoreStepsFromSolidRoadIntoShallowWater(TestContext context) {
        ServerWorld world = context.getWorld();
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(90_004, 90_004), UpgradeData.NO_UPGRADE_DATA, world,
                world.getRegistryManager().get(RegistryKeys.BIOME), null);
        int x = chunk.getPos().getStartX();
        int z = chunk.getPos().getStartZ();
        int bed = 52;
        int water = 62;
        int width = 16;
        VillageBlend.Area road = new VillageBlend.Area(0, 0, 1, 0);
        VillageBlend.Area bounds = new VillageBlend.Area(0, 0, width - 1, 0);
        VillageShore shore = new VillageShore(List.of(road), width, 1, x, z, bounds);
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[width][1];
        int[][] natural = new int[width][1];
        for (int dx = 0; dx < width; dx++) {
            natural[dx][0] = water;
            kinds[dx][0] = VillageCore.waterKind(true, shore.drainsWater(dx, 0));
            chunk.setBlockState(new BlockPos(x + dx, bed, z), Blocks.STONE.getDefaultState(), false);
            for (int y = bed + 1; y <= water; y++) {
                chunk.setBlockState(new BlockPos(x + dx, y, z), Blocks.WATER.getDefaultState(), false);
            }
        }
        Heightmap.populateHeightmaps(chunk, EnumSet.of(Heightmap.Type.WORLD_SURFACE_WG, Heightmap.Type.OCEAN_FLOOR_WG));
        chunk.setStatus(ChunkStatus.CARVERS);
        VillageGround.Plan plan = new VillageGround.Plan(x, z, kinds, shore,
                VillageBlend.shape(natural, kinds, road, bounds), Map.of(), Map.of());

        int lastDry = 0;
        for (int dx = 0; dx < width; dx++) {
            VillageGround.shapeColumn(world, chunk, x + dx, z, plan, VillageSoil.GRASS);
            if (shore.drainsWater(dx, 0)) {
                lastDry = dx;
            }
        }

        context.assertTrue(chunk.getBlockState(new BlockPos(x, water, z)).isOf(Blocks.GRASS_BLOCK),
                "a rua ficou submersa");
        context.assertTrue(chunk.getBlockState(new BlockPos(x, bed + 1, z)).isOf(Blocks.DIRT),
                "a rua ficou sem base contínua até o leito");
        boolean sandy = VillageShore.isSandy(x + lastDry, z, shore.offset(lastDry, 0));
        context.assertTrue(chunk.getBlockState(new BlockPos(x + lastDry, water, z))
                .isOf(sandy ? Blocks.SAND : Blocks.GRASS_BLOCK), "Regra 694: a borda seca ficou com o chão errado");
        int previous = water;
        for (int dx = lastDry + 1; dx < width; dx++) {
            int floor = chunk.sampleHeightmap(Heightmap.Type.OCEAN_FLOOR_WG, dx, 0);
            if (dx == lastDry + 1) {
                context.assertTrue(floor > bed, "a margem caiu direto para o leito");
            }
            context.assertTrue(floor <= previous && previous - floor <= 3, "a margem formou um paredão");
            context.assertTrue(chunk.getBlockState(new BlockPos(x + dx, water, z)).isOf(Blocks.WATER),
                    "a água sumiu acima da margem submersa");
            context.assertTrue(chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE_WG, dx, 0) == water,
                    "o relevo submerso mudou o nível da água");
            previous = floor;
        }
        context.assertTrue(previous == bed, "o aterro passou da faixa da margem");
        context.complete();
    }

    /** Regra 694 (jogo da 0.4.312 na savana): a grama chega à água, com manchas de areia, e a rampa submersa é de terra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void theBankIsGrassWithPatchesOfSand(TestContext context) {
        ServerWorld world = context.getWorld();
        int sand = 0;
        int grass = 0;

        for (int away = 0; away < 4; away++) {
            ProtoChunk chunk = new ProtoChunk(new ChunkPos(90_010, 90_010 + away), UpgradeData.NO_UPGRADE_DATA, world,
                    world.getRegistryManager().get(RegistryKeys.BIOME), null);
            chunk.setStatus(ChunkStatus.CARVERS);
            int x = chunk.getPos().getStartX();
            int z = chunk.getPos().getStartZ();

            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    chunk.setBlockState(new BlockPos(x + dx, 56, z + dz), Blocks.STONE.getDefaultState(), false);
                    for (int y = 57; y <= 62; y++) {
                        chunk.setBlockState(new BlockPos(x + dx, y, z + dz), Blocks.WATER.getDefaultState(), false);
                    }
                    int offset = 4 - dx;
                    VillageSoil.GRASS.fillShore(chunk, x + dx, z + dz, 62, 64, offset);
                    int top = VillageShore.target(56, 62, 64, offset);
                    BlockState state = chunk.getBlockState(new BlockPos(x + dx, top, z + dz));

                    if (offset < -7) {
                        continue;
                    }
                    context.assertTrue(offset < 2 || state.isOf(Blocks.GRASS_BLOCK),
                            "Regra 694: areia longe da beira, a " + offset);
                    context.assertTrue(offset >= 0 || !state.isOf(Blocks.GRASS_BLOCK), "grama debaixo d'água");
                    if (offset == 0) {
                        sand += state.isOf(Blocks.SAND) ? 1 : 0;
                        grass += state.isOf(Blocks.GRASS_BLOCK) ? 1 : 0;
                    }
                }
            }
        }

        context.assertTrue(sand + grass == 64 && sand > 0 && grass > sand,
                "Regra 694: na beira devia haver mais grama que areia: " + grass + " de grama, " + sand + " de areia");
        context.complete();
    }

    /** Regra 292: na geração, a coluna com minério desce até o alvo como as outras, e não fica de torre. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void theGenerationCutsAColumnWithOre(TestContext context) {
        ServerWorld world = context.getWorld();
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(90_003, 90_003), UpgradeData.NO_UPGRADE_DATA, world,
                world.getRegistryManager().get(RegistryKeys.BIOME), null);
        int x = chunk.getPos().getStartX();
        int z = chunk.getPos().getStartZ();

        for (int y = 55; y < 70; y++) {
            chunk.setBlockState(new BlockPos(x, y, z), Blocks.DIRT.getDefaultState(), false);
        }

        chunk.setBlockState(new BlockPos(x, 66, z), Blocks.COPPER_ORE.getDefaultState(), false);
        chunk.setBlockState(new BlockPos(x, 70, z), Blocks.GRASS_BLOCK.getDefaultState(), false);
        Heightmap.populateHeightmaps(chunk, EnumSet.of(Heightmap.Type.WORLD_SURFACE_WG, Heightmap.Type.OCEAN_FLOOR_WG));
        chunk.setStatus(ChunkStatus.CARVERS);

        VillageGround.column(world, chunk, x, z, 70, 62, false);

        context.assertTrue(chunk.getBlockState(new BlockPos(x, 66, z)).isAir(),
                "a coluna com minério ficou de pé, como torre");
        context.assertTrue(chunk.getBlockState(new BlockPos(x, 62, z)).isOf(Blocks.GRASS_BLOCK),
                "a coluna com minério não desceu até o alvo");
        context.complete();
    }

    /** Regra 655: o arbusto seco e o cogumelo do chão cortado saem com ele no nascimento da vila, e não ficam no ar. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_ground_height", tickLimit = 5)
    public void thePlantOfTheCutGroundDoesNotFloat(TestContext context) {
        ServerWorld world = context.getWorld();
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(90_004, 90_004), UpgradeData.NO_UPGRADE_DATA, world,
                world.getRegistryManager().get(RegistryKeys.BIOME), null);
        int x = chunk.getPos().getStartX();
        int z = chunk.getPos().getStartZ();
        net.minecraft.block.Block[] plants = {Blocks.DEAD_BUSH, Blocks.SWEET_BERRY_BUSH, Blocks.RED_MUSHROOM};

        for (int dx = 0; dx < plants.length; dx++) {
            for (int y = 55; y < 70; y++) {
                chunk.setBlockState(new BlockPos(x + dx, y, z), Blocks.DIRT.getDefaultState(), false);
            }
            chunk.setBlockState(new BlockPos(x + dx, 70, z), Blocks.GRASS_BLOCK.getDefaultState(), false);
            chunk.setBlockState(new BlockPos(x + dx, 71, z), plants[dx].getDefaultState(), false);
        }
        Heightmap.populateHeightmaps(chunk, EnumSet.of(Heightmap.Type.WORLD_SURFACE_WG, Heightmap.Type.OCEAN_FLOOR_WG));
        chunk.setStatus(ChunkStatus.CARVERS);

        for (int dx = 0; dx < plants.length; dx++) {
            int top = VillageGround.topOf(chunk, x + dx, z, 80);

            context.assertTrue(top == 70, plants[dx] + " contou como chão, em " + top);
            VillageGround.column(world, chunk, x + dx, z, top, 66, false);
            context.assertTrue(chunk.getBlockState(new BlockPos(x + dx, 71, z)).isAir(), plants[dx] + " ficou no ar");
        }

        context.complete();
    }
}
