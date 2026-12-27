package com.villagecolony.fabric.command;

import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.FreeGround;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.FreeZoneMap;
import com.villagecolony.fabric.integration.LotJournal;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * O sinalizador da escolha de lotes — Regra 408 (ADR-067). Para quem ligou {@code /vc lotes ligar}, a cada meio
 * segundo: o contorno branco do último lote testado, cada recusa recente na coluna culpada com a cor do motivo, o contorno
 * verde dos aceitos e a coluna de onde a busca partiu. Perto do jogador, a grade marca chão livre em ciano, árvores
 * removíveis em verde-lima e obstáculos protegidos em laranja (Regra 415). Faíscas das colunas lidas e progresso na
 * barra de ação só para quem ligou.
 */
public final class LotMarker {

    /** De quantos em quantos tiques o sinalizador desenha. */
    static final int EVERY_TICKS = 10;

    /** Quantas tentativas recentes aparecem. */
    static final int SHOWN = 64;

    private static final int ATTEMPT_LIFETIME = 300;
    private static final int SCAN_LIFETIME = 30;

    /** Até onde do jogador uma marca é desenhada. */
    static final int WITHIN = 96;

    /** A cor de cada desfecho, de {@code LotRefusals.Reason} mais o aceito. */
    static final Map<String, Vector3f> COLORS = Map.ofEntries(
            Map.entry(LotJournal.ACCEPTED, new Vector3f(0.2f, 1.0f, 0.2f)),
            Map.entry("TOO_CLOSE", new Vector3f(1.0f, 0.55f, 0.0f)),
            Map.entry("NO_GROUND", new Vector3f(0.15f, 0.15f, 0.15f)),
            Map.entry("OFF_ROAD_LEVEL", new Vector3f(1.0f, 1.0f, 0.0f)),
            Map.entry("BED", new Vector3f(1.0f, 0.4f, 0.8f)),
            Map.entry("OCCUPIED", new Vector3f(1.0f, 0.0f, 0.0f)),
            Map.entry("ROAD", new Vector3f(0.2f, 0.4f, 1.0f)),
            Map.entry("NOT_NATURAL_GROUND", new Vector3f(0.55f, 0.3f, 0.1f)),
            Map.entry("PROTECTED", new Vector3f(0.6f, 0.0f, 0.9f)),
            Map.entry("NO_WAY", new Vector3f(0.5f, 0.5f, 0.5f)),
            Map.entry("STEEP", new Vector3f(0.0f, 0.5f, 0.45f)));

    /** O nome da cor de cada desfecho, para a legenda no chat. */
    static final Map<String, String> COLOR_NAMES = Map.ofEntries(
            Map.entry(LotJournal.ACCEPTED, "verde"),
            Map.entry("TOO_CLOSE", "laranja"),
            Map.entry("NO_GROUND", "preto"),
            Map.entry("OFF_ROAD_LEVEL", "amarelo"),
            Map.entry("BED", "rosa"),
            Map.entry("OCCUPIED", "vermelho"),
            Map.entry("ROAD", "azul"),
            Map.entry("NOT_NATURAL_GROUND", "marrom"),
            Map.entry("PROTECTED", "roxo"),
            Map.entry("NO_WAY", "cinza"),
            Map.entry("STEEP", "verde-azulado"));

    private static final Vector3f OTHER = new Vector3f(1.0f, 1.0f, 1.0f);

    /** A cor da grade das zonas livres (Regra 415). */
    static final Vector3f FREE_ZONE = new Vector3f(0.4f, 0.9f, 0.9f);
    private static final Vector3f REMOVABLE_TREE_ZONE = new Vector3f(0.55f, 1.0f, 0.2f);
    private static final Vector3f PROTECTED_TREE_ZONE = new Vector3f(1.0f, 0.55f, 0.15f);

    /** Até onde do jogador a grade das zonas livres vai, e de quantos em quantos blocos. */
    static final int ZONES_WITHIN = 24;
    static final int ZONES_STEP = 3;

    /** Quem ligou o sinalizador. */
    private static final Set<UUID> WATCHERS = new HashSet<>();

    private static int tickCounter;

    static {
        ServerMemory.register(LotMarker.class, WATCHERS::clear);
    }

    private LotMarker() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(LotMarker::tick);
    }

    /** Liga ou desliga o sinalizador deste jogador; devolve se ficou ligado. */
    static boolean set(UUID player, boolean on) {
        if (on) {
            WATCHERS.add(player);
        } else {
            WATCHERS.remove(player);
        }

        return WATCHERS.contains(player);
    }

    static boolean isOn(UUID player) {
        return WATCHERS.contains(player);
    }

    /** A cor do desfecho; branco para o que não tem cor. */
    static Vector3f colorOf(String outcome) {
        return COLORS.getOrDefault(outcome, OTHER);
    }

    /** Até {@value #SHOWN} tentativas, com a última marca por coluna e duração limitada (Regra 408). */
    static List<LotJournal.Attempt> shown(List<LotJournal.Attempt> recent, long now) {
        List<LotJournal.Attempt> result = new ArrayList<>();
        Set<Long> refusals = new HashSet<>();
        Set<Long> accepted = new HashSet<>();

        for (LotJournal.Attempt attempt : recent.reversed()) {
            if (now - attempt.tick() > ATTEMPT_LIFETIME || result.size() == SHOWN) {
                break;
            }

            boolean first = attempt.accepted()
                    ? accepted.add(BlockPos.asLong(attempt.lotX(), 0, attempt.lotZ()))
                    : refusals.add(BlockPos.asLong(attempt.atX(), 0, attempt.atZ()));
            if (first) {
                result.add(attempt);
            }
        }

        return List.copyOf(result.reversed());
    }

    private static void tick(MinecraftServer server) {
        if (WATCHERS.isEmpty() || ++tickCounter < EVERY_TICKS) {
            return;
        }

        tickCounter = 0;

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (WATCHERS.contains(player.getUuid())) {
                draw(player);
            }
        }
    }

    private static void draw(ServerPlayerEntity player) {
        Optional<Colony> colony = VillageLogCommand.villageAtPlayerColumn(player,
                new ColonyPos(player.getBlockX(), player.getBlockY(), player.getBlockZ()));

        if (colony.isEmpty()) {
            return;
        }

        ServerWorld world = player.getServerWorld();
        UUID colonyId = colony.get().id();
        freeZones(world, player, colonyId);
        drawScan(world, player, colonyId);
        List<LotJournal.Attempt> recent = shown(LotJournal.recent(colonyId), world.getTime());

        if (recent.isEmpty()) {
            return;
        }

        LotJournal.Attempt last = recent.getLast();

        outline(world, player, last, ParticleTypes.END_ROD);
        column(world, player, last.fromX(), last.fromZ());

        for (LotJournal.Attempt attempt : recent) {
            if (attempt.accepted()) {
                outline(world, player, attempt, new DustParticleEffect(colorOf(attempt.outcome()), 1.5f));
            } else if (near(player, attempt.atX(), attempt.atZ())) {
                world.spawnParticles(player, new DustParticleEffect(colorOf(attempt.outcome()), 2.0f), true,
                        attempt.atX() + 0.5, attempt.atY() + 1.2, attempt.atZ() + 0.5, 4, 0.15, 0.3, 0.15, 0);
            }
        }
    }

    /** Mostra o avanço da leitura da caixa e as últimas colunas visitadas (Regras 408 e 415). */
    private static void drawScan(ServerWorld world, ServerPlayerEntity player, UUID colonyId) {
        Optional<FreeZoneMap.Progress> progress = FreeZoneMap.progress(colonyId);

        if (progress.isEmpty()) {
            player.sendMessage(Text.literal("Lotes · aguardando a primeira busca"), true);
            return;
        }

        FreeZoneMap.Progress scan = progress.get();
        String status = "mapa pronto";
        if (scan.checked() < scan.total()) {
            int percent = (int) (100L * scan.checked() / scan.total());
            status = "varredura " + percent + "% (" + scan.checked() + "/" + scan.total() + ")";
        } else if (scan.pending() > 0) {
            status = "atualizando " + scan.pending() + " colunas";
        }

        player.sendMessage(Text.literal("Lotes · " + status), true);
        if (scan.lastColumns().isEmpty() || world.getTime() - scan.lastReadAt() > SCAN_LIFETIME) {
            return;
        }

        for (BlockPos at : scan.lastColumns()) {
            if (near(player, at.getX(), at.getZ()) && world.isChunkLoaded(at)) {
                int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ());
                world.spawnParticles(player, ParticleTypes.ELECTRIC_SPARK, true,
                        at.getX() + 0.5, y + 0.65, at.getZ() + 0.5, 2, 0.1, 0.2, 0.1, 0);
            }
        }
    }

    /** O contorno do lote, um palmo acima do chão de cada coluna da borda. */
    private static void outline(ServerWorld world, ServerPlayerEntity player, LotJournal.Attempt attempt,
                                ParticleEffect effect) {
        int maxX = attempt.lotX() + attempt.size().x() - 1;
        int maxZ = attempt.lotZ() + attempt.size().z() - 1;

        for (int x = attempt.lotX(); x <= maxX; x++) {
            for (int z = attempt.lotZ(); z <= maxZ; z++) {
                boolean border = x == attempt.lotX() || x == maxX || z == attempt.lotZ() || z == maxZ;

                if (border && near(player, x, z) && world.isChunkLoaded(x >> 4, z >> 4)) {
                    int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
                    world.spawnParticles(player, effect, true, x + 0.5, y + 0.3, z + 0.5, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    /** A grade das colunas livres do mapa de zonas livres em volta do jogador (Regra 415). */
    private static void freeZones(ServerWorld world, ServerPlayerEntity player, UUID colonyId) {
        Optional<FreeGround> map = FreeZoneMap.current(colonyId);

        if (map.isEmpty()) {
            return;
        }

        DustParticleEffect free = new DustParticleEffect(FREE_ZONE, 0.8f);
        DustParticleEffect removable = new DustParticleEffect(REMOVABLE_TREE_ZONE, 0.8f);
        DustParticleEffect protectedTree = new DustParticleEffect(PROTECTED_TREE_ZONE, 0.8f);
        int fromX = Math.floorDiv(player.getBlockX(), ZONES_STEP) * ZONES_STEP;
        int fromZ = Math.floorDiv(player.getBlockZ(), ZONES_STEP) * ZONES_STEP;

        for (int dx = -ZONES_WITHIN; dx <= ZONES_WITHIN; dx += ZONES_STEP) {
            for (int dz = -ZONES_WITHIN; dz <= ZONES_WITHIN; dz += ZONES_STEP) {
                int x = fromX + dx;
                int z = fromZ + dz;

                int flag = map.get().flagAt(x, z);
                DustParticleEffect effect = switch (flag) {
                    case FreeGround.FREE -> free;
                    case FreeGround.REMOVABLE_TREE -> removable;
                    case FreeGround.PROTECTED_TREE -> protectedTree;
                    default -> null;
                };
                if (effect != null && world.isChunkLoaded(x >> 4, z >> 4)) {
                    int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                    world.spawnParticles(player, effect, true, x + 0.5, y + 0.15, z + 0.5, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    /** A coluna de onde a busca partiu. */
    private static void column(ServerWorld world, ServerPlayerEntity player, int x, int z) {
        if (!near(player, x, z) || !world.isChunkLoaded(x >> 4, z >> 4)) {
            return;
        }

        int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);

        for (int step = 0; step < 8; step++) {
            world.spawnParticles(player, ParticleTypes.END_ROD, true, x + 0.5, y + step * 0.75, z + 0.5,
                    1, 0, 0, 0, 0);
        }
    }

    private static boolean near(ServerPlayerEntity player, int x, int z) {
        double dx = x + 0.5 - player.getX();
        double dz = z + 0.5 - player.getZ();

        return dx * dx + dz * dz <= (double) WITHIN * WITHIN;
    }
}
