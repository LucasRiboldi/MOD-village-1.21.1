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
 * Regras 390, 495 e 514: o caminho sem o grafo por cima vira relva, ou arenito no deserto; o da vila gerada sai logo, o que a
 * colônia calçou espera 2 dias, só o Zelador troca, ao lado da coluna, um bloco por vez, e o caminho que o jogador pôs fica.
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

            com.villagecolony.data.save.ColonySavedData.get(world.getServer()).roadGraphs()
                    .markLaid(colony.id(), colonyPath.getX(), colonyPath.getZ());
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
     * Regra 561 (jogo da 0.4.276: o Zelador esperou 1.200 tiques em cada coluna fora de alcance, e voltou a ela na releitura
     * seguinte): parado sem chegar mais perto por 200 tiques, ele larga a coluna, segue para a próxima, e a largada só
     * volta no dia seguinte.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_trim_keeper", tickLimit = 20)
    public void theColumnOutOfReachIsLeftForTheDay(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_850_400, 0, 2_850_000);

        chunks(world, origin, true);

        for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
            world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), 18);
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(12, 1, 12));
        Colony colony = fixture.colony();
        BlockPos near = origin.add(12, 0, 3);
        BlockPos far = origin.add(22, 0, 22);
        List<ColonyPos> surplus = List.of(MinecraftTypeAdapter.toColonyPos(near), MinecraftTypeAdapter.toColonyPos(far));
        Worker worker = fixture.emptyHandedWorker(context, ProfessionType.GROUNDSKEEPER, new BlockPos(1, 2, 1));
        int wait = PathTrim.waitDays;

        try {
            PathTrim.waitDays = 0;
            world.setBlockState(near, Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(far, Blocks.DIRT_PATH.getDefaultState(), 18);
            PathTrim.offer(colony.id(), surplus);

            VillagerEntity keeper = (VillagerEntity) world.getEntity(worker.villagerId());

            if (keeper == null) {
                throw new AssertionError("o Zelador do teste não existe");
            }

            keeper.setAiDisabled(true);
            keeper.refreshPositionAndAngles(origin.add(3, 1, 3), 0, 0);

            int passes = 0;

            while (PathTrim.work(world, colony, keeper) == -1 && passes < 200) {
                passes++;
            }

            context.assertTrue(passes * GroundKeeper.EVERY <= PathTrim.STALL_AFTER + 2 * GroundKeeper.EVERY,
                    "Regra 561: ele esperou " + passes * GroundKeeper.EVERY + " tiques parado na coluna fora de alcance");

            context.assertTrue(GroundKeeper.idleReason(world, colony, keeper).equals("trim_out_of_reach"),
                    "Regra 570: o motivo da espera devia ser a coluna que ele largou: "
                            + GroundKeeper.idleReason(world, colony, keeper));

            PathTrim.offer(colony.id(), surplus);
            PathTrim.work(world, colony, keeper);
            context.assertTrue(PathTrim.targetOf(colony.id(), keeper.getUuid()).filter(far::equals).isPresent(),
                    "Regra 561: depois da releitura ele voltou à coluna que largou hoje: "
                            + PathTrim.targetOf(colony.id(), keeper.getUuid()));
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
     * Regra 521 (jogo da 0.4.252 no deserto: o Zelador abriu o céu da boca da mina numa duna em 49 passadas e trocou só 2
     * caminhos no jogo todo): a limpeza da porta e da escada da mina não gasta a janela do chão. Na mesma passada ele
     * segue para a troca do caminho.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_trim_keeper", tickLimit = 20)
    public void clearingTheMineStairDoesNotStarveTheTrim(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_850_200, 0, 2_850_000);

        chunks(world, origin, true);

        for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
            world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), 18);
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(12, 1, 12));
        Colony colony = fixture.colony();
        BlockPos colonyPath = origin.add(20, 0, 20);
        Worker worker = fixture.emptyHandedWorker(context, ProfessionType.GROUNDSKEEPER, new BlockPos(1, 2, 1));
        int wait = PathTrim.waitDays;
        var clearings = GroundKeeper.clearings;

        try {
            world.setBlockState(colonyPath, Blocks.DIRT_PATH.getDefaultState(), 18);
            com.villagecolony.data.save.ColonySavedData.get(world.getServer()).roadGraphs()
                    .markLaid(colony.id(), colonyPath.getX(), colonyPath.getZ());
            PathTrim.waitDays = 0;
            PathTrim.offer(colony.id(), List.of(MinecraftTypeAdapter.toColonyPos(colonyPath)));

            VillagerEntity keeper = (VillagerEntity) world.getEntity(worker.villagerId());

            if (keeper == null) {
                throw new AssertionError("o Zelador do teste não existe");
            }

            keeper.setAiDisabled(true);
            keeper.refreshPositionAndAngles(colonyPath.add(-1, 1, 0), 0, 0);
            // A boca da mina tem sempre 16 blocos a tirar, como a duna do deserto.
            GroundKeeper.clearings = (on, of) -> 16;
            KeeperShift.open(colony.id(), true);

            for (int pass = 0; pass < KeeperShift.COLUMNS_PER_SHIFT && VillageRoad.isPathBlock(world.getBlockState(colonyPath));
                    pass++) {
                GroundKeeper.day(world, colony, keeper);
            }

            context.assertFalse(VillageRoad.isPathBlock(world.getBlockState(colonyPath)),
                    "Regra 521: com a escada da mina a limpar, o Zelador não trocou o caminho ao lado dele");
        } finally {
            GroundKeeper.clearings = clearings;
            PathTrim.waitDays = wait;
            KeeperShift.nothingLeft(colony.id());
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
     * Regra 514: só o Zelador troca o caminho. Quem está no turno de nivelamento não anda até ele nem o muda, e dois
     * Zeladores (Regra 451) vão cada um para a sua coluna.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_trim_shift", tickLimit = 20)
    public void onlyTheKeepersTrimAndEachHasHisColumn(TestContext context) {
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
        Worker secondWorker = fixture.emptyHandedWorker(context, ProfessionType.GROUNDSKEEPER, new BlockPos(1, 2, 2));
        Worker helperWorker = fixture.emptyHandedWorker(context, ProfessionType.FARMER, new BlockPos(2, 2, 1));
        int wait = PathTrim.waitDays;
        long clock = world.getTimeOfDay();

        try {
            VillagerEntity keeper = (VillagerEntity) world.getEntity(keeperWorker.villagerId());
            VillagerEntity second = (VillagerEntity) world.getEntity(secondWorker.villagerId());
            VillagerEntity helper = (VillagerEntity) world.getEntity(helperWorker.villagerId());

            if (keeper == null || second == null || helper == null) {
                throw new AssertionError("os aldeões do teste não existem");
            }

            keeper.setAiDisabled(true);
            second.setAiDisabled(true);
            helper.setAiDisabled(true);
            world.setBlockState(near, Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(far, Blocks.DIRT_PATH.getDefaultState(), 18);
            PathTrim.waitDays = 0;
            PathTrim.offer(colony.id(), List.of(MinecraftTypeAdapter.toColonyPos(far), MinecraftTypeAdapter.toColonyPos(near)));

            helper.refreshPositionAndAngles(far.add(1, 1, 0), 0, 0);
            world.setTimeOfDay(Math.floorDiv(clock, 24_000L) * 24_000L + 3_000L);
            LevelingShift.begin(helper, world.getTime());

            LevelingShift.pass(world, colony, helper, true);
            context.assertFalse(PathTrim.isWalking(colony.id(), helper.getUuid()),
                    "Regra 514: quem está no turno de nivelamento foi limpar o caminho");
            context.assertTrue(VillageRoad.isPathBlock(world.getBlockState(far)),
                    "Regra 514: quem está no turno de nivelamento trocou o caminho");

            // Os dois mais perto da mesma coluna: o primeiro a reserva, e o segundo vai para a outra.
            keeper.refreshPositionAndAngles(origin.add(12, 1, 12), 0, 0);
            second.refreshPositionAndAngles(origin.add(13, 1, 13), 0, 0);
            context.assertTrue(PathTrim.work(world, colony, keeper) == -1, "o Zelador longe não foi andar até a coluna");
            context.assertTrue(PathTrim.work(world, colony, second) == -1, "o segundo Zelador não ganhou coluna");
            second.refreshPositionAndAngles(far.add(1, 1, 0), 0, 0);
            context.assertTrue(PathTrim.work(world, colony, second) == 1,
                    "Regra 495: o segundo Zelador não trocou a coluna dele, ou foi para a do primeiro");
            context.assertTrue(VillageRoad.isPathBlock(world.getBlockState(near)), "a coluna do Zelador mudou com ele longe");
        } finally {
            world.setTimeOfDay(clock);
            PathTrim.waitDays = wait;
            WorkTargets.clear(keeperWorker.villagerId());
            WorkTargets.clear(secondWorker.villagerId());
            WorkTargets.clear(helperWorker.villagerId());
            fixture.cleanUp();

            for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 2, SIZE))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 18);
            }

            chunks(world, origin, false);
        }

        context.complete();
    }

    /**
     * Regra 514 (jogo da 0.4.248: 760 caminhos fora da linha e nenhum trocado nos 2 primeiros dias): o caminho que a colônia
     * não calçou sai sem esperar, e vira relva também no bioma de neve.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "path_trim_keeper", tickLimit = 20)
    public void theVillagePathLeavesAtOnceAsGrass(TestContext context) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 100, 1)).add(2_850_000, 0, 2_850_300);

        chunks(world, origin, true);

        for (BlockPos at : BlockPos.iterate(origin, origin.add(SIZE, 0, SIZE))) {
            world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), 18);
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(12, 1, 12));
        Colony colony = fixture.colony();
        BlockPos plains = origin.add(3, 0, 3);
        BlockPos snowy = origin.add(18, 0, 18);

        try {
            biome(world, snowy, "minecraft:snowy_plains");
            world.setBlockState(plains, Blocks.DIRT_PATH.getDefaultState(), 18);
            world.setBlockState(snowy, Blocks.DIRT_PATH.getDefaultState(), 18);
            PathTrim.offer(colony.id(), List.of(MinecraftTypeAdapter.toColonyPos(plains), MinecraftTypeAdapter.toColonyPos(snowy)));

            context.assertTrue(PathTrim.pass(world, colony) == 2, "Regra 514: o caminho da vila gerada esperou os 2 dias");
            context.assertTrue(world.getBlockState(plains).isOf(Blocks.GRASS_BLOCK),
                    "Regra 514: na planície virou " + world.getBlockState(plains));
            context.assertTrue(world.getBlockState(snowy).isOf(Blocks.GRASS_BLOCK),
                    "Regra 514: na neve virou " + world.getBlockState(snowy));
        } finally {
            fixture.cleanUp();
            biome(world, snowy, "minecraft:plains");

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
