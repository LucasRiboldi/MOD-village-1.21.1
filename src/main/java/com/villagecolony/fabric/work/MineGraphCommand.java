package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.joml.Vector3f;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Mostra as células da mina mais próxima para o jogador que pediu (ADR-042 D7). */
public final class MineGraphCommand {
    private static final int RANGE = 32;
    private static final int LIMIT = 100;
    private static final int FRAME_TICKS = 10;
    private static final DustParticleEffect PLANNED = dust(0.1f, 0.85f, 1.0f);
    private static final DustParticleEffect OPEN = dust(0.2f, 1.0f, 0.25f);
    private static final DustParticleEffect MINING = dust(1.0f, 0.55f, 0.08f);
    private static final DustParticleEffect BLOCKED = dust(1.0f, 0.1f, 0.17f);
    private static final Set<UUID> VIEWERS = new HashSet<>();

    static {
        ServerMemory.register(MineGraphCommand.class, VIEWERS::clear);
    }

    private MineGraphCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
                dispatcher.register(CommandManager.literal("vc")
                        .then(CommandManager.literal("mina")
                                .then(CommandManager.literal("grafo")
                                        .then(CommandManager.literal("ligar")
                                                .executes(context -> toggle(context.getSource(), true)))
                                        .then(CommandManager.literal("desligar")
                                                .executes(context -> toggle(context.getSource(), false)))))));
        ServerTickEvents.END_SERVER_TICK.register(MineGraphCommand::tick);
    }

    /** Liga ou desliga o grafo da mina deste jogador (também pelo {@code /vc grafos}, Regra 430). */
    public static void view(UUID player, boolean on) {
        if (on) {
            VIEWERS.add(player);
        } else {
            VIEWERS.remove(player);
        }
    }

    /** Se o grafo da mina está ligado para este jogador. */
    public static boolean isViewing(UUID player) {
        return VIEWERS.contains(player);
    }

    private static int toggle(ServerCommandSource source, boolean on) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Use este comando dentro do jogo."));
            return 0;
        }
        view(player.getUuid(), on);
        if (!on) {
            player.sendMessage(Text.literal("Grafo da mina desligado."), false);
            return 1;
        }
        player.sendMessage(Text.literal("Grafo da mina ligado. Ciano = planejado, verde = aberto, "
                + "laranja = alvo do mineiro, vermelho = bloqueado."), false);
        if (closest(player).isEmpty()) {
            player.sendMessage(Text.literal("Aproxime-se de uma mina no mundo principal."), false);
        }
        return 1;
    }

    private static void tick(MinecraftServer server) {
        if (VIEWERS.isEmpty() || server.getTicks() % FRAME_TICKS != 0) {
            return;
        }
        VIEWERS.removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
        for (UUID id : VIEWERS) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
            if (player != null) {
                closest(player).ifPresent(mine -> render(player, mine));
            }
        }
    }

    private static Optional<Mine> closest(ServerPlayerEntity player) {
        if (!player.getServerWorld().getRegistryKey().equals(World.OVERWORLD)) {
            return Optional.empty();
        }
        BlockPos at = player.getBlockPos();
        return VillageColonyMod.MINES.all().stream()
                .min(Comparator.comparingDouble(mine -> distance(at, mine)))
                .filter(mine -> distance(at, mine) <= 96 * 96);
    }

    private static double distance(BlockPos at, Mine mine) {
        double distance = distance(at, mine.camp().map(Mine.Camp::mouth).orElse(mine.entry()));
        distance = Math.min(distance, distance(at, mine.entry()));
        for (MineRound round : mine.graph().rounds()) {
            distance = Math.min(distance, distance(at, round.feet()));
        }
        if (mine.shaft().isRamp()) {
            distance = Math.min(distance, distance(at, MineExit.landing(mine.shaft())));
        }
        return distance;
    }

    private static double distance(BlockPos at, ColonyPos cell) {
        return at.getSquaredDistance(MinecraftTypeAdapter.toBlockPos(cell));
    }

    private static void render(ServerPlayerEntity player, Mine mine) {
        ServerWorld world = player.getServerWorld();
        BlockPos at = player.getBlockPos();
        Set<BlockPos> targets = new HashSet<>();
        MinerWork.JOBS.forEach((worker, job) -> {
            if (job.target != null && job.task.colonyId().equals(mine.colonyId())
                    && MineWorkSites.idOf(mine.colonyId(), worker).equals(mine.id())) {
                targets.add(job.target);
            }
        });
        Set<BlockPos> markers = new HashSet<>(targets);
        for (MineRound round : mine.graph().rounds()) {
            for (MineRound.Gallery gallery : round.galleries()) {
                for (int row = 1; row <= gallery.length(); row++) {
                    for (int lane = -1; lane <= 1; lane++) {
                        for (int height = 0; height < MineShaft.HEADROOM; height++) {
                            addNear(markers, at, gallery.cell(round.feet(), row, lane, height));
                        }
                    }
                }
            }
        }
        for (MineShaft level : MineEntrance.levels(world, mine.colonyId(), mine)) {
            for (int arm = 0; arm < (level.isRamp() ? 1 : Mine.ARMS); arm++) {
                for (int index = 0; !level.beyondTheArm(index); index++) {
                    addNear(markers, at, mine.graph().positionAt(level, index));
                }
                level = level.turned();
            }
        }
        markers.stream().filter(cell -> world.isChunkLoaded(cell) && at.getSquaredDistance(cell) <= RANGE * RANGE)
                .sorted(Comparator.comparing((BlockPos cell) -> !targets.contains(cell))
                        .thenComparingDouble(at::getSquaredDistance))
                .limit(LIMIT).forEach(cell -> draw(player, world, cell, targets.contains(cell)));

        int surfaceY = MineEntrance.surfaceOf(world, mine.colonyId(), mine).y();
        String status = "Mina · profundidade aqui: " + Math.max(0, surfaceY - at.getY() + 1)
                + " blocos · rondas: " + mine.graph().rounds().size();
        if (mine.shaft().isRamp()) {
            BlockPos exit = MinecraftTypeAdapter.toBlockPos(MineExit.landing(mine.shaft()));
            status += " · saída: " + exit.toShortString();
        }
        player.sendMessage(Text.literal(status), true);
    }

    private static void addNear(Set<BlockPos> markers, BlockPos player, ColonyPos position) {
        BlockPos cell = MinecraftTypeAdapter.toBlockPos(position);
        if (player.getSquaredDistance(cell) <= RANGE * RANGE) {
            markers.add(cell);
        }
    }

    private static void draw(ServerPlayerEntity player, ServerWorld world, BlockPos cell, boolean active) {
        DustParticleEffect effect = state(world, cell, active);
        world.spawnParticles(player, effect, true, cell.getX() + 0.5, cell.getY() + 0.5, cell.getZ() + 0.5,
                1, 0, 0, 0, 0);
    }

    private static DustParticleEffect state(ServerWorld world, BlockPos cell, boolean active) {
        if (active) {
            return MINING;
        }
        if (MineRounds.open(world, cell)) {
            return OPEN;
        }
        if (MineMarks.isOutOfReach(world, cell) || !MineRock.isDiggableRock(world, cell)
                || MineFlooding.holdsBackFluid(world, cell) || MineSettling.looseAbove(world, cell)) {
            return BLOCKED;
        }
        return PLANNED;
    }

    private static DustParticleEffect dust(float red, float green, float blue) {
        return new DustParticleEffect(new Vector3f(red, green, blue), 1.05f);
    }
}
