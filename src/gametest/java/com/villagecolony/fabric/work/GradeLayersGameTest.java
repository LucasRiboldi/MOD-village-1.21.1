package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.fabric.integration.MineMouths;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.WorldPathTerrain;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.UUID;

/**
 * Regras 597 a 603 (escolhas do autor de 2026-12-23, jogo da 0.4.297): do centro para fora, sem aterrar vale longe das
 * casas, sem criar degrau de 2, com a planta de volta, a mina limpa só na folga da boca e o chão do jogador aberto só onde
 * impede a passagem.
 */
public class GradeLayersGameTest implements FabricGameTest {

    private static final int SIDE = GradeRampGameTest.SIDE;

    /** Regra 600: coluna a coluna, nenhum par de vizinhas em que se anda ganha degrau de 2. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_layers_step", tickLimit = 60)
    public void levellingNeverMakesAStepOfTwo(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        // Uma encosta suave até um terraço 6 acima, com a casa no alto: o chão em volta dela sobe vários blocos.
        BlockPos base = GradeRampGameTest.arena(context, 3_700_000, (x, z) -> 10 + Math.clamp((x - 10) / 2, 0, 6));
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        UUID house = GradeRampGameTest.house(world, colonyId, base, 10, 12, 14);

        context.waitAndRun(2, () -> {
            try {
                GradeSurvey.Survey plan = GradeSurvey.read(world, colony).orElseThrow();
                int[][] before = tops(world, base);
                int moved = 0;

                while (moved < 3_000 && GradeWork.apply(world, colony, 1) == 1) {
                    int[][] now = tops(world, base);
                    String made = madeStep(plan, base, before, now);

                    context.assertTrue(made == null, "Regra 600: na coluna " + moved + " nasceu " + made);
                    before = now;
                    moved++;
                }

                context.assertTrue(moved > 60, "só " + moved + " colunas andaram: o teste não mede nada");
                context.assertTrue(GradeRampGameTest.top(world, base.getX() + 12, base.getZ() + 17) == base.getY() + 14,
                        "a frente da porta não chegou à altura dela");
            } finally {
                VillageColonyMod.BUILDINGS.remove(house);
                GradeWork.forget(colonyId);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    /** Regra 600 na janela da obra (Regra 297): com poucas colunas por passada, a parede é desfeita em camadas. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_layers_window", tickLimit = 60)
    public void theLotWindowNeverMakesAStepOfTwo(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        // Um paredão de 4: uma coluna levada de uma vez ao meio dele vira pilar ao lado das que ainda não andaram.
        BlockPos base = GradeRampGameTest.arena(context, 3_706_000, (x, z) -> x >= 12 ? 14 : 10);
        
        try {
            GradeSurvey.Survey plan = GradeSurvey.read(world, GradeRampGameTest.colony(colonyId, base)).orElseThrow();

            int[][] before = tops(world, base);
            int moved = 0;

            for (int pass = 0; pass < 200; pass++) {
                moved += GroundSmoothing.smoothWindow(world, null, base.getX(), base.getZ(), GroundSmoothing.WINDOW, 1);

                int[][] now = tops(world, base);
                String made = madeStep(plan, base, before, now);

                context.assertTrue(made == null, "Regra 600: na passada " + pass + " da janela nasceu " + made);
                before = now;
            }

            context.assertTrue(moved > 0, "a janela não mexeu em nada: o teste não mede nada");
        } finally {
            GradeWork.forget(colonyId);
            GradeRampGameTest.force(world, base, false);
        }

        context.complete();
    }

    /** Regra 598: sem casa a até 12 blocos, a ravina fica como é; o buraco pequeno é tapado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_layers_valley", tickLimit = 60)
    public void theValleyAwayFromTheHousesIsNotFilled(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 3_701_000, (x, z) -> x >= 16 && x <= 19 ? 12
                : x == 6 && z == 6 ? 17 : 20);
        Colony colony = GradeRampGameTest.colony(colonyId, base);

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);

                for (int x = 16; x <= 19; x++) {
                    for (int z = 0; z < SIDE; z++) {
                        int top = GradeRampGameTest.top(world, base.getX() + x, base.getZ() + z) - base.getY();

                        context.assertTrue(top == 12, "Regra 598: o vale foi de 12 para " + top + " em " + x + "," + z);
                    }
                }
                context.assertTrue(GradeRampGameTest.top(world, base.getX() + 6, base.getZ() + 6) == base.getY() + 20,
                        "o buraco pequeno ficou aberto");
            } finally {
                GradeWork.forget(colonyId);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    /** Regra 601: a flor e a flor alta descem com o chão, a baga sobe com ele, e nenhuma some nem segura a coluna. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_layers_plants", tickLimit = 60)
    public void thePlantComesBackAtTheNewHeight(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = GradeRampGameTest.arena(context, 3_702_000, (x, z) -> 10);
        BlockPos poppy = base.add(4, 11, 4);
        BlockPos rose = base.add(8, 11, 4);
        BlockPos berry = base.add(12, 11, 4);

        context.waitAndRun(2, () -> {
            try {
                world.setBlockState(poppy, Blocks.POPPY.getDefaultState());
                TallPlantBlock.placeAt(world, Blocks.ROSE_BUSH.getDefaultState(), rose, 2);
                world.setBlockState(berry, Blocks.SWEET_BERRY_BUSH.getDefaultState());

                for (BlockPos plant : new BlockPos[] {poppy, rose}) {
                    context.assertTrue(GroundSmoothing.column(world, plant.getX(), plant.getZ(), plant.getY() - 1, plant.getY() - 2),
                            "Regra 601: a planta segurou a coluna: " + GroundSmoothing.refusal(world, plant.getX(), plant.getZ(),
                                    plant.getY() - 1, plant.getY() - 2));
                }
                context.assertTrue(GroundSmoothing.column(world, berry.getX(), berry.getZ(), berry.getY() - 1, berry.getY() + 1),
                        "Regra 601: a baga segurou o aterro");

                context.assertTrue(world.getBlockState(poppy.down()).isOf(Blocks.POPPY), "Regra 601: a flor não voltou");
                context.assertTrue(world.getBlockState(poppy).isAir(), "a flor ficou voando");
                context.assertTrue(isRose(world.getBlockState(rose.down()), DoubleBlockHalf.LOWER)
                        && isRose(world.getBlockState(rose), DoubleBlockHalf.UPPER), "Regra 601: a flor alta não voltou inteira");
                context.assertTrue(world.getBlockState(rose.up()).isAir(), "sobrou metade da flor alta");
                context.assertTrue(world.getBlockState(berry.up(2)).isOf(Blocks.SWEET_BERRY_BUSH), "Regra 601: a baga não subiu");
            } finally {
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    /** Regra 646: o arbusto seco sai com o nivelamento e não volta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_layers_dead_bush", tickLimit = 60)
    public void theDeadBushDoesNotComeBack(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = GradeRampGameTest.arena(context, 3_706_000, (x, z) -> 10);
        BlockPos bush = base.add(4, 11, 4);

        context.waitAndRun(2, () -> {
            try {
                for (int y = 8; y <= 10; y++) {
                    world.setBlockState(base.add(4, y, 4), Blocks.SAND.getDefaultState());
                }
                world.setBlockState(bush, Blocks.DEAD_BUSH.getDefaultState());
                context.assertTrue(GroundSmoothing.column(world, bush.getX(), bush.getZ(), bush.getY() - 1, bush.getY() - 2),
                        "Regra 646: o arbusto seco segurou a coluna");
                context.assertTrue(world.getBlockState(bush.down()).isAir() && world.getBlockState(bush).isAir(),
                        "Regra 646: o arbusto seco voltou para o chão nivelado");
            } finally {
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    /** Regra 603: o buraco de 2 que o jogador deixou no caminho sobe só até dar passagem; o de 1 fica como ele deixou. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_layers_player", tickLimit = 60)
    public void thePlayersGroundOpensOnlyWhereItBlocksTheWay(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 3_703_000, (x, z) -> x == 6 && z == 6 ? 8
                : x == 12 && z == 6 ? 9 : x == 18 && z == 6 ? 2 : 10);
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        var marks = PlayerGround.snapshot();

        for (int x : new int[] {6, 12, 18}) {
            PlayerGround.broke(base.add(x, 10, 6), Blocks.GRASS_BLOCK.getDefaultState());
        }

        context.waitAndRun(2, () -> {
            try {
                GradeRampGameTest.apply(world, colony);

                context.assertTrue(topAt(world, base, 6) == 9, "Regra 603: o buraco de 2 do jogador ficou em " + topAt(world, base, 6));
                context.assertTrue(topAt(world, base, 12) == 9, "Regra 334: o buraco de 1 do jogador foi para " + topAt(world, base, 12));
                context.assertTrue(topAt(world, base, 18) == 2, "Regra 603: o poço fundo do jogador foi para " + topAt(world, base, 18));
            } finally {
                PlayerGround.restore(marks);
                GradeWork.forget(colonyId);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    /** Regra 597: com um calombo ao lado do Zelador e outro perto do centro, ele vai ao do centro. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_layers_rings", tickLimit = 60)
    public void theKeeperStartsFromTheCenter(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        BlockPos base = GradeRampGameTest.arena(context, 3_704_000, (x, z) -> (x == 7 && z == 7) || (x == 28 && z == 28) ? 12 : 10);
        // O centro fica em 4,4: o calombo de 28,28 é do segundo anel.
        Colony colony = GradeRampGameTest.colony(colonyId, base);
        VillagerEntity keeper = EntityType.VILLAGER.create(world);

        if (keeper == null) {
            throw new AssertionError("o Zelador do teste não nasceu");
        }

        keeper.setAiDisabled(true);
        keeper.refreshPositionAndAngles(base.add(26, 11, 28), 0, 0);
        world.spawnEntity(keeper);

        context.waitAndRun(2, () -> {
            try {
                GradeWork.walk(world, colony, keeper);

                int[] target = GradeWork.targetOf(colonyId, keeper.getUuid()).orElseThrow();

                context.assertTrue(target[0] == base.getX() + 7 && target[1] == base.getZ() + 7, "Regra 597: ele foi a "
                        + (target[0] - base.getX()) + "," + (target[1] - base.getZ()) + " com o centro por nivelar");

                String line = GradeSurvey.read(world, colony).orElseThrow().line(colonyId, 0);

                context.assertTrue(line.contains(" rings=1/1/0/0/0"), "a linha diária não conta por anel: " + line);
            } finally {
                keeper.discard();
                GradeWork.forget(colonyId);
                GradeRampGameTest.force(world, base, false);
            }

            context.complete();
        });
    }

    /** Regra 602: por cima da escada, longe da boca, o chão é do nivelamento e a limpeza da mina não o tira. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "grade_layers_mine", tickLimit = 20)
    public void theMineClearsOnlyAroundItsMouth(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos base = GradeRampGameTest.arena(context, 3_705_000, (x, z) -> 10);
        BlockPos mouth = base.add(16, 11, 28);
        BlockPos far = MineMouths.stairCells(mouth, Direction.NORTH).stream()
                .filter(cell -> Math.abs(cell.getX() - mouth.getX()) > WorldPathTerrain.MINE_CLEARANCE
                        || Math.abs(cell.getZ() - mouth.getZ()) > WorldPathTerrain.MINE_CLEARANCE)
                .findFirst().map(cell -> new BlockPos(cell.getX(), mouth.getY() + 1, cell.getZ())).orElse(null);
        BlockPos close = mouth.up(1);

        try {
            context.assertTrue(far != null, "a escada não sai da folga da boca: o teste não mede nada");
            world.setBlockState(far, Blocks.DIRT.getDefaultState());
            world.setBlockState(close, Blocks.DIRT.getDefaultState());
            MineStairClearing.clearSky(world, mouth, Direction.NORTH, 64);

            context.assertTrue(world.getBlockState(far).isOf(Blocks.DIRT), "Regra 602: a mina tirou o chão em " + far.subtract(mouth));
            context.assertTrue(world.getBlockState(close).isAir(), "Regra 359: o céu da boca ficou tapado");
        } finally {
            GradeRampGameTest.force(world, base, false);
        }

        context.complete();
    }

    private static boolean isRose(BlockState state, DoubleBlockHalf half) {
        return state.isOf(Blocks.ROSE_BUSH) && state.get(TallPlantBlock.HALF) == half;
    }

    private static int topAt(ServerWorld world, BlockPos base, int x) {
        return GradeRampGameTest.top(world, base.getX() + x, base.getZ() + 6) - base.getY();
    }

    private static int[][] tops(ServerWorld world, BlockPos base) {
        int[][] tops = new int[SIDE][SIDE];

        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                tops[x][z] = GradeRampGameTest.top(world, base.getX() + x, base.getZ() + z);
            }
        }

        return tops;
    }

    /** O primeiro degrau maior que 1 que cresceu entre uma foto e a outra, em chão em que se anda; a frente de porta não conta. */
    private static String madeStep(GradeSurvey.Survey plan, BlockPos base, int[][] before, int[][] now) {
        for (int x = 0; x < SIDE; x++) {
            for (int z = 0; z < SIDE; z++) {
                for (int[] side : new int[][] {{1, 0}, {0, 1}}) {
                    int nx = x + side[0];
                    int nz = z + side[1];

                    if (nx >= SIDE || nz >= SIDE || !plan.isWalked(base.getX() + x, base.getZ() + z)
                            || !plan.isWalked(base.getX() + nx, base.getZ() + nz)) {
                        continue;
                    }

                    int step = Math.abs(now[nx][nz] - now[x][z]);

                    if (step > 1 && step > Math.abs(before[nx][nz] - before[x][z])) {
                        return "degrau de " + step + " entre " + x + "," + z + " e " + nx + "," + nz;
                    }
                }
            }
        }

        return null;
    }
}
