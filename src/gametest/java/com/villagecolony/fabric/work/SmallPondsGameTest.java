package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.PlayerGround;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.UUID;

/** Regras 723 e 725: a poça pequena perto das casas vira chão, e o corte do nivelamento não abre água. */
public class SmallPondsGameTest implements FabricGameTest {

    private static final int SIDE = 24;

    /** Uma casa e um gramado; {@code act} recebe o canto do gramado. */
    private static void village(TestContext context, int offset, java.util.function.BiConsumer<BlockPos, Colony> act) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(offset, 20, offset);
        UUID houseId = UUID.randomUUID();

        chunks(world, base, true);
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                for (int y = 0; y < 4; y++) {
                    set(world, base.add(x, y, z), y == 0 ? Blocks.STONE.getDefaultState() : Blocks.DIRT.getDefaultState());
                }
                set(world, base.add(x, 4, z), Blocks.GRASS_BLOCK.getDefaultState());
            }
        }

        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(base.add(12, 5, 12)));
        colony.restoreBounds(new VillageBounds(base.getX() + 1, base.getY(), base.getZ() + 1, base.getX() + SIDE - 2,
                base.getY() + 8, base.getZ() + SIDE - 2));
        VillageColonyMod.BUILDINGS.register(new Building(houseId, colony.id(), ResourceId.vanilla("house"),
                MinecraftTypeAdapter.toColonyPos(base.add(3, 4, 3)), MinecraftTypeAdapter.toColonyPos(base.add(6, 8, 6))));

        context.waitAndRun(2, () -> {
            try {
                act.accept(base, colony);
            } finally {
                VillageColonyMod.BUILDINGS.remove(houseId);
                GradeWork.forget(colony.id());
                chunks(world, base, false);
            }
            context.complete();
        });
    }

    /** A poça de 7 por 2 e 2 de fundo do jogo da 0.4.326. */
    private static void pond(ServerWorld world, BlockPos corner, int length, int width) {
        for (int x = 0; x < length; x++) {
            for (int z = 0; z < width; z++) {
                set(world, corner.add(x, 0, z), Blocks.WATER.getDefaultState());
                set(world, corner.add(x, -1, z), Blocks.WATER.getDefaultState());
            }
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "small_pond_filled", tickLimit = 60)
    public void theSmallPondNearAHouseBecomesGround(TestContext context) {
        village(context, 2_760_000, (base, colony) -> {
            ServerWorld world = context.getWorld();
            BlockPos corner = base.add(9, 4, 9);

            pond(world, corner, 7, 2);
            SmallPonds.fill(world, colony);

            for (int x = 0; x < 7; x++) {
                for (int z = 0; z < 2; z++) {
                    for (int y = -1; y <= 0; y++) {
                        BlockState now = world.getBlockState(corner.add(x, y, z));
                        context.assertTrue(now.getFluidState().isEmpty() && now.isOpaqueFullCube(world, corner.add(x, y, z)),
                                "Regra 723: a poça ficou aberta em " + corner.add(x, y, z).toShortString() + ": " + now);
                    }
                }
            }
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "small_pond_kept", tickLimit = 60)
    public void theBedTheLakeAndThePlayersPoolStay(TestContext context) {
        village(context, 2_762_000, (base, colony) -> {
            ServerWorld world = context.getWorld();
            BlockPos bed = base.add(9, 4, 3);
            BlockPos lake = base.add(9, 4, 9);
            BlockPos own = base.add(3, 4, 12);

            pond(world, bed, 1, 1);
            set(world, bed.east(), Blocks.FARMLAND.getDefaultState());
            pond(world, lake, 9, 9);
            pond(world, own, 2, 2);

            var marks = PlayerGround.snapshot();
            try {
                PlayerGround.broke(own, Blocks.DIRT.getDefaultState());
                int filled = SmallPonds.fill(world, colony);

                for (BlockPos water : new BlockPos[] {bed, lake, own}) {
                    context.assertFalse(world.getFluidState(water).isEmpty(), "a água de " + water.toShortString()
                            + " devia ficar; blocos postos: " + filled);
                }
            } finally {
                PlayerGround.restore(marks);
            }
        });
    }

    /** A coluna que segura a água ao lado não desce: o corte a soltaria. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_beside_water", tickLimit = 60)
    public void theCutDoesNotOpenTheWaterBesideIt(TestContext context) {
        village(context, 2_764_000, (base, colony) -> {
            ServerWorld world = context.getWorld();
            BlockPos water = base.add(14, 4, 14);
            BlockPos wall = water.east();

            pond(world, water, 1, 1);
            String refusal = GroundSmoothing.refusal(world, wall.getX(), wall.getZ(), wall.getY(), wall.getY() - 1);

            context.assertTrue("water_beside".equals(refusal), "Regra 725: o corte abriria a água ao lado: " + refusal);
            context.assertTrue(GroundSmoothing.refusal(world, wall.getX() + 1, wall.getZ(), wall.getY(), wall.getY() - 1) == null,
                    "a coluna longe da água devia poder descer");
            context.assertTrue(GroundSmoothing.refusal(world, wall.getX(), wall.getZ(), wall.getY(), wall.getY() + 1) == null,
                    "subir ao lado da água não a abre");
        });
    }

    private static void set(ServerWorld world, BlockPos at, BlockState state) {
        world.setBlockState(at, state, Block.NOTIFY_LISTENERS);
    }

    private static void chunks(ServerWorld world, BlockPos base, boolean forced) {
        for (int x = (base.getX() - 16) >> 4; x <= (base.getX() + SIDE + 16) >> 4; x++) {
            for (int z = (base.getZ() - 16) >> 4; z <= (base.getZ() + SIDE + 16) >> 4; z++) {
                world.setChunkForced(x, z, forced);
            }
        }
    }
}
