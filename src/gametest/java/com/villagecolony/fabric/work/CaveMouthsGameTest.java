package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.PlayerGround;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

/** A boca de caverna perto das casas é fechada, sem ninguém dentro — Regra 737, ADR-103. */
public class CaveMouthsGameTest implements FabricGameTest {

    private static final int SIDE = 24;

    /** A altura do chão da vila de teste, em cima da base. */
    private static final int GROUND = 13;

    /** O piso da vala a céu aberto, três blocos abaixo do chão. */
    private static final int TRENCH = GROUND - 3;

    /** O vão coberto da boca, encostado na vala. */
    private static final BlockPos MOUTH = new BlockPos(12, TRENCH, 13);

    /** O fundo da caverna, sete blocos abaixo da boca. */
    private static final BlockPos DEEP = new BlockPos(12, TRENCH - 7, 20);

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "cave_mouth_closed", tickLimit = 60)
    public void theCaveMouthNearAHouseIsClosed(TestContext context) {
        village(context, 2_770_000, (base, colony) -> {
            ServerWorld world = context.getWorld();

            cave(world, base);
            int wall = CaveMouths.close(world, colony);

            for (int y = 0; y < 2; y++) {
                BlockState now = world.getBlockState(base.add(MOUTH).up(y));
                context.assertTrue(now.isOpaqueFullCube(world, base.add(MOUTH).up(y)),
                        "Regra 737: a boca da caverna continuou aberta: " + now + ", parede de " + wall);
            }

            context.assertTrue(world.getBlockState(base.add(DEEP)).isAir(), "Regra 737: a caverna devia ficar, só a boca fecha");
            context.assertTrue(world.getBlockState(base.add(MOUTH).north()).isAir(), "Regra 737: a vala a céu aberto é do plano de alturas");
            context.assertTrue(wall == 2, "Regra 737: a parede devia ter os 2 blocos da boca, e teve " + wall);
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "cave_mouth_waits", tickLimit = 60)
    public void theMouthWaitsForTheSheepInside(TestContext context) {
        village(context, 2_772_000, (base, colony) -> {
            ServerWorld world = context.getWorld();

            cave(world, base);
            SheepEntity sheep = EntityType.SHEEP.create(world);
            sheep.refreshPositionAndAngles(base.add(DEEP), 0, 0);

            CaveMouths.close(world, colony, colony.bounds().orElseThrow(), around -> List.of(sheep));
            context.assertTrue(world.getBlockState(base.add(MOUTH)).isAir(), "Regra 737: a boca fechou com a ovelha dentro");

            sheep.refreshPositionAndAngles(base.add(12, GROUND + 1, 20), 0, 0); // em cima da caverna, no pasto
            CaveMouths.close(world, colony, colony.bounds().orElseThrow(), around -> List.of(sheep));
            context.assertFalse(world.getBlockState(base.add(MOUTH)).isAir(), "Regra 737: sem ninguém dentro, a boca devia fechar");
        });
    }

    /** Ficam abertos o recuo raso, a escavação do jogador e a caverna longe das casas. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "cave_mouth_kept", tickLimit = 60)
    public void theHollowAndThePlayersCaveStay(TestContext context) {
        village(context, 2_774_000, (base, colony) -> {
            ServerWorld world = context.getWorld();
            var marks = PlayerGround.snapshot();

            trench(world, base);
            for (int z = 13; z < 19; z++) {
                for (int x = 10; x < 15; x++) {
                    air(world, base.add(x, TRENCH, z), 2);
                }
            }
            context.assertTrue(CaveMouths.close(world, colony) == 0, "Regra 737: o recuo sem fundura não é caverna");

            try {
                cave(world, base);
                PlayerGround.broke(base.add(MOUTH), Blocks.STONE.getDefaultState());
                context.assertTrue(CaveMouths.close(world, colony) == 0, "Regra 334: a boca que o jogador cavou é dele");
            } finally {
                PlayerGround.restore(marks);
            }

            VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
            context.assertTrue(CaveMouths.close(world, colony) == 0, "Regra 737: longe das construções a boca fica");
        });
    }

    /** Uma vala de dois por dez a céu aberto e, na ponta dela, a caverna que desce de bloco em bloco até uma sala. */
    private static void cave(ServerWorld world, BlockPos base) {
        trench(world, base);

        for (int step = 0; step < 7; step++) {
            air(world, base.add(MOUTH).add(0, -step, step), step == 0 ? 2 : 3);
        }
        for (int x = 9; x <= 15; x++) {
            for (int z = 19; z <= 21; z++) {
                air(world, base.add(x, DEEP.getY(), z), 3);
            }
        }
    }

    private static void trench(ServerWorld world, BlockPos base) {
        for (int z = 4; z < 13; z++) {
            air(world, base.add(12, TRENCH, z), GROUND - TRENCH + 1);
        }
    }

    private static void air(ServerWorld world, BlockPos from, int height) {
        for (int y = 0; y < height; y++) {
            world.setBlockState(from.up(y), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }

    private static void village(TestContext context, int far, BiConsumer<BlockPos, Colony> act) {
        ServerWorld world = context.getWorld();
        BlockPos corner = context.getAbsolutePos(BlockPos.ORIGIN);
        BlockPos base = new BlockPos((corner.getX() >> 4 << 4) + far, 80, corner.getZ() >> 4 << 4);

        chunks(world, base, true);
        for (BlockPos at : BlockPos.iterate(base, base.add(SIDE - 1, GROUND, SIDE - 1))) {
            int y = at.getY() - base.getY();
            world.setBlockState(at, (y < GROUND - 3 ? Blocks.STONE : y < GROUND ? Blocks.DIRT : Blocks.GRASS_BLOCK).getDefaultState(),
                    Block.NOTIFY_LISTENERS);
        }

        Colony colony = Colony.create(UUID.randomUUID(), MinecraftTypeAdapter.toColonyPos(base.add(12, GROUND + 1, 12)));
        colony.restoreBounds(new VillageBounds(base.getX() + 1, base.getY(), base.getZ() + 1, base.getX() + SIDE - 2,
                base.getY() + GROUND + 4, base.getZ() + SIDE - 2));
        VillageColonyMod.BUILDINGS.register(new Building(UUID.randomUUID(), colony.id(), ResourceId.vanilla("house"),
                MinecraftTypeAdapter.toColonyPos(base.add(3, GROUND, 3)), MinecraftTypeAdapter.toColonyPos(base.add(6, GROUND + 4, 6))));

        context.waitAndRun(2, () -> {
            try {
                act.accept(base, colony);
            } finally {
                VillageColonyMod.BUILDINGS.removeOfColony(colony.id());
                BlockPos.iterate(base, base.add(SIDE - 1, GROUND, SIDE - 1)).forEach(at ->
                        world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS));
                chunks(world, base, false);
            }
            context.complete();
        });
    }

    private static void chunks(ServerWorld world, BlockPos base, boolean forced) {
        for (int x = base.getX() >> 4; x <= (base.getX() + SIDE) >> 4; x++) {
            for (int z = base.getZ() >> 4; z <= (base.getZ() + SIDE) >> 4; z++) {
                world.setChunkForced(x, z, forced);
            }
        }
    }
}
