package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Regra 428: a guarda confere a rede aberta como a escada — o chão furado de uma galeria aberta é tapado e o bloco que
 * surgiu nela vira o próximo corte; a caverna além da parte aberta não vira conserto.
 */
public class MineNetworkKeeperGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_network_keeper")
    public void theOpenGalleryIsKeptLikeTheStair(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        ColonyPos feet = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 140, 6)));
        MineRound.Gallery gallery = new MineRound.Gallery(Side.EAST, 10);
        MineRound.Gallery cave = new MineRound.Gallery(Side.WEST, 1);
        MineRound round = new MineRound(feet, List.of(gallery, cave), false);
        BlockPos origin = MinecraftTypeAdapter.toBlockPos(feet);
        BlockPos low = origin.add(-2, -3, -3);
        BlockPos high = origin.add(12, 4, 3);
        Mine mine = Mine.restore(colonyId, MineShaft.from(new ColonyPos(feet.x(), feet.y() + 40, feet.z()), Side.NORTH), 0);

        try {
            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at, Blocks.STONE.getDefaultState());
            }
            for (int row = 1; row <= 4; row++) {
                for (int lane = -1; lane <= 1; lane++) {
                    for (int height = 0; height < MineShaft.HEADROOM; height++) {
                        world.setBlockState(at(gallery, feet, row, lane, height), Blocks.AIR.getDefaultState());
                    }
                }
            }
            BlockPos hole = at(gallery, feet, 3, 1, -1);
            BlockPos appeared = at(gallery, feet, 2, 1, 2);
            world.setBlockState(hole, Blocks.AIR.getDefaultState());
            world.setBlockState(appeared, Blocks.STONE.getDefaultState());
            world.setBlockState(at(gallery, feet, 7, 0, 0), Blocks.AIR.getDefaultState());
            world.setBlockState(at(gallery, feet, 7, 0, 1), Blocks.AIR.getDefaultState());
            world.setBlockState(at(gallery, feet, 7, 1, 1), Blocks.STONE.getDefaultState());
            // Uma caverna sem parede nem teto na boca de outra galeria: não é túnel aberto, e o chão dela fica.
            for (int lane = -2; lane <= 2; lane++) {
                for (int height = -1; height <= MineShaft.HEADROOM; height++) {
                    world.setBlockState(at(cave, feet, 1, lane, height), Blocks.AIR.getDefaultState());
                }
            }
            BlockPos caveFloor = at(cave, feet, 1, 0, -1);
            mine.graph().recordRound(round);
            VillageColonyMod.MINES.restore(mine);

            MineStairKeeper.check(world, mine, mine.arm(0));
            Optional<BlockPos> repair = MineStairKeeper.next(world, mine, mine.arm(0));

            context.assertTrue(!world.getBlockState(hole).isAir(),
                    "Regra 428: o chão furado da galeria aberta devia ser tapado: " + world.getBlockState(hole));
            context.assertTrue(repair.filter(appeared::equals).isPresent(),
                    "Regra 428: o bloco que surgiu na galeria aberta devia ser o próximo corte: " + repair);
            context.assertTrue(MineNetworkKeeper.openedFloors(world, mine).stream()
                            .noneMatch(floor -> floor.equals(MinecraftTypeAdapter.toColonyPos(at(gallery, feet, 7, 0, -1)))),
                    "a caverna além da parte aberta não é fileira aberta");
            context.assertTrue(world.getBlockState(caveFloor).isAir(),
                    "Regra 428: a caverna aberta na boca da galeria não é túnel e não devia ser aterrada");
        } finally {
            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            VillageColonyMod.MINES.removeOfColony(colonyId);
        }
        context.complete();
    }

    private static BlockPos at(MineRound.Gallery gallery, ColonyPos feet, int row, int lane, int height) {
        return MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, row, lane, height));
    }

    /** Regra 659: a galeria aberta que perdeu piso, parede ou teto para uma caverna é fechada de novo. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_network_cave")
    public void theGalleryOpenedToACaveIsClosedAgain(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        ColonyPos feet = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(2, 170, 6)));
        MineRound.Gallery gallery = new MineRound.Gallery(Side.EAST, 8);
        MineRound round = new MineRound(feet, List.of(gallery), false);
        BlockPos origin = MinecraftTypeAdapter.toBlockPos(feet);
        BlockPos low = origin.add(-2, -4, -5);
        BlockPos high = origin.add(12, 6, 5);
        Mine mine = Mine.restore(colonyId, MineShaft.from(new ColonyPos(feet.x(), feet.y() + 40, feet.z()), Side.NORTH), 0);

        try {
            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at, Blocks.STONE.getDefaultState());
            }
            for (int row = 1; row <= 5; row++) {
                for (int lane = -1; lane <= 1; lane++) {
                    for (int height = 0; height < MineShaft.HEADROOM; height++) {
                        world.setBlockState(at(gallery, feet, row, lane, height), Blocks.AIR.getDefaultState());
                    }
                }
            }
            List<BlockPos> holes = List.of(at(gallery, feet, 4, 0, -1), at(gallery, feet, 4, 2, 0), at(gallery, feet, 4, -2, 1),
                    at(gallery, feet, 4, 0, MineShaft.HEADROOM), at(gallery, feet, 5, 2, 1));
            holes.forEach(at -> world.setBlockState(at, Blocks.AIR.getDefaultState()));
            mine.graph().recordRound(round);
            VillageColonyMod.MINES.restore(mine);

            MineStairKeeper.check(world, mine, mine.arm(0));

            for (BlockPos hole : holes) {
                context.assertTrue(!world.getBlockState(hole).isAir(), "Regra 659: o vão em "
                        + hole.subtract(origin).toShortString() + " da galeria aberta ficou aberto");
            }
            context.assertTrue(world.getBlockState(at(gallery, feet, 4, 0, 0)).isAir(), "a passagem foi tapada");
        } finally {
            for (BlockPos at : BlockPos.iterate(low, high)) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            VillageColonyMod.MINES.removeOfColony(colonyId);
        }
        context.complete();
    }
}
