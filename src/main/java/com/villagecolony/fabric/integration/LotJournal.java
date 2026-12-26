package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.world.ColonyDay;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * O diário dos lotes — Regra 407 (ADR-067). Cada lote que uma busca testa vira uma linha em
 * {@code logs/villagecolony-lots-<sessão>.jsonl}: qual busca era e de onde partiu, o canto e o tamanho do lote, o
 * desfecho ({@code ACCEPTED} ou o motivo de {@link LotRefusals.Reason}), a coluna que decidiu, o bloco dela e o detalhe
 * (desnível, peça que ocupa). {@code scripts/lot_report.py} transforma o diário na lista de problemas.
 *
 * <p>O mesmo lote com o mesmo desfecho sai uma vez por dia de jogo, e o arquivo para em {@value #MAX_LINES} linhas por
 * sessão: a busca testa milhares de lotes por ciclo. As últimas {@value #RECENT} tentativas de cada colônia ficam em
 * memória para o sinalizador do {@code /vc lotes} (Regra 408).
 */
public final class LotJournal {

    /** Que busca testou o lote. */
    public enum Search {
        /** A beira de rua, pelo índice de ruas, do centro para fora (Regra 17). */
        VILLAGE_ROADS,
        /** O quadrado em anéis a partir do centro. */
        VILLAGE_RINGS,
        /** A rua que cresce quando a volta termina sem lote (Regra 15). */
        ROAD_GROWTH,
        /** A casa do mineiro junto da boca da mina (Regra 175). */
        MINER_HOME,
        /** A casa do fazendeiro junto da plantação grande (Regra 382). */
        FARMER_HOME,
        /** A casa do lenhador (Regra 409). */
        LUMBERJACK_HOME,
        /** A casa grande da fundação, do meio das casas para fora (Regra 414). */
        BIG_HOUSE,
        /** Os lotes livres do mapa de zonas livres, do centro para fora (Regra 415). */
        FREE_MAP,
        /** Os lotes livres longe da rua, que abrem a própria rua pelo grafo (Regra 420). */
        FREE_MAP_FAR,
        /** O lote comprido (roça, curral). */
        STRIP,
        /** Busca que não se apresentou. */
        OTHER
    }

    /** Uma tentativa: onde, de que tamanho, por qual busca, e o que decidiu. */
    public record Attempt(long tick, UUID colony, Search search, int fromX, int fromZ, int lotX, int lotZ,
                          ColonyPos size, String outcome, int atX, int atY, int atZ, String block, String detail) {

        /** Se o lote passou. */
        public boolean accepted() {
            return ACCEPTED.equals(outcome);
        }
    }

    /** O desfecho do lote que passou em todas as perguntas. */
    public static final String ACCEPTED = "ACCEPTED";

    /** Quantas tentativas de cada colônia ficam em memória para o sinalizador. */
    static final int RECENT = 256;

    /** Teto do arquivo por sessão. */
    static final int MAX_LINES = 100_000;

    static final int FLUSH_EVERY = 200;

    static final int MAX_PENDING = 2_000;

    private static final DateTimeFormatter SESSION = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private static final Map<UUID, Search> SEARCH = new HashMap<>();

    private static final Map<UUID, int[]> FROM = new HashMap<>();

    private static final Map<UUID, Deque<Attempt>> RECENT_BY_COLONY = new HashMap<>();

    private static final Set<String> SEEN_TODAY = new HashSet<>();

    private static final List<String> PENDING = new ArrayList<>();

    private static long seenDay = -1;

    private static int written;

    private static int dropped;

    private static @Nullable Path file;

    static {
        ServerMemory.register(LotJournal.class, LotJournal::clearAll);
    }

    private LotJournal() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(LotJournal::open);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> flush());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getOverworld().getTime() % FLUSH_EVERY == 0) {
                flush();
            }
        });
    }

    private static void open(MinecraftServer server) {
        Path logs = server.getRunDirectory().resolve("logs");

        try {
            Files.createDirectories(logs);
            file = logs.resolve("villagecolony-lots-" + LocalDateTime.now(ZoneId.systemDefault()).format(SESSION)
                    + ".jsonl");
            written = 0;
            dropped = 0;
        } catch (IOException failure) {
            VillageColonyMod.LOGGER.warn("The lot journal is off — cannot create {}", logs, failure);
            file = null;
        }
    }

    /** A busca que vem a seguir nesta colônia, e o ponto de onde ela parte. */
    public static void searching(UUID colonyId, Search search, int fromX, int fromZ) {
        SEARCH.put(colonyId, search);
        FROM.put(colonyId, new int[] {fromX, fromZ});
    }

    /** A busca em curso desta colônia. */
    public static Search searchOf(UUID colonyId) {
        return SEARCH.getOrDefault(colonyId, Search.OTHER);
    }

    /**
     * Um lote testado. {@code at} é a coluna que decidiu (para o lote aceito, o canto); o bloco é lido ali.
     */
    static void tested(ServerWorld world, UUID colonyId, int lotX, int lotZ, ColonyPos size, String outcome,
                       BlockPos at, String detail) {
        String block = Registries.BLOCK.getId(world.getBlockState(at).getBlock()).toString();
        int[] from = FROM.getOrDefault(colonyId, new int[] {lotX, lotZ});
        Attempt attempt = new Attempt(world.getTime(), colonyId, searchOf(colonyId), from[0], from[1], lotX, lotZ,
                size, outcome, at.getX(), at.getY(), at.getZ(), block, detail);

        remember(attempt);
        write(ColonyDay.of(world), attempt);
    }

    static void remember(Attempt attempt) {
        Deque<Attempt> recent = RECENT_BY_COLONY.computeIfAbsent(attempt.colony(), id -> new ArrayDeque<>());

        recent.addLast(attempt);

        while (recent.size() > RECENT) {
            recent.removeFirst();
        }
    }

    /** As últimas tentativas desta colônia, da mais antiga para a mais nova. */
    public static List<Attempt> recent(UUID colonyId) {
        Deque<Attempt> recent = RECENT_BY_COLONY.get(colonyId);

        return recent == null ? List.of() : List.copyOf(recent);
    }

    /** Se a linha deve ir para o arquivo: uma vez por lote, tamanho e desfecho em cada dia, até o teto. */
    static boolean isNew(long day, Attempt attempt) {
        if (day != seenDay) {
            SEEN_TODAY.clear();
            seenDay = day;
        }

        return SEEN_TODAY.add(attempt.colony() + ":" + attempt.lotX() + ":" + attempt.lotZ() + ":" + attempt.size()
                + ":" + attempt.outcome());
    }

    private static void write(long day, Attempt attempt) {
        if (!isNew(day, attempt)) {
            return;
        }

        if (written >= MAX_LINES) {
            dropped++;
            return;
        }

        written++;
        PENDING.add(line(attempt));

        if (PENDING.size() >= MAX_PENDING) {
            flush();
        }
    }

    /** A linha do diário. */
    static String line(Attempt attempt) {
        return "{\"t\":" + attempt.tick()
                + ",\"colony\":\"" + attempt.colony().toString().substring(0, 8) + "\""
                + ",\"search\":\"" + attempt.search() + "\""
                + ",\"from\":[" + attempt.fromX() + "," + attempt.fromZ() + "]"
                + ",\"lot\":[" + attempt.lotX() + "," + attempt.lotZ() + "]"
                + ",\"size\":[" + attempt.size().x() + "," + attempt.size().y() + "," + attempt.size().z() + "]"
                + ",\"outcome\":\"" + attempt.outcome() + "\""
                + ",\"at\":[" + attempt.atX() + "," + attempt.atY() + "," + attempt.atZ() + "]"
                + ",\"block\":\"" + attempt.block() + "\""
                + (attempt.detail().isEmpty() ? "" : ",\"detail\":\"" + attempt.detail().replace("\"", "'") + "\"")
                + "}";
    }

    /** O lote vai para o disco; falha de disco desliga o diário, nunca o jogo. */
    public static void flush() {
        Path target = file;

        if (target == null || PENDING.isEmpty()) {
            PENDING.clear();
            return;
        }

        if (dropped > 0) {
            PENDING.add("{\"dropped\":" + dropped + ",\"cap\":" + MAX_LINES + "}");
            dropped = 0;
        }

        try {
            Files.write(target, PENDING, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException failure) {
            VillageColonyMod.LOGGER.warn("The lot journal stopped — cannot write {}", target, failure);
            file = null;
        }

        PENDING.clear();
    }

    /** Para o teste: o que ainda não foi para o disco. */
    static List<String> pending() {
        return List.copyOf(PENDING);
    }

    static void clearAll() {
        flush();
        SEARCH.clear();
        FROM.clear();
        RECENT_BY_COLONY.clear();
        SEEN_TODAY.clear();
        seenDay = -1;
    }
}
