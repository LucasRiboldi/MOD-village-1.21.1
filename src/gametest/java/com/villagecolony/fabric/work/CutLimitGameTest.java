package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.GradePlan;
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
 * Regra 556 (autor 2026-12-19, jogo da 0.4.273: "fazendo muito buracos no chão da vila e criando crateras"): a ravina ao
 * lado da vila não puxa o chão para baixo, nem no plano de alturas nem no lote da obra aberta. O preparo do entorno da
 * obra está em {@code SiteSurroundingsGameTest}.
 */
public class CutLimitGameTest implements FabricGameTest {

    private static final int SIDE = 32;
    private static final int FLOOR = 20;
    private static final int BOTTOM = 6;

    /** Chão plano cortado por uma ravina de 4 de largura e 14 de fundo, com um degrau de 2 no fundo dela. */
    private static void ravine(ServerWorld world, BlockPos base) {
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                boolean deep = x >= 18 && x <= 21;
                int top = !deep ? FLOOR : x == 19 && z == 16 ? BOTTOM - 2 : BOTTOM;

                for (int y = 0; y <= FLOOR + 2; y++) {
                    world.setBlockState(base.add(x, y, z), (y > top ? Blocks.AIR : y == top && !deep ? Blocks.GRASS_BLOCK
                            : Blocks.STONE).getDefaultState());
                }
            }
        }
    }

    private static void force(ServerWorld world, BlockPos base, boolean forced) {
        for (int cx = (base.getX() >> 4) - 1; cx <= ((base.getX() + SIDE) >> 4) + 1; cx++) {
            for (int cz = (base.getZ() >> 4) - 1; cz <= ((base.getZ() + SIDE) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, forced);
            }
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "cut_limit_plan", tickLimit = 40)
    public void theHeightPlanDoesNotDigDownToTheRavine(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        UUID houseId = UUID.randomUUID();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_700_000, 20, 2_600_000);

        force(world, base, true);
        ravine(world, base);

        Colony colony = Colony.create(colonyId, MinecraftTypeAdapter.toColonyPos(base.add(10, FLOOR, 10)));
        colony.restoreBounds(new VillageBounds(base.getX(), base.getY(), base.getZ(), base.getX() + SIDE - 1,
                base.getY() + FLOOR + 4, base.getZ() + SIDE - 1));
        VillageColonyMod.BUILDINGS.register(new Building(houseId, colonyId, ResourceId.vanilla("house"),
                MinecraftTypeAdapter.toColonyPos(base.add(8, FLOOR, 14)),
                MinecraftTypeAdapter.toColonyPos(base.add(11, FLOOR + 3, 17))));

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey read = GradeSurvey.read(world, colony).orElseThrow();

                for (int x = 0; x < SIDE; x++) {
                    for (int z = 0; z < SIDE; z++) {
                        BlockPos at = base.add(x, FLOOR, z);

                        if ((x >= 18 && x <= 21) || read.kind(at.getX(), at.getZ()) == GradePlan.Kind.OUT) {
                            continue;
                        }

                        int target = read.targets()[at.getX() - read.minX()][at.getZ() - read.minZ()];

                        context.assertTrue(target >= at.getY(), "Regra 556: o plano cava " + (at.getY() - target)
                                + " blocos em " + x + "," + z + " por causa da ravina");
                    }
                }
            } finally {
                VillageColonyMod.BUILDINGS.remove(houseId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "cut_limit_lot", tickLimit = 40)
    public void theLotOfTheOpenBuildDoesNotDigDownToTheRavine(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(BlockPos.ORIGIN).add(2_750_000, 20, 2_600_000);

        force(world, base, true);
        ravine(world, base);

        context.waitAndRun(2, () -> {
            try {
                // A borda da janela cai no fundo da ravina, como a do lote da fazenda grande em (86, 180) no jogo.
                for (int pass = 0; pass < 12; pass++) {
                    GroundSmoothing.smoothWindow(world, null, base.getX() + 2, base.getZ() + 4, 18, GroundSmoothing.EDITS);
                }

                for (int x = 2; x < 18; x++) {
                    for (int z = 4; z < 22; z++) {
                        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, base.getX() + x,
                                base.getZ() + z) - 1 - base.getY();

                        context.assertTrue(top >= FLOOR, "Regra 556: o lote da obra foi cavado " + (FLOOR - top)
                                + " blocos em " + x + "," + z);
                    }
                }
            } finally {
                force(world, base, false);
            }

            context.complete();
        });
    }
}
