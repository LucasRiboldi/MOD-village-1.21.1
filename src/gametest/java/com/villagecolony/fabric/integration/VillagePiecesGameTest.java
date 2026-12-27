package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.VillageBlend;
import com.villagecolony.core.construction.model.VillageCore;
import com.villagecolony.core.construction.model.VillageSurface;
import com.villagecolony.core.construction.model.VillageTerraces;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePiecesList;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.List;

/**
 * Regra 296: as peças rígidas da vila descem ou sobem ao solo suavizado antes de serem postas — a caixa e a posição da
 * peça andam juntas, e o piso novo entra na conta do terreno como coluna fixa, sem pilar em volta.
 */
public class VillagePiecesGameTest implements FabricGameTest {

    private static final String HOUSE = "minecraft:village/plains/houses/plains_small_house_1";

    /** Numa encosta de 3 por bloco, duas casas que vieram altas demais descem ao chão da vila, sem pilar. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_pieces", tickLimit = 5)
    public void rigidPiecesSettleOnTheSmoothedGround(TestContext context) {
        StructureTemplateManager templates = context.getWorld().getStructureTemplateManager();
        int size = 48;
        PoolStructurePiece low = house(templates, new BlockPos(6, 150, 18));
        PoolStructurePiece high = house(templates, new BlockPos(30, 150, 18));
        StructureStart start = new StructureStart(
                context.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_PLAINS),
                new ChunkPos(0, 0), 0, new StructurePiecesList(List.<StructurePiece>of(low, high)));
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                natural[x][z] = 60 + 3 * x;
                kinds[x][z] = VillageSurface.Kind.FREE;
            }
        }

        VillageBlend.Area core = new VillageBlend.Area(2, 2, size - 3, size - 3);
        VillageBlend.Area reach = new VillageBlend.Area(0, 0, size - 1, size - 1);
        BlockPos lowBefore = low.getPos();

        VillagePieces.settle(start, natural, kinds, core, reach, 0, 0);

        int shift = low.getPos().getY() - lowBefore.getY();
        context.assertTrue(shift < 0, "a casa que veio alta demais não desceu");
        context.assertTrue(low.getBoundingBox().getMinY() - shift == 150,
                "a caixa da casa não andou junto com a posição: " + low.getBoundingBox());

        VillageBlend.Shape shape = VillageBlend.shape(natural, kinds, core, reach);

        for (PoolStructurePiece piece : List.of(low, high)) {
            BlockBox box = piece.getBoundingBox();
            int floor = box.getMinY() + piece.getGroundLevelDelta() - 1;

            context.assertTrue(kinds[box.getMinX()][box.getMinZ()] == VillageSurface.Kind.FIXED
                    && natural[box.getMinX()][box.getMinZ()] == floor, "o piso novo da casa não ficou fixo no terreno");

            for (int z = box.getMinZ(); z <= box.getMaxZ(); z++) {
                for (int x : new int[] {box.getMinX() - 1, box.getMaxX() + 1}) {
                    int around = shape.target(x, z, natural[x][z]);
                    context.assertTrue(Math.abs(around - floor) <= 1,
                            "a casa com piso " + floor + " ficou em pilar: ao lado, " + around);
                }
            }
        }

        context.complete();
    }

    /**
     * Regra 747: numa ladeira de 1 bloco a cada 4, as casas nascem em patamares de 4 em 4, e as da mesma faixa, na mesma altura. Sem
     * os patamares, cada casa ficava na altura do meio dela.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_pieces_terraces", tickLimit = 5)
    public void theHousesOfAHillAreBornOnTerraces(TestContext context) {
        StructureTemplateManager templates = context.getWorld().getStructureTemplateManager();
        int size = 96;
        List<StructurePiece> houses = new java.util.ArrayList<>();

        for (int x = 6; x < 84; x += 20) {
            houses.add(house(templates, new BlockPos(x, 80, 20)));
            houses.add(house(templates, new BlockPos(x, 80, 50)));
        }

        StructureStart start = new StructureStart(
                context.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_PLAINS),
                new ChunkPos(0, 0), 0, new StructurePiecesList(houses));
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

        for (int x = 0; x < size; x++) {
            java.util.Arrays.fill(natural[x], 80 + x / 4);
            java.util.Arrays.fill(kinds[x], VillageSurface.Kind.FREE);
        }

        VillageBlend.Area all = new VillageBlend.Area(0, 0, size - 1, size - 1);
        VillageCore core = VillageCore.of(all, size, size);
        java.util.Map<Long, Integer> aprons = new java.util.HashMap<>();

        VillagePieces.settle(start, natural, kinds, core, all, 0, 0, templates, context.getWorld().getRegistryManager(),
                new java.util.HashMap<>(), aprons, VillageTerraces.cut(natural, kinds, core, 63));

        java.util.Set<Integer> levels = new java.util.TreeSet<>(aprons.values());

        context.assertTrue(levels.size() > 1, "a ladeira de 23 blocos ficou com um patamar só: " + levels);
        context.assertTrue(levels.stream().map(level -> Math.floorMod(level, VillageTerraces.STEP)).distinct().count() == 1,
                "Regra 747: casa fora do patamar, nas alturas " + levels);

        for (int i = 0; i < houses.size(); i += 2) {
            context.assertTrue(houses.get(i).getBoundingBox().getMinY() == houses.get(i + 1).getBoundingBox().getMinY(),
                    "Regra 747: as duas casas da mesma faixa ficaram em alturas diferentes");
        }

        context.complete();
    }

    /**
     * Regra 305: a casa ganha pelo menos 2 colunas de patamar no piso em volta (até 8, Regra 730), e a entrada de cada porta
     * é a primeira coluna à frente dela sem bloco da estrutura, também no piso — mesmo dentro da caixa do molde.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_pieces_apron", tickLimit = 5)
    public void aHouseGetsAnApronAndAnEntryOnItsFloor(TestContext context) {
        StructureTemplateManager templates = context.getWorld().getStructureTemplateManager();
        int size = 40;
        PoolStructurePiece house = house(templates, new BlockPos(15, 80, 15));
        StructureStart start = new StructureStart(
                context.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_PLAINS),
                new ChunkPos(0, 0), 0, new StructurePiecesList(List.<StructurePiece>of(house)));
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                natural[x][z] = 60 + x;
                kinds[x][z] = VillageSurface.Kind.FREE;
            }
        }

        VillageBlend.Area all = new VillageBlend.Area(0, 0, size - 1, size - 1);
        java.util.Map<Long, Integer> doors = new java.util.HashMap<>();
        java.util.Map<Long, Integer> aprons = new java.util.HashMap<>();

        VillagePieces.settle(start, natural, kinds, com.villagecolony.core.construction.model.VillageCore.of(all, size,
                size), all, 0, 0, templates, context.getWorld().getRegistryManager(),
                doors, aprons, VillageTerraces.NONE);

        BlockBox box = house.getBoundingBox();
        int floor = box.getMinY() + house.getGroundLevelDelta() - 1;

        context.assertFalse(doors.isEmpty(), "Regra 305: a casa ficou sem coluna de entrada");
        doors.values().forEach(level -> context.assertTrue(level == floor || level == floor - 1,
                "Regra 313: a entrada não ficou no piso " + floor + " nem um abaixo, ficou em " + level));
        // O patamar acompanha a entrada mais baixa: um abaixo do piso quando a porta tem degrau (Regra 313).
        int apron = Math.max(floor - 1, doors.values().stream().mapToInt(Integer::intValue).min().orElse(floor));

        for (int x = box.getMinX() - 2; x <= box.getMaxX() + 2; x++) {
            for (int z = box.getMinZ() - 2; z <= box.getMaxZ() + 2; z++) {
                boolean ring = x < box.getMinX() || x > box.getMaxX() || z < box.getMinZ() || z > box.getMaxZ();

                if (ring) {
                    long column = com.villagecolony.core.construction.model.ColonyRoads.column(x, z);
                    context.assertTrue(kinds[x][z] == VillageSurface.Kind.FIXED
                                    && natural[x][z] == (doors.get(column) != null ? doors.get(column) : apron)
                                    && (aprons.get(column) != null || doors.get(column) != null),
                            "Regra 305: o patamar em " + x + "," + z + " não ficou em " + apron + ": " + natural[x][z]);
                }
            }
        }

        context.complete();
    }

    /** Regra 730: numa encosta suave, a casa nasce com oito blocos retos nos quatro lados, e dali o chão vai de 1 em 1. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_pieces_yard", tickLimit = 5)
    public void aHouseIsBornOnEightFlatBlocks(TestContext context) {
        StructureTemplateManager templates = context.getWorld().getStructureTemplateManager();
        var registries = context.getWorld().getRegistryManager();
        int size = 64;
        PoolStructurePiece house = house(templates, new BlockPos(28, 100, 28));
        StructureStart start = new StructureStart(registries.get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_PLAINS),
                new ChunkPos(0, 0), 0, new StructurePiecesList(List.<StructurePiece>of(house)));
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

        for (int x = 0; x < size; x++) {
            java.util.Arrays.fill(natural[x], 80 + x / 3);
            java.util.Arrays.fill(kinds[x], VillageSurface.Kind.FREE);
        }

        VillageBlend.Area all = new VillageBlend.Area(0, 0, size - 1, size - 1);
        java.util.Map<Long, Integer> doors = new java.util.HashMap<>();
        java.util.Map<Long, Integer> aprons = new java.util.HashMap<>();
        var core = VillagePieces.coreOf(start, natural, kinds, 0, 0, templates, registries);

        VillagePieces.settle(start, natural, kinds, core, all, 0, 0, templates, registries, doors, aprons,
                VillageTerraces.NONE);

        VillageBlend.Shape shape = VillageBlend.shape(natural, kinds, core, all);
        BlockBox box = house.getBoundingBox();
        int middle = (box.getMinZ() + box.getMaxZ()) / 2;
        int level = shape.target(box.getMinX() - 1, middle, 0);

        for (int away = 1; away <= 10; away++) {
            for (int x : new int[] {box.getMinX() - away, box.getMaxX() + away}) {
                int height = shape.target(x, middle, natural[x][middle]);

                context.assertTrue(away > 8 ? Math.abs(height - level) <= away - 8 : height == level,
                        "Regra 730: a " + away + " blocos da casa, o chão nasce em " + height + " e não em " + level);
            }
        }

        context.complete();
    }

    /** Regra 766: o chão entre duas casas já nasce reto, sem o calombo do meio. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_pieces_gap", tickLimit = 5)
    public void theGroundBetweenTwoHousesIsBornFlat(TestContext context) {
        StructureTemplateManager templates = context.getWorld().getStructureTemplateManager();
        var registries = context.getWorld().getRegistryManager();
        int size = 80;
        PoolStructurePiece west = house(templates, new BlockPos(16, 100, 30));
        PoolStructurePiece east = house(templates, new BlockPos(56, 100, 30));
        StructureStart start = new StructureStart(registries.get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_PLAINS),
                new ChunkPos(0, 0), 0, new StructurePiecesList(List.<StructurePiece>of(west, east)));
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];
        int from = west.getBoundingBox().getMaxX() + 1;
        int to = east.getBoundingBox().getMinX() - 1;
        int hump = (from + to) / 2;

        for (int x = 0; x < size; x++) {
            java.util.Arrays.fill(natural[x], 80 + Math.max(0, 5 - Math.abs(x - hump)));
            java.util.Arrays.fill(kinds[x], VillageSurface.Kind.FREE);
        }

        VillageBlend.Area all = new VillageBlend.Area(0, 0, size - 1, size - 1);
        var core = VillagePieces.coreOf(start, natural, kinds, 0, 0, templates, registries);

        VillagePieces.settle(start, natural, kinds, core, all, 0, 0, templates, registries, new java.util.HashMap<>(),
                new java.util.HashMap<>(), VillageTerraces.NONE);

        VillageBlend.Shape shape = VillageBlend.shape(natural, kinds, core, all);
        int middle = (west.getBoundingBox().getMinZ() + west.getBoundingBox().getMaxZ()) / 2;
        int level = shape.target(from, middle, 0);

        for (int x = from; x <= to; x++) {
            int height = shape.target(x, middle, natural[x][middle]);

            context.assertTrue(height == level, "Regra 766: entre as casas o chão nasce em " + height + " e não em " + level);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_shore", tickLimit = 5)
    public void theCoastRoundsTheVillageWithoutFloodingItsRoad(TestContext context) {
        var world = context.getWorld();
        var templates = world.getStructureTemplateManager();
        ChunkPos origin = new ChunkPos(49_000, -49_000);
        BlockPos position = new BlockPos(origin.getStartX(), 63, origin.getStartZ());
        PoolStructurePiece house = house(templates, position);
        BlockBox houseBox = house.getBoundingBox();
        BlockPos roadPosition = new BlockPos(houseBox.getMinX(), 63, houseBox.getMaxZ() + 1);
        var roadElement = StructurePoolElement.ofSingle("minecraft:village/plains/streets/straight_01")
                .apply(StructurePool.Projection.TERRAIN_MATCHING);
        BlockBox roadBox = roadElement.getBoundingBox(templates, roadPosition, BlockRotation.NONE);
        var road = new PoolStructurePiece(templates, roadElement, roadPosition, 1, BlockRotation.NONE, roadBox,
                StructureLiquidSettings.APPLY_WATERLOGGING);
        var start = new StructureStart(world.getRegistryManager().get(RegistryKeys.STRUCTURE)
                .get(StructureKeys.VILLAGE_PLAINS), origin, 0, new StructurePiecesList(List.of(house, road)));
        VillageGround.Plan plan = VillageGround.planOf(world, start, world.getChunkManager().getChunkGenerator());

        context.assertTrue(plan.drainsWater(houseBox.getMinX(), houseBox.getMinZ()),
                "a fundacao da casa precisa de solo");
        context.assertTrue(plan.drainsWater(roadBox.getMaxX(), roadBox.getMaxZ()),
                "a peca de rua precisa de solo ate a ponta");
        context.assertTrue(plan.drainsWater(houseBox.getMinX(), houseBox.getMinZ() - 3),
                "faltou praia ao lado da casa");
        context.assertFalse(plan.drainsWater(houseBox.getMinX() - 4, houseBox.getMinZ() - 4),
                "o canto quadrado da casa ainda vira terra acima da agua");
        context.complete();
    }

    /**
     * Regra 538: a casa que nasce da rua, dentro da caixa da praça, desce ao chão da praça. O encaixe com a rua é o que a
     * separa do aldeão do molde, que segue a casa dele.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_pieces", tickLimit = 5)
    public void aHouseFromTheStreetStandsOnTheSquare(TestContext context) {
        StructureTemplateManager templates = context.getWorld().getStructureTemplateManager();
        PoolStructurePiece square = piece(templates, "minecraft:village/taiga/town_centers/taiga_meeting_point_1",
                new BlockPos(10, 70, 10), BlockRotation.NONE);
        PoolStructurePiece house = piece(templates, "minecraft:village/taiga/houses/taiga_small_house_5",
                new BlockPos(13, 73, 14), BlockRotation.NONE);
        square.addJunction(new net.minecraft.structure.JigsawJunction(13, 71, 14, 0, StructurePool.Projection.TERRAIN_MATCHING));
        house.addJunction(new net.minecraft.structure.JigsawJunction(13, 73, 14, 0, StructurePool.Projection.TERRAIN_MATCHING));
        StructureStart start = new StructureStart(
                context.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_TAIGA),
                new ChunkPos(0, 0), 0, new StructurePiecesList(List.<StructurePiece>of(square, house)));
        int size = 48;
        int[][] natural = new int[size][size];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[size][size];

        for (int x = 0; x < size; x++) {
            java.util.Arrays.fill(natural[x], 64);
            java.util.Arrays.fill(kinds[x], VillageSurface.Kind.FREE);
        }

        VillagePieces.settle(start, natural, kinds, new VillageBlend.Area(2, 2, size - 3, size - 3),
                new VillageBlend.Area(0, 0, size - 1, size - 1), 0, 0);

        context.assertTrue(square.getBoundingBox().getMinY() + square.getGroundLevelDelta() - 1 == 64,
                "a praça não desceu ao chão: " + square.getBoundingBox());
        context.assertTrue(house.getBoundingBox().getMinY() + house.getGroundLevelDelta() - 1 == 64,
                "a casa ficou no ar sobre a praça: " + house.getBoundingBox());
        context.complete();
    }

    /** Regras 540 e 541: posta no mundo, a casa do pescador fica sem água e os canteiros do pedreiro não prendem. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_pieces_repairs", tickLimit = 20)
    public void thePiecesAreBornDryAndWithoutTrapdoorTraps(TestContext context) {
        net.minecraft.server.world.ServerWorld world = context.getWorld();
        StructureTemplateManager templates = world.getStructureTemplateManager();

        for (BlockRotation rotation : List.of(BlockRotation.NONE, BlockRotation.CLOCKWISE_90)) {
            BlockPos at = context.getAbsolutePos(new BlockPos(0, 120, 0));
            PoolStructurePiece fisher = piece(templates, "minecraft:village/taiga/houses/taiga_fisher_cottage_1", at, rotation);
            PoolStructurePiece mason = piece(templates, "minecraft:village/taiga/houses/taiga_masons_house_1",
                    at.add(0, 30, 0), rotation);
            // O pepino-do-mar do molde guarda água dentro dele (Regra 541).
            PoolStructurePiece pickle = piece(templates, "minecraft:village/desert/houses/desert_small_house_8",
                    at.add(0, 50, 0), rotation);
            StructureStart start = new StructureStart(
                    world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_TAIGA),
                    new ChunkPos(at), 0, new StructurePiecesList(List.<StructurePiece>of(fisher, mason, pickle)));
            PieceRepairs repairs = PieceRepairs.of(start, templates, world.getRegistryManager());
            List<BlockPos> touched = new java.util.ArrayList<>();

            for (PoolStructurePiece piece : List.of(fisher, mason, pickle)) {
                BlockBox box = piece.getBoundingBox();
                piece.generate(world, world.getStructureAccessor(), world.getChunkManager().getChunkGenerator(),
                        world.getRandom(), box, new ChunkPos(at), piece.getPos());
                BlockPos.stream(box).forEach(pos -> touched.add(pos.toImmutable()));
            }

            long before = touched.stream().filter(pos -> !world.getFluidState(pos).isEmpty()).count();
            touched.stream().map(ChunkPos::new).distinct().forEach(pos -> repairs.apply(world.getChunk(pos.x, pos.z)));
            long water = touched.stream().filter(pos -> !world.getFluidState(pos).isEmpty()).count();
            long pickles = touched.stream().filter(pos -> world.getBlockState(pos).isOf(net.minecraft.block.Blocks.SEA_PICKLE)).count();
            List<BlockPos> traps = touched.stream().filter(pos -> world.getBlockState(pos).isAir()
                    && net.minecraft.util.math.Direction.Type.HORIZONTAL.stream().allMatch(side ->
                    ColonyPathing.uprightTrapdoor(world, pos.getX() + side.getOffsetX(), pos.getY(),
                            pos.getZ() + side.getOffsetZ()) == net.minecraft.entity.ai.pathing.PathNodeType.BLOCKED)).toList();
            touched.forEach(pos -> world.setBlockState(pos, net.minecraft.block.Blocks.AIR.getDefaultState(),
                    net.minecraft.block.Block.NOTIFY_LISTENERS | net.minecraft.block.Block.FORCE_STATE));

            context.assertTrue(before > 0, "a casa do pescador nasceu sem água: o teste não mede nada");
            context.assertTrue(water == 0, "Regra 541: sobraram " + water + " blocos de água, giro " + rotation);
            context.assertTrue(pickles == 0, "Regra 541: o pepino-do-mar ficou na casa, giro " + rotation);
            context.assertTrue(traps.isEmpty(), "Regra 540: canteiro que prende em " + traps + ", giro " + rotation);
        }

        context.complete();
    }

    private static PoolStructurePiece piece(StructureTemplateManager templates, String id, BlockPos pos, BlockRotation rotation) {
        StructurePoolElement element = StructurePoolElement.ofLegacySingle(id).apply(StructurePool.Projection.RIGID);

        return new PoolStructurePiece(templates, element, pos, 1, rotation, element.getBoundingBox(templates, pos, rotation),
                StructureLiquidSettings.APPLY_WATERLOGGING);
    }

    private static PoolStructurePiece house(StructureTemplateManager templates, BlockPos pos) {
        StructurePoolElement element = StructurePoolElement.ofSingle(HOUSE).apply(StructurePool.Projection.RIGID);
        BlockBox box = element.getBoundingBox(templates, pos, BlockRotation.NONE);

        return new PoolStructurePiece(templates, element, pos, 1, BlockRotation.NONE, box,
                StructureLiquidSettings.APPLY_WATERLOGGING);
    }
}
