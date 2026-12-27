package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.RoadGraph;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.data.save.ColonySavedData;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** O chão pronto fica e a porta é medida no mundo — Regras 650 a 654, ADR-093 (opção B do autor, 24-12, jogo da 0.4.304). */
public class GradeSettledGameTest implements FabricGameTest {

    private static final int SIDE = GradeRampGameTest.SIDE;

    /** Regra 650: o bloco que o jogador cava na frente da porta não baixa o chão em volta da casa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_settled_level", tickLimit = 60)
    public void aBlockDugAtTheDoorDoesNotLowerTheHouse(TestContext context) {
        Scene scene = new Scene(context, 3_810_000, 10);
        UUID house = scene.house(12, 12, 10);

        scene.run(() -> {
            scene.apply();
            BlockPos front = scene.base.add(14, 10, 17);
            scene.world.setBlockState(front, Blocks.AIR.getDefaultState());
            GradeSurvey.Survey after = scene.read();

            context.assertTrue(after.isFront(front.getX(), front.getZ()), "a coluna cavada não é a frente: o teste não mede nada");
            context.assertTrue(after.target(front.getX() - 4, front.getZ()) == scene.base.getY() + 10,
                    "Regra 650: a casa inteira desceu com o bloco cavado na porta");
        }, house);
    }

    /** Regra 651: a obra nova ajusta o chão dela, e a coluna que o Zelador já acabou não volta atrás. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_settled_columns", tickLimit = 80)
    public void aNewHouseDoesNotUndoTheFinishedGround(TestContext context) {
        Scene scene = new Scene(context, 3_840_000,
                (x, z) -> 12 + (int) Math.round(4 * Math.sin(x / 2.5) + 3 * Math.cos(z / 2.0)));
        UUID first = scene.house(3, 3, 12);
        List<UUID> houses = new ArrayList<>(List.of(first));

        scene.run(() -> {
            int[][] start = scene.tops();
            scene.apply();
            int[][] done = scene.tops();
            houses.add(scene.house(18, 14, 12));
            scene.apply();
            int[][] end = scene.tops();
            int back = 0;
            int moved = 0;

            for (int x = 0; x < SIDE; x++) {
                for (int z = 0; z < SIDE; z++) {
                    // Até 8 blocos da obra nova o chão é dela (Regra 708).
                    if (x >= 10 && x <= 30 && z >= 6 && z <= 26) {
                        continue;
                    }
                    moved += done[x][z] != start[x][z] ? 1 : 0;
                    // A que foi à altura das duas casas é do vão novo entre elas (Regra 765).
                    back += end[x][z] == scene.base.getY() + 12 ? 0 : Integer.signum(done[x][z] - start[x][z]) * Integer.signum(end[x][z] - done[x][z]) < 0 ? 1 : 0;
                }
            }

            context.assertTrue(moved > 100, "só " + moved + " colunas niveladas: o teste não mede nada");
            context.assertTrue(back == 0, "Regra 651: " + back + " de " + moved + " colunas prontas voltaram atrás com a obra nova");
        }, houses);
    }

    /** Regra 652: a porta com o chão 2 abaixo da soleira ganha chão na altura da soleira, e conta como sem acesso até lá. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_settled_sunk", tickLimit = 60)
    public void theGroundRisesToADoorThatHangs(TestContext context) {
        Scene scene = new Scene(context, 3_870_000, 10);
        UUID house = scene.house(12, 12, 12);
        scene.street(24);

        scene.run(() -> {
            BlockPos front = scene.base.add(14, 10, 17);
            GradeSurvey.Survey before = scene.read();

            context.assertTrue(before.closedDoors() == 1, "Regra 652: a porta 2 blocos acima do chão contou como aberta");
            scene.apply();
            int top = GradeRampGameTest.top(scene.world, front.getX(), front.getZ()) - scene.base.getY();

            context.assertTrue(top == 12, "Regra 743: a frente da porta ficou na altura " + top + ", e a soleira é 12");
            context.assertTrue(scene.read().closedDoors() == 0, "Regra 652: a porta continua sem acesso depois do nivelamento");
        }, house);
    }

    /** Regra 743: a porta com o chão 1 abaixo da soleira também ganha chão rente: o aldeão bate a cabeça na verga ao pular. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_settled_sill", tickLimit = 60)
    public void theGroundRisesToASillOneBlockUp(TestContext context) {
        Scene scene = new Scene(context, 3_990_000, 10);
        UUID house = scene.house(12, 12, 11);
        scene.street(24);

        scene.run(() -> {
            BlockPos front = scene.base.add(14, 10, 17);

            context.assertTrue(scene.read().closedDoors() == 1, "Regra 743: a porta 1 bloco acima do chão contou como aberta");
            scene.apply();
            int top = GradeRampGameTest.top(scene.world, front.getX(), front.getZ()) - scene.base.getY();

            context.assertTrue(top == 11, "Regra 743: a frente da porta ficou na altura " + top + ", e a soleira é 11");
            context.assertTrue(scene.read().closedDoors() == 0, "Regra 743: a porta continua sem acesso depois do nivelamento");
        }, house);
    }

    /** Regra 653: o beiral do telhado não é o chão da porta; o plano e a crônica dão a mesma resposta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_settled_eave", tickLimit = 60)
    public void aDoorUnderTheEaveIsOpenInBothCounts(TestContext context) {
        Scene scene = new Scene(context, 3_900_000, 10);
        UUID house = scene.house(12, 12, 10);
        scene.street(24);

        for (int x = 11; x <= 17; x++) {
            for (int z = 17; z <= 18; z++) {
                scene.world.setBlockState(scene.base.add(x, 14, z), Blocks.OAK_PLANKS.getDefaultState());
            }
        }

        scene.run(() -> {
            GradeWork.apply(scene.world, scene.colony, 0);
            int plan = scene.read().closedDoors();

            context.assertTrue(plan == 0, "Regra 653: o plano leu o beiral como chão e fechou " + plan + " porta(s)");
            context.assertTrue(scene.chronicle() == 0, "Regra 653: a crônica fechou " + scene.chronicle() + " porta(s) aberta(s)");

            // Um muro em volta da frente fecha a porta de verdade, e as duas contas veem.
            for (int[] at : new int[][] {{13, 17}, {13, 18}, {13, 19}, {14, 19}, {15, 19}, {15, 18}, {15, 17}}) {
                for (int y = 11; y <= 13; y++) {
                    scene.world.setBlockState(scene.base.add(at[0], y, at[1]), Blocks.STONE_BRICKS.getDefaultState());
                }
            }
            GradeWork.apply(scene.world, scene.colony, 0);
            context.assertTrue(scene.read().closedDoors() == 1 && scene.chronicle() == 1,
                    "Regra 653: com o muro o plano contou " + scene.read().closedDoors() + " e a crônica " + scene.chronicle());
        }, house);
    }

    /** Regra 653: com a saída reta tapada, a entrada fica do lado de fora, e não dentro da casa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_settled_bell", tickLimit = 40)
    public void aBlockInTheWayDoesNotMoveTheEntranceIndoors(TestContext context) {
        Scene scene = new Scene(context, 3_930_000, 10);
        ServerWorld world = scene.world;
        BlockPos base = scene.base;

        scene.run(() -> {
            // Casa oca com a varanda dentro da caixa; a porta olha para fora, como em casas da vila gerada.
            for (int x = 10; x <= 16; x++) {
                for (int z = 10; z <= 16; z++) {
                    boolean wall = x == 10 || x == 16 || z == 10 || z == 16;
                    for (int y = 11; y <= 14; y++) {
                        world.setBlockState(base.add(x, y, z), (wall || y == 14 ? Blocks.BRICKS : Blocks.AIR).getDefaultState());
                    }
                    world.setBlockState(base.add(x, 10, z), Blocks.SMOOTH_SANDSTONE.getDefaultState());
                }
            }
            for (int x = 10; x <= 16; x++) {
                world.setBlockState(base.add(x, 10, 17), Blocks.SMOOTH_SANDSTONE.getDefaultState());
                world.setBlockState(base.add(x, 10, 18), Blocks.SMOOTH_SANDSTONE.getDefaultState());
            }
            BlockState door = Blocks.OAK_DOOR.getDefaultState().with(net.minecraft.block.DoorBlock.FACING,
                    net.minecraft.util.math.Direction.SOUTH);
            world.setBlockState(base.add(13, 11, 16), door);
            world.setBlockState(base.add(13, 12, 16), door.with(net.minecraft.block.DoorBlock.HALF,
                    net.minecraft.block.enums.DoubleBlockHalf.UPPER));
            world.setBlockState(base.add(13, 11, 19), Blocks.BELL.getDefaultState());

            List<BlockPos> fronts = DoorFronts.of(world, base.add(10, 10, 10), base.add(16, 14, 18));

            context.assertTrue(fronts.size() == 1 && fronts.getFirst().getZ() > base.getZ() + 16,
                    "Regra 653: a entrada foi parar dentro da casa: " + fronts.stream().map(at -> at.subtract(base)).toList());
        }, List.of());
    }

    /** Regra 654: o degrau de 2 na linha do grafo vem antes do resto da rua e dos outros anéis. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_settled_steps", tickLimit = 40)
    public void theStepThatStopsTheStreetComesFirst(TestContext context) {
        Scene scene = new Scene(context, 3_960_000, (x, z) -> x >= 24 ? 13 : x >= 6 && x <= 8 ? 11 : 10);
        List<ColonyPos> street = new ArrayList<>();
        for (int x = 1; x <= 30; x++) {
            street.add(MinecraftTypeAdapter.toColonyPos(scene.base.add(x, 10, 5)));
        }
        ColonySavedData.get(scene.world.getServer()).roadGraphs().update(scene.id, new RoadGraph(
                List.of(new RoadGraph.Node(street.getFirst(), Set.of(RoadGraph.Role.HUB)),
                        new RoadGraph.Node(street.getLast(), Set.of(RoadGraph.Role.ENDPOINT))),
                List.of(new RoadGraph.Edge(street.getFirst(), street.getLast(), street, RoadGraph.RoadClass.PRIMARY))));

        scene.run(() -> {
            List<int[]> work = scene.read().work();
            int[] first = work.getFirst();

            context.assertTrue(first[3] == GradeOrder.FRONT && Math.abs(first[0] - scene.base.getX() - 24) <= 1
                            && first[1] == scene.base.getZ() + 5,
                    "Regra 654: a primeira coluna foi " + (first[0] - scene.base.getX()) + "," + (first[1] - scene.base.getZ())
                            + " na ordem " + first[3]);
        }, List.of());
    }

    private static final class Scene {

        final TestContext context;
        final ServerWorld world;
        final BlockPos base;
        final UUID id = UUID.randomUUID();
        final Colony colony;

        Scene(TestContext context, int away, int height) {
            this(context, away, (x, z) -> height);
        }

        Scene(TestContext context, int away, java.util.function.IntBinaryOperator top) {
            this.context = context;
            world = context.getWorld();
            base = GradeRampGameTest.arena(context, away, top);
            colony = GradeRampGameTest.colony(id, base);
        }

        UUID house(int minX, int minZ, int floor) {
            return GradeRampGameTest.house(world, id, base, minX, minZ, floor);
        }

        /** Uma rua de caminho de ponta a ponta da arena, na linha {@code z}. */
        void street(int z) {
            for (int x = 0; x < SIDE; x++) {
                world.setBlockState(base.add(x, 10, z), Blocks.DIRT_PATH.getDefaultState());
            }
        }

        GradeSurvey.Survey read() {
            return GradeSurvey.read(world, colony).orElseThrow();
        }

        void apply() {
            GradeRampGameTest.apply(world, colony);
        }

        int[][] tops() {
            int[][] tops = new int[SIDE][SIDE];
            for (int x = 0; x < SIDE; x++) {
                for (int z = 0; z < SIDE; z++) {
                    tops[x][z] = GradeRampGameTest.top(world, base.getX() + x, base.getZ() + z);
                }
            }
            return tops;
        }

        /** As portas sem caminho na conta da crônica, com a rua de {@link #street}. */
        int chronicle() {
            TerrainChronicleCapture.Layout plain = TerrainChronicleCapture.layout(world, colony);
            List<ColonyPos> road = new ArrayList<>();
            for (int x = 0; x < SIDE; x++) {
                road.add(MinecraftTypeAdapter.toColonyPos(base.add(x, 10, 24)));
            }
            TerrainChronicleCapture.Layout layout = new TerrainChronicleCapture.Layout(plain.bounds(), plain.center(),
                    plain.structures(), true, road, null);
            TerrainChronicleCapture.Column[] columns = new TerrainChronicleCapture.Column[(int) layout.size()];
            HashMap<BlockState, String> names = new HashMap<>();
            for (int index = 0; index < columns.length; index++) {
                columns[index] = TerrainChronicleCapture.read(world, layout, index, names);
            }
            return TerrainChronicleSummary.of(layout, columns, GradeMemory.doorsOf(id)).closedDoors();
        }

        void run(Runnable body, UUID house) {
            run(body, List.of(house));
        }

        void run(Runnable body, List<UUID> houses) {
            context.waitAndRun(2, () -> {
                try {
                    body.run();
                } finally {
                    houses.forEach(VillageColonyMod.BUILDINGS::remove);
                    GradeWork.forget(id);
                    GradeRampGameTest.force(world, base, false);
                }

                context.complete();
            });
        }
    }
}
