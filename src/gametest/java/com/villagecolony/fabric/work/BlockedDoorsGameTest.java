package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.UUID;

/**
 * Regra 528: a linha diária {@code VC_GRADE} conta as portas térreas com a frente tapada, e o Zelador as deixa livres
 * (Regras 356 e 505) sem que o nivelamento as tape de novo.
 */
public class BlockedDoorsGameTest implements FabricGameTest {

    private static final int SIDE = 16;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "blocked_doors", tickLimit = 60)
    public void theDailyLineCountsTheBlockedDoorAndTheKeeperFreesIt(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        UUID house = UUID.randomUUID();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_964_000, 20, 2_964_000);
        BlockPos door = base.add(5, 2, 7);

        force(world, base, true);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                world.setBlockState(base.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState());

                for (int y = 2; y <= 6; y++) {
                    boolean wall = x >= 3 && x <= 7 && z >= 3 && z <= 7 && (x == 3 || x == 7 || z == 3 || z == 7);
                    world.setBlockState(base.add(x, y, z), wall && y <= 4 ? Blocks.SPRUCE_PLANKS.getDefaultState()
                            : Blocks.AIR.getDefaultState());
                }
            }
        }

        // Quem põe a porta olha para dentro (norte); a saída é o sul, e a terra tapa os pés e a cabeça de quem sai.
        world.setBlockState(door, Blocks.SPRUCE_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        world.setBlockState(door.up(), Blocks.SPRUCE_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
        world.setBlockState(door.south(), Blocks.DIRT.getDefaultState());
        world.setBlockState(door.south().up(), Blocks.DIRT.getDefaultState());

        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(8, 1, 8)));
        colony.restoreBounds(new VillageBounds(base.getX(), base.getY(), base.getZ(), base.getX() + SIDE - 1, base.getY() + 6,
                base.getZ() + SIDE - 1));
        VillageColonyMod.BUILDINGS.register(new Building(house, colonyId, ResourceId.vanilla("house"),
                MinecraftTypeAdapter.toColonyPos(base.add(3, 1, 3)), MinecraftTypeAdapter.toColonyPos(base.add(7, 5, 7))));

        context.waitAndRun(2, () -> {
            try {
                String before = GradeSurvey.read(world, colony).orElseThrow().line(colonyId, 0);

                context.assertTrue(before.contains(" blocked=1"), "Regra 528: a linha não conta a porta tapada: " + before);

                for (int round = 0; round < 10; round++) {
                    DoorClearing.pass(world, colony);
                    GradeWork.apply(world, colony, 64);
                }

                String after = GradeSurvey.read(world, colony).orElseThrow().line(colonyId, 0);

                context.assertTrue(after.contains(" blocked=0"), "Regra 528: a porta ficou tapada: " + after);
                context.assertTrue(world.getBlockState(door.south()).isAir() && world.getBlockState(door.south().up()).isAir(),
                        "Regra 505: a frente da porta: " + world.getBlockState(door.south()) + " e "
                                + world.getBlockState(door.south().up()));
            } finally {
                VillageColonyMod.BUILDINGS.remove(house);
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    private static void force(ServerWorld world, BlockPos base, boolean forced) {
        for (int cx = (base.getX() >> 4) - 1; cx <= ((base.getX() + SIDE) >> 4) + 1; cx++) {
            for (int cz = (base.getZ() >> 4) - 1; cz <= ((base.getZ() + SIDE) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, forced);
            }
        }
    }
}
