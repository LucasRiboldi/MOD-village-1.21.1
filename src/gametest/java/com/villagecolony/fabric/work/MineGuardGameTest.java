package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.gametest.ColonyFixture;
import com.villagecolony.fabric.integration.MineFlooding;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Regra 751, ADR-105: uma guarda só cuida da casca da mina inteira — escada, salão, galeria e bunker — e anda com o ciclo da
 * vila, sem mineiro nenhum procurando pedra.
 */
public class MineGuardGameTest implements FabricGameTest {

    /** Passagens que bastam para trocar toda a rocha natural desta mina, com {@link MineGuard#NATURAL} por vez. */
    private static final int PASSES = 60;

    /** Fundo o bastante para nada ser superfície. */
    private static final int DEEP = 60;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_guard", tickLimit = 100)
    public void theWholeMapIsCasedWithoutAMiner(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos center = context.getAbsolutePos(new BlockPos(1, 1, 1)).add(3_100_000, 150, 3_100_000);
        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(center));
        VillageColonyMod.COLONIES.register(colony);
        ColonyFixture fixture = ColonyFixture.create().owning(colony);
        Mine mine = VillageColonyMod.MINES.open(colony.id(),
                MineShaft.opening(MinecraftTypeAdapter.toColonyPos(center), Side.SOUTH, 8));
        MineShaft shaft = mine.shaft();
        mine.arm(0).rewindTo(shaft.armEnd());
        List<BlockPos> boxes = new ArrayList<>();
        List<BlockPos> cells = new ArrayList<>();

        try {
            for (int index = DEEP; index < shaft.armEnd(); index++) {
                cells.add(MinecraftTypeAdapter.toBlockPos(shaft.positionAt(index)));
            }
            ColonyPos feet = MinecraftTypeAdapter.toColonyPos(center.add(60, -40, 0));
            MineRound.Gallery gallery = new MineRound.Gallery(Side.EAST, 8);
            for (int row = 1; row <= gallery.length(); row++) {
                for (int lane = -1; lane <= 1; lane++) {
                    for (int height = 0; height < MineShaft.HEADROOM; height++) {
                        cells.add(MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, row, lane, height)));
                    }
                }
            }
            MineBunker bunker = new MineBunker(MinecraftTypeAdapter.toColonyPos(center.add(100, -40, 0)), Side.SOUTH);
            List<BlockPos> room = bunker.volume().stream().map(MinecraftTypeAdapter::toBlockPos).toList();

            granite(world, cells, boxes);
            granite(world, room, boxes);
            cells.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
            bunker.room().forEach(at -> world.setBlockState(MinecraftTypeAdapter.toBlockPos(at), Blocks.AIR.getDefaultState(), 18));
            mine.graph().recordRound(new MineRound(feet, List.of(gallery), true));
            mine.graph().recordBunker(bunker);

            // Um vão em cada parte: na escada, no teto do salão, na galeria e no canto do bunker.
            List<BlockPos> holes = List.of(outside(cells, 0, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST),
                    outside(cells, shaft.shared() - DEEP + 40, Direction.UP),
                    MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, 4, 2, 1)),
                    MinecraftTypeAdapter.toBlockPos(bunker.shell().getLast()));
            holes.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));

            MineWorkSites.update(world, colony);
            for (BlockPos hole : holes) {
                context.assertTrue(world.getBlockState(hole).isOf(MineShell.stoneAt(hole)),
                        "Regra 751: o ciclo da vila deixou aberto o vão em " + hole.subtract(center).toShortString());
            }

            for (int pass = 0; pass < PASSES; pass++) {
                MineGuard.pass(world, mine);
            }
            List<BlockPos> bare = bare(world, cells);
            context.assertTrue(bare.isEmpty(), "Regra 751: " + bare.size() + " blocos em volta da mina sem a pedra dela, o "
                    + "primeiro em " + (bare.isEmpty() ? "" : bare.getFirst().subtract(center).toShortString()));
            context.assertTrue(cells.stream().allMatch(at -> world.getBlockState(at).isAir()), "a casca tapou a passagem");
        } finally {
            fixture.cleanUp();
            VillageColonyMod.MINES.removeOfColony(colony.id());
            boxes.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState(), 18));
        }
        context.complete();
    }

    /** O primeiro vizinho, nestas faces, que não é passagem, a partir desta célula. */
    private static BlockPos outside(List<BlockPos> cells, int from, Direction... faces) {
        for (BlockPos cell : cells.subList(from, cells.size())) {
            for (Direction face : faces) {
                if (!cells.contains(cell.offset(face)) && !MineFlooding.isPassage(cell.offset(face))) {
                    return cell.offset(face);
                }
            }
        }
        throw new IllegalStateException("sem parede");
    }

    /** As paredes e o teto que não são a pedra da mina. */
    private static List<BlockPos> bare(ServerWorld world, List<BlockPos> cells) {
        List<BlockPos> bare = new ArrayList<>();
        for (BlockPos cell : cells) {
            for (Direction face : Direction.values()) {
                BlockPos at = cell.offset(face);
                if (face != Direction.DOWN && !MineFlooding.isPassage(at) && !world.getBlockState(at).isOf(MineShell.stoneAt(at))) {
                    bare.add(at);
                }
            }
        }
        return bare;
    }

    private static void granite(ServerWorld world, List<BlockPos> cells, List<BlockPos> boxes) {
        BlockPos low = cells.getFirst();
        BlockPos high = low;
        for (BlockPos at : cells) {
            low = BlockPos.min(low, at);
            high = BlockPos.max(high, at);
        }
        for (BlockPos at : BlockPos.iterate(low.add(-3, -3, -3), high.add(3, 4, 3))) {
            world.setBlockState(at, Blocks.GRANITE.getDefaultState(), 18);
            boxes.add(at.toImmutable());
        }
    }
}
