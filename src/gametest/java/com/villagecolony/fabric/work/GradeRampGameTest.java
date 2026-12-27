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
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.UUID;
import java.util.function.IntBinaryOperator;

/**
 * Regras 586 a 589 (autor 2026-12-22, jogo da 0.4.294: "que todo terreno da vila seja acessível ao máximo por blocos de 1
 * de altura"): executado o plano, nenhum par de colunas vizinhas dele tem degrau maior que 1.
 */
public class GradeRampGameTest implements FabricGameTest {

    static final int SIDE = 32;

    static BlockPos arena(TestContext context, int away, IntBinaryOperator top) {
        ServerWorld world = context.getWorld();
        BlockPos drawn = context.getAbsolutePos(BlockPos.ORIGIN).add(away, 20, 2_600_000);
        // Sempre no canto de um quadrado da Regra 599: o servidor sorteia a posição, e a grade de 4 em 4 mudaria o caso medido.
        BlockPos base = drawn.add(-Math.floorMod(drawn.getX(), 4), 0, -Math.floorMod(drawn.getZ(), 4));

        force(world, base, true);

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                int height = top.applyAsInt(x, z);

                for (int y = 0; y <= 26; y++) {
                    world.setBlockState(base.add(x, y, z), (y > height ? Blocks.AIR : y == height ? Blocks.GRASS_BLOCK
                            : y == 0 ? Blocks.STONE : Blocks.DIRT).getDefaultState());
                }
            }
        }

        return base;
    }

    static void force(ServerWorld world, BlockPos base, boolean forced) {
        for (int cx = (base.getX() >> 4) - 1; cx <= ((base.getX() + SIDE) >> 4) + 1; cx++) {
            for (int cz = (base.getZ() >> 4) - 1; cz <= ((base.getZ() + SIDE) >> 4) + 1; cz++) {
                world.setChunkForced(cx, cz, forced);
            }
        }
    }

    static Colony colony(UUID id, BlockPos base) {
        Colony colony = Colony.create(id, MinecraftTypeAdapter.toColonyPos(base.add(4, 1, 4)));

        colony.restoreBounds(new VillageBounds(base.getX(), base.getY(), base.getZ(), base.getX() + SIDE - 1,
                base.getY() + 30, base.getZ() + SIDE - 1));

        return colony;
    }

    /** Uma casa maciça de 3 de altura, com a porta no meio do lado sul e a porta no chão de {@code floor}. */
    static UUID house(ServerWorld world, UUID colonyId, BlockPos base, int minX, int minZ, int floor) {
        for (int x = minX; x < minX + 5; x++) {
            for (int z = minZ; z < minZ + 5; z++) {
                for (int y = floor + 1; y <= floor + 3; y++) {
                    world.setBlockState(base.add(x, y, z), Blocks.BRICKS.getDefaultState());
                }
            }
        }

        BlockPos door = base.add(minX + 2, floor + 1, minZ + 4);

        world.setBlockState(door, Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        world.setBlockState(door.up(), Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH)
                .with(DoorBlock.HALF, DoubleBlockHalf.UPPER));

        UUID id = UUID.randomUUID();

        VillageColonyMod.BUILDINGS.register(new Building(id, colonyId, ResourceId.vanilla("house"),
                MinecraftTypeAdapter.toColonyPos(base.add(minX, floor, minZ)),
                MinecraftTypeAdapter.toColonyPos(base.add(minX + 4, floor + 3, minZ + 4))));

        return id;
    }

    /** O primeiro degrau maior que 1 entre colunas do plano no chão de agora, ou nulo. */
    static String wall(ServerWorld world, GradeSurvey.Survey plan, BlockPos base) {
        return wall(world, plan, base, 0, SIDE);
    }

    /** O mesmo, só entre {@code fromZ} e {@code toZ}, sem contar o último. */
    static String wall(ServerWorld world, GradeSurvey.Survey plan, BlockPos base, int fromZ, int toZ) {
        for (int x = 0; x < SIDE; x++) {
            for (int z = fromZ; z < toZ; z++) {
                for (int[] side : new int[][] {{1, 0}, {0, 1}}) {
                    int ax = base.getX() + x;
                    int az = base.getZ() + z;
                    int bx = ax + side[0];
                    int bz = az + side[1];

                    if (plan.kind(ax, az) == GradePlan.Kind.OUT || plan.kind(bx, bz) == GradePlan.Kind.OUT) {
                        continue;
                    }

                    int step = Math.abs(top(world, ax, az) - top(world, bx, bz));

                    if (step > 1) {
                        return "degrau de " + step + " entre " + x + "," + z + " e " + (x + side[0]) + "," + (z + side[1]);
                    }
                }
            }
        }

        return null;
    }

    static int top(ServerWorld world, int x, int z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    static void apply(ServerWorld world, Colony colony) {
        for (int round = 0; round < 60; round++) {
            GradeWork.apply(world, colony, 64);
        }
    }

    /** Com uma casa a até 12 blocos; o vale longe das casas fica como é (Regra 598, {@link GradeLayersGameTest}). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_ramp_ravine", tickLimit = 60)
    public void theRavineTheCutLimitKeepsBecomesARamp(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = arena(context, 2_100_000, (x, z) -> x >= 16 && x <= 19 ? 12 : 20);
        Colony colony = colony(colonyId, base);
        UUID house = house(world, colonyId, base, 9, 12, 20);

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey plan = GradeSurvey.read(world, colony).orElseThrow();

                context.assertTrue(wall(world, plan, base) != null, "a arena nasceu sem parede: o teste não mede nada");
                apply(world, colony);

                String wall = wall(world, plan, base, 0, 20);

                context.assertTrue(wall == null, "Regra 586: sobrou " + wall);
                context.assertTrue(top(world, base.getX() + 14, base.getZ() + 16) == base.getY() + 20,
                        "Regra 556: o platô ao lado da ravina desceu");
            } finally {
                VillageColonyMod.BUILDINGS.remove(house);
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    /**
     * Regras 686 e 687: duas casas a 2 colunas e 5 de altura. A escada não cabe entre elas: cada uma guarda o chão na base, com o
     * muro no meio, e o caminho entre as duas portas passa pela frente, em degraus de 1.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_ramp_houses", tickLimit = 60)
    public void twoCloseHousesOfDifferentHeightsKeepTheirBases(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = arena(context, 2_150_000, (x, z) -> x >= 16 ? 15 : 10);
        Colony colony = colony(colonyId, base);
        UUID low = house(world, colonyId, base, 9, 12, 10);
        UUID high = house(world, colonyId, base, 16, 12, 15);

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey plan = GradeSurvey.read(world, colony).orElseThrow();

                context.assertTrue(plan.doors() == 2, "o teste esperava duas portas e leu " + plan.doors());
                context.assertTrue(!plan.conflicts().isEmpty(), "as duas casas não brigam: o teste não mede nada");
                apply(world, colony);

                context.assertTrue(top(world, base.getX() + 14, base.getZ() + 14) == base.getY() + 10
                        && top(world, base.getX() + 15, base.getZ() + 14) == base.getY() + 15,
                        "Regra 687: o chão entre as casas saiu da base de uma delas");

                for (int x = 9; x < 20; x++) {
                    int step = Math.abs(top(world, base.getX() + x, base.getZ() + 20) - top(world, base.getX() + x + 1, base.getZ() + 20));

                    context.assertTrue(step <= 1, "Regra 686: degrau de " + step + " na frente das casas, em " + x + ",20");
                }

                context.assertTrue(top(world, base.getX() + 11, base.getZ() + 17) == base.getY() + 10
                        && top(world, base.getX() + 18, base.getZ() + 17) == base.getY() + 15,
                        "Regra 587: a frente de porta saiu da altura dela");
            } finally {
                VillageColonyMod.BUILDINGS.remove(low);
                VillageColonyMod.BUILDINGS.remove(high);
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    /** Regra 588: feita uma parte do plano, a leitura seguinte pede as mesmas alturas, e a fila só encolhe. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_ramp_stands", tickLimit = 60)
    public void theTargetStandsWhileTheGroundIsLevelled(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        // Ondas de 5 blocos de altura: a média do chão muda a cada pedaço nivelado.
        BlockPos base = arena(context, 2_200_000, (x, z) -> 12 + (int) Math.round(4 * Math.sin(x / 2.5) + 3 * Math.cos(z / 2.0)));
        Colony colony = colony(colonyId, base);

        context.waitAndRun(2, () -> {
            try {
                GradeWork.apply(world, colony, 0);

                GradeSurvey.Survey first = GradeSurvey.read(world, colony).orElseThrow();

                GradeWork.apply(world, colony, first.pending() / 2);

                GradeSurvey.Survey second = GradeSurvey.read(world, colony).orElseThrow();
                int moved = 0;

                for (int x = 0; x < SIDE; x++) {
                    for (int z = 0; z < SIDE; z++) {
                        moved += first.targets()[x][z] != second.targets()[x][z] ? 1 : 0;
                    }
                }

                context.assertTrue(first.pending() > 100, "só " + first.pending() + " colunas a mexer: o teste não mede nada");
                context.assertTrue(moved == 0, "Regra 588: o alvo de " + moved + " colunas mudou no meio do trabalho");
                context.assertTrue(second.pending() < first.pending(), "Regra 588: a fila não encolheu: " + first.pending()
                        + " e depois " + second.pending());
            } finally {
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }

    /** Regra 589: a árvore na beira do paredão que o plano corta não fica em cima de uma coluna de terra. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_ramp_tree", tickLimit = 60)
    public void theGroundAroundATreeStaysWithinOneBlockOfItsBase(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        // Um paredão de 10, com a árvore na beira de cima: o plano o corta em encosta.
        BlockPos base = arena(context, 2_250_000, (x, z) -> x >= 15 ? 20 : 10);
        Colony colony = colony(colonyId, base);
        UUID house = house(world, colonyId, base, 2, 22, 10);

        for (int y = 21; y <= 25; y++) {
            world.setBlockState(base.add(16, y, 16), Blocks.OAK_LOG.getDefaultState());
        }

        context.waitAndRun(2, () -> {
            try {
                apply(world, colony);

                for (Direction side : Direction.Type.HORIZONTAL) {
                    BlockPos beside = base.add(16, 0, 16).offset(side);
                    int height = top(world, beside.getX(), beside.getZ()) - base.getY();

                    context.assertTrue(height >= 19 && height <= 21, "Regra 589: o chão a " + side.asString()
                            + " da árvore ficou em " + height + ", com a base dela em 20");
                }

                String wall = wall(world, GradeSurvey.read(world, colony).orElseThrow(), base, 19, SIDE);

                context.assertTrue(wall == null, "Regra 589: sobrou " + wall);
                context.assertTrue(world.getBlockState(base.add(16, 21, 16)).isOf(Blocks.OAK_LOG), "a árvore saiu do lugar");
            } finally {
                for (int y = 21; y <= 25; y++) {
                    world.setBlockState(base.add(16, y, 16), Blocks.AIR.getDefaultState());
                }
                VillageColonyMod.BUILDINGS.remove(house);
                GradeWork.forget(colonyId);
                force(world, base, false);
            }

            context.complete();
        });
    }
}
