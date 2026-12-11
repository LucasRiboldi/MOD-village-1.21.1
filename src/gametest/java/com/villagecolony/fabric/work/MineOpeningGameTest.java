package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineMouths;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A boca em escada reta que o save trouxe (Regra 426) e a rede gravada (Regra 425) no caminho do mineiro: da boca ele desce pela escada
 * reta até o nível de baixo, e a pedra num corredor da rede, longe do salão, ainda é do nível.
 */
public class MineOpeningGameTest implements FabricGameTest {

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "mine_opening")
    public void theStraightMouthLeadsDownAndTheNetworkCountsAsTheLevel(TestContext context) {
        ServerWorld world = context.getWorld();
        UUID colonyId = UUID.randomUUID();
        ColonyPos mouth = MinecraftTypeAdapter.toColonyPos(context.getAbsolutePos(new BlockPos(3, 72, 3)));
        MineShaft opening = MineShaft.straightOpening(mouth, Side.NORTH);
        MineShaft now = opening.deepened();
        BlockPos mouthAt = MinecraftTypeAdapter.toBlockPos(mouth);
        BlockPos nowAt = MinecraftTypeAdapter.toBlockPos(now.entry());
        ColonyPos corridor = new ColonyPos(now.entry().x() + 20, now.entry().y() + 1, now.entry().z());
        BlockPos far = MinecraftTypeAdapter.toBlockPos(corridor).east(30);

        try {
            // A boca tem chão; o nível de baixo, rocha alta em cima, para o mapa de alturas não o tomar por superfície.
            world.setBlockState(mouthAt.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(nowAt.up(16), Blocks.STONE.getDefaultState());
            Mine mine = Mine.restore(colonyId, now, 0);
            mine.graph().recordStage(opening);
            mine.graph().recordRound(new MineRound(corridor, List.of(new MineRound.Gallery(Side.EAST, 32)), false));
            VillageColonyMod.MINES.restore(mine);
            MineEntrance.forget(colonyId);

            List<BlockPos> route = MineEntrance.route(world, colonyId, mine);
            context.assertTrue(route.size() > 5 && route.getFirst().equals(mouthAt) && route.getLast().equals(nowAt),
                    "a rota devia ir da boca ao nível de baixo: " + route);
            for (int flight = 1; flight <= 4; flight++) {
                BlockPos leg = route.get(flight);
                int row = 3 * flight;
                context.assertTrue(leg.equals(new BlockPos(mouthAt.getX(),
                                mouthAt.getY() - Math.min(row, MineShaft.OPENING_STEPS), mouthAt.getZ() - row)),
                        "Regra 426: a descida da boca devia ser reta, para o norte, 10 blocos: " + route.subList(0, 5));
            }

            BlockPos lastStep = MinecraftTypeAdapter.toBlockPos(opening.positionAt(MineShaft.CARVED - 1));
            context.assertTrue(MineMouths.stairCells(mouthAt, Direction.NORTH).contains(lastStep),
                    "Regra 356 com a 426: a escada que fica aberta na boca devia ser a reta da mina que nasceu nela");

            Optional<BlockPos> fromTheSurface = MineEntrance.legDown(world, colonyId, far.up(25), far);
            context.assertTrue(fromTheSurface.filter(at -> at.isWithinDistance(mouthAt, 2.5)).isPresent(),
                    "Regra 425: com a pedra no corredor da rede, longe do salão, na superfície ele devia ir à boca: "
                            + fromTheSurface);
            Optional<BlockPos> inTheCorridor = MineEntrance.legDown(world, colonyId, far.west(5), far);
            context.assertTrue(inTheCorridor.isEmpty(),
                    "no corredor da rede, no nível da pedra, a descida não devia mandar nele: " + inTheCorridor);
        } finally {
            world.setBlockState(mouthAt.down(), Blocks.AIR.getDefaultState());
            world.setBlockState(nowAt.up(16), Blocks.AIR.getDefaultState());
            VillageColonyMod.MINES.removeOfColony(colonyId);
            MineEntrance.forget(colonyId);
        }
        context.assertTrue(MineMouths.stairCells(mouthAt, Direction.NORTH)
                        .contains(MinecraftTypeAdapter.toBlockPos(MineShaft.opening(mouth, Side.NORTH).positionAt(
                                MineShaft.opening(mouth, Side.NORTH).carved() - 1))),
                "Regra 468: a boca sem mina conhecida desce pela escadaria circular");

        context.complete();
    }
}
