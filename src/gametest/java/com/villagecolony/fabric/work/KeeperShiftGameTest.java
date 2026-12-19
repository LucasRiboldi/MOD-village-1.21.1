package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * O dia do Zelador entre a calçada e o plano de alturas — Regra 441: depois de cada vez de calçar ele nivela algumas
 * colunas; em todo bioma (Regra 443) a coluna da linha fora da altura do plano espera o nivelamento e vem primeiro na
 * fila, e o calombo de caminho na linha do grafo desce ao perfil liso; e a coluna que o nivelamento recusaria não é
 * escolhida.
 */
public class KeeperShiftGameTest implements FabricGameTest {

    private static final int SIZE = 16;

    /** A calçada não segura o Zelador o dia inteiro: a lombada sai antes de a linha de 12 passos acabar. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_shift_turns", tickLimit = 20)
    public void theKeeperLevelsBetweenPavingTurns(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 120, 1));
        ColonyFixture fixture = village(world, origin, Blocks.GRASS_BLOCK);
        Colony colony = fixture.colony();
        long before = world.getTimeOfDay();
        BlockPos bump = origin.add(12, 1, 12);
        List<PathStep> steps = new ArrayList<>();

        try {
            world.setTimeOfDay(2_000);
            world.setBlockState(bump, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);

            for (int x = 1; x <= 12; x++) {
                steps.add(new PathStep(origin.getX() + x, origin.getY(), origin.getZ() + 2, Side.EAST, 0, 0));
            }

            Entity keeper = world.getEntity(fixture.equippedWorker(context, ProfessionType.GROUNDSKEEPER, BlockPos.ORIGIN.up())
                    .villagerId());
            PathLinks.offerRepair(colony.id(), steps);
            int pavedWhenLevelled = -1;

            for (int pass = 0; pass < 300 && pavedWhenLevelled < 0; pass++) {
                besideTheWork(world, colony, keeper);
                PathPaving.pass(world, colony);
                besideTheWork(world, colony, keeper);
                GroundKeeper.pass(world, colony);

                if (top(world, bump.getX(), bump.getZ()) == origin.getY()) {
                    pavedWhenLevelled = (int) steps.stream().filter(step -> world.getBlockState(
                            new BlockPos(step.x(), step.floorY(), step.z())).isOf(Blocks.DIRT_PATH)).count();
                }
            }

            context.assertTrue(pavedWhenLevelled >= 0, "Regra 441: o Zelador não nivelou a lombada");
            context.assertTrue(pavedWhenLevelled < steps.size(),
                    "Regra 441: o Zelador só nivelou depois de calçar a linha inteira (" + pavedWhenLevelled + " passos)");
        } finally {
            world.setTimeOfDay(before);
            cleanUp(world, origin, fixture);
        }

        context.complete();
    }

    /** No deserto a coluna da linha acima do plano não é calçada torta: ela espera, e é a primeira que o Zelador nivela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_shift_desert_line", tickLimit = 20)
    public void theDesertLineIsLevelledBeforeItIsPaved(TestContext context) {
        lineIsLevelledBeforeItIsPaved(context, Blocks.SAND, "minecraft:desert");
        context.complete();
    }

    /** Regra 443: na planície também a coluna da linha acima do plano espera o nivelamento, como no deserto. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_shift_plains_line", tickLimit = 20)
    public void thePlainsLineIsLevelledBeforeItIsPaved(TestContext context) {
        lineIsLevelledBeforeItIsPaved(context, Blocks.GRASS_BLOCK, "minecraft:plains");
        context.complete();
    }

    /** Regra 443: o calombo de caminho de 1 bloco na linha do grafo desce ao nível da rua; antes ficava na altura natural. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_shift_path_bump", tickLimit = 20)
    public void aPathBumpOnTheLineComesDown(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 120, 1));
        ColonyFixture fixture = village(world, origin, Blocks.GRASS_BLOCK);
        Colony colony = fixture.colony();
        var store = com.villagecolony.data.save.ColonySavedData.get(world.getServer()).roadGraphs();
        BlockPos bump = origin.add(5, 1, 2);
        BlockPos besideTheLine = origin.add(5, 1, 9);

        try {
            List<com.villagecolony.core.type.ColonyPos> columns = new ArrayList<>();

            for (int x = 1; x <= 10; x++) {
                world.setBlockState(origin.add(x, 0, 2), Blocks.DIRT_PATH.getDefaultState(), Block.NOTIFY_LISTENERS);
                columns.add(new com.villagecolony.core.type.ColonyPos(origin.getX() + x, origin.getY(), origin.getZ() + 2));
            }

            world.setBlockState(bump.down(), Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(bump, Blocks.DIRT_PATH.getDefaultState(), Block.NOTIFY_LISTENERS);
            // Fora da linha, o caminho acompanha o chão em volta (Regra 543).
            world.setBlockState(besideTheLine.down(), Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(besideTheLine, Blocks.DIRT_PATH.getDefaultState(), Block.NOTIFY_LISTENERS);
            store.update(colony.id(), new com.villagecolony.core.construction.model.RoadGraph(List.of(
                    new com.villagecolony.core.construction.model.RoadGraph.Node(columns.get(0),
                            java.util.Set.of(com.villagecolony.core.construction.model.RoadGraph.Role.ENDPOINT)),
                    new com.villagecolony.core.construction.model.RoadGraph.Node(columns.get(9),
                            java.util.Set.of(com.villagecolony.core.construction.model.RoadGraph.Role.ENDPOINT))),
                    List.of(new com.villagecolony.core.construction.model.RoadGraph.Edge(columns.get(0), columns.get(9), columns,
                            com.villagecolony.core.construction.model.RoadGraph.RoadClass.PRIMARY))));

            GradeWork.apply(world, colony, 1_000);

            context.assertTrue(top(world, bump.getX(), bump.getZ()) == origin.getY(),
                    "Regra 443: o calombo de caminho na linha ficou em " + top(world, bump.getX(), bump.getZ()));
            context.assertTrue(world.getBlockState(bump.down()).isOf(Blocks.DIRT_PATH), "a coluna nivelada perdeu o caminho");
            context.assertTrue(top(world, besideTheLine.getX(), besideTheLine.getZ()) == origin.getY(),
                    "Regra 543: o calombo do caminho fora da linha ficou em "
                            + top(world, besideTheLine.getX(), besideTheLine.getZ()));
        } finally {
            store.update(colony.id(), new com.villagecolony.core.construction.model.RoadGraph(List.of(), List.of()));
            cleanUp(world, origin, fixture);
        }

        context.complete();
    }

    private static void lineIsLevelledBeforeItIsPaved(TestContext context, Block ground, String biome) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 120, 1));

        chunks(world, origin, true);
        world.getServer().getCommandManager().executeWithPrefix(world.getServer().getCommandSource().withSilent(),
                "fillbiome " + origin.getX() + " " + (origin.getY() - 2) + " " + origin.getZ() + " " + (origin.getX() + SIZE)
                        + " " + (origin.getY() + 6) + " " + (origin.getZ() + SIZE) + " " + biome);

        ColonyFixture fixture = village(world, origin, ground);
        Colony colony = fixture.colony();
        long before = world.getTimeOfDay();
        BlockPos lineBump = origin.add(4, 1, 2);
        BlockPos nearBump = origin.add(1, 1, 7);

        try {
            world.setTimeOfDay(2_000);
            world.setBlockState(lineBump, ground.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(nearBump, ground.getDefaultState(), Block.NOTIFY_LISTENERS);

            List<PathStep> steps = new ArrayList<>();

            for (int x = 2; x <= 6; x++) {
                steps.add(new PathStep(origin.getX() + x, top(world, origin.getX() + x, origin.getZ() + 2), origin.getZ() + 2,
                        Side.EAST, 0, 0));
            }

            Entity keeper = world.getEntity(fixture.equippedWorker(context, ProfessionType.GROUNDSKEEPER, BlockPos.ORIGIN.up())
                    .villagerId());
            PathLinks.offerRepair(colony.id(), steps);

            for (int pass = 0; pass < 40 && PathLinks.planOf(colony.id()).isPresent(); pass++) {
                besideTheWork(world, colony, keeper);
                PathPaving.pass(world, colony);
            }

            context.assertFalse(com.villagecolony.fabric.integration.VillageRoad.isPathBlock(world.getBlockState(lineBump)),
                    "Regra 443: a coluna da linha foi calçada acima da altura do plano em " + biome);
            context.assertTrue(com.villagecolony.fabric.integration.VillageRoad.isPathBlock(world.getBlockState(origin.add(2, 0, 2))),
                    "a coluna plana da linha não foi calçada");

            keeper.refreshPositionAndAngles(nearBump.getX() + 0.5, origin.getY() + 1, nearBump.getZ() + 1.5, 0, 0);
            GroundKeeper.day(world, colony, (net.minecraft.entity.passive.VillagerEntity) keeper);
            Optional<int[]> target = GradeWork.targetOf(colony.id());

            context.assertTrue(target.isPresent() && target.get()[0] == lineBump.getX() && target.get()[1] == lineBump.getZ(),
                    "Regra 443: o Zelador não foi primeiro à coluna da linha em " + biome + ": "
                            + target.map(at -> at[0] + "," + at[1]).orElse("nenhuma"));
        } finally {
            world.setTimeOfDay(before);
            cleanUp(world, origin, fixture);
            chunks(world, origin, false);
        }

    }

    /** A coluna que o nivelamento recusaria (aqui, com um baú em cima) não tira o Zelador da coluna que ele pode nivelar. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_shift_refused", tickLimit = 20)
    public void theKeeperSkipsAColumnHeCannotLevel(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 120, 1));
        ColonyFixture fixture = village(world, origin, Blocks.GRASS_BLOCK);
        Colony colony = fixture.colony();
        long before = world.getTimeOfDay();
        BlockPos refused = origin.add(2, 1, 2);
        BlockPos free = origin.add(12, 1, 12);

        try {
            world.setTimeOfDay(2_000);
            world.setBlockState(refused, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(free, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
            // O plano é lido com as duas lombadas; depois um baú vai para cima da primeira.
            GradeWork.covers(world, colony, refused.getX(), refused.getZ());
            world.setBlockState(refused.up(), Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);

            Entity keeper = world.getEntity(fixture.equippedWorker(context, ProfessionType.GROUNDSKEEPER, BlockPos.ORIGIN.up())
                    .villagerId());
            // Longe das duas, mais perto da do baú: a primeira escolha dele já é a coluna que ele pode nivelar.
            keeper.refreshPositionAndAngles(refused.getX() + 0.5, origin.getY() + 1, refused.getZ() + 6.5, 0, 0);
            GroundKeeper.day(world, colony, (net.minecraft.entity.passive.VillagerEntity) keeper);
            Optional<int[]> target = GradeWork.targetOf(colony.id());

            context.assertTrue(target.isPresent() && target.get()[0] == free.getX() && target.get()[1] == free.getZ(),
                    "Regra 441: o Zelador foi andar até a coluna do baú: "
                            + target.map(at -> at[0] + "," + at[1]).orElse("nenhuma"));

            besideTheWork(world, colony, keeper);
            GroundKeeper.day(world, colony, (net.minecraft.entity.passive.VillagerEntity) keeper);
            context.assertTrue(top(world, free.getX(), free.getZ()) == origin.getY(), "a lombada livre não foi nivelada");
        } finally {
            world.setTimeOfDay(before);
            world.setBlockState(refused.up(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            cleanUp(world, origin, fixture);
        }

        context.complete();
    }

    /** Um chão plano de {@value #SIZE} blocos com pedra embaixo e a caixa da vila sobre ele. */
    private static ColonyFixture village(ServerWorld world, BlockPos origin, Block ground) {
        for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
            world.setBlockState(at.down(), Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(at, ground.getDefaultState(), Block.NOTIFY_LISTENERS);

            for (int up = 1; up <= 6; up++) {
                world.setBlockState(at.up(up), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(SIZE / 2, 1, SIZE / 2));

        fixture.colony().measure(new VillageBounds(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + SIZE,
                origin.getY() + 5, origin.getZ() + SIZE));

        return fixture;
    }

    /** Põe o Zelador ao lado do que ele faz agora, sem esperar ele andar: o passo da calçada ou a coluna do plano. */
    private static void besideTheWork(ServerWorld world, Colony colony, Entity keeper) {
        Optional<PathLinks.Plan> plan = PathLinks.planOf(colony.id());

        if (PathPaving.isPaving(keeper.getUuid()) && plan.isPresent()) {
            PathStep step = plan.get().steps.get(plan.get().next);

            keeper.refreshPositionAndAngles(step.x() + 0.5, step.floorY() + 1, step.z() + 1.5, 0, 0);
        } else {
            GradeWork.targetOf(colony.id()).ifPresent(at -> keeper.refreshPositionAndAngles(at[0] + 1.5,
                    top(world, at[0] + 1, at[1]) + 1, at[1] + 0.5, 0, 0));
        }
    }

    private static int top(ServerWorld world, int x, int z) {
        return world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
    }

    private static void chunks(ServerWorld world, BlockPos origin, boolean forced) {
        for (int x = origin.getX() >> 4; x <= (origin.getX() + SIZE) >> 4; x++) {
            for (int z = origin.getZ() >> 4; z <= (origin.getZ() + SIZE) >> 4; z++) {
                world.setChunkForced(x, z, forced);
            }
        }
    }

    private static void cleanUp(ServerWorld world, BlockPos origin, ColonyFixture fixture) {
        PathLinks.drop(fixture.colony().id());
        GroundSmoothing.clearAll();
        KeeperShift.clearAll();
        fixture.cleanUp();

        for (BlockPos at : BlockPos.iterate(origin.down(), origin.add(SIZE, 6, SIZE))) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }
}
