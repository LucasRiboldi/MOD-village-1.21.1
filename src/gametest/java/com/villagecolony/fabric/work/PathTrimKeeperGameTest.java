package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.core.worker.model.Worker;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.fabric.integration.PlayerGround;
import com.villagecolony.fabric.integration.VillageRoad;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/**
 * Regras 390 e 495: o caminho fora de toda linha volta ao solo do bioma depois de 2 dias, quem o troca é o Zelador ou quem
 * está no turno de nivelamento, ao lado da coluna, um bloco por vez, e o caminho que o jogador pôs fica.
 */
public class PathTrimKeeperGameTest implements FabricGameTest {

    private static final int SIZE = 24;

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_trim_keeper", tickLimit = 20)
    public void onlyTheColonyPathLeavesAndTheKeeperWalksToIt(TestContext context) {
        ServerWorld world = context.getWorld();
        // Longe da bateria: a plataforma não pode invadir a arena vizinha.
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_850_000, 0, 2_850_000);

        chunks(world, origin, true);

        for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
            world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), 18);
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(12, 1, 12));
        Colony colony = fixture.colony();
        BlockPos colonyPath = origin.add(20, 0, 20);
        BlockPos playerPath = origin.add(21, 0, 20);
        List<ColonyPos> surplus = List.of(MinecraftTypeAdapter.toColonyPos(colonyPath),
                MinecraftTypeAdapter.toColonyPos(playerPath));
        Worker worker = fixture.emptyHandedWorker(context, ProfessionType.GROUNDSKEEPER, new BlockPos(1, 2, 1));
        int wait = PathTrim.waitDays;

        try {
            world.setBlockState(colonyPath, Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(playerPath, Blocks.DIRT_PATH.getDefaultState(), 18);
            PlayerGround.placed(playerPath, Blocks.GRASS_BLOCK.getDefaultState(), Blocks.DIRT_PATH.getDefaultState());

            PathTrim.offer(colony.id(), surplus);
            context.assertTrue(PathTrim.pass(world, colony) == 0, "Regra 390: o caminho saiu antes dos 2 dias fora da linha");
            context.assertTrue(VillageRoad.isPathBlock(world.getBlockState(colonyPath)), "Regra 390: o caminho da colônia sumiu cedo");

            PathTrim.waitDays = 0;
            PathTrim.offer(colony.id(), surplus);

            VillagerEntity keeper = (VillagerEntity) world.getEntity(worker.villagerId());

            if (keeper == null) {
                throw new AssertionError("o Zelador do teste não existe");
            }

            keeper.setAiDisabled(true);
            keeper.refreshPositionAndAngles(origin.add(3, 1, 3), 0, 0);

            context.assertTrue(PathTrim.work(world, colony, keeper) == -1, "Regra 390: o Zelador longe não foi andar até a coluna");
            context.assertTrue(VillageRoad.isPathBlock(world.getBlockState(colonyPath)),
                    "Regra 390: o caminho mudou com o Zelador longe dele");
            context.assertTrue(WorkTargets.of(keeper.getUuid()).isPresent(), "Regra 390: o Zelador não ganhou para onde andar");

            keeper.refreshPositionAndAngles(colonyPath.add(-1, 1, 0), 0, 0);

            context.assertTrue(PathTrim.work(world, colony, keeper) == 1, "Regra 390: o Zelador ao lado não trocou a coluna");
            context.assertFalse(VillageRoad.isPathBlock(world.getBlockState(colonyPath)),
                    "Regra 390: o caminho da colônia não voltou ao solo");
            context.assertTrue(PathTrim.work(world, colony, keeper) == 0, "Regra 390: o Zelador trocou mais de um bloco");
            context.assertTrue(VillageRoad.isPathBlock(world.getBlockState(playerPath)),
                    "Regra 390: o caminho do jogador voltou ao solo");
        } finally {
            PathTrim.waitDays = wait;
            WorkTargets.clear(worker.villagerId());
            fixture.cleanUp();

            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 2, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            chunks(world, origin, false);
        }

        context.complete();
    }

    /**
     * Regra 495 (jogo da 0.4.244: 1.022 caminhos fora da linha, 1 a 16 trocados por dia): quem está no turno de nivelamento
     * também limpa, cada um na sua coluna, e a coluna de um não é a do outro.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_trim_keeper", tickLimit = 20)
    public void whoeverIsOnTheLevelingShiftTrimsToo(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_850_000, 0, 2_850_200);

        chunks(world, origin, true);

        for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
            world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), 18);
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(12, 1, 12));
        Colony colony = fixture.colony();
        BlockPos near = origin.add(18, 0, 18);
        BlockPos far = origin.add(4, 0, 4);
        Worker keeperWorker = fixture.emptyHandedWorker(context, ProfessionType.GROUNDSKEEPER, new BlockPos(1, 2, 1));
        Worker helperWorker = fixture.emptyHandedWorker(context, ProfessionType.FARMER, new BlockPos(2, 2, 1));
        int wait = PathTrim.waitDays;
        long clock = world.getTimeOfDay();

        try {
            VillagerEntity keeper = (VillagerEntity) world.getEntity(keeperWorker.villagerId());
            VillagerEntity helper = (VillagerEntity) world.getEntity(helperWorker.villagerId());

            if (keeper == null || helper == null) {
                throw new AssertionError("os aldeões do teste não existem");
            }

            keeper.setAiDisabled(true);
            helper.setAiDisabled(true);
            world.setBlockState(near, Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(far, Blocks.DIRT_PATH.getDefaultState(), 18);
            PathTrim.waitDays = 0;
            PathTrim.offer(colony.id(), List.of(MinecraftTypeAdapter.toColonyPos(far), MinecraftTypeAdapter.toColonyPos(near)));

            // Os dois mais perto da mesma coluna: o Zelador a reserva, e o ajudante vai para a outra.
            keeper.refreshPositionAndAngles(origin.add(12, 1, 12), 0, 0);
            helper.refreshPositionAndAngles(origin.add(13, 1, 13), 0, 0);
            world.setTimeOfDay(Math.floorDiv(clock, 24_000L) * 24_000L + 3_000L);
            LevelingShift.begin(helper, world.getTime());

            context.assertTrue(PathTrim.work(world, colony, keeper) == -1, "o Zelador longe não foi andar até a coluna");
            LevelingShift.pass(world, colony, helper, true);
            context.assertTrue(PathTrim.isWalking(colony.id(), helper.getUuid()),
                    "Regra 495: quem está no turno de nivelamento não foi limpar o caminho");

            helper.refreshPositionAndAngles(far.add(1, 1, 0), 0, 0);
            LevelingShift.pass(world, colony, helper, true);
            context.assertFalse(VillageRoad.isPathBlock(world.getBlockState(far)),
                    "Regra 495: o ajudante ao lado não trocou a coluna dele, ou foi para a do Zelador");
            context.assertTrue(VillageRoad.isPathBlock(world.getBlockState(near)), "a coluna do Zelador mudou com ele longe");
        } finally {
            world.setTimeOfDay(clock);
            PathTrim.waitDays = wait;
            WorkTargets.clear(keeperWorker.villagerId());
            WorkTargets.clear(helperWorker.villagerId());
            fixture.cleanUp();

            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 2, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            chunks(world, origin, false);
        }

        context.complete();
    }

    /** Regra 440: no deserto, a coluna de caminho de areia que sai da linha vira arenito firme, e não areia solta. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_trim_keeper", tickLimit = 20)
    public void theDesertPathLeavesAsSandstone(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_850_000, 0, 2_850_100);

        chunks(world, origin, true);

        for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
            world.setBlockState(at, Blocks.SAND.getDefaultState(), 18);
            world.setBlockState(at.down(), Blocks.SANDSTONE.getDefaultState(), 18);
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(12, 1, 12));
        Colony colony = fixture.colony();
        BlockPos colonyPath = origin.add(20, 0, 20);
        Worker worker = fixture.emptyHandedWorker(context, ProfessionType.GROUNDSKEEPER, new BlockPos(1, 2, 1));
        int wait = PathTrim.waitDays;

        try {
            biome(world, colonyPath, "minecraft:desert");
            world.setBlockState(colonyPath, com.villagecolony.fabric.content.ModContent.SAND_PATH.getDefaultState(), 18);
            PathTrim.waitDays = 0;
            PathTrim.offer(colony.id(), List.of(MinecraftTypeAdapter.toColonyPos(colonyPath)));

            VillagerEntity keeper = (VillagerEntity) world.getEntity(worker.villagerId());

            if (keeper == null) {
                throw new AssertionError("o Zelador do teste não existe");
            }

            keeper.setAiDisabled(true);
            keeper.refreshPositionAndAngles(colonyPath.add(-1, 1, 0), 0, 0);

            context.assertTrue(PathTrim.work(world, colony, keeper) == 1, "Regra 390: o Zelador ao lado não trocou a coluna");
            context.assertTrue(world.getBlockState(colonyPath).isOf(Blocks.SANDSTONE),
                    "Regra 440: a coluna do deserto que saiu da linha virou " + world.getBlockState(colonyPath));
        } finally {
            PathTrim.waitDays = wait;
            WorkTargets.clear(worker.villagerId());
            fixture.cleanUp();
            biome(world, colonyPath, "minecraft:plains");

            for (BlockPos at : BlockPos.iterate(origin.down(), origin.add(SIZE, 2, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            chunks(world, origin, false);
        }

        context.complete();
    }

    private static void biome(ServerWorld world, BlockPos at, String biome) {
        world.getServer().getCommandManager().executeWithPrefix(world.getServer().getCommandSource().withSilent(),
                "fillbiome " + (at.getX() - 2) + " " + (at.getY() - 2) + " " + (at.getZ() - 2) + " "
                        + (at.getX() + 2) + " " + (at.getY() + 2) + " " + (at.getZ() + 2) + " " + biome);
    }

    private static void chunks(ServerWorld world, BlockPos origin, boolean forced) {
        for (int x = origin.getX() >> 4; x <= (origin.getX() + SIZE) >> 4; x++) {
            for (int z = origin.getZ() >> 4; z <= (origin.getZ() + SIZE) >> 4; z++) {
                world.setChunkForced(x, z, forced);
            }
        }
    }
}
