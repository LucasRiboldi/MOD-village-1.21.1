package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouths;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.UUID;

/**
 * O chão encostado nas estruturas — notas 10 e 11 do jogo da 0.4.268 na taiga, ao lado da casa do mineiro: a cova que
 * desce e sobe é enchida (Regra 545), e a relva acima da base da casa colada na mina sai (Regra 544).
 */
public class StructureEdgeGameTest implements FabricGameTest {

    private static final int SIDE = 34;

    /** A altura do chão do cenário, acima da base. */
    private static final int GROUND = 4;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "structure_edge", tickLimit = 20)
    public void thePitIsFilledAndTheGrassAboveTheBaseByTheMineIsCut(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_900_000, 20, 2_900_000);
        UUID colonyId = UUID.randomUUID();
        UUID houseId = UUID.randomUUID();
        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(28, GROUND, 28)));
        BlockPos mouth = base.add(8, GROUND, 4);
        BlockPos grass = base.add(8, GROUND + 1, 7);

        colony.restoreBounds(new VillageBounds(base.getX() + 1, base.getY(), base.getZ() + 1, base.getX() + SIDE - 2,
                base.getY() + 12, base.getZ() + SIDE - 2));
        force(world, base, true);

        try {
            for (int x = 0; x < SIDE; x++) {
                for (int z = 0; z < SIDE; z++) {
                    boolean pit = x >= 18 && x <= 22 && z >= 9 && z <= 12;
                    for (int y = 0; y <= GROUND; y++) {
                        world.setBlockState(base.add(x, y, z), y == GROUND && !pit ? Blocks.GRASS_BLOCK.getDefaultState()
                                : y > GROUND - 2 && pit ? Blocks.AIR.getDefaultState() : Blocks.DIRT.getDefaultState());
                    }
                }
            }
            for (int x = 6; x <= 10; x++) {
                for (int z = 8; z <= 12; z++) {
                    for (int y = GROUND; y <= GROUND + 4; y++) {
                        world.setBlockState(base.add(x, y, z), Blocks.SPRUCE_PLANKS.getDefaultState());
                    }
                }
            }
            world.setBlockState(grass, Blocks.GRASS_BLOCK.getDefaultState());

            VillageColonyMod.BUILDINGS.register(new Building(houseId, colonyId, ResourceId.vanilla("house"),
                    MinecraftTypeAdapter.toColonyPos(base.add(6, GROUND, 8)),
                    MinecraftTypeAdapter.toColonyPos(base.add(10, GROUND + 4, 12))));
            VillageColonyMod.MINES.restore(Mine.restore(colonyId,
                    MineShaft.from(MinecraftTypeAdapter.toColonyPos(mouth), Side.NORTH), 1));
            MineMouths.remember(colonyId, mouth, Direction.NORTH);
            context.assertTrue(MineMouths.isNear(grass.getX(), grass.getZ()), "o cenário não pôs a casa na folga da boca");

            GradeWork.apply(world, colony, 1_000);

            for (BlockPos at : BlockPos.iterate(base.add(18, GROUND, 9), base.add(22, GROUND, 12))) {
                context.assertFalse(world.getBlockState(at).isAir(),
                        "Regra 545: a cova de 5 por 4 perto da casa ficou aberta em " + at.subtract(base).toShortString());
            }
            context.assertTrue(world.getBlockState(grass).isAir(),
                    "Regra 544: a relva acima da base da casa colada na mina ficou: "
                            + GroundSmoothing.refusal(world, grass.getX(), grass.getZ(), grass.getY(), grass.getY() - 1));
            context.assertTrue(GroundSmoothing.refusal(world, grass.getX(), grass.getZ(), grass.getY() - 1, grass.getY())
                    != null, "Regra 356: o aterro na folga da boca da mina foi aceito");
        } finally {
            GradeWork.forget(colonyId);
            MineMouths.forget(colonyId);
            VillageColonyMod.MINES.removeOfColony(colonyId);
            VillageColonyMod.BUILDINGS.remove(houseId);
            force(world, base, false);
        }

        context.complete();
    }

    private static void force(ServerWorld world, BlockPos base, boolean forced) {
        for (int cx = (base.getX() >> 4) - 1; cx <= ((base.getX() + SIDE) >> 4) + 1; cx++) {
            for (int cz = (base.getZ() >> 4) - 1; cz <= ((base.getZ() + SIDE) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, forced);
            }
        }
    }
}
