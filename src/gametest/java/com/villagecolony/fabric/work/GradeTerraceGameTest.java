package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.GradeTerraces;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;

/**
 * Regras 592 e 593 (autor 2026-12-23, jogo da 0.4.295: "nivelar o espaço entre uma estrutura e outra"): o vão entre duas
 * casas fica em patamares, com os degraus juntos no meio, e o Zelador o termina antes da margem distante.
 */
public class GradeTerraceGameTest implements FabricGameTest {

    /** Duas casas que não se encaram, a 10 colunas uma da outra, com um morro largo de 2 blocos entre elas. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_terrace_flat", tickLimit = 60)
    public void theHillBetweenTwoHousesGoesFlat(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_300_000, (x, z) -> x >= 9 && x <= 14 && z <= 16 ? 12
                : x == 10 && z == 29 ? 12 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID one = GradeRampGameTest.house(world, colonyId, base, 2, 2, 10);
        UUID other = GradeRampGameTest.house(world, colonyId, base, 17, 9, 10);

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey plan = GradeSurvey.read(world, colony).orElseThrow();
                List<int[]> work = plan.work();
                int far = position(work, base, 10, 29);
                int gap = position(work, base, 11, 8);

                context.assertTrue(plan.doors() == 2, "o teste esperava duas portas e leu " + plan.doors());
                context.assertTrue(far >= 0 && gap >= 0, "o plano não mexe no morro (" + gap + ") ou no calombo longe (" + far + ")");
                context.assertTrue(gap < far, "Regra 593: a margem distante veio antes do vão entre as casas");
                context.assertTrue(work.get(far)[3] % GradeOrder.RING_SPAN == GradeOrder.FAR, "o calombo longe entrou na ordem " + work.get(far)[3]);

                GradeRampGameTest.apply(world, colony);

                for (int x = 7; x <= 16; x++) {
                    for (int z = 0; z <= 16; z++) {
                        if (!isGap(x, z, 2)) {
                            continue;
                        }

                        int height = GradeRampGameTest.top(world, base.getX() + x, base.getZ() + z) - base.getY();

                        context.assertTrue(height == 10, "Regra 592: o vão entre as casas ficou em " + height + " em " + x + "," + z);
                    }
                }

                String wall = GradeRampGameTest.wall(world, plan, base);

                context.assertTrue(wall == null, "Regra 586: sobrou " + wall);
            } finally {
                forget(world, colonyId, base, one, other);
            }

            context.complete();
        });
    }

    /** A encosta de um degrau a cada três colunas vira dois patamares: o chão ao lado de cada casa fica na altura dela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_terrace_stair", tickLimit = 60)
    public void theSlopeBetweenTwoHousesBecomesTwoTerraces(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_350_000, (x, z) -> 14 - Math.clamp((x - 5) / 3, 0, 4));
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID high = GradeRampGameTest.house(world, colonyId, base, 0, 2, 14);
        UUID low = GradeRampGameTest.house(world, colonyId, base, 17, 9, 10);

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey plan = GradeSurvey.read(world, colony).orElseThrow();

                GradeRampGameTest.apply(world, colony);

                int[] row = new int[12];

                for (int x = 5; x <= 16; x++) {
                    row[x - 5] = GradeRampGameTest.top(world, base.getX() + x, base.getZ() + 8) - base.getY();
                }

                String seen = java.util.Arrays.toString(row);

                context.assertTrue(row[0] == 14 && row[1] == 14 && row[2] == 14, "Regra 592: o patamar da casa alta é " + seen);
                context.assertTrue(row[9] == 10 && row[10] == 10 && row[11] == 10, "Regra 592: o patamar da casa baixa é " + seen);

                String wall = GradeRampGameTest.wall(world, plan, base);

                context.assertTrue(wall == null, "Regra 586: sobrou " + wall);

                GradeWork.forget(colonyId);

                long again = GradeSurvey.read(world, colony).orElseThrow().work().stream()
                        .filter(item -> isGap(item[0] - base.getX(), item[1] - base.getZ(), 0)).count();

                context.assertTrue(again == 0, "Regra 592: o plano refeito do zero ainda quer mexer em " + again
                        + " colunas do vão");
            } finally {
                forget(world, colonyId, base, high, low);
            }

            context.complete();
        });
    }

    /** Se a coluna está no vão entre a casa de {@code firstX}, 2 e a de 17, 9, as duas de 5 por 5. */
    private static boolean isGap(int x, int z, int firstX) {
        int one = away(x, z, firstX, 2);
        int other = away(x, z, 17, 9);

        return one > 0 && other > 0 && one + other <= GradeTerraces.MAX_GAP + 1;
    }

    private static int away(int x, int z, int minX, int minZ) {
        return Math.max(Math.max(Math.max(minX - x, x - minX - 4), Math.max(minZ - z, z - minZ - 4)), 0);
    }

    private static int position(List<int[]> work, BlockPos base, int x, int z) {
        for (int i = 0; i < work.size(); i++) {
            if (work.get(i)[0] == base.getX() + x && work.get(i)[1] == base.getZ() + z) {
                return i;
            }
        }

        return -1;
    }

    private static void forget(ServerWorld world, UUID colonyId, BlockPos base, UUID one, UUID other) {
        VillageColonyMod.BUILDINGS.remove(one);
        VillageColonyMod.BUILDINGS.remove(other);
        GradeWork.forget(colonyId);
        GradeRampGameTest.force(world, base, false);
    }
}
