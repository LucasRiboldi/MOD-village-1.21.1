package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.coordination.TickSlices;
import com.villagecolony.fabric.integration.TerrainEdits;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * A foto do terreno da colônia — Regra 361, ADR-064. Para cada coluna da caixa da vila mais {@value #MARGIN} de margem: a altura do
 * topo, o bloco do topo, o tipo, quem mexeu nela desde que o servidor abriu ({@link TerrainEdits}) e a altura-alvo do
 * plano (Regra 357); mais as caixas das estruturas, a frente das portas e as bocas da mina. Vai para
 * {@code logs/villagecolony-terrain-<colônia>-<rótulo>.json.gz}: {@code start} uma vez, {@code day<N>} no fim do
 * expediente e {@code last} ao salvar e ao fechar o servidor. É telemetria: o jogo nunca lê a foto de volta.
 */
public final class TerrainSnapshot {

    public static final int VERSION = 1;

    /** Quanto a foto passa da caixa da vila, em cada lado. */
    static final int MARGIN = 16;

    /** O maior lado da foto. */
    static final int MAX_SIDE = 512;

    /** A altura da coluna sem chunk carregado, ou fora do plano. */
    static final int NO_HEIGHT = -32768;

    static final int KIND_UNKNOWN = 0;

    static final int KIND_NATURAL = 1;

    static final int KIND_PATH = 2;

    static final int KIND_WATER = 3;

    static final int KIND_COLONY = 4;

    static final int KIND_OTHER = 5;

    private TerrainSnapshot() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ServerWorld world = server.getOverworld();

            for (Colony colony : List.copyOf(VillageColonyMod.COLONIES.all())) {
                save(world, colony, "last", Optional.empty());
            }
        });
    }

    /** A foto do começo, se esta colônia ainda não tem. */
    public static void start(ServerWorld world, Colony colony) {
        if (!Files.exists(fileOf(dirOf(world), colony, "start"))) {
            later(world, colony, "start", dirOf(world), Optional.empty());
        }
    }

    /** A foto do dia, com o plano já lido. */
    static void day(ServerWorld world, Colony colony, long day, Optional<GradeSurvey.Survey> survey) {
        later(world, colony, "day" + day, dirOf(world), survey);
    }

    /** Grava a foto com este rótulo na pasta de logs; usa o plano já lido, se houver. */
    public static Optional<Path> save(ServerWorld world, Colony colony, String label,
                                      Optional<GradeSurvey.Survey> survey) {
        return write(world, colony, label, dirOf(world), survey);
    }

    /** A foto feita de uma vez, com o arquivo gravado na volta: o comando, o fechamento do servidor e o teste. */
    static Optional<Path> write(ServerWorld world, Colony colony, String label, Path dir,
                                Optional<GradeSurvey.Survey> survey) {
        Optional<TerrainPhoto> photo = photoOf(world, colony, label, survey);

        photo.ifPresent(TerrainPhoto::finish);

        return photo.flatMap(taken -> taken.write(dir));
    }

    /** A mesma foto em pedaços por tique, com o arquivo gravado na fila de gravação do jogo (Regra 739). */
    static void later(ServerWorld world, Colony colony, String label, Path dir, Optional<GradeSurvey.Survey> survey) {
        photoOf(world, colony, label, survey).ifPresent(photo -> TickSlices.add("TerrainSnapshot", () -> {
            boolean last = photo.advance();

            if (last) {
                Util.getIoWorkerExecutor().execute(() -> photo.write(dir));
            }

            return last;
        }));
    }

    private static Optional<TerrainPhoto> photoOf(ServerWorld world, Colony colony, String label, Optional<GradeSurvey.Survey> survey) {
        return colony.bounds().map(box -> new TerrainPhoto(world, colony, box, label, survey));
    }

    static Path fileOf(Path dir, Colony colony, String label) {
        return dir.resolve("villagecolony-terrain-" + colony.id().toString().substring(0, 8) + "-" + label + ".json.gz");
    }

    private static Path dirOf(ServerWorld world) {
        return world.getServer().getRunDirectory().resolve("logs");
    }
}
