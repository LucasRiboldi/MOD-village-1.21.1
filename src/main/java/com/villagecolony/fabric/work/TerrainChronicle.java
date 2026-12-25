package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Column;
import com.villagecolony.fabric.work.TerrainChronicleCapture.Layout;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.world.World;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/** Medição opcional do save, sem chamadas de planejamento ou escrita no terreno. ADR-090. */
public final class TerrainChronicle {
    private static final int MAX_COLUMNS = 262_144;
    private static final int COLUMNS_PER_TICK = 64;
    private static final long READ_BUDGET_NS = 2_000_000L;
    private static final long INTERVAL = 200;

    /** Quantos quadros seguidos um pedido faz, no máximo (Regra 618). */
    private static final int MAX_SERIES = 60;

    private static final class Survey {
        private final Colony colony;
        private final Layout layout;
        private final long firstTick;
        private final Column[] first;
        private final Column[] second;
        private Column[] pass;
        private int cursor;
        private boolean stable = true;

        private Survey(Colony colony, Layout layout, long now) {
            this.colony = colony;
            this.layout = layout;
            firstTick = now;
            first = new Column[(int) layout.size()];
            second = new Column[first.length];
            pass = first;
        }

        private boolean advance(ServerWorld world, Map<BlockState, String> names) {
            long deadline = System.nanoTime() + READ_BUDGET_NS;
            for (int n = 0; n < COLUMNS_PER_TICK && (n == 0 || System.nanoTime() < deadline); n++) {
                var column = TerrainChronicleCapture.read(world, layout, cursor, names);
                pass[cursor] = column;
                if (pass == second && !column.equals(first[cursor])) {
                    stable = false;
                }
                if (++cursor != pass.length) {
                    continue;
                }
                if (pass == second) {
                    return true;
                }
                pass = second;
                cursor = 0;
            }
            return false;
        }
    }

    private static final class Journal {
        private final Path directory;
        private long revision;
        private long next;
        private Layout layout;
        private Column[] columns;
        private boolean stable;
        private int asked;
        private long recordedAt;
        private @org.jspecify.annotations.Nullable ServerCommandSource listener;
        private String message = "aguardando a primeira medição";
        private CompletableFuture<Void> writer;

        private Journal(Path directory, long revision) {
            this.directory = directory;
            this.revision = revision;
        }

        private void publish(String colony, String dimension, Survey survey, Layout end, long now) {
            boolean consistent = survey.stable && survey.layout.equals(end);
            // A obra que mudou no meio não descarta a leitura: o quadro sai com as estruturas dela, como instável (Regra 618).
            Layout seen = survey.layout.structures().equals(end.structures()) ? end : survey.layout;
            boolean changed = !seen.equals(layout) || consistent != stable || !Arrays.equals(survey.second, columns);
            if (!TerrainChronicleFiles.isDue(changed, asked > 0, now - recordedAt)) {
                return;
            }
            Column[] previous = layout != null && layout.bounds().equals(seen.bounds()) ? columns : null;
            long preceding = revision;
            long number = preceding + 1;
            var written = new Published(number, seen, survey.second, consistent, now);
            // As portas do último plano do Zelador, lidas aqui no tique do servidor (Regra 653).
            var doors = GradeMemory.doorsOf(survey.colony.id());
            writer = CompletableFuture.runAsync(() -> {
                var frame = TerrainChronicleFiles.frame(colony, dimension, number, preceding, survey.firstTick, now,
                        consistent, seen, previous, survey.second, doors);
                try {
                    TerrainChronicleFiles.write(directory, frame);
                    written.summary = frame.summary();
                } catch (IOException failure) {
                    throw new UncheckedIOException(failure);
                }
            }).whenComplete((ignored, failure) -> {
                if (failure != null) {
                    VillageColonyMod.LOGGER.warn("VC_TERRAIN_CHRONICLE colony={} revision={} failed", colony, number, failure);
                }
            });
            // A próxima leitura só começa após confirmar o resultado da escrita.
            written.requested = asked > 0;
            asked = Math.max(0, asked - 1);
            pending = written;
        }

        private Published pending;

        /** O resultado de cada quadro pedido vai para quem pediu (Regra 618). */
        private void answer() {
            if (!pending.requested) {
                return;
            }
            if (listener != null) {
                String text = message + (asked > 0 ? ". Faltam " + asked + " quadros." : ".");
                listener.sendFeedback(() -> Text.literal(text), false);
            }
            if (asked == 0) {
                listener = null;
            }
        }

        private void finishWrite() {
            if (writer == null || !writer.isDone()) {
                return;
            }
            try {
                writer.join();
                revision = pending.number;
                layout = pending.layout;
                columns = pending.columns;
                stable = pending.stable;
                recordedAt = pending.tick;
                message = "quadro " + revision + (stable ? " estável na janela" : " mudou entre leituras") + ": "
                        + pending.summary.steps() + " degraus maiores que 1, " + pending.summary.closedDoors()
                        + " portas sem caminho, " + pending.summary.water() + " colunas com água, "
                        + pending.summary.pending() + " sem leitura, " + pending.summary.player() + " mexidas pelo jogador, "
                        + pending.summary.mod() + " mexidas pela vila";
                answer();
            } catch (CompletionException failure) {
                asked++;
                message = "falha de gravação, nova tentativa na próxima leitura";
            }
            writer = null;
            pending = null;
        }
    }

    private static final class Published {
        private final long tick;
        private boolean requested;
        private volatile TerrainChronicleSummary.Summary summary = new TerrainChronicleSummary.Summary(0, 0, 0, 0, 0, 0);
        private final long number;
        private final Layout layout;
        private final Column[] columns;
        private final boolean stable;

        private Published(long number, Layout layout, Column[] columns, boolean stable, long tick) {
            this.number = number;
            this.layout = layout;
            this.columns = columns;
            this.stable = stable;
            this.tick = tick;
        }
    }

    private static final class Session {
        private final Map<UUID, Journal> journals = new LinkedHashMap<>();
        private final Map<BlockState, String> names = new HashMap<>();
        private Survey scan;
        private Journal current;
        private boolean restored;
    }

    private static Session session;

    private TerrainChronicle() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                dispatcher.register(literal("vc").then(literal("terreno_historico")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> command(context.getSource(), "estado"))
                        .then(literal("ligar").executes(context -> command(context.getSource(), "ligar")))
                        .then(literal("parar").executes(context -> command(context.getSource(), "parar")))
                        .then(literal("estado").executes(context -> command(context.getSource(), "estado")))
                        .then(literal("medir").executes(context -> command(context.getSource(), "medir"))
                                .then(argument("quadros", IntegerArgumentType.integer(1, MAX_SERIES)).executes(context ->
                                        command(context.getSource(), "medir", IntegerArgumentType.getInteger(context, "quadros"))))))));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> session = new Session());
        ServerTickEvents.END_SERVER_TICK.register(TerrainChronicle::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (session != null) {
                session.journals.values().forEach(journal -> {
                    if (journal.writer != null) {
                        journal.writer.handle((ignored, failure) -> null).join();
                    }
                });
                session = null;
            }
        });
    }

    private static Path folder(MinecraftServer server, UUID colony) {
        return server.getSavePath(WorldSavePath.ROOT).resolve("villagecolony").resolve("terrain-chronicle")
                .resolve(colony.toString());
    }

    private static int command(ServerCommandSource source, String action) {
        return command(source, action, 1);
    }

    private static int command(ServerCommandSource source, String action, int frames) {
        if (session == null || !source.getWorld().getRegistryKey().equals(World.OVERWORLD)) {
            source.sendError(Text.literal("Histórico disponível somente no mundo principal com servidor iniciado."));
            return 0;
        }
        var pos = source.getPosition();
        var point = new ColonyPos((int) Math.floor(pos.x), (int) Math.floor(pos.y), (int) Math.floor(pos.z));
        var colony = VillageColonyMod.COLONIES.all().stream().filter(Colony::isActive)
                .filter(value -> value.bounds().filter(box -> point.x() >= box.minX() && point.x() <= box.maxX()
                        && point.z() >= box.minZ() && point.z() <= box.maxZ()).isPresent())
                .min(java.util.Comparator.comparingLong(value -> horizontalDistance(value.center(), point)));
        if (colony.isEmpty()) {
            source.sendError(Text.literal("Posicione-se dentro de uma vila ativa."));
            return 0;
        }
        UUID id = colony.orElseThrow().id();
        var directory = folder(source.getServer(), id);
        var marker = directory.resolve("enabled");
        try {
            Journal journal = session.journals.get(id);
            if ("ligar".equals(action)) {
                Files.createDirectories(directory);
                if (journal == null) {
                    journal = new Journal(directory, TerrainChronicleFiles.latest(directory));
                    session.journals.put(id, journal);
                }
                Files.writeString(marker, "ADR-090");
                source.sendFeedback(() -> Text.literal("Histórico ligado. Pasta: " + directory), false);
            } else if ("parar".equals(action)) {
                Files.deleteIfExists(marker);
                if (session.current == journal) {
                    session.scan = null;
                    session.current = null;
                }
                if (journal != null && journal.writer == null) {
                    session.journals.remove(id);
                }
                source.sendFeedback(() -> Text.literal("Histórico pausado. Quadros gravados continuam na pasta do save."), false);
            } else if (journal == null || !Files.exists(marker)) {
                source.sendFeedback(() -> Text.literal("Histórico pausado. Use /vc terreno_historico ligar."), false);
            } else if ("medir".equals(action)) {
                journal.next = 0;
                journal.asked = frames;
                journal.listener = source;
                source.sendFeedback(() -> Text.literal("Leitura solicitada: " + frames
                        + (frames == 1 ? " quadro" : " quadros") + ". O resultado aparece aqui."), false);
            } else {
                var scan = session.current == journal ? session.scan : null;
                String status = scan == null ? journal.message : "medindo, passagem "
                        + (scan.pass == scan.first ? "1" : "2") + "/2, " + scan.cursor + "/" + scan.pass.length;
                source.sendFeedback(() -> Text.literal(status + ". Pasta: " + directory), false);
            }
            return 1;
        } catch (IOException failure) {
            source.sendError(Text.literal("Falha no histórico do terreno. Confira VC_TERRAIN_CHRONICLE no log."));
            VillageColonyMod.LOGGER.warn("VC_TERRAIN_CHRONICLE colony={} command={}", id, action, failure);
            return 0;
        }
    }

    private static long horizontalDistance(ColonyPos a, ColonyPos b) {
        long x = (long) a.x() - b.x();
        long z = (long) a.z() - b.z();
        return x * x + z * z;
    }

    private static void tick(MinecraftServer server) {
        Session live = session;
        if (live == null) {
            return;
        }
        if (!live.restored) {
            restore(server, live);
        }
        if (live.journals.isEmpty()) {
            return;
        }
        ServerWorld world = server.getOverworld();
        long now = world.getTime();
        if (live.scan != null) {
            Survey scan = live.scan;
            if (!scan.advance(world, live.names)) {
                return;
            }
            Journal journal = live.current;
            live.current = null;
            live.scan = null;
            if (scan.colony.isActive() && scan.colony.bounds().filter(scan.layout.bounds()::equals).isPresent()) {
                Layout end = TerrainChronicleCapture.layout(world, scan.colony);
                journal.publish(scan.colony.id().toString(), world.getRegistryKey().getValue().toString(), scan, end, now);
            }
            journal.next = journal.asked > 0 ? now : now + INTERVAL;
            return;
        }

        var iterator = live.journals.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Journal journal = entry.getValue();
            journal.finishWrite();
            if (journal.writer != null || now < journal.next) {
                continue;
            }
            if (!Files.exists(journal.directory.resolve("enabled"))) {
                iterator.remove();
                continue;
            }
            Optional<Colony> colony = VillageColonyMod.COLONIES.find(entry.getKey()).filter(Colony::isActive)
                    .filter(value -> value.bounds().isPresent());
            journal.next = now + INTERVAL;
            if (colony.isEmpty()) {
                continue;
            }
            Layout layout = TerrainChronicleCapture.layout(world, colony.orElseThrow());
            if (layout.size() > MAX_COLUMNS) {
                journal.message = "medição pendente: área acima do limite de " + MAX_COLUMNS + " colunas";
                continue;
            }
            UUID id = entry.getKey();
            iterator.remove();
            live.journals.put(id, journal);
            live.scan = new Survey(colony.orElseThrow(), layout, now);
            live.current = journal;
            return;
        }
    }

    private static void restore(MinecraftServer server, Session live) {
        live.restored = true;
        for (Colony colony : VillageColonyMod.COLONIES.all()) {
            Path directory = folder(server, colony.id());
            if (Files.exists(directory.resolve("enabled")) && !live.journals.containsKey(colony.id())) {
                try {
                    live.journals.put(colony.id(), new Journal(directory, TerrainChronicleFiles.latest(directory)));
                } catch (IOException failure) {
                    VillageColonyMod.LOGGER.warn("VC_TERRAIN_CHRONICLE could not reopen {}", directory, failure);
                }
            }
        }
    }
}
