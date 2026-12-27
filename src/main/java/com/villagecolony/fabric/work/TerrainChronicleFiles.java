package com.villagecolony.fabric.work;

import com.google.gson.Gson;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Column;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Layout;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPOutputStream;

/** Quadros de telemetria recuperáveis. ADR-090. */
final class TerrainChronicleFiles {
    private static final Gson JSON = new Gson();

    record Frame(int version, String colony, String dimension, long revision, long previous,
                 String recordedAt, long firstTick, long lastTick, boolean stable, Layout layout,
                 List<Column> changes, TerrainChronicleSummary.Summary summary) {}

    private TerrainChronicleFiles() {}

    static long latest(Path folder) throws IOException {
        try (var files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString()).filter(name -> name.matches("[0-9]{16}\\.json\\.gz"))
                    .mapToLong(name -> Long.parseLong(name.substring(0, 16))).max().orElse(0);
        }
    }

    static Frame frame(String colony, String dimension, long revision, long previous, long firstTick, long lastTick,
                       boolean stable, Layout layout, Column[] before, Column[] after,
                       @org.jspecify.annotations.Nullable List<DoorFronts.Entrance> doors) {
        var changed = Arrays.stream(after).filter(column -> before == null
                || !column.equals(before[column.index()])).toList();
        return new Frame(1, colony, dimension, revision, before == null ? 0 : previous, Instant.now().toString(),
                firstTick, lastTick, stable, layout, changed, TerrainChronicleSummary.of(layout, after, doors));
    }

    /** De quanto em quanto tempo o quadro sai mesmo sem mudança, em tiques (Regra 618). */
    static final long HEARTBEAT = 6_000;

    /** Se o quadro lido é gravado: mudou, foi pedido ou o último tem {@value #HEARTBEAT} tiques (Regra 618). */
    static boolean isDue(boolean changed, boolean requested, long sinceLast) {
        return changed || requested || sinceLast >= HEARTBEAT;
    }

    static void write(Path folder, Frame frame) throws IOException {
        var file = folder.resolve(String.format(Locale.ROOT, "%016d.json.gz", frame.revision()));
        var temp = Files.createTempFile(folder, "terrain-", ".tmp");
        try {
            try (var stream = new GZIPOutputStream(Files.newOutputStream(temp));
                 var writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8)) {
                JSON.toJson(frame, writer);
            }
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, file);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
