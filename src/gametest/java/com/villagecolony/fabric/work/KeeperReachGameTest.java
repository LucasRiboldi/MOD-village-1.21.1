package com.villagecolony.fabric.work;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.PathStep;
import com.villagecolony.core.type.Side;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.brain.WorkTargets;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Regra 770 (jogo da 0.4.336: o Zelador passou 78% do expediente andando, a colunas a 70 blocos que ele não alcançava): ele faz
 * o serviço mais perto, larga de uma vez a região que não alcança e não para entre dois trechos da caminhada.
 */
public class KeeperReachGameTest implements FabricGameTest {

    private static final int LENGTH = 40;
    private static final int WIDTH = 12;

    /** Uma faixa plana de grama de 40 por 12, acima da arena, com o Zelador parado numa ponta. */
    private record Strip(ServerWorld world, BlockPos origin, Colony colony, VillagerEntity keeper) {

        BlockPos at(int x, int z) {
            return origin.add(x, 0, z);
        }

        /** Um calombo de 1 bloco: serviço do plano de alturas. */
        BlockPos bump(int x, int z) {
            world.setBlockState(at(x, z).up(), Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
            return at(x, z);
        }

        /** Caminho sem o grafo por cima: serviço de troca. */
        BlockPos path(int x, int z) {
            world.setBlockState(at(x, z), Blocks.DIRT_PATH.getDefaultState(), Block.NOTIFY_LISTENERS);
            return at(x, z);
        }

        void offerTrims(BlockPos... paths) {
            PathTrim.offer(colony.id(), Stream.of(paths).map(MinecraftTypeAdapter::toColonyPos).toList());
        }

        String level() {
            return GradeWork.targetOf(colony.id(), keeper.getUuid())
                    .map(to -> (to[0] - origin.getX()) + "," + (to[1] - origin.getZ())).orElse("nenhuma");
        }

        String trim() {
            return PathTrim.targetOf(colony.id(), keeper.getUuid())
                    .map(to -> (to.getX() - origin.getX()) + "," + (to.getZ() - origin.getZ())).orElse("nenhuma");
        }
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_reach", tickLimit = 20)
    public void withStreetToPaveHeOnlyLevelsBesideHim(TestContext context) {
        onStrip(context, strip -> {
            strip.bump(36, 6);
            PathLinks.offerRepair(strip.colony.id(), List.of(new PathStep(strip.at(5, 6).getX(), strip.origin.getY(),
                    strip.at(5, 6).getZ(), Side.EAST, 0, 0)));
            KeeperShift.open(strip.colony.id(), false);
            GroundKeeper.day(strip.world, strip.colony, strip.keeper);
            context.assertTrue(strip.level().equals("nenhuma"),
                    "Regra 770: com rua a calçar ao lado, ele foi nivelar a 33 blocos: " + strip.level());

            PathLinks.drop(strip.colony.id());
            GroundKeeper.day(strip.world, strip.colony, strip.keeper);
            context.assertTrue(strip.level().equals("36,6"),
                    "controle, Regra 357: sem rua por arrumar, ele devia ir à coluna longe, e a dele é " + strip.level());
        });
    }

    /** Regra 802 (jogo da 0.4.347: 29 paradas com rua por calçar e nada a nivelar ao lado): sem serviço, ele vai à coluna longe. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_reach", tickLimit = 20)
    public void withNothingBesideHimHeStopsWaitingForTheStreet(TestContext context) {
        onStrip(context, strip -> {
            strip.bump(36, 6);
            PathLinks.offerRepair(strip.colony.id(), List.of(new PathStep(strip.at(5, 6).getX(), strip.origin.getY(),
                    strip.at(5, 6).getZ(), Side.EAST, 0, 0)));
            KeeperShift.open(strip.colony.id(), false);
            GroundKeeper.day(strip.world, strip.colony, strip.keeper);
            context.assertTrue(strip.level().equals("nenhuma"), "controle, Regra 770: ele largou a rua na primeira passada");

            GroundReach.idleSince(strip.keeper.getUuid(), strip.world.getTime() - GroundReach.WAIT);
            GroundKeeper.day(strip.world, strip.colony, strip.keeper);
            context.assertTrue(strip.level().equals("36,6"),
                    "Regra 802: dez segundos sem serviço ao lado, e ele continuou parado: " + strip.level());
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_reach", tickLimit = 20)
    public void heLevelsBesideHimBeforeAFarPath(TestContext context) {
        onStrip(context, strip -> {
            strip.bump(9, 6);
            strip.offerTrims(strip.path(36, 6));
            GroundKeeper.day(strip.world, strip.colony, strip.keeper);
            context.assertTrue(strip.level().equals("9,6") && strip.trim().equals("nenhuma"),
                    "Regra 770: com um calombo a 6 blocos, ele foi ao caminho a 33: nivelar " + strip.level() + ", trocar " + strip.trim());
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_reach", tickLimit = 20)
    public void theCoveredPathAlsoWaitsByDistance(TestContext context) {
        onStrip(context, strip -> {
            PathTrim.cover(strip.colony.id(), strip.path(36, 6));
            strip.offerTrims(strip.path(12, 6));
            PathTrim.work(strip.world, strip.colony, strip.keeper);
            context.assertTrue(strip.trim().equals("12,6"),
                    "Regra 770: ele atravessou a vila até o caminho coberto, e o de perto ficou: " + strip.trim());
            context.assertTrue(PathTrim.coveredOf(strip.colony.id()).contains(strip.at(36, 6)), "o caminho coberto saiu da fila");

            strip.offerTrims();
            PathTrim.release(strip.colony.id(), strip.keeper.getUuid());
            PathTrim.work(strip.world, strip.colony, strip.keeper);
            context.assertTrue(strip.trim().equals("36,6"), "Regra 180: o caminho coberto ficou esquecido: " + strip.trim());
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_reach", tickLimit = 20)
    public void thePathRegionOutOfReachIsLeftAtOnce(TestContext context) {
        onStrip(context, strip -> {
            strip.offerTrims(strip.path(20, 4), strip.path(20, 6), strip.path(22, 8), strip.path(38, 6));

            for (int pass = 0; pass < 200 && PathTrim.work(strip.world, strip.colony, strip.keeper) == -1; pass++) {
                context.assertTrue(strip.trim().startsWith("20,"), "o cenário começa pela região de perto: " + strip.trim());
            }

            PathTrim.work(strip.world, strip.colony, strip.keeper);
            context.assertTrue(strip.trim().equals("38,6"),
                    "Regra 770: largada uma coluna, ele foi tentar a vizinha dela: " + strip.trim());
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_reach", tickLimit = 20)
    public void theGroundRegionOutOfReachIsLeftAtOnce(TestContext context) {
        onStrip(context, strip -> {
            strip.bump(20, 3);
            strip.bump(20, 8);
            strip.bump(37, 6);

            for (int pass = 0; pass < 200 && GradeWork.walk(strip.world, strip.colony, strip.keeper) == -1; pass++) {
                context.assertTrue(strip.level().startsWith("20,"), "o cenário começa pela região de perto: " + strip.level());
            }

            GradeWork.walk(strip.world, strip.colony, strip.keeper);
            context.assertTrue(strip.level().equals("37,6"),
                    "Regra 770: largada uma coluna, ele foi tentar a vizinha dela: " + strip.level());
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "keeper_reach_walk", tickLimit = 20)
    public void heDoesNotStopBetweenTwoLegsOfTheWalk(TestContext context) {
        onStrip(context, strip -> {
            BlockPos here = strip.keeper.getBlockPos();

            strip.bump(36, 6);
            GroundKeeper.day(strip.world, strip.colony, strip.keeper);
            WorkTargets.set(strip.keeper.getUuid(), here, 2);
            GroundKeeper.pass(strip.world, strip.colony, false);
            context.assertFalse(WorkTargets.of(strip.keeper.getUuid()).filter(here::equals).isPresent(),
                    "Regra 770: indo nivelar, ele parou no fim do trecho à espera da passada inteira");

            GradeWork.release(strip.colony.id(), strip.keeper.getUuid());
            strip.offerTrims(strip.path(34, 3));
            PathTrim.work(strip.world, strip.colony, strip.keeper);
            WorkTargets.set(strip.keeper.getUuid(), here, 2);
            GroundKeeper.pass(strip.world, strip.colony, false);
            context.assertFalse(WorkTargets.of(strip.keeper.getUuid()).filter(here::equals).isPresent(),
                    "Regra 770: indo trocar o caminho, ele parou no fim do trecho à espera da passada inteira");
        });
    }

    private static void onStrip(TestContext context, Consumer<Strip> test) {
        ServerWorld world = context.getWorld();
        BlockPos origin = context.getAbsolutePos(new BlockPos(1, 180, 1));

        List<ChunkPos> forced = force(world, origin);

        for (BlockPos at : BlockPos.iterate(origin, origin.add(LENGTH, 0, WIDTH))) {
            world.setBlockState(at.down(), Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            world.setBlockState(at, Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        ColonyFixture fixture = ColonyFixture.colonyAtWorld(origin.add(LENGTH / 2, 1, WIDTH / 2));
        Colony colony = fixture.colony();
        long clock = world.getTimeOfDay();
        int wait = PathTrim.waitDays;

        colony.measure(new VillageBounds(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + LENGTH,
                origin.getY() + 5, origin.getZ() + WIDTH));

        VillagerEntity keeper = (VillagerEntity) world.getEntity(
                fixture.emptyHandedWorker(context, ProfessionType.GROUNDSKEEPER, new BlockPos(1, 2, 1)).villagerId());

        if (keeper == null) {
            throw new AssertionError("o Zelador do teste não existe");
        }

        try {
            PathTrim.waitDays = 0;
            world.setTimeOfDay(Math.floorDiv(clock, 24_000L) * 24_000L + 3_000L);
            keeper.setAiDisabled(true);
            keeper.refreshPositionAndAngles(origin.add(3, 1, 6), 0, 0);
            test.accept(new Strip(world, origin, colony, keeper));
        } finally {
            world.setTimeOfDay(clock);
            PathTrim.waitDays = wait;
            PathTrim.offer(colony.id(), List.of());
            PathTrim.release(colony.id(), keeper.getUuid());
            PathLinks.drop(colony.id());
            GradeWork.forget(colony.id());
            KeeperShift.nothingLeft(colony.id());
            WorkTargets.clear(keeper.getUuid());
            fixture.cleanUp();
            keeper.discard();

            for (BlockPos at : BlockPos.iterate(origin.down(), origin.add(LENGTH, 2, WIDTH))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            }

            forced.forEach(chunk -> world.setChunkForced(chunk.x, chunk.z, false));
        }

        context.complete();
    }

    /** Segura os pedaços do mapa que a bateria ainda não segurava, e devolve quais. */
    private static List<ChunkPos> force(ServerWorld world, BlockPos origin) {
        List<ChunkPos> mine = ChunkPos.stream(new ChunkPos(origin), new ChunkPos(origin.add(LENGTH, 0, WIDTH)))
                .filter(chunk -> !world.getForcedChunks().contains(chunk.toLong())).toList();

        mine.forEach(chunk -> world.setChunkForced(chunk.x, chunk.z, true));

        return mine;
    }
}
