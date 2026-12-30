package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFloor;
import com.villagecolony.fabric.integration.MineFlooding;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Regra 748 (jogo da 0.4.335, taiga): a escadaria circular que cruza uma caverna ganha piso, teto e paredes antes de o
 * mineiro seguir, no lance e no salão, e a escada que recomeça do primeiro degrau é conferida até onde já foi aberta.
 */
public class MineCaveStairGameTest implements FabricGameTest {

    private static final int RUN = 8;

    private static final int MOUTH_Y = 88;

    /** Os cortes do lance que caem dentro da caverna, como no jogo. */
    private static final int CAVE_FROM = 207;

    private static final int CAVE_TO = 333;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_cave_stair", tickLimit = 40)
    public void theStairIsCasedInTheCaveBeforeTheMinerGoesOn(TestContext context) {
        ServerWorld world = context.getWorld();
        Mine mine = mineAt(context, 2_700_000, CAVE_FROM);
        List<BlockPos> box = rock(world, mine.shaft(), 0, CAVE_TO + 60);

        try {
            open(world, mine.shaft(), 0, CAVE_FROM);
            cave(world, mine.shaft(), CAVE_FROM, CAVE_TO, 0);
            MineArm arm = mine.arm(0);
            digOn(world, mine, arm, CAVE_TO + 30);

            context.assertTrue(!arm.isDone() && arm.cut() >= CAVE_TO + 30,
                    "Regra 748: a escada parou na caverna, no corte " + arm.cut() + ", ramal encerrado: " + arm.isDone());
            List<BlockPos> gaps = gaps(world, mine.shaft(), CAVE_FROM, CAVE_TO);
            context.assertTrue(gaps.isEmpty(), "Regra 748: " + gaps.size() + " vãos em volta da escada na caverna, o primeiro em "
                    + (gaps.isEmpty() ? "" : gaps.getFirst().toShortString()));
        } finally {
            cleanUp(world, mine, box);
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_cave_stair", tickLimit = 40)
    public void theHallIsCasedInTheCaveBeforeTheMinerGoesOn(TestContext context) {
        ServerWorld world = context.getWorld();
        Mine mine = mineAt(context, 2_750_000, 0);
        MineShaft shaft = mine.shaft();
        List<BlockPos> box = rock(world, shaft, 0, shaft.armEnd());

        try {
            open(world, shaft, 0, shaft.shared());
            // A caverna passa por baixo do piso e por cima do teto do salão, e vai além da parede dele.
            cave(world, shaft, shaft.shared() + 60, shaft.armEnd(), 2);
            MineArm arm = mine.arm(0);
            arm.rewindTo(shaft.shared());
            digOn(world, mine, arm, shaft.armEnd());

            context.assertTrue(arm.cut() >= shaft.armEnd(),
                    "Regra 748: o salão parou na caverna, no corte " + arm.cut() + " de " + shaft.armEnd());
            List<BlockPos> gaps = gaps(world, shaft, shaft.shared(), shaft.armEnd());
            context.assertTrue(gaps.isEmpty(), "Regra 748: " + gaps.size() + " vãos em volta do salão na caverna, o primeiro em "
                    + (gaps.isEmpty() ? "" : gaps.getFirst().toShortString()));
        } finally {
            cleanUp(world, mine, box);
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_cave_stair", tickLimit = 40)
    public void theRetriedStairIsCheckedAsDeepAsItWasOpened(TestContext context) {
        ServerWorld world = context.getWorld();
        Mine mine = mineAt(context, 2_800_000, CAVE_TO);
        List<BlockPos> box = rock(world, mine.shaft(), 0, CAVE_TO + 60);

        try {
            open(world, mine.shaft(), 0, CAVE_TO);
            cave(world, mine.shaft(), CAVE_FROM, CAVE_TO, 0);
            mine.retryTheStair();
            context.assertTrue(mine.arm(0).cut() == 0, "o ramal recomeça no primeiro degrau");
            MineGuard.check(world, mine);

            List<BlockPos> gaps = gaps(world, mine.shaft(), CAVE_FROM, CAVE_TO);
            context.assertTrue(gaps.isEmpty(), "Regra 748: a conferência deixou " + gaps.size()
                    + " vãos na escada recomeçada, o primeiro em " + (gaps.isEmpty() ? "" : gaps.getFirst().toShortString()));
        } finally {
            cleanUp(world, mine, box);
        }
        context.complete();
    }

    /** O jogo da 0.4.335, refeito: o mineiro parou num degrau de rocha ao lado da escada, e a caverna inteira esperava ele voltar. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_cave_stair", tickLimit = 200)
    public void theFloorDoesNotWaitForWhoStandsInTheCave(TestContext context) {
        ServerWorld world = context.getWorld();
        Mine mine = mineAt(context, 2_850_000, CAVE_FROM);
        MineShaft shaft = mine.shaft();
        List<BlockPos> box = rock(world, shaft, 0, CAVE_TO + 60);
        force(world, box, true);
        open(world, shaft, 0, CAVE_FROM);
        cave(world, shaft, CAVE_FROM, CAVE_TO, 0);
        BlockPos ledge = ledgeBeside(world, shaft);
        VillagerEntity miner = EntityType.VILLAGER.create(world);
        miner.setAiDisabled(true);
        miner.refreshPositionAndAngles(ledge, 0, 0);

        // O chunk forçado só mostra as entidades uns tiques depois, e quantos depende da máquina.
        context.runAtTick(10, () -> world.spawnEntity(miner));
        int[] ticks = {0};
        context.forEachRemainingTick(() -> {
            ticks[0]++;

            if (miner.isRemoved() || ticks[0] < 20 || (ticks[0] < 180 && !MineCasing.lostOf(world, mine).contains(miner))) {
                return;
            }

            try {
                context.assertTrue(MineCasing.lostOf(world, mine).contains(miner),
                        "cenário: o mineiro devia estar fora da mina, com volta a pé");
                MineArm arm = mine.arm(0);
                digOn(world, mine, arm, CAVE_TO + 30);

                context.assertTrue(!arm.isDone() && arm.cut() >= CAVE_TO + 30,
                        "Regra 748: com o mineiro na beira da caverna a escada parou no corte " + arm.cut());
                for (int index = CAVE_FROM; index < CAVE_TO; index++) {
                    BlockPos floor = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)).down();
                    context.assertTrue(MineFlooding.isPassage(floor) || !world.getBlockState(floor).isAir(),
                            "Regra 748: o degrau ficou sem piso em " + floor.toShortString());
                }
                context.assertTrue(world.getBlockState(ledge).isAir() && world.getBlockState(ledge.up()).isAir(),
                        "a casca não fecha em cima de quem está ali");
            } finally {
                miner.discard();
                cleanUp(world, mine, box);
                force(world, box, false);
            }
            context.complete();
        });
    }

    /** Vila em morro: a caixa dela começa lá embaixo, e a rocha funda debaixo do morro não é o chão da vila. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_cave_stair", tickLimit = 40)
    public void theStairUnderAHillVillageIsCasedToo(TestContext context) {
        ServerWorld world = context.getWorld();
        Mine mine = mineAt(context, 2_900_000, CAVE_FROM);
        List<BlockPos> box = rock(world, mine.shaft(), 0, CAVE_TO + 60);
        Colony village = villageOver(box, 20);

        try {
            open(world, mine.shaft(), 0, CAVE_FROM);
            cave(world, mine.shaft(), CAVE_FROM, CAVE_TO, 0);
            digOn(world, mine, mine.arm(0), CAVE_TO + 30);

            List<BlockPos> gaps = gaps(world, mine.shaft(), CAVE_FROM, CAVE_TO);
            context.assertTrue(gaps.isEmpty(), "Regra 750: " + gaps.size() + " vãos em volta da escada debaixo do morro, o "
                    + "primeiro em " + (gaps.isEmpty() ? "" : gaps.getFirst().toShortString()));
        } finally {
            VillageColonyMod.COLONIES.remove(village.id());
            cleanUp(world, mine, box);
        }
        context.complete();
    }

    /** O chão da vila é medido na coluna: os cinco blocos de cima, no morro e debaixo da casa. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_cave_stair", tickLimit = 40)
    public void theVillageGroundIsTheTopOfItsOwnColumn(TestContext context) {
        ServerWorld world = context.getWorld();
        Mine mine = mineAt(context, 2_950_000, 0);
        List<BlockPos> box = rock(world, mine.shaft(), 0, CAVE_FROM);
        Colony village = villageOver(box, 20);
        BlockPos ground = box.getLast();
        BlockPos roof = ground.up(4);

        try {
            shellOf(context, world, ground, "no morro");
            world.setBlockState(roof, Blocks.OAK_PLANKS.getDefaultState(), 18);
            shellOf(context, world, ground, "debaixo da casa");
            context.assertTrue(MineReturn.isVillageShell(world, ground.up()), "o quarto da casa é da vila");
        } finally {
            world.setBlockState(roof, Blocks.AIR.getDefaultState(), 18);
            VillageColonyMod.COLONIES.remove(village.id());
            cleanUp(world, mine, box);
        }
        context.complete();
    }

    private static void shellOf(TestContext context, ServerWorld world, BlockPos ground, String where) {
        context.assertTrue(MineReturn.isVillageShell(world, ground)
                        && MineReturn.isVillageShell(world, ground.down(MineReturn.SHELL_DEPTH - 1)),
                where + ": os cinco blocos de cima são o chão da vila");
        context.assertFalse(MineReturn.isVillageShell(world, ground.down(MineReturn.SHELL_DEPTH + 1)),
                "Regra 750, " + where + ": a rocha funda não é o chão da vila");
    }

    /** Uma vila com a caixa em cima deste terreno, com o fundo {@code below} blocos abaixo dele. */
    private static Colony villageOver(List<BlockPos> box, int below) {
        BlockPos low = box.getFirst();
        BlockPos high = box.getLast();
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(high));
        colony.measure(new VillageBounds(low.getX(), low.getY() - below, low.getZ(), high.getX(), high.getY() + 6, high.getZ()));
        VillageColonyMod.COLONIES.register(colony);
        return colony;
    }

    /** Um lugar de pé fora da mina, encostado no último degrau aberto antes da caverna. */
    private static BlockPos ledgeBeside(ServerWorld world, MineShaft shaft) {
        for (int index = CAVE_FROM - 1; index >= 0; index--) {
            BlockPos cell = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index));
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos at = cell.offset(side);
                if (!world.getBlockState(cell.down()).isAir() && !MineFlooding.isPassage(at) && !MineFlooding.isPassage(at.up())
                        && !MineFlooding.isPassage(at.down()) && !MineFlooding.isPassage(cell.down())) {
                    world.setBlockState(at.down(), Blocks.STONE.getDefaultState(), 18);
                    world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
                    world.setBlockState(at.up(), Blocks.AIR.getDefaultState(), 18);
                    return at;
                }
            }
        }
        throw new IllegalStateException("sem lugar ao lado da escada");
    }

    private static Mine mineAt(TestContext context, int away, int cut) {
        BlockPos at = context.getAbsolutePos(new BlockPos(3, 2, 3));
        MineShaft shaft = MineShaft.opening(new ColonyPos(at.getX() + away, MOUTH_Y, at.getZ() + away), Side.SOUTH, RUN);
        Mine mine = Mine.restore(UUID.randomUUID(), shaft, cut);
        VillageColonyMod.MINES.restore(mine);
        return mine;
    }

    /** O trabalho do mineiro sem o andar: a pedra escolhida ganha a casca, sai, e o piso dela é remendado. */
    private static void digOn(ServerWorld world, Mine mine, MineArm arm, int until) {
        UUID miner = UUID.randomUUID();
        for (int pass = 0; pass < 1_500 && arm.cut() < until && !arm.isDone(); pass++) {
            Optional<BlockPos> next = MineCuts.nextCut(world, miner, mine, arm, true);
            next.ifPresent(at -> {
                MineShell.wrap(world, at);
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
                MineFloor.patch(world, at, mine.plannedCells());
                mine.arm(0).digging();
            });
        }
    }

    /** Os vizinhos de face das células abertas que dão para fora da mina e não têm bloco nenhum. */
    private static List<BlockPos> gaps(ServerWorld world, MineShaft shaft, int from, int to) {
        List<BlockPos> gaps = new ArrayList<>();
        for (int index = from; index < to; index++) {
            BlockPos cell = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index));
            for (Direction face : Direction.values()) {
                BlockPos at = cell.offset(face);
                if (world.getBlockState(cell).isAir() && world.getBlockState(at).isAir() && !MineFlooding.isPassage(at)) {
                    gaps.add(at);
                }
            }
        }
        return gaps;
    }

    private static List<BlockPos> rock(ServerWorld world, MineShaft shaft, int from, int to) {
        BlockPos low = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(from));
        BlockPos high = low;
        for (int index = from; index < to; index++) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index));
            low = BlockPos.min(low, at);
            high = BlockPos.max(high, at);
        }
        List<BlockPos> box = new ArrayList<>();
        BlockPos.iterate(low.add(-5, -5, -5), high.add(5, 6, 5)).forEach(at -> box.add(at.toImmutable()));
        box.forEach(at -> world.setBlockState(at, Blocks.STONE.getDefaultState(), 18));
        return box;
    }

    private static void open(ServerWorld world, MineShaft shaft, int from, int to) {
        for (int index = from; index < to; index++) {
            world.setBlockState(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)), Blocks.AIR.getDefaultState(), 18);
        }
    }

    /** O vão da caverna: as células deste trecho e dois blocos em volta; {@code above} sobe o que fica em volta do degrau. */
    private static void cave(ServerWorld world, MineShaft shaft, int from, int to, int above) {
        for (int index = from; index < to; index++) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index));
            BlockPos.iterate(at.add(-2, -2, -2), at.add(2, above, 2)).forEach(
                    cell -> world.setBlockState(cell, Blocks.AIR.getDefaultState(), 18));
        }
    }

    private static void force(ServerWorld world, List<BlockPos> box, boolean forced) {
        BlockPos low = box.getFirst();
        BlockPos high = box.getLast();
        for (int x = low.getX() >> 4; x <= high.getX() >> 4; x++) {
            for (int z = low.getZ() >> 4; z <= high.getZ() >> 4; z++) {
                world.setChunkForced(x, z, forced);
            }
        }
    }

    private static void cleanUp(ServerWorld world, Mine mine, List<BlockPos> box) {
        VillageColonyMod.MINES.removeOfColony(mine.colonyId());
        box.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
    }
}
