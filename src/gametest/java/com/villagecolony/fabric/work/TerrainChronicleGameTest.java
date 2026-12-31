package com.villagecolony.fabric.work;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Column;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Layout;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Structure;
import com.villagecolony.gametest.ColonyFixture;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.zip.GZIPInputStream;

/** Sentinelas do histórico de superfície. ADR-090. */
public class TerrainChronicleGameTest implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "terrain_chronicle", tickLimit = 40)
    public void checkpointAndDeltaKeepSurfaceChanges(TestContext context) throws IOException {
        var world = context.getWorld();
        var base = remote(context, 2_700_000);
        force(world, base, true);
        try {
            var names = new HashMap<BlockState, String>();
            var layout = layout(base, 3, 1, List.of());
            for (int x = 0; x < 3; x++) {
                world.setBlockState(base.east(x), Blocks.STONE.getDefaultState());
            }
            Column[] before = { TerrainChronicleCapture.read(world, layout, 0, names),
                    TerrainChronicleCapture.read(world, layout, 1, names),
                    TerrainChronicleCapture.read(world, layout, 2, names) };

            world.setBlockState(base.east().up(), Blocks.STONE.getDefaultState());
            world.setBlockState(base.east().up(2), Blocks.STONE.getDefaultState());
            Column[] after = { TerrainChronicleCapture.read(world, layout, 0, names),
                    TerrainChronicleCapture.read(world, layout, 1, names),
                    TerrainChronicleCapture.read(world, layout, 2, names) };
            context.assertTrue(before[1].ground() == base.getY() && after[1].ground() == base.getY() + 2,
                    "histórico deve preservar os dois blocos acrescentados");
            context.assertTrue(after[1].runs().stream().anyMatch(run -> run.length() == 3 && run.state().contains("stone")),
                    "faltou a sequência dos três blocos na mesma coluna");

            var folder = Files.createTempDirectory("vc-terrain-chronicle");
            try {
                var full = TerrainChronicleFiles.frame("village", "overworld", 1, 0, 1, 2, true, layout, null, before, null);
                var delta = TerrainChronicleFiles.frame("village", "overworld", 2, 1, 3, 4, true, layout, before, after, null);
                TerrainChronicleFiles.write(folder, full);
                TerrainChronicleFiles.write(folder, delta);
                context.assertTrue(full.changes().size() == 3 && delta.changes().equals(List.of(after[1])),
                        "o delta deve guardar somente a coluna alterada");
                context.assertTrue(TerrainChronicleFiles.latest(folder) == 2, "reinício deve achar a última revisão");
                var second = folder.resolve("0000000000000002.json.gz");
                try (var reader = new InputStreamReader(new GZIPInputStream(Files.newInputStream(second)),
                        StandardCharsets.UTF_8)) {
                    var parsed = JsonParser.parseReader(reader).getAsJsonObject();
                    context.assertTrue(parsed.get("previous").getAsLong() == 1
                                    && parsed.getAsJsonArray("changes").size() == 1,
                            "dado compactado perdeu a referência à base");
                }
            } finally {
                try (var paths = Files.list(folder)) {
                    for (var file : paths.toList()) {
                        Files.delete(file);
                    }
                }
                deleteEmptied(folder);
            }
        } finally {
            force(world, base, false);
        }
        context.complete();
    }

    /** O Windows pode segurar por instantes o arquivo recém-apagado, e a pasta ainda conta como cheia: tenta de novo. */
    private static void deleteEmptied(Path folder) throws IOException {
        for (int tries = 0; tries < 20; tries++) {
            try {
                Files.delete(folder);
                return;
            } catch (java.nio.file.DirectoryNotEmptyException held) {
                java.util.concurrent.locks.LockSupport.parkNanos(50_000_000L);
            }
        }

        Files.delete(folder);
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "terrain_chronicle", tickLimit = 40)
    public void recordsWaterLavaAndBlockedEntranceSeparately(TestContext context) {
        var world = context.getWorld();
        var base = remote(context, 2_710_000);
        force(world, base, true);
        try {
            var names = new HashMap<BlockState, String>();
            world.setBlockState(base, Blocks.WATER.getDefaultState());
            world.setBlockState(base.up(2), Blocks.OAK_PLANKS.getDefaultState());
            world.setBlockState(base.east(2), Blocks.LAVA.getDefaultState());
            var doorway = base.east(4);
            world.setBlockState(doorway, Blocks.STONE.getDefaultState());
            var lower = Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.EAST);
            world.setBlockState(doorway.up(), lower);
            world.setBlockState(doorway.up(2), lower.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            world.setBlockState(doorway.up(3), Blocks.OAK_PLANKS.getDefaultState());
            var blocked = doorway.east();
            world.setBlockState(blocked, Blocks.STONE.getDefaultState());
            world.setBlockState(blocked.up(2), Blocks.OAK_PLANKS.getDefaultState());
            var canopy = base.east(6);
            world.setBlockState(canopy, Blocks.GRASS_BLOCK.getDefaultState());
            world.setBlockState(canopy.up(16), Blocks.OAK_LOG.getDefaultState());
            var house = new Structure("house", "house", pos(doorway.up()), pos(blocked.up(3)), true);
            var layout = layout(base, 7, 1, List.of(house));

            var bridge = TerrainChronicleCapture.read(world, layout, 0, names);
            var lava = TerrainChronicleCapture.read(world, layout, 2, names);
            var entrance = TerrainChronicleCapture.read(world, layout, 4, names);
            var lowCeiling = TerrainChronicleCapture.read(world, layout, 5, names);
            context.assertTrue(bridge.fluids().contains(new TerrainChronicleCapture.Fluid(base.getY(), "water"))
                            && bridge.floors().stream().anyMatch(floor -> floor.y16() == (base.getY() + 3) * 16),
                    "água e piso seco da ponte devem ocupar alturas distintas");
            context.assertTrue(lava.fluids().contains(new TerrainChronicleCapture.Fluid(base.getY(), "lava"))
                            && lava.floors().isEmpty(), "lava nunca pode virar piso");
            context.assertTrue(entrance.entrances().equals(List.of(
                            new TerrainChronicleCapture.Entrance(base.getY() + 1, "east", "house"))),
                    "porta deve conservar posição, orientação e construção");
            context.assertTrue(lowCeiling.floors().stream().noneMatch(floor -> floor.y16() == (base.getY() + 1) * 16),
                    "teto baixo impede que o chão seja reconhecido como piso caminhável");
            var underCanopy = TerrainChronicleCapture.read(world, layout, 6, names);
            context.assertTrue(underCanopy.ground() == base.getY()
                            && underCanopy.floors().stream().anyMatch(floor -> floor.y16() == (base.getY() + 1) * 16),
                    "a leitura deve encontrar o chão abaixo de uma cobertura alta");
            var unloaded = base.add(2_048, 0, 2_048);
            context.assertTrue(!TerrainChronicleCapture.read(world, layout(unloaded, 1, 1, List.of()), 0, names).known(),
                    "coluna descarregada deve ficar pendente");
        } finally {
            force(world, base, false);
        }
        context.complete();
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "terrain_chronicle", tickLimit = 40)
    public void villagerFindsRouteAfterTwoBlockStepIsSplit(TestContext context) {
        var world = context.getWorld();
        var base = context.getAbsolutePos(BlockPos.ORIGIN).withY(180);
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 3; z++) {
                world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                if (x >= 5) {
                    world.setBlockState(base.add(x, 1, z), Blocks.STONE.getDefaultState());
                    world.setBlockState(base.add(x, 2, z), Blocks.STONE.getDefaultState());
                }
            }
        }
        var start = base.add(1, 1, 1);
        var goal = base.add(6, 3, 1);
        VillagerEntity villager = EntityType.VILLAGER.create(world);
        if (villager == null) {
            throw new IllegalStateException("Não foi possível criar aldeão para o teste");
        }
        place(villager, start);
        world.spawnEntity(villager);
        context.waitAndRun(5, () -> {
            place(villager, start);
            villager.getNavigation().stop();
            var blocked = villager.getNavigation().findPathTo(goal, 0);
            context.assertTrue(blocked == null || !blocked.reachesTarget(), "degrau de dois blocos deve bloquear subida");
            for (int x = 3; x < 5; x++) {
                for (int z = 0; z < 3; z++) {
                    world.setBlockState(base.add(x, 1, z), Blocks.STONE.getDefaultState());
                }
            }
        });
        context.waitAndRun(10, () -> {
            try {
                place(villager, start);
                villager.getNavigation().stop();
                var up = villager.getNavigation().findPathTo(goal, 0);
                context.assertTrue(up != null && up.reachesTarget(), "dois degraus de um bloco devem permitir a subida: "
                        + (up == null ? "sem caminho" : up.getEnd().getBlockPos().subtract(base).toShortString()));
                place(villager, goal);
                villager.getNavigation().stop();
                var down = villager.getNavigation().findPathTo(start, 0);
                context.assertTrue(down != null && down.reachesTarget(), "o aldeão deve encontrar a volta pelo mesmo trecho");
            } finally {
                villager.discard();
                for (int x = 0; x < 8; x++) {
                    for (int z = 0; z < 3; z++) {
                        for (int y = 0; y <= 2; y++) {
                            world.setBlockState(base.add(x, y, z), Blocks.AIR.getDefaultState());
                        }
                    }
                }
            }
            context.complete();
        });
    }

    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "terrain_chronicle", tickLimit = 260)
    public void commandsEnableAndMeasureHistoryOnlyInTheSelectedSave(TestContext context) {
        var world = context.getWorld();
        var base = remote(context, 2_730_000);
        force(world, base, true);
        world.setBlockState(base, Blocks.STONE.getDefaultState());
        BlockPos low = base.east();
        world.setBlockState(low.down(), Blocks.DIRT.getDefaultState());
        world.setBlockState(low, Blocks.GRASS_BLOCK.getDefaultState());
        for (int height = 0; height <= 2; height++) {
            world.setBlockState(base.east(2).up(height), Blocks.STONE.getDefaultState());
        }
        var fixture = ColonyFixture.colonyAtWorld(base.up());
        var colony = fixture.colony();
        colony.restoreBounds(layout(base, 3, 1, List.of()).bounds());
        var server = world.getServer();
        var root = server.getSavePath(WorldSavePath.ROOT).resolve("villagecolony").resolve("terrain-chronicle");
        var folder = root.resolve(colony.id().toString());
        var marker = folder.resolve("enabled");
        var source = server.getCommandSource().withWorld(world).withPosition(Vec3d.ofCenter(base.up())).withSilent();
        var commands = server.getCommandManager();
        commands.executeWithPrefix(source, "vc terreno_historico estado");
        commands.executeWithPrefix(source, "vc terreno_historico medir");
        context.assertTrue(!Files.exists(folder), "consultar ou medir antes de ligar não deve iniciar o registro");
        commands.executeWithPrefix(source, "vc terreno_historico ligar");
        context.assertTrue(Files.isRegularFile(marker), "ativação deve ficar no save da colônia");
        var first = folder.resolve("0000000000000001.json.gz");
        var forced = folder.resolve("0000000000000002.json.gz");
        var leveled = folder.resolve("0000000000000003.json.gz");
        var series = folder.resolve("0000000000000004.json.gz");
        var house = java.util.UUID.randomUUID();
        int[] phase = {0};
        context.runAtEveryTick(() -> {
            if (!Files.isRegularFile(first)) {
                return;
            }
            if (phase[0] == 0) {
                context.assertTrue(!Files.exists(forced), "ligar deve gravar primeiro a base");
                commands.executeWithPrefix(source, "vc terreno_historico medir");
                phase[0] = 1;
                return;
            }
            if (!Files.isRegularFile(forced)) {
                return;
            }
            try {
                var baseline = readFrame(first);
                var second = readFrame(forced);
                context.assertTrue(second.get("previous").getAsLong() == 1
                                && second.get("firstTick").getAsLong() >= baseline.get("lastTick").getAsLong()
                                && second.getAsJsonArray("changes").isEmpty(),
                        "medir precisa gravar outra revisão mesmo sem alteração de terreno");
                context.assertTrue(second.getAsJsonObject("summary").get("steps").getAsInt() >= 1,
                        "Regra 618: o quadro não traz o resumo dos degraus");
                if (phase[0] == 1) {
                    context.assertTrue(GroundSmoothing.column(world, low.getX(), low.getZ(), low.getY(), low.getY() + 1),
                            "o nivelamento deve repartir o degrau de dois blocos");
                    commands.executeWithPrefix(source, "vc terreno_historico medir 2");
                    phase[0] = 2;
                    return;
                }
                if (!Files.isRegularFile(leveled)) {
                    return;
                }
                // A obra nova aparece depois da leitura pedida: o segundo quadro da série sai do mesmo jeito.
                if (phase[0] == 2) {
                    com.villagecolony.VillageColonyMod.BUILDINGS.register(new com.villagecolony.core.construction.model.Building(
                            house, colony.id(), com.villagecolony.core.type.ResourceId.vanilla("village/plains/houses/test"),
                            pos(base.up()), pos(base.up(2))));
                    phase[0] = 3;
                    return;
                }
                if (!Files.isRegularFile(series)) {
                    return;
                }
                var third = readFrame(leveled);
                var changes = third.getAsJsonArray("changes");
                context.assertTrue(third.get("previous").getAsLong() == 2
                                && changes.asList().stream().map(element -> element.getAsJsonObject())
                                .anyMatch(column -> column.get("index").getAsInt() == 1
                                        && column.get("ground").getAsInt() == low.getY() + 1),
                        "a revisão nova deve mostrar o degrau de um bloco produzido pelo nivelamento");
                commands.executeWithPrefix(source, "vc terreno_historico parar");
                context.assertTrue(!Files.exists(marker) && Files.isRegularFile(first) && Files.isRegularFile(leveled),
                        "parar deve preservar o dado histórico");
                context.assertTrue(world.getBlockState(base).isOf(Blocks.STONE),
                        "execução do histórico deve preservar o bloco medido");
                Files.delete(first);
                Files.delete(forced);
                Files.delete(leveled);
                Files.delete(series);
                com.villagecolony.VillageColonyMod.BUILDINGS.remove(house);
                deleteEmptied(folder);
            } catch (IOException failure) {
                throw new IllegalStateException(failure);
            }
            fixture.cleanUp();
            force(world, base, false);
            context.complete();
        });
    }

    /**
     * Regra 618 (autor 2026-12-24, jogo da 0.4.298: 8 quadros em duas horas): o resumo do quadro conta degraus, água e portas sem
     * caminho, o quadro sai em intervalo fixo mesmo sem mudança, e a obra que muda no meio da leitura não o descarta.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "terrain_chronicle", tickLimit = 40)
    public void theFrameCarriesItsSummaryAndIsNeverDropped(TestContext context) {
        var world = context.getWorld();
        var base = remote(context, 2_740_000);
        force(world, base, true);
        try {
            var names = new HashMap<BlockState, String>();
            // Rua em x 0 e 1; paredão de 3 em x 2; a porta fica no alto, em x 4; água em z 1.
            for (int x = 0; x < 6; x++) {
                int height = x < 2 ? 0 : 3;
                for (int y = 0; y <= height; y++) {
                    world.setBlockState(base.add(x, y, 0), Blocks.STONE.getDefaultState());
                    world.setBlockState(base.add(x, y, 1), Blocks.STONE.getDefaultState());
                }
            }
            world.setBlockState(base.south(), Blocks.WATER.getDefaultState());
            var doorway = base.add(4, 4, 0);
            var lower = Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.EAST);
            world.setBlockState(doorway, lower);
            world.setBlockState(doorway.up(), lower.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            var house = new Structure("house", "house", pos(doorway), pos(doorway.east().up(2)), true);
            var plain = layout(base, 6, 2, List.of(house));
            var layout = new Layout(plain.bounds(), plain.center(), plain.structures(), true, List.of(pos(base)), null);
            var columns = new Column[(int) layout.size()];
            for (int i = 0; i < columns.length; i++) {
                columns[i] = TerrainChronicleCapture.read(world, layout, i, names);
            }

            var summary = TerrainChronicleSummary.of(layout, columns, null);

            context.assertTrue(summary.water() == 1, "colunas de água: " + summary.water());
            context.assertTrue(summary.steps() == 2, "degraus maiores que 1 no chão seco: " + summary.steps());
            context.assertTrue(summary.closedDoors() == 1, "portas sem caminho: " + summary.closedDoors());

            for (int z = 0; z < 2; z++) {
                world.setBlockState(base.add(2, 3, z), Blocks.AIR.getDefaultState());
                world.setBlockState(base.add(2, 2, z), Blocks.AIR.getDefaultState());
                world.setBlockState(base.add(3, 3, z), Blocks.AIR.getDefaultState());
            }
            for (int i = 0; i < columns.length; i++) {
                columns[i] = TerrainChronicleCapture.read(world, layout, i, names);
            }
            summary = TerrainChronicleSummary.of(layout, columns, null);
            context.assertTrue(summary.closedDoors() == 0 && summary.steps() == 0,
                    "com a escada: portas " + summary.closedDoors() + ", degraus " + summary.steps());

            context.assertTrue(TerrainChronicleFiles.isDue(false, false, 6_000), "Regra 618: sem mudança o quadro não saiu");
            context.assertTrue(!TerrainChronicleFiles.isDue(false, false, 5_999) && TerrainChronicleFiles.isDue(true, false, 1)
                    && TerrainChronicleFiles.isDue(false, true, 1), "Regra 618: o quadro sai na mudança, no pedido e no intervalo");
        } finally {
            for (BlockPos at : BlockPos.iterate(base, base.add(6, 6, 1))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            force(world, base, false);
        }
        context.complete();
    }

    private static JsonObject readFrame(Path file) throws IOException {
        try (var reader = new InputStreamReader(new GZIPInputStream(Files.newInputStream(file)),
                StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static Layout layout(BlockPos base, int width, int depth, List<Structure> structures) {
        return new Layout(new VillageBounds(base.getX(), base.getY() - 3, base.getZ(),
                base.getX() + width - 1, base.getY() + 5, base.getZ() + depth - 1), pos(base.up()),
                structures, true, List.of(), null);
    }

    private static ColonyPos pos(BlockPos at) {
        return new ColonyPos(at.getX(), at.getY(), at.getZ());
    }

    private static BlockPos remote(TestContext context, int offset) {
        var at = context.getAbsolutePos(BlockPos.ORIGIN).add(offset, 0, offset);
        return new BlockPos((at.getX() & ~15) + 4, 180, (at.getZ() & ~15) + 4);
    }

    private static void force(ServerWorld world, BlockPos at, boolean forced) {
        world.setChunkForced(at.getX() >> 4, at.getZ() >> 4, forced);
    }

    private static void place(VillagerEntity villager, BlockPos at) {
        villager.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        villager.setOnGround(true);
    }

    /** Regra 701: cada coluna do histórico diz quem mexeu nela, e a marca do jogador volta com o save. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "terrain_chronicle", tickLimit = 40)
    public void theFrameSaysWhoChangedEachColumn(TestContext context) {
        var world = context.getWorld();
        var base = remote(context, 2_760_000);
        var kept = com.villagecolony.fabric.integration.PlayerGround.snapshot();
        force(world, base, true);
        try {
            var names = new HashMap<BlockState, String>();
            var layout = layout(base, 4, 1, List.of());
            for (int x = 0; x < 4; x++) {
                world.setBlockState(base.east(x), Blocks.STONE.getDefaultState());
            }
            com.villagecolony.fabric.integration.TerrainEdits.record(base.east(), com.villagecolony.fabric.integration.TerrainEdits.PLAYER);
            com.villagecolony.fabric.integration.TerrainEdits.record(base.east(2), com.villagecolony.fabric.integration.TerrainEdits.MOD);
            // Depois de reabrir o save só esta marca existe: a dos outros vive na memória.
            com.villagecolony.fabric.integration.PlayerGround.broke(base.east(3), Blocks.DIRT.getDefaultState());

            var columns = new Column[4];
            for (int i = 0; i < columns.length; i++) {
                columns[i] = TerrainChronicleCapture.read(world, layout, i, names);
            }

            context.assertTrue(columns[0].by() == 0 && columns[1].by() == 1 && columns[2].by() == 2 && columns[3].by() == 1,
                    "Regra 701: quem mexeu em cada coluna: " + java.util.Arrays.stream(columns).map(Column::by).toList());
            var summary = TerrainChronicleSummary.of(layout, columns, null);
            context.assertTrue(summary.player() == 2 && summary.mod() == 1,
                    "Regra 701: o resumo conta 2 do jogador e 1 da vila: " + summary);
        } finally {
            for (int x = 0; x < 4; x++) {
                world.setBlockState(base.east(x), Blocks.AIR.getDefaultState());
            }
            com.villagecolony.fabric.integration.PlayerGround.restore(kept);
            force(world, base, false);
        }
        context.complete();
    }

    /**
     * Regra 828 (autor 31-12: "lugares que já funcionam não precisam ser lidos para sempre"): a segunda leitura lê só a coluna que
     * mudou e a pegada da construção nova, e o resultado é o mesmo da vila lida inteira.
     */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "terrain_chronicle", tickLimit = 40)
    public void theSecondSurveyReadsOnlyWhatChanged(TestContext context) {
        var world = context.getWorld();
        var base = remote(context, 2_770_000);
        var fixture = ColonyFixture.colonyAtWorld(base.up());
        var colony = fixture.colony();
        force(world, base, true);
        try {
            for (int x = 0; x < 8; x++) {
                for (int z = 0; z < 8; z++) {
                    world.setBlockState(base.add(x, 0, z), Blocks.STONE.getDefaultState());
                }
            }
            var plain = layout(base, 8, 8, List.of());
            var first = survey(world, colony, plain, null);
            context.assertTrue(first.read() == 64 && first.stable(), "a primeira leitura leu " + first.read() + " de 64 colunas");

            var quiet = survey(world, colony, plain, first);
            context.assertTrue(quiet.read() == 0, "Regra 828: sem mudança, a vila foi relida: " + quiet.read() + " colunas");

            world.setBlockState(base.add(3, 1, 5), Blocks.STONE.getDefaultState());
            var one = survey(world, colony, plain, quiet);
            context.assertTrue(one.read() == 1, "Regra 828: um bloco mudado releu " + one.read() + " colunas");
            context.assertTrue(first.columns()[3 * 8 + 5].ground() == base.getY(), "a leitura anterior foi alterada pela nova");
            assertSameAsWhole(context, world, plain, one);

            var house = new Structure("house", "house", pos(base.add(1, 1, 1)), pos(base.add(2, 3, 3)), true);
            var built = layout(base, 8, 8, List.of(house));
            var raised = survey(world, colony, built, one);
            context.assertTrue(raised.read() == 6, "Regra 828: a construção nova de 2 por 3 releu " + raised.read() + " colunas");
            assertSameAsWhole(context, world, built, raised);

            var gone = survey(world, colony, plain, raised);
            context.assertTrue(gone.read() == 6, "Regra 828: a construção tirada releu " + gone.read() + " colunas");
            assertSameAsWhole(context, world, plain, gone);
        } finally {
            com.villagecolony.fabric.integration.ColumnChanges.stop(colony.id());
            for (BlockPos at : BlockPos.iterate(base, base.add(7, 1, 7))) {
                world.setBlockState(at, Blocks.AIR.getDefaultState());
            }
            fixture.cleanUp();
            force(world, base, false);
        }
        context.complete();
    }

    /** Regra 828: a coluna que muda enquanto a vila é lida é lida de novo no fim, e a leitura sai marcada como instável. */
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = "terrain_chronicle", tickLimit = 40)
    public void theColumnChangedDuringTheSurveyIsReadAgain(TestContext context) {
        var world = context.getWorld();
        var base = remote(context, 2_780_000);
        var fixture = ColonyFixture.colonyAtWorld(base.up());
        var colony = fixture.colony();
        force(world, base, true);
        try {
            world.setBlockState(base, Blocks.STONE.getDefaultState());
            var plain = layout(base, 11, 11, List.of());
            var names = new HashMap<BlockState, String>();
            var scan = new TerrainSurvey(world, colony, plain, null, world.getTime());

            // A fatia tem 64 colunas; a primeira, com a pedra, já foi lida quando o bloco de cima aparece.
            context.assertTrue(!scan.advance(world, names), "121 colunas não cabem em uma fatia");
            world.setBlockState(base.up(), Blocks.STONE.getDefaultState());
            for (int slices = 0; !scan.advance(world, names); slices++) {
                context.assertTrue(slices < 200, "a leitura não termina");
            }

            context.assertTrue(!scan.stable() && scan.read() == 122, "Regra 828: leu " + scan.read() + " colunas, estável "
                    + scan.stable());
            assertSameAsWhole(context, world, plain, scan);
        } finally {
            com.villagecolony.fabric.integration.ColumnChanges.stop(colony.id());
            world.setBlockState(base, Blocks.AIR.getDefaultState());
            world.setBlockState(base.up(), Blocks.AIR.getDefaultState());
            fixture.cleanUp();
            force(world, base, false);
        }
        context.complete();
    }

    private static TerrainSurvey survey(ServerWorld world, com.villagecolony.core.colony.model.Colony colony, Layout layout,
                                        TerrainSurvey before) {
        var names = new HashMap<BlockState, String>();
        var scan = new TerrainSurvey(world, colony, layout, before, world.getTime());

        for (int slices = 0; !scan.advance(world, names); slices++) {
            if (slices > 200) {
                throw new IllegalStateException("a leitura não termina");
            }
        }

        return scan;
    }

    private static void assertSameAsWhole(TestContext context, ServerWorld world, Layout layout, TerrainSurvey scan) {
        var names = new HashMap<BlockState, String>();

        for (int i = 0; i < layout.size(); i++) {
            Column direct = TerrainChronicleCapture.read(world, layout, i, names);

            context.assertTrue(direct.equals(scan.columns()[i]), "coluna " + i + ": " + scan.columns()[i] + " em vez de " + direct);
        }
    }
}
