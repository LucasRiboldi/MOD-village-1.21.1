package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.ColonyRoads;
import com.villagecolony.core.construction.model.VillageBlend;
import com.villagecolony.core.construction.model.VillageCore;
import com.villagecolony.core.construction.model.VillageSurface;
import com.villagecolony.core.construction.model.VillageTerraces;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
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
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Regra 731: a casa que traz a própria escada nasce com o chão no pé dela. O teste percorre todas as casas de vila do jogo:
 * assenta cada uma sozinha num chão plano, como na criação do mundo, e anda do chão de fora até uma porta.
 */
public class OwnStairsGameTest implements FabricGameTest {

    private static final int SIZE = 48;

    /** Quanto acima do chão plano a casa vem antes de ser assentada. */
    private static final int STREET = 100;

    /** Quanto o aldeão sobe de uma vez ({@code LandPathNodeMaker}). */
    private static final double STEP = 1.125;

    /** A casa, o nível do chão em volta dela e a frente das portas, depois de assentada. */
    private record Born(PoolStructurePiece piece, int level, Map<Long, Integer> doors, int[][] ground) {
    }

    /** As casas com porta das cinco vilas do jogo, sem as da vila zumbi. */
    static List<String> houses(ServerWorld world) {
        List<String> houses = new ArrayList<>();

        world.getServer().getResourceManager().findResources("structure/village",
                id -> id.getNamespace().equals("minecraft") && id.getPath().contains("/houses/")
                        && id.getPath().endsWith(".nbt") && !id.getPath().contains("zombie")).keySet().forEach(id ->
                houses.add("minecraft:" + id.getPath().substring("structure/".length(), id.getPath().length() - 4)));
        houses.sort(null);

        return houses;
    }

    static Born born(ServerWorld world, String house, BlockPos corner, BlockRotation rotation) {
        StructureTemplateManager templates = world.getStructureTemplateManager();
        StructurePoolElement element = StructurePoolElement.ofLegacySingle(house).apply(StructurePool.Projection.RIGID);
        BlockPos pos = new BlockPos(corner.getX() + 24, STREET + 7, corner.getZ() + 24);
        PoolStructurePiece piece = new PoolStructurePiece(templates, element, pos, 1, rotation,
                element.getBoundingBox(templates, pos, rotation), StructureLiquidSettings.APPLY_WATERLOGGING);
        StructureStart start = new StructureStart(world.getRegistryManager().get(RegistryKeys.STRUCTURE)
                .get(StructureKeys.VILLAGE_PLAINS), new ChunkPos(pos), 0, new StructurePiecesList(List.<StructurePiece>of(piece)));
        int[][] natural = new int[SIZE][SIZE];
        VillageSurface.Kind[][] kinds = new VillageSurface.Kind[SIZE][SIZE];

        for (int x = 0; x < SIZE; x++) {
            java.util.Arrays.fill(natural[x], STREET);
            java.util.Arrays.fill(kinds[x], VillageSurface.Kind.FREE);
        }

        VillageBlend.Area all = new VillageBlend.Area(0, 0, SIZE - 1, SIZE - 1);
        Map<Long, Integer> doors = new HashMap<>();

        VillagePieces.settle(start, natural, kinds, VillageCore.of(all, SIZE, SIZE), all, corner.getX(), corner.getZ(), templates,
                world.getRegistryManager(), doors, new HashMap<>(), VillageTerraces.NONE);

        BlockBox box = piece.getBoundingBox();

        return new Born(piece, natural[box.getMinX() - 1 - corner.getX()][box.getMinZ() - 1 - corner.getZ()], doors, natural);
    }

    /** O chão em volta da casa que tem escada fica no pé dela, e a casa assenta por ele. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "own_stairs", tickLimit = 20)
    public void theGroundOfAHouseWithItsOwnStairsIsAtTheirFoot(TestContext context) {
        ServerWorld world = context.getWorld();
        StringBuilder wrong = new StringBuilder();

        // A altura do pé da escada acima da base da planta, medida no molde do jogo.
        Map.of("savanna/houses/savanna_cartographer_1", 0, "savanna/houses/savanna_library_1", 0,
                "savanna/houses/savanna_butchers_shop_2", 0, "savanna/houses/savanna_fisher_cottage_1", 1,
                "desert/houses/desert_cartographer_house_1", 0, "snowy/houses/snowy_masons_house_1", 0,
                "taiga/houses/taiga_medium_house_1", 2).forEach((house, foot) -> {
                    for (BlockRotation rotation : BlockRotation.values()) {
                        Born born = born(world, "minecraft:village/" + house, new BlockPos(0, 0, 0), rotation);
                        int base = born.piece().getBoundingBox().getMinY();

                        if (born.level() != base + foot || born.level() != STREET
                                || !born.doors().values().stream().allMatch(level -> level == base + foot)) {
                            wrong.append(house).append(' ').append(rotation).append(": base ").append(base).append(", chão em volta ")
                                    .append(born.level()).append(", entradas ").append(born.doors().values()).append("; ");
                        }
                    }
                });

        context.assertTrue(wrong.length() == 0, "Regra 731: " + wrong);
        context.complete();
    }

    /** O encaixe com a rua de toda casa do jogo fica um acima do chão: é a altura em que ela nasce. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "own_stairs", tickLimit = 20)
    public void everyVillageHouseIsBornAtTheStreet(TestContext context) {
        ServerWorld world = context.getWorld();
        StringBuilder wrong = new StringBuilder();
        int read = 0;

        for (String house : houses(world)) {
            int connector = connectorOf(world, house);
            Born born = born(world, house, new BlockPos(0, 0, 0), BlockRotation.NONE);

            if (connector < 0 || born.doors().isEmpty()) {
                continue;
            }

            read++;
            int level = born.level() - born.piece().getBoundingBox().getMinY();

            // Com o encaixe na camada 0 o piso da casa fica no chão ou um acima dele, com degrau na porta (Regra 313).
            if (born.level() != STREET || level != Math.max(0, connector - 1) && !(connector == 0 && level == -1)) {
                wrong.append(house.substring(house.lastIndexOf('/') + 1)).append(" (encaixe ").append(connector).append(", chão ")
                        .append(level).append(" a ").append(born.level() - STREET).append(" da rua); ");
            }
        }

        context.assertTrue(read > 60, "só " + read + " casas lidas: o teste não mede nada");
        context.assertTrue(wrong.length() == 0, "Regra 731: casas fora da altura da rua: " + wrong);
        context.complete();
    }

    /** A camada do encaixe {@code building_entrance} da planta, ou -1. */
    private static int connectorOf(ServerWorld world, String house) {
        return world.getStructureTemplateManager().getTemplateOrBlank(net.minecraft.util.Identifier.of(house))
                .getInfosForBlock(BlockPos.ORIGIN, new net.minecraft.structure.StructurePlacementData(), Blocks.JIGSAW).stream()
                .filter(info -> info.nbt() != null && info.nbt().getString("name").equals("minecraft:building_entrance"))
                .mapToInt(info -> info.pos().getY()).min().orElse(-1);
    }

    /** De qualquer casa com porta se chega a pé, do chão de fora até a porta, sem subir mais de um bloco. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "own_stairs", tickLimit = 200)
    public void everyVillageHouseIsReachedOnFoot(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(BlockPos.ORIGIN).add(2_700_000, 0, 2_700_000);
        StringBuilder wrong = new StringBuilder();
        int read = 0;

        for (String house : houses(world)) {
            Born born = born(world, house, corner, BlockRotation.NONE);

            if (born.doors().isEmpty()) {
                continue;
            }

            read++;
            build(world, corner, born);

            if (!reachesADoor(world, born)) {
                wrong.append(house.substring(house.lastIndexOf('/') + 1)).append(" (chão ").append(born.level() - born.piece()
                        .getBoundingBox().getMinY()).append(", portas ").append(born.doors().values()).append("); ");
            }

            clear(world, born);
        }

        context.assertTrue(read > 60, "só " + read + " casas com porta lidas: o teste não mede nada");
        context.assertTrue(wrong.length() == 0, "Regra 731: não se chega a pé à porta de " + wrong);
        context.complete();
    }

    private static void build(ServerWorld world, BlockPos corner, Born born) {
        BlockBox box = born.piece().getBoundingBox();

        for (int x = box.getMinX() - 3; x <= box.getMaxX() + 3; x++) {
            for (int z = box.getMinZ() - 3; z <= box.getMaxZ() + 3; z++) {
                int top = born.ground()[x - corner.getX()][z - corner.getZ()];

                world.getChunk(x >> 4, z >> 4);
                for (int y = box.getMinY() - 3; y <= top; y++) {
                    set(world, new BlockPos(x, y, z), Blocks.DIRT.getDefaultState());
                }
            }
        }

        born.piece().generate(world, world.getStructureAccessor(), world.getChunkManager().getChunkGenerator(), world.getRandom(),
                box, new ChunkPos(born.piece().getPos()), born.piece().getPos());
    }

    private static void clear(ServerWorld world, Born born) {
        BlockBox box = born.piece().getBoundingBox();

        for (BlockPos at : BlockPos.iterate(box.getMinX() - 3, box.getMinY() - 3, box.getMinZ() - 3, box.getMaxX() + 3,
                box.getMaxY() + 3, box.getMaxZ() + 3)) {
            set(world, at.toImmutable(), Blocks.AIR.getDefaultState());
        }

        world.getEntitiesByClass(net.minecraft.entity.Entity.class, net.minecraft.util.math.Box.from(box).expand(6),
                entity -> !(entity instanceof net.minecraft.entity.player.PlayerEntity)).forEach(net.minecraft.entity.Entity::discard);
    }

    private static void set(ServerWorld world, BlockPos at, BlockState state) {
        world.setBlockState(at, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    /** Anda do canto de fora da casa, coluna a coluna, subindo no máximo um bloco de cada vez, até o vão de uma porta. */
    private static boolean reachesADoor(ServerWorld world, Born born) {
        BlockBox box = born.piece().getBoundingBox();
        record Step(int x, int z, double feet) {
        }

        ArrayDeque<Step> open = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        open.add(new Step(box.getMinX() - 2, box.getMinZ() - 2, born.level() + 1));

        while (!open.isEmpty()) {
            Step at = open.poll();
            BlockState here = world.getBlockState(BlockPos.ofFloored(at.x(), at.feet() + 0.01, at.z()));

            if (here.getBlock() instanceof DoorBlock && here.isIn(BlockTags.WOODEN_DOORS)
                    && here.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                return true;
            }

            for (Direction side : Direction.Type.HORIZONTAL) {
                int x = at.x() + side.getOffsetX();
                int z = at.z() + side.getOffsetZ();

                if (x < box.getMinX() - 3 || x > box.getMaxX() + 3 || z < box.getMinZ() - 3 || z > box.getMaxZ() + 3) {
                    continue;
                }

                for (double feet : floors(world, x, z, at.feet())) {
                    if (seen.add(BlockPos.asLong(x, (int) Math.round(feet * 4), z))) {
                        open.add(new Step(x, z, feet));
                    }
                }
            }
        }

        return false;
    }

    /** As alturas em que se fica de pé nesta coluna, vindo de {@code feet}: até um bloco acima e três abaixo, com espaço. */
    private static List<Double> floors(ServerWorld world, int x, int z, double feet) {
        List<Double> floors = new ArrayList<>();

        for (int y = (int) Math.floor(feet) + 1; y >= (int) Math.floor(feet) - 3; y--) {
            VoxelShape shape = shape(world, new BlockPos(x, y, z));

            if (!shape.isEmpty()) {
                double top = y + shape.getMax(Direction.Axis.Y);

                if (top - feet <= STEP && isFree(world, x, z, top) && isFree(world, x, z, Math.max(top, feet))) {
                    floors.add(top);
                }

                if (top <= feet) {
                    break;
                }
            }
        }

        return floors;
    }

    /** Se um aldeão cabe em pé aqui. */
    private static boolean isFree(ServerWorld world, int x, int z, double feet) {
        for (int y = (int) Math.floor(feet); y < feet + 1.9; y++) {
            VoxelShape shape = shape(world, new BlockPos(x, y, z));

            if (!shape.isEmpty() && y + shape.getMax(Direction.Axis.Y) > feet && y + shape.getMin(Direction.Axis.Y) < feet + 1.9) {
                return false;
            }
        }

        return true;
    }

    /** O corpo do bloco para quem anda; a porta e o portão abrem. */
    private static VoxelShape shape(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return state.isIn(BlockTags.WOODEN_DOORS) || state.isIn(BlockTags.FENCE_GATES)
                ? net.minecraft.util.shape.VoxelShapes.empty() : state.getCollisionShape(world, at);
    }
}
