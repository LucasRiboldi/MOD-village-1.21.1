package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

/**
 * A duna acima da rua é cortada até a rua — autor, 2026-10-20, depois do deserto jogado: 0 lotes
 * aprovados em 2,8 dias, com o relevo de +3 a +11 acima da rua. O corte vai até
 * {@link LotTerraform#MAX_CUT}; fora da arena, porque o teto de barreira dela fica a 8 do chão.
 */
public class DuneCutGameTest implements FabricGameTest {

    private static final int SIDE = 3;
    private static final int BORDER = 2;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "dune_cut")
    public void aDuneUpToTheCutIsAcceptedAndLevelledToTheStreet(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = footprint(context, 0, new int[][] {{LotTerraform.MAX_CUT, 4, 3}, {4, 3, 1}, {3, 1, 0}});

        try {
            Optional<Integer> floor = LotLevel.flatGroundAt(world, UUID.randomUUID(), origin.getX(), origin.getZ(),
                    origin.getY(), origin.getY(), new ColonyPos(SIDE, 3, SIDE));

            // O piso fica logo acima da base, e a base é a rua (o mesmo do aLotTwoAboveTheRoad... da fase 1).
            context.assertTrue(floor.isPresent() && floor.get() == origin.getY() + 1,
                    "a duna até o corte devia ser aceita com a base na rua (" + origin.getY() + "): " + floor
                            + ", chão das colunas " + groundOf(world, origin));

            LotTerraform.levelFootprint(world, origin.getX(), origin.getZ(), SIDE, SIDE, origin.getY());

            for (int dx = 0; dx < SIDE; dx++) {
                for (int dz = 0; dz < SIDE; dz++) {
                    context.assertTrue(world.getBlockState(origin.add(dx, 1, dz)).isAir()
                                    && world.getBlockState(origin.add(dx, 0, dz)).isOf(Blocks.SAND),
                            "a coluna (" + dx + ", " + dz + ") não ficou com a areia na rua");
                }
            }
        } finally {
            clear(context, origin);
        }

        context.complete();
    }

    /** A rampa em volta da casa sobe um bloco por coluna; a rua permanece (Regra 131). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "dune_cut")
    public void aCorridorIsCutAroundTheHouseButNotThroughTheStreet(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 4, 1)).add(1_000_000, 0, 2_800_000);
        int ring = LotTerraform.RING;
        world.getChunk(origin);

        for (int dx = -ring - 1; dx <= SIDE + ring; dx++) {
            for (int dz = -ring - 1; dz <= SIDE + ring; dz++) {
                for (int dy = -2; dy <= 4; dy++) {
                    world.setBlockState(origin.add(dx, dy, dz), (dy < -1 ? Blocks.STONE : Blocks.SAND).getDefaultState());
                }
            }
        }
        BlockPos street = origin.add(-1, 4, 1);
        world.setBlockState(street, Blocks.DIRT_PATH.getDefaultState());

        try {
            int cut = LotTerraform.cutRing(world, origin.getX(), origin.getZ(), SIDE, SIDE, origin.getY());

            context.assertTrue(cut > 0, "o corredor não cortou nada");
            context.assertTrue(world.getBlockState(origin.add(-1, 1, 0)).isAir()
                            && world.getBlockState(origin.add(-1, 0, 0)).isOf(Blocks.SAND)
                            && world.getBlockState(origin.add(-2, 2, 0)).isAir()
                            && world.getBlockState(origin.add(-2, 1, 0)).isOf(Blocks.SAND)
                            && world.getBlockState(origin.add(-ring, 4, 0)).isOf(Blocks.SAND),
                    "a rampa não sobe um bloco por coluna");
            context.assertTrue(world.getBlockState(origin.add(-ring - 1, 4, 0)).isOf(Blocks.SAND),
                    "o corte passou do corredor");
            context.assertTrue(world.getBlockState(origin.add(1, 4, 1)).isOf(Blocks.SAND),
                    "o corredor mexeu na pegada da casa");
            context.assertTrue(world.getBlockState(street).isOf(Blocks.DIRT_PATH), "controle: o corredor cortou a rua");
        } finally {
            for (BlockPos pos : BlockPos.iterate(origin.add(-ring - 1, -2, -ring - 1), origin.add(SIDE + ring, 5, SIDE + ring))) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState());
            }
        }

        context.complete();
    }

    /** Controle: um acima do corte continua recusado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "dune_cut")
    public void aDuneAboveTheCutIsRefused(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = footprint(context, 40, new int[][] {{LotTerraform.MAX_CUT + 1, 1, 0}, {1, 0, 0}, {0, 0, 0}});

        try {
            context.assertTrue(LotLevel.flatGroundAt(world, UUID.randomUUID(), origin.getX(), origin.getZ(),
                    origin.getY(), origin.getY(), new ColonyPos(SIDE, 3, SIDE)).isEmpty(),
                    "a duna acima do corte foi aceita");
        } finally {
            clear(context, origin);
        }

        context.complete();
    }

    /** Regra 407: a recusa vai para o diário com a busca, a coluna culpada, o bloco dela e o detalhe. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "dune_cut")
    public void theRefusedDuneIsJournalledWithItsColumnAndBlock(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = footprint(context, 50, new int[][] {{LotTerraform.MAX_CUT + 1, 1, 0}, {1, 0, 0}, {0, 0, 0}});
        UUID colony = UUID.randomUUID();

        try {
            LotJournal.searching(colony, LotJournal.Search.VILLAGE_RINGS, origin.getX() - 10, origin.getZ());
            LotLevel.flatGroundAt(world, colony, origin.getX(), origin.getZ(), origin.getY(), origin.getY(),
                    new ColonyPos(SIDE, 3, SIDE));

            java.util.List<LotJournal.Attempt> recent = LotJournal.recent(colony);
            context.assertTrue(!recent.isEmpty(), "Regra 407: a recusa não foi para o diário");
            LotJournal.Attempt attempt = recent.getLast();
            context.assertTrue("NO_GROUND".equals(attempt.outcome()), "desfecho " + attempt.outcome());
            context.assertTrue(attempt.search() == LotJournal.Search.VILLAGE_RINGS, "busca " + attempt.search());
            context.assertTrue(attempt.atX() == origin.getX() && attempt.atZ() == origin.getZ()
                    && attempt.atY() == origin.getY(),
                    "Regra 407: a coluna culpada não é a da duna: " + attempt);
            context.assertTrue("minecraft:sand".equals(attempt.block()), "bloco " + attempt.block());
            context.assertTrue(attempt.detail().equals("no ground near y=" + origin.getY()),
                    "detalhe " + attempt.detail());
        } finally {
            clear(context, origin);
        }

        context.complete();
    }

    /**
     * Pegada de areia com o topo da coluna (dx, dz) em {@code rua + heights[dx][dz]}, longe da arena, e areia na
     * altura da rua em volta, para o lote ter os lados acessíveis da Regra 459.
     */
    private static BlockPos footprint(TestContext context, int offset, int[][] heights) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 4, 1)).add(1_000_000, 0, 1_700_000 + offset);
        world.getChunk(origin);
        world.getChunk(origin.add(-BORDER, 0, -BORDER));
        world.getChunk(origin.add(SIDE + BORDER, 0, SIDE + BORDER));

        for (int dx = -BORDER; dx < SIDE + BORDER; dx++) {
            for (int dz = -BORDER; dz < SIDE + BORDER; dz++) {
                for (int dy = -3; dy <= LotTerraform.MAX_CUT + 3; dy++) {
                    world.setBlockState(origin.add(dx, dy, dz),
                            (dy < -1 ? Blocks.STONE : dy <= 0 ? Blocks.SAND : Blocks.AIR).getDefaultState());
                }
            }
        }

        for (int dx = 0; dx < SIDE; dx++) {
            for (int dz = 0; dz < SIDE; dz++) {
                for (int dy = -3; dy <= LotTerraform.MAX_CUT + 3; dy++) {
                    Block block = dy < -1 ? Blocks.STONE : dy <= heights[dx][dz] ? Blocks.SAND : Blocks.AIR;
                    world.setBlockState(origin.add(dx, dy, dz), block.getDefaultState());
                }
            }
        }

        return origin;
    }

    private static String groundOf(ServerWorld world, BlockPos origin) {
        StringBuilder out = new StringBuilder();
        for (int dx = 0; dx < SIDE; dx++) {
            for (int dz = 0; dz < SIDE; dz++) {
                out.append(LotGround.groundInColumn(world, origin.getX() + dx, origin.getZ() + dz, origin.getY(),
                        LotTerraform.MAX_CUT).map(pos -> pos.getY() - origin.getY()).orElse(99)).append(' ');
            }
        }
        return out.toString();
    }

    private static void clear(TestContext context, BlockPos origin) {
        for (BlockPos pos : BlockPos.iterate(origin.add(-BORDER, -3, -BORDER),
                origin.add(SIDE + BORDER - 1, LotTerraform.MAX_CUT + 3, SIDE + BORDER - 1))) {
            context.getWorld().setBlockState(pos, Blocks.AIR.getDefaultState());
        }
    }
}
