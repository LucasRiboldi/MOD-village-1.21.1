package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.fabric.integration.BlockProtection;
import com.villagecolony.fabric.integration.MineGate;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.TreeHarvester;
import com.villagecolony.gametest.ColonyFixture;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructurePiecesList;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.HashMap;
import java.util.List;

/**
 * Jogo da 0.4.248 na taiga: a caixa da praça e da rua protegia também a árvore e a terra do mundo dentro dela. O tronco
 * cortado pela metade ficava (Regra 502), e a terra alta na frente da porta prendia o fazendeiro em casa (Regra 505). O
 * arco da mina ficava com folhas (Regra 503), e o tronco inteiro sem copa nunca era derrubado (Regra 504).
 */
public class VillagePieceGroundGameTest implements FabricGameTest {

    private static final String SQUARE = "village/taiga/town_centers/taiga_meeting_point_2";

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_piece_ground", tickLimit = 5)
    public void aTreeInsideTheSquareIsNotTheVillage(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos square = context.getAbsolutePos(new BlockPos(1, 2, 1));
        BlockPos own = world.getServer().getStructureTemplateManager().getTemplateOrBlank(Identifier.ofVanilla(SQUARE))
                .getInfosForBlock(square, new StructurePlacementData(), Blocks.SPRUCE_LOG).getFirst().pos();
        BlockPos tree = own.up(20);

        inTheSquare(context, square, BlockBox.create(own.add(-1, -2, -1), own.add(1, 24, 1)), () -> {
            world.setBlockState(own, Blocks.SPRUCE_LOG.getDefaultState());
            world.setBlockState(tree, Blocks.SPRUCE_LOG.getDefaultState());

            try {
                context.assertTrue(BlockProtection.isVillageOriginal(world, own),
                        "a tora do molde da praça perdeu a proteção da vila");
                context.assertFalse(BlockProtection.isVillageOriginal(world, tree),
                        "Regra 502: a árvore do mundo dentro da caixa da praça conta como peça da vila");
            } finally {
                world.setBlockState(own, Blocks.AIR.getDefaultState());
                world.setBlockState(tree, Blocks.AIR.getDefaultState());
            }
        });
        context.complete();
    }

    /** A casa encostada na praça, com a terra e o caminho um bloco acima da soleira. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_piece_ground", tickLimit = 5)
    public void theDoorBesideTheSquareIsDugOut(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos door = context.getAbsolutePos(new BlockPos(3, 2, 3));
        // Quem põe a porta olha para dentro (norte); a saída é o sul.
        BlockPos near = door.south();
        BlockPos far = door.south(2);
        BlockBox square = BlockBox.create(near.add(-2, 0, 0), far.add(2, 2, 2));

        inTheSquare(context, near, square, () -> {
            for (BlockPos at : BlockPos.iterate(door.add(-1, -1, -1), far.add(1, -1, 0))) {
                world.setBlockState(at.toImmutable(), Blocks.DIRT.getDefaultState());
            }
            for (BlockPos wall : List.of(door.west(), door.east(), door.west().up(), door.east().up(), door.up(2))) {
                world.setBlockState(wall, Blocks.SPRUCE_PLANKS.getDefaultState());
            }
            world.setBlockState(door, Blocks.SPRUCE_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                    .with(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            world.setBlockState(door.up(), Blocks.SPRUCE_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                    .with(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            world.setBlockState(near, Blocks.DIRT_PATH.getDefaultState());
            world.setBlockState(far, Blocks.GRASS_BLOCK.getDefaultState());

            context.assertTrue(BlockProtection.isVillageOriginal(world, near), "a fixture não registrou a praça da vila");

            DoorClearing.clear(world, door.add(-1, -1, -1), door.add(1, 2, 0), DoorClearing.BUDGET);

            context.assertTrue(world.getBlockState(near).isAir() && world.getBlockState(far).isAir(),
                    "Regra 505: o chão acima da soleira continua tapando a porta: " + world.getBlockState(near) + " e "
                            + world.getBlockState(far));
        });
        context.complete();
    }

    /** Regra 509: o caminho da rua que nasceu com a vila também desce com o nivelamento; o caminho fora da linha fica. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_piece_ground", tickLimit = 5)
    public void theBumpOfTheGeneratedStreetIsLevelled(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos bump = context.getAbsolutePos(new BlockPos(3, 3, 3));

        inTheStreet(context, bump, BlockBox.create(bump.add(-2, -2, -2), bump.add(2, 2, 2)), () -> {
            world.setBlockState(bump.down(2), Blocks.DIRT.getDefaultState());
            world.setBlockState(bump.down(), Blocks.DIRT.getDefaultState());
            world.setBlockState(bump, Blocks.DIRT_PATH.getDefaultState());
            context.assertTrue(BlockProtection.isVillageOriginal(world, bump), "a fixture não registrou a rua da vila");

            context.assertFalse(GroundSmoothing.column(world, bump.getX(), bump.getZ(), bump.getY(), bump.getY() - 1,
                    "teste", false), "Regra 364: o caminho fora da linha do grafo desceu");
            context.assertTrue(GroundSmoothing.column(world, bump.getX(), bump.getZ(), bump.getY(), bump.getY() - 1,
                    "teste", true), "Regra 509: o nivelamento recusou a lomba da rua da vila: "
                    + GroundSmoothing.refusal(world, bump.getX(), bump.getZ(), bump.getY(), bump.getY() - 1));
            context.assertTrue(world.getBlockState(bump).isAir()
                    && world.getBlockState(bump.down()).isOf(Blocks.DIRT_PATH), "Regra 509: a lomba não virou rua plana");
        });
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_piece_ground", tickLimit = 5)
    public void theArchReplacesTheLeavesOfTheWorld(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos mouth = context.getAbsolutePos(new BlockPos(3, 20, 3));
        List<BlockPos> arch = MineGate.positions(mouth, Direction.SOUTH);
        BlockPos gap = mouth.up();

        try {
            for (BlockPos at : arch) {
                world.setBlockState(at, Blocks.SPRUCE_LEAVES.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
            }
            world.setBlockState(gap, Blocks.SPRUCE_LEAVES.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);

            com.villagecolony.fabric.integration.MineGateTestAccess.raise(world, mouth, Direction.SOUTH);

            for (BlockPos at : arch) {
                context.assertFalse(world.getBlockState(at).isIn(BlockTags.LEAVES),
                        "Regra 503: o arco da mina ficou com folha em " + at.toShortString());
            }
            context.assertFalse(world.getBlockState(gap).isIn(BlockTags.LEAVES), "Regra 503: o vão do arco ficou com folha");
        } finally {
            arch.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE));
            world.setBlockState(gap, Blocks.AIR.getDefaultState());
        }
        context.complete();
    }

    /** Três troncos de pé na terra: o sem copa cai; o do jogador e o que sustenta obra ficam. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "village_piece_bare_trunk", tickLimit = 5)
    public void theBareStandingTrunkIsALeftover(TestContext context) {
        ServerWorld world = context.getWorld();
        // Acima do teto de barreira da arena.
        BlockPos bare = context.getAbsolutePos(new BlockPos(1, 12, 1));
        BlockPos post = context.getAbsolutePos(new BlockPos(5, 12, 5));
        ColonyFixture fixture = ColonyFixture.colonyAtWorld(bare.add(2, 0, 2));
        Colony colony = fixture.colony();

        try {
            colony.restoreBounds(new VillageBounds(bare.getX() - 1, bare.getY() - 2, bare.getZ() - 1, bare.getX() + 6,
                    bare.getY() + 12, bare.getZ() + 6));

            for (BlockPos base : List.of(bare, post)) {
                world.setBlockState(base.down(), Blocks.DIRT.getDefaultState());
                for (int y = 0; y < 10; y++) {
                    world.setBlockState(base.up(y), Blocks.SPRUCE_LOG.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
            PlayerGround.placed(post, Blocks.AIR.getDefaultState(), Blocks.SPRUCE_LOG.getDefaultState());

            context.assertTrue(TreeHarvester.plan(world, bare).logs() == 10,
                    "Regra 504: o tronco de pé sem copa não é colhido");
            context.assertTrue(TreeHarvester.plan(world, post).isEmpty(), "o poste de toras do jogador virou sobra de árvore");
            context.assertTrue(LeftTrunks.find(world, colony).filter(at -> at.getX() == bare.getX()
                    && at.getZ() == bare.getZ()).isPresent(), "Regra 504: a busca de sobras não achou o tronco de pé");

            world.setBlockState(bare.up(9).north(), Blocks.OAK_PLANKS.getDefaultState());
            context.assertTrue(TreeHarvester.plan(world, bare).isEmpty(), "o pilar encostado numa obra virou sobra de árvore");
        } finally {
            PlayerGround.clearAll();
            fixture.cleanUp();
            world.setBlockState(bare.up(9).north(), Blocks.AIR.getDefaultState());
            for (BlockPos base : List.of(bare, post)) {
                for (int y = -1; y < 10; y++) {
                    world.setBlockState(base.up(y), Blocks.AIR.getDefaultState());
                }
            }
        }
        context.complete();
    }

    /** Registra a praça da taiga, com esta caixa, no chunk de {@code square} enquanto {@code body} roda. */
    private static void inTheSquare(TestContext context, BlockPos square, BlockBox box, Runnable body) {
        inThePiece(context, SQUARE, square, box, body);
    }

    private static void inTheStreet(TestContext context, BlockPos street, BlockBox box, Runnable body) {
        inThePiece(context, "village/taiga/streets/straight_01", street, box, body);
    }

    private static void inThePiece(TestContext context, String template, BlockPos square, BlockBox box, Runnable body) {
        ServerWorld world = context.getWorld();
        var village = world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_TAIGA);
        var element = StructurePoolElement.ofSingle("minecraft:" + template).apply(StructurePool.Projection.RIGID);
        var piece = new PoolStructurePiece(world.getStructureTemplateManager(), element, square, 1, BlockRotation.NONE, box,
                StructureLiquidSettings.APPLY_WATERLOGGING);
        var home = world.getChunk(square);
        var previousStarts = new HashMap<>(home.getStructureStarts());
        var chunks = new HashMap<net.minecraft.world.chunk.Chunk, HashMap<net.minecraft.world.gen.structure.Structure,
                it.unimi.dsi.fastutil.longs.LongSet>>();

        home.setStructureStart(village, new StructureStart(village, home.getPos(), 0, new StructurePiecesList(List.of(piece))));

        for (int x = box.getMinX() >> 4; x <= box.getMaxX() >> 4; x++) {
            for (int z = box.getMinZ() >> 4; z <= box.getMaxZ() >> 4; z++) {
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
            home.setStructureStarts(previousStarts);
            chunks.forEach((chunk, references) -> chunk.setStructureReferences(references));

            for (BlockPos at : BlockPos.iterate(0, 1, 0, 7, 7, 7)) {
                context.setBlockState(at.toImmutable(), Blocks.AIR);
            }
        }
    }
}
