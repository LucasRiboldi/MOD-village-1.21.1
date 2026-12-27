package com.villagecolony.fabric.work;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.Set;

/** A entrada de cada porta térrea, pelo lado de fora — Regra 207. Em coordenada do mundo: a arena pode vir girada. */
public class DoorFrontsGameTest implements FabricGameTest {

    private static void door(ServerWorld world, BlockPos at, Direction inward) {
        var lower = Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, inward);

        world.setBlockState(at, lower.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), 18);
        world.setBlockState(at.up(), lower.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);
    }

    private static void ground(ServerWorld world, BlockPos origin) {
        for (BlockPos at : BlockPos.iterate(origin.add(-3, -1, -3), origin.add(9, 5, 9))) {
            world.setBlockState(at, at.getY() == origin.getY() ? Blocks.GRASS_BLOCK.getDefaultState() : Blocks.AIR.getDefaultState(), 18);
        }
    }

    private static void clean(ServerWorld world, BlockPos origin) {
        for (BlockPos at : BlockPos.iterate(origin.add(-3, -1, -3), origin.add(9, 5, 9))) {
            world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
        }
    }

    /** Sem parede no fundo os dois lados empatam, e o lado de dentro ganhava. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_tie", tickLimit = 20)
    public void withBothSidesFreeItLeavesByTheOutside(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 60, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(4, 4, 4);

        ground(world, origin);

        try {
            door(world, origin.add(4, 1, 2), Direction.WEST);

            List<BlockPos> fronts = DoorFronts.of(world, min, max);

            context.assertTrue(fronts.equals(List.of(origin.add(5, 0, 2))), "Regra 207: não saiu pelo lado de fora: " + fronts);
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_many", tickLimit = 20)
    public void everyGroundDoorCountsOnceAndInnerDoorsDoNot(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 68, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(4, 4, 4);

        ground(world, origin);

        try {
            // Duas portas em lados diferentes.
            door(world, origin.add(4, 1, 0), Direction.WEST);
            door(world, origin.add(0, 1, 4), Direction.EAST);
            // Porta dupla: conta uma vez.
            door(world, origin.add(4, 1, 3), Direction.WEST);
            door(world, origin.add(4, 1, 4), Direction.WEST);
            // Porta de dentro, entre duas paredes.
            door(world, origin.add(2, 1, 2), Direction.WEST);
            world.setBlockState(origin.add(1, 1, 2), Blocks.STONE.getDefaultState(), 18);
            world.setBlockState(origin.add(3, 1, 2), Blocks.STONE.getDefaultState(), 18);

            Set<BlockPos> fronts = Set.copyOf(DoorFronts.of(world, min, max));

            context.assertTrue(fronts.size() == 3, "Regra 207: contou errado as portas: " + fronts);
            context.assertTrue(fronts.containsAll(List.of(origin.add(5, 0, 0), origin.add(-1, 0, 4))), "Regra 207: faltou porta: " + fronts);
            context.assertTrue(fronts.contains(origin.add(5, 0, 3)) != fronts.contains(origin.add(5, 0, 4)), "Regra 207: a porta dupla não contou uma vez: " + fronts);
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /**
     * A porta alta: o nó fica na primeira coluna à frente dela fora dos blocos da estrutura — o chão depois do degrau —, e
     * não no degrau (Regra 305; antes, Regra 223).
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_stairs", tickLimit = 20)
    public void theNodeStandsOnTheFirstGroundPastTheStep(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 76, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(4, 4, 4);

        ground(world, origin);

        try {
            door(world, origin.add(4, 2, 2), Direction.WEST);
            world.setBlockState(origin.add(5, 1, 2), Blocks.OAK_STAIRS.getDefaultState(), 18);

            List<BlockPos> fronts = DoorFronts.of(world, min, max);

            context.assertTrue(fronts.equals(List.of(origin.add(6, 0, 2))),
                    "Regra 305: o nó não ficou no primeiro chão depois do degrau: " + fronts);
            context.assertTrue(DoorFronts.outside(world, min, max).equals(List.of(origin.add(6, 0, 2))),
                    "Regra 207: não desceu o degrau até o chão: " + DoorFronts.outside(world, min, max));
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /** Regra 743: a limpeza enche só a coluna colada à porta; a segunda, 1 abaixo, é degrau que se sobe, e o plano decide nela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_second", tickLimit = 20)
    public void theClearingFillsOnlyTheColumnAtTheDoor(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 92, 1));

        ground(world, origin);

        try {
            world.setBlockState(origin.add(4, 1, 2), Blocks.OAK_PLANKS.getDefaultState(), 18);
            door(world, origin.add(4, 2, 2), Direction.WEST);
            DoorClearing.clear(world, origin.up(), origin.add(4, 4, 4), DoorClearing.BUDGET);

            context.assertTrue(world.getBlockState(origin.add(5, 1, 2)).isSolidBlock(world, origin.add(5, 1, 2)),
                    "Regra 743: a frente da porta ficou 1 bloco abaixo da soleira");
            context.assertTrue(world.getBlockState(origin.add(6, 1, 2)).isAir(),
                    "Regra 743: a limpeza encheu a segunda coluna, que o plano tira");
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /** Uma parede logo do lado de fora: a porta sai pelo outro lado, em vez de sumir. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_blocked", tickLimit = 20)
    public void aBlockedOutsideFallsBackToTheOtherSide(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 84, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(4, 4, 4);

        ground(world, origin);

        try {
            door(world, origin.add(4, 1, 2), Direction.WEST);
            world.setBlockState(origin.add(5, 1, 2), Blocks.STONE.getDefaultState(), 18);

            List<BlockPos> fronts = DoorFronts.of(world, min, max);

            context.assertTrue(fronts.equals(List.of(origin.add(3, 0, 2))), "Regra 207: com o lado de fora fechado, a porta sumiu: " + fronts);
            context.assertTrue(DoorFronts.outside(world, min, max).equals(List.of(origin.add(-1, 0, 2))),
                    "Regra 207: a saída não atravessou a caixa: " + DoorFronts.outside(world, min, max));
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /** A única porta dá para um quintal fechado, dentro da caixa da peça: a entrada é o primeiro chão depois dela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_yard", tickLimit = 20)
    public void theOnlyDoorOfAClosedYardCountsAtItsFirstGround(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 92, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(8, 4, 4);

        ground(world, origin);

        try {
            door(world, origin.add(2, 1, 2), Direction.WEST);
            world.setBlockState(origin.add(1, 1, 2), Blocks.STONE.getDefaultState(), 18);
            world.setBlockState(origin.add(5, 1, 2), Blocks.GRINDSTONE.getDefaultState(), 18);
            yardWalls(world, origin, 1, 5, 1, 3, -1);

            List<BlockPos> fronts = DoorFronts.of(world, min, max);

            context.assertTrue(fronts.equals(List.of(origin.add(3, 0, 2))), "Regra 209: a única porta ficou sem entrada: " + fronts);
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /** Paredes em volta do quintal, com um vão opcional no lado norte. */
    private static void yardWalls(ServerWorld world, BlockPos origin, int fromX, int toX, int fromZ, int toZ, int gapX) {
        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                boolean wall = x == fromX || x == toX || z == fromZ || z == toZ;

                if (wall && !(z == fromZ && x == gapX)) {
                    world.setBlockState(origin.add(x, 1, z), Blocks.STONE.getDefaultState(), 18);
                    world.setBlockState(origin.add(x, 2, z), Blocks.STONE.getDefaultState(), 18);
                }
            }
        }
    }

    /** A areia tapou a porta dos dois lados: a entrada continua na frente dela, e o Zelador acerta o chão (Regra 360). */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_buried", tickLimit = 20)
    public void aBuriedDoorKeepsItsEntranceInFront(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 124, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(4, 4, 4);

        ground(world, origin);

        try {
            door(world, origin.add(4, 1, 2), Direction.WEST);
            world.setBlockState(origin.add(5, 1, 2), Blocks.SANDSTONE.getDefaultState(), 18);
            world.setBlockState(origin.add(3, 1, 2), Blocks.SANDSTONE.getDefaultState(), 18);

            List<BlockPos> fronts = DoorFronts.of(world, min, max);

            context.assertTrue(fronts.equals(List.of(origin.add(5, 0, 2))),
                    "Regra 360: com a porta tapada, a entrada saiu da frente dela: " + fronts);
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /**
     * A oficina do armeiro: a porta dá num quintal murado com um vão; a entrada fica no vão mais perto da porta, e o
     * caminho do vão até a porta é o que se calça (Regra 460).
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_yard_gap", tickLimit = 20)
    public void aYardWithAGapHasItsEntranceWhereItOpens(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 116, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(8, 4, 4);

        ground(world, origin);

        try {
            door(world, origin.add(2, 1, 2), Direction.WEST);
            world.setBlockState(origin.add(1, 1, 2), Blocks.STONE.getDefaultState(), 18);
            yardWalls(world, origin, 1, 6, 0, 4, 4);
            world.setBlockState(origin.add(5, 1, 2), Blocks.GRINDSTONE.getDefaultState(), 18);

            // A caixa começa em z=1: o vão em z=0 dá direto para fora dela.
            BlockPos box = origin.add(0, 1, 1);
            List<BlockPos> fronts = DoorFronts.of(world, box, max);

            context.assertTrue(fronts.equals(List.of(origin.add(4, 0, 0))), "Regra 460: a entrada não ficou no vão do muro: " + fronts);

            List<BlockPos> way = DoorFronts.entrances(world, box, max).getFirst().way();
            context.assertTrue(way.size() == 4 && way.getFirst().equals(origin.add(3, 0, 2))
                            && way.getLast().equals(origin.add(4, 0, 0)),
                    "Regra 460: o caminho a calçar não vai da frente da porta ao vão: " + way);
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /** O açougue e o pastor da vila gerada: uma porta livre e outra para o quintal cercado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_yard_other", tickLimit = 20)
    public void aClosedYardDoesNotCountWhenAnotherDoorIsFree(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(8, 4, 4);

        ground(world, origin);

        try {
            door(world, origin.add(2, 1, 2), Direction.WEST);
            world.setBlockState(origin.add(1, 1, 2), Blocks.STONE.getDefaultState(), 18);
            world.setBlockState(origin.add(5, 1, 2), Blocks.OAK_FENCE.getDefaultState(), 18);
            door(world, origin.add(1, 1, 4), Direction.NORTH);

            List<BlockPos> fronts = DoorFronts.of(world, min, max);

            context.assertTrue(fronts.equals(List.of(origin.add(1, 0, 5))), "Regra 209: o quintal fechado contou como entrada: " + fronts);
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /** Assoalho não é quintal: a porta de dentro, sobre tábua, não vira entrada nem sendo a única. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_floor", tickLimit = 20)
    public void aWoodFloorIsNotAYard(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 108, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(8, 4, 4);

        ground(world, origin);

        try {
            door(world, origin.add(2, 1, 2), Direction.WEST);

            for (BlockPos at : BlockPos.iterate(origin.add(1, 0, 2), origin.add(4, 0, 2))) {
                world.setBlockState(at, Blocks.OAK_PLANKS.getDefaultState(), 18);
            }

            world.setBlockState(origin.add(5, 1, 2), Blocks.STONE.getDefaultState(), 18);
            world.setBlockState(origin.add(1, 1, 2), Blocks.STONE.getDefaultState(), 18);

            List<BlockPos> fronts = DoorFronts.of(world, min, max);

            context.assertTrue(fronts.isEmpty(), "Regra 209: o assoalho virou entrada: " + fronts);
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /**
     * Regra 366 (nota do jogo da 0.4.143, H2 🅱️: "nó de entrada no lugar errado da casa"): a porta que olha para fora não
     * leva o nó para trás da casa. A parede do fundo com laje dupla em cima não é degrau, e entre os dois lados da porta
     * ganha o que sai com menos passos.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_slab_wall", tickLimit = 20)
    public void aDoorFacingOutDoesNotCrossTheHouse(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 108, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(4, 4, 4);

        ground(world, origin);

        try {
            for (int x = 1; x <= 3; x++) {
                for (int z = 0; z <= 4; z++) {
                    world.setBlockState(origin.add(x, 0, z), Blocks.SMOOTH_SANDSTONE.getDefaultState(), 18);
                }
            }
            for (int z = 0; z <= 4; z++) {
                world.setBlockState(origin.add(0, 1, z), Blocks.SMOOTH_SANDSTONE.getDefaultState(), 18);
                world.setBlockState(origin.add(0, 2, z), Blocks.SMOOTH_SANDSTONE_SLAB.getDefaultState()
                        .with(net.minecraft.block.SlabBlock.TYPE, net.minecraft.block.enums.SlabType.DOUBLE), 18);
            }
            // A porta no lado leste olha para leste, como a casa do deserto do jogo: o facing aponta para fora.
            door(world, origin.add(4, 1, 2), Direction.EAST);

            List<BlockPos> fronts = DoorFronts.of(world, min, max);

            context.assertTrue(fronts.equals(List.of(origin.add(5, 0, 2))),
                    "Regra 366: o nó foi para trás da casa: " + fronts);
        } finally {
            clean(world, origin);
        }

        context.complete();
    }

    /**
     * Regra 335, emenda de 26-11 (nota do jogo da 0.4.145, J3 🅲: "esse nó nessa estrutura específica está errado"): a
     * casa de meio-andar tem uma porta um bloco acima da principal, dando para fora pelo lado alto; só a porta mais baixa
     * da construção vira entrada.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "door_fronts_split_level", tickLimit = 20)
    public void onlyTheLowestDoorOfASplitLevelHouseCounts(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 132, 1));
        BlockPos min = origin.up();
        BlockPos max = origin.add(4, 4, 4);

        ground(world, origin);

        try {
            // O lado leste do terreno e da casa um bloco mais alto: o meio-andar.
            for (int x = 3; x <= 9; x++) {
                for (int z = -3; z <= 9; z++) {
                    world.setBlockState(origin.add(x, 1, z), Blocks.GRASS_BLOCK.getDefaultState(), 18);
                }
            }
            door(world, origin.add(0, 1, 2), Direction.EAST);
            door(world, origin.add(4, 2, 2), Direction.WEST);

            List<BlockPos> fronts = DoorFronts.of(world, min, max);

            context.assertTrue(fronts.equals(List.of(origin.add(-1, 0, 2))),
                    "Regra 335: a porta do meio-andar virou entrada: " + fronts);
        } finally {
            clean(world, origin);
        }

        context.complete();
    }
}
