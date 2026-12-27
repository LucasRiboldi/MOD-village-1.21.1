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
 * A terraplanagem do lote, fase 1 — autor, 2026-10-20: cada coluna a até dois da rua é aceita, e
 * aplainada até a base na rua; a casa pronta segue a Regra 19.
 */
public class LotTerraformGameTest implements FabricGameTest {

    private static final int SIDE = 3;

    /** Pegada de 3 × 3 com o chão da coluna (dx, dz) em {@code roadY + heights[dx][dz]}, sobre pedra. */
    private static BlockPos footprint(TestContext context, int[][] heights, Block ground) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(2, 4, 2));

        for (int dx = 0; dx < SIDE; dx++) {
            for (int dz = 0; dz < SIDE; dz++) {
                BlockPos column = origin.add(dx, 0, dz);

                for (int dy = -3; dy <= 3; dy++) {
                    int top = heights[dx][dz];
                    Block block = dy < top ? Blocks.STONE : dy == top ? ground : Blocks.AIR;
                    world.setBlockState(column.up(dy), block.getDefaultState());
                }
            }
        }

        return origin;
    }

    private static void clear(TestContext context, BlockPos origin) {
        for (BlockPos pos : BlockPos.iterate(origin.add(0, -3, 0), origin.add(SIDE - 1, 3, SIDE - 1))) {
            context.getWorld().setBlockState(pos, Blocks.AIR.getDefaultState());
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_terraform")
    public void aCutLotMeetsTheHillsideInOneBlockSteps(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(8, 4, 8));
        for (int distance = 1; distance <= 6; distance++) {
            BlockPos column = origin.add(-distance, 0, 0);
            for (int dy = -3; dy <= 5; dy++) {
                world.setBlockState(column.up(dy),
                        (dy < 5 ? Blocks.DIRT : Blocks.GRASS_BLOCK).getDefaultState());
            }
            for (int dy = 6; dy <= 7; dy++) {
                world.setBlockState(column.up(dy), Blocks.AIR.getDefaultState());
            }
        }
        try {
            LotTerraform.cutRing(world, origin.getX(), origin.getZ(), SIDE, SIDE, origin.getY());
            for (int distance = 1; distance <= 6; distance++) {
                BlockPos at = origin.add(-distance, distance - 1, 0);
                context.assertTrue(world.getBlockState(at).isOf(Blocks.GRASS_BLOCK),
                        "a borda a " + distance + " blocos não termina no degrau " + (distance - 1));
                context.assertTrue(world.getBlockState(at.down()).isSideSolidFullSquare(world, at.down(),
                        net.minecraft.util.math.Direction.UP), "grama sem apoio na borda " + distance);
                context.assertTrue(world.getBlockState(at.up()).isAir(), "encosta não foi cortada na borda " + distance);
            }
        } finally {
            for (int distance = 1; distance <= 6; distance++) {
                BlockPos column = origin.add(-distance, 0, 0);
                for (int dy = -3; dy <= 7; dy++) {
                    world.setBlockState(column.up(dy), Blocks.AIR.getDefaultState());
                }
            }
        }
        context.complete();
    }

    /**
     * Regra 615 (autor 2026-12-24, jogo da 0.4.298: "remover toda a árvore ao ser atingida pela construção"): o corte da
     * encosta debaixo de uma árvore leva a árvore inteira, tronco e copa, mesmo a parte fora do corte.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_terraform_tree")
    public void theTreeOnTheCutHillsideLeavesWhole(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(BlockPos.ORIGIN).add(2_470_000, 20, 2_600_000);
        BlockPos trunk = origin.add(-2, 6, 1);
        int reach = 16;

        for (int cx = (origin.getX() - reach) >> 4; cx <= (origin.getX() + reach) >> 4; cx++) {
            for (int cz = (origin.getZ() - reach) >> 4; cz <= (origin.getZ() + reach) >> 4; cz++) {
                world.setChunkForced(cx, cz, true);
            }
        }

        try {
            for (int dx = -9; dx < 0; dx++) {
                for (int dz = -9; dz <= SIDE + 9; dz++) {
                    for (int dy = -3; dy <= 5; dy++) {
                        world.setBlockState(origin.add(dx, dy, dz), (dy < 5 ? Blocks.DIRT : Blocks.GRASS_BLOCK).getDefaultState());
                    }
                }
            }
            for (int y = 0; y < 5; y++) {
                world.setBlockState(trunk.up(y), Blocks.SPRUCE_LOG.getDefaultState());
            }
            java.util.List<BlockPos> crown = java.util.List.of(trunk.up(5), trunk.up(4).north(), trunk.up(4).west(),
                    trunk.up(4).north().west());

            crown.forEach(leaf -> world.setBlockState(leaf, Blocks.SPRUCE_LEAVES.getDefaultState()));

            LotTerraform.cutRing(world, origin.getX(), origin.getZ(), SIDE, SIDE, origin.getY());

            context.assertTrue(world.getBlockState(trunk.down()).isAir(), "o chão da árvore não foi cortado: o teste não mede nada");
            for (int y = 0; y < 5; y++) {
                context.assertTrue(world.getBlockState(trunk.up(y)).isAir(), "Regra 615: o tronco ficou no ar, a " + y
                        + " blocos da base antiga");
            }
            for (BlockPos leaf : crown) {
                context.assertTrue(world.getBlockState(leaf).isAir(), "Regra 615: sobrou copa em " + leaf.subtract(origin));
            }
        } finally {
            for (BlockPos at : BlockPos.iterate(origin.add(-9, -3, -9), origin.add(0, 13, SIDE + 9))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 2);
            }
            for (int cx = (origin.getX() - reach) >> 4; cx <= (origin.getX() + reach) >> 4; cx++) {
                for (int cz = (origin.getZ() - reach) >> 4; cz <= (origin.getZ() + reach) >> 4; cz++) {
                    world.setChunkForced(cx, cz, false);
                }
            }
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_terraform")
    public void aLotTwoAboveTheRoadIsAcceptedWithTheBaseOnTheStreet(TestContext context) {
        BlockPos origin = footprint(context, new int[][] {{2, 2, 2}, {2, 2, 2}, {2, 2, 2}}, Blocks.GRASS_BLOCK);
        // A rua em volta, na altura da base: os lados acessíveis da Regra 459.
        for (int dx = -2; dx < SIDE + 2; dx++) {
            for (int dz = -2; dz < SIDE + 2; dz++) {
                if (dx < 0 || dx >= SIDE || dz < 0 || dz >= SIDE) {
                    context.getWorld().setBlockState(origin.add(dx, 0, dz), Blocks.GRASS_BLOCK.getDefaultState());
                }
            }
        }

        try {
            Optional<Integer> floor = LotLevel.flatGroundAt(context.getWorld(), UUID.randomUUID(),
                    origin.getX(), origin.getZ(), origin.getY(), origin.getY(), new ColonyPos(SIDE, 3, SIDE));

            context.assertTrue(floor.isPresent() && floor.get() == origin.getY() + 1,
                    "o lote dois acima da rua devia ser aceito com o piso logo acima da rua: " + floor);
        } finally {
            clear(context, origin);
            for (BlockPos pos : BlockPos.iterate(origin.add(-2, 0, -2), origin.add(SIDE + 1, 0, SIDE + 1))) {
                context.getWorld().setBlockState(pos, Blocks.AIR.getDefaultState());
            }
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_terraform")
    public void anUnevenFootprintIsLevelledToTheStreet(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = footprint(context, new int[][] {{2, 0, -2}, {1, 0, -1}, {2, -2, 0}}, Blocks.GRASS_BLOCK);

        try {
            java.util.Map<net.minecraft.item.Item, Integer> taken = new java.util.HashMap<>();
            int moved = LotTerraform.levelFootprint(world, origin.getX(), origin.getZ(), SIDE, SIDE, origin.getY(), taken);

            // Regra 110: o que se corta é anotado para guardar — 2 + 1 + 2 blocos acima da rua.
            context.assertTrue(taken.values().stream().mapToInt(Integer::intValue).sum() == 5,
                    "anotou " + taken + " do que cortou, e não 5 blocos");

            for (int dx = 0; dx < SIDE; dx++) {
                for (int dz = 0; dz < SIDE; dz++) {
                    int top = LotGround.groundInColumn(world, origin.getX() + dx, origin.getZ() + dz, origin.getY())
                            .map(BlockPos::getY).orElse(Integer.MIN_VALUE);
                    context.assertTrue(top == origin.getY(),
                            "a coluna (" + dx + ", " + dz + ") ficou com o chão em " + (top - origin.getY()));
                }
            }

            context.assertTrue(moved == 2 + 2 + 1 + 1 + 2 + 2, "mexeu " + moved + " blocos, e não 10");
        } finally {
            clear(context, origin);
        }

        context.complete();
    }

    /** O bloco que o jogador pôs não é cortado: o lote ali não serve, e a encosta em volta fica como ele deixou (Regra 771). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_terraform_player")
    public void theBlockThePlayerPlacedIsNeverCut(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = footprint(context, new int[][] {{0, 0, 0}, {0, 2, 0}, {0, 0, 0}}, Blocks.GRASS_BLOCK);
        BlockPos his = origin.add(1, 2, 1);
        BlockPos slope = origin.add(-1, 0, 1);
        java.util.List<Long> marked = PlayerGround.snapshot();

        try {
            for (int dy = -3; dy <= 3; dy++) {
                world.setBlockState(slope.up(dy), Blocks.DIRT.getDefaultState());
            }
            context.assertTrue(LotTerraform.columnLevels(world, his.getX(), his.getZ(), his.getY(), origin.getY()),
                    "controle: o calombo que ninguém pôs devia poder ser cortado");

            for (BlockPos placed : java.util.List.of(his, slope.up(3))) {
                EditLedger.player(world, placed, Blocks.AIR.getDefaultState(), world.getBlockState(placed));
                PlayerGround.placed(placed, Blocks.AIR.getDefaultState(), world.getBlockState(placed));
            }

            context.assertFalse(LotTerraform.columnLevels(world, his.getX(), his.getZ(), his.getY(), origin.getY()),
                    "Regra 771: o lote aceitou cortar o bloco que o jogador pôs");
            LotTerraform.levelFootprint(world, origin.getX(), origin.getZ(), SIDE, SIDE, origin.getY());
            context.assertTrue(world.getBlockState(his).isOf(Blocks.GRASS_BLOCK), "Regra 771: o bloco do jogador sumiu do lote");
            LotTerraform.cutRing(world, origin.getX(), origin.getZ(), SIDE, SIDE, origin.getY());
            context.assertTrue(world.getBlockState(slope.up(3)).isOf(Blocks.DIRT),
                    "Regra 334: a volta do lote cortou o chão que o jogador pôs");
        } finally {
            PlayerGround.restore(marked);
            EditLedger.mod(world, his, Blocks.AIR.getDefaultState(), "teste");
            EditLedger.mod(world, slope.up(3), Blocks.AIR.getDefaultState(), "teste");
            for (int dy = -3; dy <= 3; dy++) {
                world.setBlockState(slope.up(dy), Blocks.AIR.getDefaultState());
            }
            clear(context, origin);
        }

        context.complete();
    }

    /** O chão que é só uma casca sobre o vazio não vira lote: cortado, a base ficaria no ar e a obra seria recusada (Regra 771). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_terraform_player")
    public void aCrustOverAHoleIsNotCut(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = footprint(context, new int[][] {{0, 0, 0}, {0, 2, 0}, {0, 0, 0}}, Blocks.GRASS_BLOCK);
        BlockPos crust = origin.add(1, 2, 1);

        try {
            world.setBlockState(crust.down(2), Blocks.AIR.getDefaultState());
            context.assertTrue(LotTerraform.columnLevels(world, crust.getX(), crust.getZ(), crust.getY(), origin.getY()),
                    "controle: um vão de 1 bloco é aterrado pela base");
            world.setBlockState(crust.down(3), Blocks.AIR.getDefaultState());
            context.assertFalse(LotTerraform.columnLevels(world, crust.getX(), crust.getZ(), crust.getY(), origin.getY()),
                    "Regra 771: o lote cortou o chão e só depois viu que não havia base embaixo");
        } finally {
            clear(context, origin);
        }

        context.complete();
    }

    /** Cortar terra encostada na água abriria o lote para ela: a coluna da beira não se corta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_terraform")
    public void groundBesideWaterIsNeverCut(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = footprint(context, new int[][] {{2, 2, 2}, {2, 2, 2}, {2, 2, 2}}, Blocks.GRASS_BLOCK);
        BlockPos shore = origin.add(-1, 1, 1);

        world.setBlockState(shore, Blocks.WATER.getDefaultState());

        try {
            context.assertFalse(LotTerraform.columnLevels(world, origin.getX(), origin.getZ() + 1,
                    origin.getY() + 2, origin.getY()), "a coluna encostada na água foi dada como cortável");
            context.assertTrue(LotTerraform.columnLevels(world, origin.getX() + 2, origin.getZ() + 1,
                    origin.getY() + 2, origin.getY()), "controle: a coluna longe da água deixou de ser cortável");
        } finally {
            world.setBlockState(shore, Blocks.AIR.getDefaultState());
            clear(context, origin);
        }

        context.complete();
    }

    /** Controle: o que não é chão do bioma não se corta, e o lote não é aceito. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "lot_terraform")
    public void aBumpThatIsNotGroundIsNeverCut(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = footprint(context, new int[][] {{0, 0, 0}, {0, 2, 0}, {0, 0, 0}}, Blocks.GRASS_BLOCK);
        world.setBlockState(origin.add(1, 1, 1), Blocks.COBBLESTONE.getDefaultState());
        world.setBlockState(origin.add(1, 2, 1), Blocks.COBBLESTONE.getDefaultState());

        try {
            context.assertFalse(LotTerraform.columnLevels(world, origin.getX() + 1, origin.getZ() + 1,
                    origin.getY() + 2, origin.getY()), "o degrau de pedregulho foi dado como cortável");
            context.assertTrue(LotLevel.flatGroundAt(world, UUID.randomUUID(), origin.getX(), origin.getZ(),
                    origin.getY(), origin.getY(), new ColonyPos(SIDE, 3, SIDE)).isEmpty(),
                    "o lote com um degrau de pedregulho foi aceito");
        } finally {
            clear(context, origin);
        }

        context.complete();
    }
}
