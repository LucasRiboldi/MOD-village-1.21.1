package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.VillageBounds;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

/** A pedreira de superfície do deserto — Regra 236: fora da caixa, uma camada por vez, longe da água. */
public class DesertQuarryGameTest implements FabricGameTest {

    private static final int SIZE = 30;

    private static void forceChunks(ServerWorld world, BlockPos origin, boolean force) {
        for (int x = origin.getX() >> 4; x <= (origin.getX() + SIZE) >> 4; x++) {
            for (int z = origin.getZ() >> 4; z <= (origin.getZ() + SIZE) >> 4; z++) {
                world.setChunkForced(x, z, force);
            }
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_quarry", tickLimit = 20)
    public void theQuarryShavesSandOutsideTheBox(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 102, 1));
        int y = origin.getY();
        VillageBounds box = new VillageBounds(origin.getX() + 14, y, origin.getZ() + 14, origin.getX() + 16, y + 5, origin.getZ() + 16);

        forceChunks(world, origin, true);

        try {
            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
                world.setBlockState(at, Blocks.SAND.getDefaultState(), 18);
            }

            Optional<BlockPos> first = DesertQuarry.pick(world, UUID.randomUUID(), box, y);

            context.assertTrue(first.isPresent(), "Regra 236: a areia fora da caixa não serviu");
            BlockPos at = first.orElseThrow();
            boolean outside = at.getX() < box.minX() || at.getX() > box.maxX() || at.getZ() < box.minZ() || at.getZ() > box.maxZ();
            context.assertTrue(outside && at.getY() == y, "Regra 236: a pedreira não ficou fora da caixa, no topo: " + at);

            BlockPos column = origin.add(4, 0, 4);
            context.assertTrue(DesertQuarry.shavable(world, column, y).isPresent(), "Regra 236: o chão plano de areia não serviu");
            context.assertTrue(DesertQuarry.shavable(world, column, y + DesertQuarry.DEPTH).isEmpty(),
                    "Regra 236: a pedreira desceu além do fundo");

            world.setBlockState(column.east().up(), Blocks.SAND.getDefaultState(), 18);
            context.assertTrue(DesertQuarry.shavable(world, column, y).isEmpty(), "Regra 236: a pedreira cavou abaixo da vizinha");
            world.setBlockState(column.east().up(), Blocks.AIR.getDefaultState(), 18);

            world.setBlockState(column.west(), Blocks.WATER.getDefaultState(), 18);
            context.assertTrue(DesertQuarry.shavable(world, column, y).isEmpty(), "Regra 236: a pedreira cavou junto da água");
        } finally {
            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 2, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            forceChunks(world, origin, false);
        }

        context.complete();
    }

    /**
     * Regra 813: o mineiro esgota o trecho em que está, camada por camada, antes de dar a volta na vila. Aqui há areia dos
     * dois lados da caixa, e a coluna seguinte do anel fica sempre mais longe.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_quarry", tickLimit = 20)
    public void theMinerEmptiesThePatchBeforeWalkingAroundTheVillage(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 102, 1));
        int y = origin.getY();
        UUID colony = UUID.randomUUID();
        VillageBounds box = new VillageBounds(origin.getX() + 14, y, origin.getZ() + 14,
                origin.getX() + 16, y + 5, origin.getZ() + 16);

        forceChunks(world, origin, true);

        try {
            for (BlockPos at : BlockPos.iterate(origin.down(2), origin.add(4, 0, 4))) {
                world.setBlockState(at, Blocks.SAND.getDefaultState(), 18);
                world.setBlockState(at.add(SIZE - 4, 0, 0), Blocks.SAND.getDefaultState(), 18);
            }

            BlockPos last = null;
            int farthest = 0;

            for (int dug = 0; dug < 30; dug++) {
                BlockPos at = DesertQuarry.pick(world, colony, box, y).orElseThrow();
                if (last != null) {
                    farthest = Math.max(farthest, Math.max(Math.abs(at.getX() - last.getX()), Math.abs(at.getZ() - last.getZ())));
                }
                last = at;
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            context.assertTrue(farthest <= 5, "Regra 813: com areia ao lado, a pedreira mandou o mineiro a " + farthest + " blocos");
        } finally {
            for (BlockPos at : BlockPos.iterate(origin.down(6), origin.add(SIZE, 2, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            forceChunks(world, origin, false);
        }

        context.complete();
    }

    /**
     * Regra 803: a caixa da vila cresce durante o jogo, e a pedreira continua onde estava. O número da coluna muda com a caixa,
     * e o mineiro atravessava a vila para começar do outro lado.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "desert_quarry", tickLimit = 20)
    public void theQuarryStaysWhereItWasWhenTheVillageGrows(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 102, 1));
        int y = origin.getY();
        int x = origin.getX();
        int z = origin.getZ();
        UUID colony = UUID.randomUUID();

        forceChunks(world, origin, true);

        try {
            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
                world.setBlockState(at, Blocks.SAND.getDefaultState(), 18);
            }

            VillageBounds box = new VillageBounds(x + 14, y, z + 14, x + 16, y + 5, z + 16);
            BlockPos last = BlockPos.ORIGIN;

            for (int dug = 0; dug < 40; dug++) {
                last = DesertQuarry.pick(world, colony, box, y).orElseThrow();
                world.setBlockState(last, Blocks.AIR.getDefaultState(), 18);
            }

            VillageBounds grown = new VillageBounds(x + 13, y, z + 13, x + 17, y + 5, z + 17);
            BlockPos next = DesertQuarry.pick(world, colony, grown, y).orElseThrow();

            context.assertTrue(Math.max(Math.abs(next.getX() - last.getX()), Math.abs(next.getZ() - last.getZ())) <= 4,
                    "Regra 803: a vila cresceu um bloco e a pedreira pulou de " + last.toShortString() + " para " + next.toShortString());
        } finally {
            for (BlockPos at : BlockPos.iterate(origin.down(6), origin.add(SIZE, 2, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            forceChunks(world, origin, false);
        }

        context.complete();
    }
}
