package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Regras 685 a 688, ADR-095 (autor 2026-12-25, jogo da 0.4.312: "todas estruturas deve ter blocos na altura da base da porta, e
 * blocos no seu entorno naquela mesma altura" e "mensurar apenas as laterais das estruturas até uma distancia de 16 blocos").
 */
public class GradeSidesGameTest implements FabricGameTest {

    /** A obra que nasce 6 blocos abaixo, a quatro colunas, cavava o chão colado na casa pronta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_sides_neighbour", tickLimit = 60)
    public void aLowerNeighbourDoesNotDigTheGroundBesideTheHouse(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 1_510_000, (x, z) -> x <= 8 ? 16 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        List<UUID> houses = new ArrayList<>(List.of(GradeRampGameTest.house(world, colonyId, base, 2, 12, 16)));

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);
                context.assertTrue(ring(world, base, 2, 12, 16) == null, "antes da obra: " + ring(world, base, 2, 12, 16));

                houses.add(GradeRampGameTest.house(world, colonyId, base, 11, 12, 10));
                GradeRampGameTest.apply(world, colony);

                context.assertTrue(ring(world, base, 2, 12, 16) == null, "Regra 686, casa alta: " + ring(world, base, 2, 12, 16));
                context.assertTrue(ring(world, base, 11, 12, 10) == null, "Regra 686, casa baixa: " + ring(world, base, 11, 12, 10));

                int[] row = {height(world, base, 7, 14), height(world, base, 8, 14), height(world, base, 9, 14), height(world, base, 10, 14)};

                context.assertTrue(row[0] == 16 && row[1] == 15 && row[2] == 11 && row[3] == 10,
                        "Regra 687: o vão ficou " + java.util.Arrays.toString(row));
            } finally {
                forget(world, colonyId, base, houses);
            }

            context.complete();
        });
    }

    /** Regra 765: o morro entre duas casas sai até a altura delas, e o vão fica reto de uma à outra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_sides_gap", tickLimit = 60)
    public void theGroundIsFlatFromOneHouseToTheNext(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 1_530_000, (x, z) -> x < 14 || x > 18 ? 10 : 13);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        List<UUID> houses = List.of(GradeRampGameTest.house(world, colonyId, base, 1, 12, 10),
                GradeRampGameTest.house(world, colonyId, base, 26, 12, 10));

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);

                for (int x = 6; x < 26; x++) {
                    context.assertTrue(height(world, base, x, 14) == 10,
                            "Regra 765: entre as casas o chão em " + x + " ficou em " + height(world, base, x, 14));
                }
            } finally {
                forget(world, colonyId, base, houses);
            }

            context.complete();
        });
    }

    /** O calombo e o buraco a mais de 16 blocos da casa ficam; o que está perto sai. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_sides_reach", tickLimit = 60)
    public void theGroundBeyondSixteenBlocksIsLeftAlone(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 1_520_000, (x, z) -> (x == 28 || x == 12) && z >= 8 && z <= 9 ? 12 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        List<UUID> houses = List.of(GradeRampGameTest.house(world, colonyId, base, 2, 6, 10));

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);

                context.assertTrue(height(world, base, 12, 8) == 10, "Regra 685: o calombo perto da casa ficou em "
                        + height(world, base, 12, 8));
                context.assertTrue(height(world, base, 28, 8) == 12, "Regra 685: o calombo a 22 blocos da casa foi a "
                        + height(world, base, 28, 8));
            } finally {
                forget(world, colonyId, base, houses);
            }

            context.complete();
        });
    }

    /** A vizinha é 4 blocos mais alta, a três colunas da porta: o plano erguia a segunda coluna e a limpeza da porta a tirava, sem fim. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_sides_landing", tickLimit = 60)
    public void thePlanAndTheDoorClearingAgreeOnTheLanding(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 1_530_000, (x, z) -> z <= 13 ? 10 : 14);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        List<UUID> houses = List.of(GradeRampGameTest.house(world, colonyId, base, 12, 8, 10),
                GradeRampGameTest.house(world, colonyId, base, 12, 16, 14));

        context.waitAndRun(2, () -> {
            try {
                context.assertTrue(height(world, base, 14, 14) == 14, "a arena nasceu sem a subida: o teste não mede nada");

                for (int day = 0; day < 3; day++) {
                    DoorClearing.pass(world, colony);
                    GradeRampGameTest.apply(world, colony);
                    GradeWork.forget(colonyId);
                }

                context.assertTrue(height(world, base, 14, 13) == 10 && height(world, base, 14, 14) == 10,
                        "Regra 688: a frente da porta ficou em " + height(world, base, 14, 13) + " e " + height(world, base, 14, 14));
                context.assertTrue(DoorClearing.pass(world, colony) == 0, "Regra 688: a limpeza da porta desfez o plano");
            } finally {
                forget(world, colonyId, base, houses);
            }

            context.complete();
        });
    }

    /** A primeira coluna colada na casa de 5 por 5 fora da altura {@code level}, ou nulo. */
    private static @org.jspecify.annotations.Nullable String ring(ServerWorld world, BlockPos base, int minX, int minZ, int level) {
        for (int x = minX - 1; x <= minX + 5; x++) {
            for (int z = minZ - 1; z <= minZ + 5; z++) {
                boolean inside = x >= minX && x < minX + 5 && z >= minZ && z < minZ + 5;

                if (!inside && height(world, base, x, z) != level) {
                    return "o chão em " + x + "," + z + " está em " + height(world, base, x, z) + ", e a base em " + level;
                }
            }
        }

        return null;
    }

    private static int height(ServerWorld world, BlockPos base, int x, int z) {
        return GradeRampGameTest.top(world, base.getX() + x, base.getZ() + z) - base.getY();
    }

    private static void forget(ServerWorld world, UUID colonyId, BlockPos base, List<UUID> houses) {
        houses.forEach(VillageColonyMod.BUILDINGS::remove);
        GradeWork.forget(colonyId);
        GradeRampGameTest.force(world, base, false);
    }
}
