package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.UUID;

/**
 * Regra 527: entre duas casas da mesma altura, frente a frente, a lomba larga entre elas sai e o acesso fica reto; a
 * encosta ao lado desce até o corredor em degraus de 1.
 */
public class GradeCorridorGameTest implements FabricGameTest {

    private static final int SIDE = 24;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_corridor", tickLimit = 60)
    public void theRidgeBetweenTwoHousesOfTheSameLevelIsCut(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        UUID north = UUID.randomUUID();
        UUID south = UUID.randomUUID();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_952_000, 20, 2_952_000);

        force(world, base, true);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                world.setBlockState(base.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());
                // A lomba de 3 entre as casas, de ponta a ponta: larga demais para calombo pequeno.
                for (int y = 2; y <= 4 && z >= 9 && z <= 14; y++) {
                    world.setBlockState(base.add(x, y, z), y == 4 ? Blocks.GRASS_BLOCK.getDefaultState()
                            : Blocks.DIRT.getDefaultState());
                }
            }
        }

        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(12, 1, 12)));
        colony.restoreBounds(new VillageBounds(base.getX(), base.getY(), base.getZ(), base.getX() + SIDE - 1, base.getY() + 4,
                base.getZ() + SIDE - 1));
        VillageColonyMod.BUILDINGS.register(new Building(north, colonyId, ResourceId.vanilla("house"),
                MinecraftTypeAdapter.toColonyPos(base.add(3, 1, 3)), MinecraftTypeAdapter.toColonyPos(base.add(7, 4, 7))));
        VillageColonyMod.BUILDINGS.register(new Building(south, colonyId, ResourceId.vanilla("house"),
                MinecraftTypeAdapter.toColonyPos(base.add(3, 1, 16)), MinecraftTypeAdapter.toColonyPos(base.add(7, 4, 20))));

        context.waitAndRun(2, () -> {
            try {
                context.assertTrue(top(world, base, 5, 11) == base.getY() + 4, "a lomba não está entre as casas");

                for (int round = 0; round < 40; round++) {
                    GradeWork.apply(world, colony, 64);
                }

                for (int x = 3; x <= 7; x++) {
                    for (int z = 9; z <= 14; z++) {
                        context.assertTrue(top(world, base, x, z) == base.getY() + 1, "Regra 527: o corredor entre as casas "
                                + "ficou na altura " + (top(world, base, x, z) - base.getY()) + " em " + x + "," + z);
                    }
                }

                for (int z = 9; z <= 14; z++) {
                    context.assertTrue(Math.abs(top(world, base, 2, z) - top(world, base, 3, z)) <= 1,
                            "Regra 357: a encosta ao lado do corredor abriu degrau maior que 1 em z=" + z);
                }
            } finally {
                VillageColonyMod.BUILDINGS.remove(north);
                VillageColonyMod.BUILDINGS.remove(south);
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    private static int top(ServerWorld world, BlockPos base, int x, int z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, base.getX() + x, base.getZ() + z) - 1;
    }

    private static void force(ServerWorld world, BlockPos base, boolean forced) {
        for (int cx = (base.getX() >> 4) - 1; cx <= ((base.getX() + SIDE) >> 4) + 1; cx++) {
            for (int cz = (base.getZ() >> 4) - 1; cz <= ((base.getZ() + SIDE) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, forced);
            }
        }
    }
}
