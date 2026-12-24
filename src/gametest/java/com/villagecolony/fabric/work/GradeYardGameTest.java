package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Regras 612, 613 e 617 (autor 2026-12-24, jogo da 0.4.298): o chão em volta das estruturas fica plano em 3 blocos, a rua desce
 * até o curral grande e a porta sem caminho a pé vem antes de tudo na fila do Zelador.
 */
public class GradeYardGameTest implements FabricGameTest {

    /** Regra 613: uma casa sozinha ao pé de um morro de 4 tem 3 colunas na altura da base, e só depois os degraus. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_yard_hill", tickLimit = 60)
    public void theHillBesideALoneHouseStartsThreeBlocksAway(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_410_000, (x, z) -> x >= 17 ? 14 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID house = GradeRampGameTest.house(world, colonyId, base, 12, 12, 10);

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey plan = GradeSurvey.read(world, colony).orElseThrow();

                GradeRampGameTest.apply(world, colony);

                StringBuilder row = new StringBuilder();

                for (int x = 17; x <= 24; x++) {
                    row.append(height(world, base, x, 14)).append(' ');
                }

                context.assertTrue(row.toString().startsWith("10 10 10 11 12 13 14 "),
                        "Regra 613: do lado da casa para o morro o chão ficou em " + row);

                // Só perto da casa: longe dela o vale fica como é (Regra 598).
                String wall = GradeRampGameTest.wall(world, plan, base, 0, 28);

                context.assertTrue(wall == null, "Regra 586: sobrou " + wall);
            } finally {
                forget(world, colonyId, base, house);
            }

            context.complete();
        });
    }

    /** Regra 612: a rua calçada a 2 blocos da cerca, 3 acima dela, desce ao nível do curral e sobe em degraus de 1. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_yard_pen", tickLimit = 60)
    public void theStreetBesideTheLargePenGoesDownToItsLevel(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_420_000, (x, z) -> x >= 17 ? 13 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID pen = UUID.randomUUID();

        VillageColonyMod.BUILDINGS.register(new Building(pen, colonyId, PenPlans.MODEL,
                MinecraftTypeAdapter.toColonyPos(base.add(8, 10, 12)), MinecraftTypeAdapter.toColonyPos(base.add(16, 13, 20))));
        for (int x = 8; x <= 16; x++) {
            for (int z = 12; z <= 20; z++) {
                if (x == 8 || x == 16 || z == 12 || z == 20) {
                    world.setBlockState(base.add(x, 11, z), Blocks.OAK_FENCE.getDefaultState());
                }
            }
        }

        List<ColonyPos> street = IntStream.range(0, GradeRampGameTest.SIDE)
                .mapToObj(z -> MinecraftTypeAdapter.toColonyPos(base.add(18, 13, z))).toList();

        street.forEach(at -> world.setBlockState(MinecraftTypeAdapter.toBlockPos(at), Blocks.DIRT_PATH.getDefaultState()));
        road(world, colonyId, street);

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);

                for (int x = 17; x <= 19; x++) {
                    for (int z = 12; z <= 20; z++) {
                        context.assertTrue(height(world, base, x, z) == 10, "Regra 612: a " + (x - 16)
                                + " blocos da cerca do curral, em z " + z + ", o chão ficou em " + height(world, base, x, z));
                    }
                }
                for (int z = 1; z < GradeRampGameTest.SIDE; z++) {
                    int step = Math.abs(height(world, base, 18, z) - height(world, base, 18, z - 1));

                    context.assertTrue(step <= 1, "Regra 612: a rua tem degrau de " + step + " em z " + z);
                }
                context.assertTrue(height(world, base, 18, 0) == 13 && world.getBlockState(base.add(18, 10, 16))
                        .isOf(Blocks.DIRT_PATH), "Regra 612: a rua perdeu a altura longe do curral ou o caminho ao lado dele");
            } finally {
                forget(world, colonyId, base, pen);
            }

            context.complete();
        });
    }

    /** Regra 617: a porta no alto do paredão não tem caminho a pé; a escada dela até a rua vem na frente da fila. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_yard_door", tickLimit = 60)
    public void theStairToTheDoorWithoutAWayComesFirst(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 2_430_000, (x, z) -> x >= 14 ? 14 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID high = GradeRampGameTest.house(world, colonyId, base, 24, 12, 14);
        UUID low = GradeRampGameTest.house(world, colonyId, base, 2, 12, 10);

        road(world, colonyId, IntStream.rangeClosed(1, 10)
                .mapToObj(x -> MinecraftTypeAdapter.toColonyPos(base.add(x, 10, 20))).toList());

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey plan = GradeSurvey.read(world, colony).orElseThrow();
                Map<Long, Integer> first = new HashMap<>();

                plan.work().stream().filter(item -> item[3] == GradeOrder.FRONT)
                        .forEach(item -> first.put(key(item[0] - base.getX(), item[1] - base.getZ()), item[2] - base.getY()));

                context.assertTrue(plan.closedDoors() == 1, "Regra 617: o plano contou " + plan.closedDoors()
                        + " portas sem caminho a pé, e a arena tem uma");
                context.assertTrue(walks(world, base, first, 26, 17, 10, 20), "Regra 617: feita a frente da fila ("
                        + first.size() + " colunas), a porta do alto continua sem caminho até a rua");
                context.assertTrue(first.size() < 60, "Regra 617: " + first.size() + " colunas passaram na frente por uma porta");
                GradeRampGameTest.apply(world, colony);
                GradeWork.forget(colonyId);
                context.assertTrue(GradeSurvey.read(world, colony).orElseThrow().closedDoors() == 0,
                        "Regra 617: com a escada pronta, a porta ainda conta como sem caminho");
            } finally {
                forget(world, colonyId, base, high);
                VillageColonyMod.BUILDINGS.remove(low);
            }

            context.complete();
        });
    }

    /** Se dá para ir a pé, em degraus de 1, com as colunas de {@code planned} já na altura do plano. */
    private static boolean walks(ServerWorld world, BlockPos base, Map<Long, Integer> planned, int fromX, int fromZ, int toX,
                                 int toZ) {
        ArrayDeque<int[]> open = new ArrayDeque<>(List.of(new int[] {fromX, fromZ}));
        Set<Long> seen = new HashSet<>(Set.of(key(fromX, fromZ)));

        while (!open.isEmpty()) {
            int[] at = open.remove();

            if (at[0] == toX && at[1] == toZ) {
                return true;
            }

            for (int[] side : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = at[0] + side[0];
                int z = at[1] + side[1];

                if (x >= 0 && z >= 0 && x < GradeRampGameTest.SIDE && z < GradeRampGameTest.SIDE
                        && Math.abs(planned.getOrDefault(key(x, z), height(world, base, x, z))
                        - planned.getOrDefault(key(at[0], at[1]), height(world, base, at[0], at[1]))) <= 1
                        && seen.add(key(x, z))) {
                    open.add(new int[] {x, z});
                }
            }
        }

        return false;
    }

    private static long key(int x, int z) {
        return x * 1_000L + z;
    }

    private static int height(ServerWorld world, BlockPos base, int x, int z) {
        return GradeRampGameTest.top(world, base.getX() + x, base.getZ() + z) - base.getY();
    }

    private static void road(ServerWorld world, UUID colonyId, List<ColonyPos> street) {
        ColonySavedData.get(world.getServer()).roadGraphs().update(colonyId, new RoadGraph(
                List.of(new RoadGraph.Node(street.getFirst(), Set.of(RoadGraph.Role.HUB)),
                        new RoadGraph.Node(street.getLast(), Set.of(RoadGraph.Role.ENDPOINT))),
                List.of(new RoadGraph.Edge(street.getFirst(), street.getLast(), street, RoadGraph.RoadClass.PRIMARY))));
    }

    private static void forget(ServerWorld world, UUID colonyId, BlockPos base, UUID building) {
        VillageColonyMod.BUILDINGS.remove(building);
        GradeWork.forget(colonyId);
        GradeRampGameTest.force(world, base, false);
    }
}
