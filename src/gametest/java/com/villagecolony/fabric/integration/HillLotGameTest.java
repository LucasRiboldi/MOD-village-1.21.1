package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ColonyPos;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;
import java.util.function.IntBinaryOperator;

/**
 * Regras 459, 590 e 746: no morro, o lote corta até 8 e aterra até 4, vale com 2 lados acessíveis ligados por fora, e só onde a
 * escada de um bloco por coluna chega ao morro. Fora da arena, porque o teto de barreira dela fica a 8 do chão.
 */
public class HillLotGameTest implements FabricGameTest {

    private static final int SIDE = 3;
    private static final int AROUND = 3;

    /** A encosta de 7 ao lado da rua: o lote é cortado e a rampa abre os outros lados. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "hill_lot")
    public void aLotSevenAboveTheStreetWithTwoOpenSidesIsAccepted(TestContext context) {
        BlockPos origin = terrain(context, 0, (dx, dz) -> dx < 0 ? 0 : 7);

        try {
            Optional<Integer> floor = LotLevel.flatGroundAt(context.getWorld(), UUID.randomUUID(), origin.getX(),
                    origin.getZ(), origin.getY(), origin.getY(), new ColonyPos(SIDE, 3, SIDE));

            context.assertTrue(floor.isPresent() && floor.get() == origin.getY() + 1,
                    "Regra 459: o lote 7 acima da rua, com a rampa abrindo os lados, devia ser aceito: " + floor);
        } finally {
            clear(context, origin);
        }

        context.complete();
    }

    /** O pedestal sobre o barranco: só o lado da rua chega a ele, e o lote é recusado. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "hill_lot")
    public void aPedestalReachedOnlyFromTheStreetIsRefused(TestContext context) {
        BlockPos origin = terrain(context, 60,
                (dx, dz) -> dx < 0 ? 0 : dx < SIDE && dz >= 0 && dz < SIDE ? -2 : -4);

        try {
            Optional<Integer> floor = LotLevel.flatGroundAt(context.getWorld(), UUID.randomUUID(), origin.getX(),
                    origin.getZ(), origin.getY(), origin.getY(), new ColonyPos(SIDE, 3, SIDE));

            context.assertTrue(floor.isEmpty(),
                    "Regra 459: o pedestal com só o lado da rua acessível foi aceito: " + floor);
            context.assertTrue(LotAccess.reachableSides(context.getWorld(), origin.getX(), origin.getZ(), SIDE, SIDE,
                    origin.getY()) == 1, "controle: o lado da rua devia ser o único acessível");
        } finally {
            clear(context, origin);
        }

        context.complete();
    }

    /** Regra 590: o lote com três lados em degrau de 2 é encosta forte; com a rampa de 1 em volta, é aceito. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "hill_lot")
    public void aLotThatEndsInAPedestalIsRefusedAsSteep(TestContext context) {
        for (int drop = 1; drop <= 2; drop++) {
            int fall = drop;
            BlockPos origin = terrain(context, 120 + 60 * drop,
                    (dx, dz) -> dx < 0 || dx < SIDE && dz >= 0 && dz < SIDE ? 0 : -fall);
            UUID colonyId = UUID.randomUUID();

            try {
                Optional<Integer> floor = LotLevel.flatGroundAt(context.getWorld(), colonyId, origin.getX(),
                        origin.getZ(), origin.getY(), origin.getY(), new ColonyPos(SIDE, 3, SIDE));

                context.assertTrue(floor.isPresent() == (drop == 1), "Regra 590: com degrau de " + drop
                        + " em três lados, o lote deu " + floor);
            } finally {
                clear(context, origin);
            }
        }

        context.complete();
    }

    /** Regra 746: o paredão de 20 a oito blocos do lote pediria muro; o de 12 cabe na escada de até dezesseis blocos. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "hill_lot")
    public void aLotWhoseStairNeverReachesTheHillIsRefused(TestContext context) {
        for (int rise : new int[] {12, 20}) {
            BlockPos origin = terrain(context, 400 + 10 * rise, 17,
                    (dx, dz) -> dx < -8 || dz < -8 || dx >= SIDE + 8 || dz >= SIDE + 8 ? rise : 0);

            try {
                Optional<Integer> floor = LotLevel.flatGroundAt(context.getWorld(), UUID.randomUUID(), origin.getX(),
                        origin.getZ(), origin.getY(), origin.getY(), new ColonyPos(SIDE, 3, SIDE));

                context.assertTrue(floor.isPresent() == (rise == 12), "Regra 746: com o morro " + rise + " acima, o lote deu " + floor);
            } finally {
                clear(context, origin, 17);
            }
        }

        context.complete();
    }

    private static BlockPos terrain(TestContext context, int offset, IntBinaryOperator height) {
        return terrain(context, offset, AROUND, height);
    }

    /** Areia com o topo da coluna (dx, dz) em {@code rua + height(dx, dz)}, longe da arena, até {@code around} blocos do lote. */
    private static BlockPos terrain(TestContext context, int offset, int around, IntBinaryOperator height) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 4, 1)).add(1_000_000, 0, 3_100_000 + offset);

        for (int dx = -around; dx < SIDE + around; dx += 4) {
            for (int dz = -around; dz < SIDE + around; dz += 4) {
                world.getChunk(origin.add(dx, 0, dz));
            }
        }
        world.getChunk(origin.add(SIDE + around, 0, SIDE + around));

        for (int dx = -around; dx < SIDE + around; dx++) {
            for (int dz = -around; dz < SIDE + around; dz++) {
                int top = height.applyAsInt(dx, dz);
                for (int dy = -8; dy <= 22; dy++) {
                    Block block = dy > top ? Blocks.AIR : dy < top - 1 ? Blocks.STONE : Blocks.SAND;
                    world.setBlockState(origin.add(dx, dy, dz), block.getDefaultState());
                }
            }
        }

        return origin;
    }

    private static void clear(TestContext context, BlockPos origin) {
        clear(context, origin, AROUND);
    }

    private static void clear(TestContext context, BlockPos origin, int around) {
        for (BlockPos pos : BlockPos.iterate(origin.add(-around, -8, -around),
                origin.add(SIDE + around - 1, 22, SIDE + around - 1))) {
            context.getWorld().setBlockState(pos, Blocks.AIR.getDefaultState());
        }
    }
}
