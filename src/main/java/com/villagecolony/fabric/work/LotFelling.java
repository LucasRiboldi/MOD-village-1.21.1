package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.service.VillageDetector;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.integration.BuildSiteScanner;
import com.villagecolony.fabric.integration.SaplingRoom;
import com.villagecolony.fabric.integration.TreeHarvester;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * As árvores do lote, derrubadas pelo lenhador antes de a obra abrir — Regra 511, ADR-085: o lote escolhido fica guardado
 * enquanto ele corta, e a obra abre quando não sobra tronco que ele alcance. Sem lenhador disponível, ou sem árvore nova no
 * chão em {@link #PATIENCE} tiques de expediente, a obra abre como antes, e a preparação limpa o lote (Regra 22).
 */
final class LotFelling {

    static {
        ServerMemory.register(LotFelling.class, LotFelling::clearAll);
    }

    /** Quantos tiques de expediente o lote espera sem nenhum tronco a menos. */
    static final long PATIENCE = 2_400;

    /** A margem de um bloco em volta da planta, a mesma da preparação do lote. */
    private static final int MARGIN = 1;

    /** A abertura que espera, para retomar com o mesmo lote e a mesma planta; nula quando quem pediu pergunta de novo. */
    record Opening(BuildSiteScanner.Site site, ConstructionProject project, int builders, String drawnFrom) {
    }

    static final class Hold {
        final ColonyPos origin;
        final ColonyPos size;
        final @Nullable Opening opening;
        List<BlockPos> logs = List.of();
        long waited;
        long seen;

        Hold(ColonyPos origin, ColonyPos size, @Nullable Opening opening, long now) {
            this.origin = origin;
            this.size = size;
            this.opening = opening;
            this.seen = now;
        }
    }

    static final Map<UUID, Hold> HOLDS = new HashMap<>();

    private LotFelling() {
    }

    static void clearAll() {
        HOLDS.clear();
    }

    /** Se a colônia tem um lote à espera do lenhador: nenhum outro lote se procura enquanto isso. */
    static boolean isWaiting(ServerWorld world, UUID colonyId) {
        Hold hold = HOLDS.get(colonyId);

        // O pedido do jogador que ninguém mais pergunta foi tirado: o lote dele não segura a vila.
        if (hold != null && hold.opening == null && world.getTime() - hold.seen > 2L * VillageDetector.CYCLE_TICKS) {
            HOLDS.remove(colonyId);
            return false;
        }

        return hold != null;
    }

    /** Se é este o lote guardado. */
    static boolean isWaitingAt(UUID colonyId, ColonyPos origin) {
        Hold hold = HOLDS.get(colonyId);

        return hold != null && hold.origin.equals(origin);
    }

    /** A obra guardada, quando o lote dela já pode abrir; vazio enquanto ele espera. */
    static Optional<ConstructionProject> resume(ServerWorld world, Colony colony) {
        Hold hold = HOLDS.get(colony.id());

        if (hold == null || hold.opening == null) {
            return Optional.empty();
        }

        Opening opening = hold.opening;

        return waits(world, colony, opening.project(), opening) ? Optional.empty()
                : SiteOpening.openPlanned(world, colony, opening.site(), opening.project(), opening.builders(),
                        opening.drawnFrom());
    }

    /**
     * Se a obra deve esperar o lenhador cortar as árvores do lote dela. Guarda o lote na primeira vez e o esquece quando a
     * espera acaba, por qualquer motivo.
     */
    static boolean waits(ServerWorld world, Colony colony, ConstructionProject project, @Nullable Opening opening) {
        Hold hold = HOLDS.get(colony.id());
        long now = world.getTime();

        if (hold == null || !hold.origin.equals(project.origin())) {
            hold = new Hold(project.origin(), project.blueprint().size(), opening, now);
        }

        List<BlockPos> logs = logsOf(world, hold);
        String done = logs.isEmpty() ? "felled" : null;

        if (done == null && !hasLumberjack(world, colony)) {
            done = "no_lumberjack";
        }

        if (logs.size() < hold.logs.size()) {
            hold.waited = 0;
        } else if (com.villagecolony.core.coordination.WorkClock.isWorkTime(world.getTimeOfDay())) {
            // Só o tempo entre duas perguntas do ciclo: o jogo salvo e fechado não conta como espera.
            hold.waited += Math.min(now - hold.seen, VillageDetector.CYCLE_TICKS);
        }

        hold.seen = now;

        if (done == null && hold.waited >= PATIENCE) {
            done = "timeout";
        }

        boolean known = HOLDS.containsKey(colony.id()) && HOLDS.get(colony.id()) == hold;

        if (done != null) {
            if (known) {
                HOLDS.remove(colony.id());
                VillageColonyMod.LOGGER.info("VC_LOT_FELLING colony={} origin={} result={} logs_left={} rule=511",
                        colony.id(), project.origin(), done, logs.size());
            }

            return false;
        }

        hold.logs = logs;

        if (!known) {
            HOLDS.put(colony.id(), hold);
            VillageColonyMod.LOGGER.info("VC_LOT_FELLING colony={} origin={} result=waiting logs={} rule=511",
                    colony.id(), project.origin(), logs.size());
        }

        return true;
    }

    /**
     * O tronco do lote guardado mais perto do lenhador, e depois o do lote seguinte ({@link LotAhead}, Regra 761); vem antes
     * de qualquer outra árvore.
     */
    static Optional<BlockPos> treeFor(ServerWorld world, UUID colonyId, BlockPos here) {
        return Optional.ofNullable(HOLDS.get(colonyId)).flatMap(hold -> treeOf(world, hold, here))
                .or(() -> LotAhead.of(colonyId).flatMap(hold -> treeOf(world, hold, here)));
    }

    private static Optional<BlockPos> treeOf(ServerWorld world, Hold hold, BlockPos here) {
        return hold.logs.stream()
                .filter(log -> world.getBlockState(log).isIn(BlockTags.LOGS) && !TreeClaims.isTaken(log)
                        && !TreeMarks.isRejected(world, log) && !TreeMarks.isOutOfReach(world, log))
                .min(Comparator.comparingDouble(log -> log.getSquaredDistance(here)));
    }

    /** Se a árvore desta base é do lote guardado ou do seguinte: a muda dela não volta para o chão da obra. */
    static boolean isOnTheLot(UUID colonyId, BlockPos base) {
        Hold hold = HOLDS.get(colonyId);

        return (hold != null && covers(hold, base)) || LotAhead.isOnTheLot(colonyId, base);
    }

    /** Se a base fica perto demais do lote guardado ou do seguinte para levar uma muda (Regra 826). */
    static boolean isNearTheLot(UUID colonyId, BlockPos base) {
        return Stream.concat(Optional.ofNullable(HOLDS.get(colonyId)).stream(), LotAhead.of(colonyId).stream())
                .anyMatch(hold -> SaplingRoom.isNear(hold.origin, new ColonyPos(hold.origin.x() + hold.size.x() - 1,
                        hold.origin.y() + hold.size.y() - 1, hold.origin.z() + hold.size.z() - 1), base));
    }

    static boolean covers(Hold hold, BlockPos base) {
        return base.getX() >= hold.origin.x() - MARGIN && base.getX() < hold.origin.x() + hold.size.x() + MARGIN
                && base.getZ() >= hold.origin.z() - MARGIN && base.getZ() < hold.origin.z() + hold.size.z() + MARGIN;
    }

    /** Os troncos que o lenhador pode cortar na caixa da obra e na margem dela; um por árvore basta para escolher. */
    static List<BlockPos> logsOf(ServerWorld world, Hold hold) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        int through = hold.origin.y() + Math.max(hold.size.y(), BuildSiteScanner.VERTICAL_CLEARANCE);

        for (int x = hold.origin.x() - MARGIN; x < hold.origin.x() + hold.size.x() + MARGIN; x++) {
            for (int z = hold.origin.z() - MARGIN; z < hold.origin.z() + hold.size.z() + MARGIN; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }

                for (int y = hold.origin.y(); y <= through; y++) {
                    BlockPos at = new BlockPos(x, y, z);

                    if (!world.getBlockState(at).isIn(BlockTags.LOGS) || !seen.add(at) || TreeMarks.isRejected(world, at)) {
                        continue;
                    }

                    // A árvore que alguém está cortando conta: a obra espera ela cair inteira.
                    TreeHarvester.Plan plan = TreeHarvester.plan(world, at);

                    if (!plan.isEmpty() && !TreeMarks.isOutOfReach(world, plan.base())) {
                        plan.blocks().stream().filter(block -> world.getBlockState(block).isIn(BlockTags.LOGS)).forEach(seen::add);
                        found.add(plan.base());
                    }
                }
            }
        }

        return found;
    }

    /** Se algum lenhador da colônia pode ir: de pé no mundo, com baú e fora do descanso da desistência. */
    private static boolean hasLumberjack(ServerWorld world, Colony colony) {
        return !TreeOrders.lumberjacks(world, colony).isEmpty();
    }
}
