package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.UUID;

/**
 * Regra 525: o Zelador nivela uma coluna depois da outra enquanto há coluna da fila ao alcance da mão, sem esperar a
 * passada de 10 s nem andar, e larga a coluna da qual não chega mais perto.
 */
public class GradeChainGameTest implements FabricGameTest {

    private static final int SIDE = 24;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_chain_at_hand", tickLimit = 60)
    public void theKeeperLevelsTheColumnsAtHandOneAfterTheOther(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_951_200, 20, 2_951_200);
        Colony colony = slope(world, base, colonyId);
        VillagerEntity keeper = keeper(world, base);

        context.waitAndRun(2, () -> {
            try {
                context.assertTrue(GradeWork.walk(world, colony, keeper) == -1, "o Zelador longe não foi andar até a coluna");

                int[] first = GradeWork.targetOf(colonyId, keeper.getUuid()).orElseThrow();

                keeper.refreshPositionAndAngles(first[0] + 1, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                        first[0] + 1, first[1]), first[1], 0, 0);
                context.assertTrue(GradeWork.walk(world, colony, keeper) == 1, "o Zelador ao lado não nivelou a coluna");
                context.assertTrue(GradeWork.arrived(world, colonyId, keeper),
                        "Regra 525: depois da coluna o Zelador ficou sem a próxima ao alcance, à espera da passada de 10 s");

                int done = 0;

                for (int pass = 0; pass < 6; pass++) {
                    int[] before = tops(world, base);
                    int result = GradeWork.walk(world, colony, keeper);
                    int changed = changed(before, tops(world, base));

                    context.assertTrue(changed <= 1, "Regra 391: o Zelador mexeu em " + changed + " colunas de uma vez");
                    done += result == 1 ? 1 : 0;
                }

                context.assertTrue(done >= 3, "Regra 525: parado no mesmo lugar, o Zelador nivelou só " + done
                        + " das colunas ao alcance em 6 passadas");
            } finally {
                keeper.discard();
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_chain_stall", tickLimit = 60)
    public void theKeeperDropsTheColumnHeGetsNoCloserTo(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_951_600, 20, 2_951_600);
        Colony colony = slope(world, base, colonyId);
        VillagerEntity keeper = keeper(world, base);

        context.waitAndRun(2, () -> {
            try {
                context.assertTrue(GradeWork.walk(world, colony, keeper) == -1, "o Zelador longe não foi andar até a coluna");

                int[] first = GradeWork.targetOf(colonyId, keeper.getUuid()).orElseThrow();

                // Ele não sai do lugar: três passadas cheias, 20 s sem chegar mais perto.
                GradeWork.walk(world, colony, keeper);
                GradeWork.walk(world, colony, keeper);

                int[] now = GradeWork.targetOf(colonyId, keeper.getUuid()).orElse(new int[] {Integer.MIN_VALUE, Integer.MIN_VALUE});

                context.assertFalse(now[0] == first[0] && now[1] == first[1],
                        "Regra 525: o Zelador parado longe segurou a coluna " + first[0] + "," + first[1]
                                + " depois de 20 s sem chegar mais perto");
            } finally {
                keeper.discard();
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    /** Um chão de grama com um patamar 3 blocos mais alto a leste: o plano abre a rampa entre os dois. */
    private static Colony slope(ServerWorld world, BlockPos base, UUID colonyId) {
        force(world, base, true);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                world.setBlockState(base.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());
                for (int y = 2; y <= 4 && x >= 14; y++) {
                    world.setBlockState(base.add(x, y, z), y == 4 ? Blocks.GRASS_BLOCK.getDefaultState()
                            : Blocks.DIRT.getDefaultState());
                }
            }
        }

        BlockPos min = base.add(2, 0, 2);
        BlockPos max = base.add(21, 4, 21);
        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(12, 1, 12)));
        colony.restoreBounds(new VillageBounds(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ()));
        return colony;
    }

    /** O Zelador do teste, parado e longe do chão. */
    private static VillagerEntity keeper(ServerWorld world, BlockPos base) {
        VillagerEntity keeper = EntityType.VILLAGER.create(world);

        if (keeper == null) {
            throw new AssertionError("o Zelador do teste não nasceu");
        }

        keeper.setAiDisabled(true);
        keeper.setNoGravity(true);
        keeper.refreshPositionAndAngles(base.add(-12, 30, -12), 0, 0);
        world.spawnEntity(keeper);
        return keeper;
    }

    private static int[] tops(ServerWorld world, BlockPos base) {
        int[] tops = new int[SIDE * SIDE];

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                tops[x * SIDE + z] = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, base.getX() + x, base.getZ() + z);
            }
        }

        return tops;
    }

    private static int changed(int[] before, int[] after) {
        int changed = 0;

        for (int i = 0; i < before.length; i++) {
            changed += before[i] != after[i] ? 1 : 0;
        }

        return changed;
    }

    private static void force(ServerWorld world, BlockPos base, boolean forced) {
        for (int cx = (base.getX() >> 4) - 1; cx <= ((base.getX() + SIDE) >> 4) + 1; cx++) {
            for (int cz = (base.getZ() >> 4) - 1; cz <= ((base.getZ() + SIDE) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, forced);
            }
        }
    }
}
