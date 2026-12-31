package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.gametest.Arena;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Regra 557: o bunker fica livre, a porta dele é passagem, e ninguém põe bloco na frente de uma porta. */
public class MineBunkerFreeGameTest implements FabricGameTest {

    /** A porta fechada não prende o mineiro que acordou lá dentro: o mapa da mina passa por ela. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_free_route", tickLimit = 20)
    public void theClosedDoorIsAWayOutOfTheBunker(TestContext context) {
        ServerWorld world = context.getWorld();
        withBunker(context, (mine, bunker) -> {
            BlockPos aisle = at(bunker, 3, 0);
            BlockPos hall = MinecraftTypeAdapter.toBlockPos(bunker.wall());
            context.assertFalse(world.getBlockState(at(bunker, 1, 0)).get(DoorBlock.OPEN), "a porta nasce fechada");
            context.assertTrue(MineWalk.toward(world, mine, aisle, hall).isPresent(),
                    "Regra 557: a porta fechada do bunker virou parede no mapa da mina");
        });
        context.complete();
    }

    /** A fuga não põe bloco na sala, nem na frente da porta de qualquer casa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_free_place", tickLimit = 20)
    public void theEscapeNeverPlacesABlockInTheBunkerOrBeforeADoor(TestContext context) {
        ServerWorld world = context.getWorld();
        withBunker(context, (mine, bunker) -> {
            BlockPos aisle = at(bunker, 3, 0);
            var inside = ClimbOutward.plan(world, aisle, aisle.east(20), true);
            context.assertTrue(inside.flatMap(ClimbOutward.Move::place).isEmpty(),
                    "Regra 557: a fuga ia pôr bloco dentro do bunker: " + inside);
            context.assertTrue(new WorldTerrain(world).at(MinecraftTypeAdapter.toColonyPos(aisle))
                    != com.villagecolony.core.movement.Cell.OPEN, "Regra 557: o desvio ia pôr degrau no bunker");
        });

        BlockPos door = context.getAbsolutePos(new BlockPos(4, 2, 4));
        world.setBlockState(door.down(), Blocks.STONE.getDefaultState());
        door(world, door, Direction.SOUTH);
        for (BlockPos front : new BlockPos[] {door.south(), door.south().up(), door.north(), door.north().up()}) {
            context.assertTrue(new WorldTerrain(world).at(MinecraftTypeAdapter.toColonyPos(front))
                            != com.villagecolony.core.movement.Cell.OPEN,
                    "Regra 557: um bloco podia tapar a porta em " + front.toShortString());
        }
        context.assertTrue(new WorldTerrain(world).at(MinecraftTypeAdapter.toColonyPos(door.east()))
                == com.villagecolony.core.movement.Cell.OPEN, "ao lado da porta continua livre para pôr");
        world.setBlockState(door, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        world.setBlockState(door.up(), Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        context.complete();
    }

    /** O aterro da vila também não sobe na frente da porta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_free_fill", tickLimit = 20)
    public void theVillageFillNeverRisesBeforeADoor(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos door = context.getAbsolutePos(new BlockPos(4, 2, 4));
        world.setBlockState(door.down(), Blocks.STONE.getDefaultState());
        door(world, door, Direction.SOUTH);
        BlockPos front = door.south();
        context.assertFalse(com.villagecolony.fabric.integration.FillRoom.lift(
                world, front.getX(), front.getY(), front.getY(), front.getZ()), "Regra 557: o aterro ia tapar a porta");
        context.assertTrue(com.villagecolony.fabric.integration.FillRoom.lift(
                world, front.getX(), front.getY() - 1, front.getY() - 1, front.getZ()), "o piso da porta pode subir até ela");
        world.setBlockState(door, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        world.setBlockState(door.up(), Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
        context.complete();
    }

    /** O entulho que já entupiu a sala sai, o móvel do jogador fica, e a porta que sumiu volta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_free_clear", tickLimit = 20)
    public void theCloggedBunkerIsClearedAndItsDoorComesBack(TestContext context) {
        ServerWorld world = context.getWorld();
        withBunker(context, (mine, bunker) -> {
            BlockPos dirt = at(bunker, 2, 0);
            BlockPos shelf = at(bunker, 2, 1);
            BlockPos front = MinecraftTypeAdapter.toBlockPos(bunker.wall());
            BlockPos lower = at(bunker, 1, 0);
            world.setBlockState(dirt, Blocks.DIRT.getDefaultState());
            world.setBlockState(shelf, Blocks.BOOKSHELF.getDefaultState());
            world.setBlockState(front, Blocks.COBBLESTONE.getDefaultState());
            world.setBlockState(lower, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            world.setBlockState(lower.up(), Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);

            MineBunkerCare.keep(world, mine, bunker);

            context.assertTrue(world.getBlockState(dirt).isAir(), "Regra 557: a terra ficou no corredor do bunker");
            context.assertTrue(world.getBlockState(front).isAir(), "Regra 557: o pedregulho ficou na frente da porta");
            context.assertTrue(world.getBlockState(shelf).isOf(Blocks.BOOKSHELF), "o móvel do jogador fica");
            context.assertTrue(world.getBlockState(lower).getBlock() instanceof DoorBlock
                            && world.getBlockState(lower.up()).getBlock() instanceof DoorBlock,
                    "Regra 557: a porta que sumiu não voltou");
        });
        context.complete();
    }

    /** Regra 607: a casca do bunker com furo ou água volta a ser parede na conferência da sala. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_free_shell", tickLimit = 20)
    public void theHoleInTheShellIsClosed(TestContext context) {
        ServerWorld world = context.getWorld();
        withBunker(context, (mine, bunker) -> {
            BlockPos hole = at(bunker, 3, 2);
            BlockPos wet = at(bunker, 4, -2);
            BlockPos seep = at(bunker, 4, -1);
            world.setBlockState(hole, Blocks.AIR.getDefaultState());
            world.setBlockState(wet, Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(seep, Blocks.WATER.getDefaultState(), Block.NOTIFY_LISTENERS);

            MineBunkerCare.keep(world, mine, bunker);

            for (BlockPos wall : new BlockPos[] {hole, wet}) {
                context.assertTrue(world.getBlockState(wall).isOpaqueFullCube(world, wall),
                        "Regra 607: a casca do bunker ficou aberta em " + wall.toShortString());
            }
            context.assertTrue(world.getFluidState(seep).isEmpty(), "Regra 607: a água ficou dentro do bunker");
        });
        context.complete();
    }

    /**
     * Regra 780: na beira da cama do bunker o destino muda a cada bloco, e o caminho refeito começa no meio da cama. Com o
     * ponto seguro até chegar nele, o mineiro sai pela porta.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_leave", tickLimit = 320)
    public void theMinerLeavesTheBunkerFromTheEdgeOfTheBed(TestContext context) {
        leaves(context, "Regra 780", Side.NORTH, ClimbPoint::of);
    }

    /** Regra 820: o mesmo para quem dormiu no bunker e trabalha num nível mais fundo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_bunker_leave_down", tickLimit = 320)
    public void theMinerWhoWorksDeeperLeavesTheBunkerToo(TestContext context) {
        leaves(context, "Regra 820", Side.SOUTH, ClimbPoint::outOfTheBunker);
    }

    /** Quem escolhe o ponto para onde ele anda agora. */
    private interface Point {
        java.util.Optional<BlockPos> of(ServerWorld world, UUID miner, BlockPos here, BlockPos goal,
                                        java.util.function.Supplier<java.util.Optional<BlockPos>> next);
    }

    private static void leaves(TestContext context, String rule, Side side, Point held) {
        boolean south = side == Side.SOUTH;
        int hall = south ? 1 : 8; // a sala fica do outro lado do corredor
        ServerWorld world = context.getWorld();
        // O mineiro pisa só dentro da arena de oito blocos: o chunk vizinho pode não estar ativo, e ele pararia lá.
        BlockPos base = context.getAbsolutePos(new BlockPos(0, 1, south ? 0 : -1));
        BlockPos far = base.add(7, 5, 9);
        UUID colony = UUID.randomUUID();
        MineBunker bunker = new MineBunker(MinecraftTypeAdapter.toColonyPos(base.add(3, 1, hall)), side);
        Arena.holdWorkTime(context, 1_000); // outro lote muda a hora do mundo, e o mineiro largaria o destino
        BlockPos.iterate(base, far).forEach(cell -> world.setBlockState(cell, Blocks.STONE.getDefaultState()));
        BlockPos.iterate(base.add(0, 1, hall), base.add(6, 3, hall)).forEach(cell ->
                world.setBlockState(cell, Blocks.AIR.getDefaultState()));
        Mine mine = VillageColonyMod.MINES.open(colony, MineShaft.from(
                MinecraftTypeAdapter.toColonyPos(base.add(-48, 4, 0)), Side.SOUTH));
        context.assertTrue(MineBunkers.open(world, bunker), "a sala devia caber");
        mine.graph().recordBunker(bunker);
        mine.graph().recordRound(new MineRound(MinecraftTypeAdapter.toColonyPos(base.add(0, 1, hall)),
                List.of(new MineRound.Gallery(Side.EAST, 6)), true));
        BlockPos goal = base.add(6, 1, hall);
        var miner = EntityType.VILLAGER.create(world);
        miner.refreshPositionAndAngles(
                base.getX() + (south ? 4.5 : 2.5), base.getY() + 1.5625, base.getZ() + (south ? 7.5 : 1.5), 0, 0);
        world.spawnEntity(miner);
        StringBuilder trace = new StringBuilder();
        List<BlockPos> goals = new java.util.ArrayList<>();
        Runnable clean = () -> {
            WorkTargets.clear(miner.getUuid());
            miner.discard();
            VillageColonyMod.MINES.removeOfColony(colony);
            BlockPos.iterate(base, far).forEach(cell -> world.setBlockState(cell, Blocks.AIR.getDefaultState(),
                    Block.FORCE_STATE | Block.NOTIFY_LISTENERS));
        };
        for (int tick = 1; tick <= 300; tick++) {
            int now = tick;
            context.runAtTick(tick, () -> {
                if (miner.isRemoved()) {
                    return;
                }
                BlockPos here = miner.getBlockPos();
                if (here.getX() >= goal.getX() - 1) {
                    clean.run();
                    context.assertTrue(goals.size() <= 3, rule + ": o destino mudou " + goals.size()
                            + " vezes entre a cama e o corredor: " + trace);
                    context.complete();
                    return;
                }
                BlockPos point = held.of(world, miner.getUuid(), here, goal, () ->
                        // Em cima da cama o mapa da mina não acha caminho, e o destino vai para o outro lado da porta.
                        MineWays.next(world, mine, here, goal, 1, goal::equals).or(() -> java.util.Optional.of(base.add(south ? 0 : 2, 1, hall))))
                        .orElseThrow();
                WorkTargets.set(miner.getUuid(), point, MinerReach.ARRIVAL);
                if (goals.isEmpty() || !goals.getLast().equals(point)) {
                    goals.add(point);
                }
                if (now % 10 == 0) {
                    trace.append(here.subtract(base).toShortString()).append(" > ")
                            .append(point.subtract(base).toShortString()).append(" | ");
                }
                if (now == 300) {
                    clean.run();
                    context.assertTrue(false, rule + ": o mineiro não saiu do bunker: " + trace);
                }
            });
        }
    }

    private static BlockPos at(MineBunker bunker, int row, int lane) {
        return MinecraftTypeAdapter.toBlockPos(bunker.asGallery().cell(bunker.wall(), row, lane, 0));
    }

    private static void door(ServerWorld world, BlockPos lower, Direction facing) {
        var door = Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, facing);
        world.setBlockState(lower, door.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.NOTIFY_LISTENERS);
        world.setBlockState(lower.up(), door.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.NOTIFY_LISTENERS);
    }

    private static void withBunker(TestContext context, BiConsumer<Mine, MineBunker> body) {
        ServerWorld world = context.getWorld();
        BlockPos base = context.getAbsolutePos(new BlockPos(0, 1, 0));
        BlockPos far = base.add(6, 5, MineBunker.Plan.ROOM_V1.lastRow + 1);
        UUID colony = UUID.randomUUID();
        MineBunker bunker = new MineBunker(MinecraftTypeAdapter.toColonyPos(base.add(3, 1, 0)), Side.SOUTH);
        for (BlockPos cell : BlockPos.iterate(base, far)) {
            world.setBlockState(cell, Blocks.STONE.getDefaultState());
        }
        for (int y = 1; y <= 3; y++) {
            world.setBlockState(base.add(3, y, 0), Blocks.AIR.getDefaultState());
        }
        ColonyPos mouth = MinecraftTypeAdapter.toColonyPos(base.add(-48, 4, 0));
        Mine mine = VillageColonyMod.MINES.open(colony, MineShaft.from(mouth, Side.SOUTH));
        try {
            context.assertTrue(MineBunkers.open(world, bunker), "a sala devia caber");
            mine.graph().recordBunker(bunker);
            body.accept(mine, bunker);
        } finally {
            VillageColonyMod.MINES.removeOfColony(colony);
            for (BlockPos cell : BlockPos.iterate(base, far)) {
                world.setBlockState(cell, Blocks.AIR.getDefaultState(), Block.FORCE_STATE | Block.NOTIFY_LISTENERS);
            }
        }
    }
}
