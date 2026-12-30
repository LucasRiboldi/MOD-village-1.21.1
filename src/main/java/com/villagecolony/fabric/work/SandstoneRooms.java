package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.MineSpine;
import com.villagecolony.core.construction.model.MineVolume;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * As salas de arenito do deserto — Regra 782, ADR-109. O arenito acaba uns quinze blocos abaixo do chão, acima do primeiro
 * nível da escadaria circular. Por isso a rede dele ({@link MineSpine}) sai dos dois lados da descida reta, do degrau em que
 * ela abre mais arenito. A posição não muda depois de gravada no mapa da mina, e cada lado é de um mineiro por vez.
 *
 * <p>Sem {@value #WORTH_IT} blocos de arenito em nenhum degrau, a mina não tem sala, e o pedido vai à superfície
 * ({@link DesertQuarry}). O pedaço fora de memória não é carregado (ADR-002): a escolha espera.
 */
final class SandstoneRooms {

    /** O menor número de blocos de arenito que paga a obra da rede: dois pedidos. */
    static final int WORTH_IT = 128;

    /** De quanto em quanto se volta a olhar a mina que ainda não tem sala. */
    private static final int RETRY_TICKS = 1_200;

    /** Até onde a rede vai para cada lado da descida, e ao longo dela. */
    private static final int REACH = MineSpine.MAIN_LENGTH + 2;
    private static final int ALONG = MineSpine.BRANCH_REACH + 2;

    private record Rooms(int step, long lookedAt) {
    }

    private static final Map<Mine, Rooms> CHOSEN = new WeakHashMap<>();

    private static final Map<Mine, Map<UUID, Side>> SIDES = new WeakHashMap<>();

    static {
        ServerMemory.register(SandstoneRooms.class, () -> {
            CHOSEN.clear();
            SIDES.clear();
        });
    }

    private SandstoneRooms() {
    }

    /** O arenito deste pedido, no deserto: primeiro as salas da mina, depois a superfície (Regras 643 e 782). */
    static Optional<BlockPos> forOrder(ServerWorld world, UUID workerId, UUID colonyId, ResourceType wanted) {
        if (!DesertQuarry.serves(world, colonyId, wanted)) {
            return Optional.empty();
        }
        return MineWorkSites.forWorker(colonyId, workerId).flatMap(mine -> next(world, mine, workerId))
                .or(() -> DesertQuarry.forOrder(world, colonyId, wanted));
    }

    /** A próxima pedra das salas desta mina para este mineiro; vazio sem sala, ou com os dois lados ocupados ou prontos. */
    static Optional<BlockPos> next(ServerWorld world, Mine mine, UUID workerId) {
        MineShaft shaft = MineVolume.circleTop(mine).filter(top -> isRunOpen(mine, top)).orElse(null);
        if (shaft == null) {
            return Optional.empty();
        }
        int step = stepOf(world, mine, shaft);
        if (step == 0) {
            return Optional.empty();
        }

        Map<UUID, Side> held = SIDES.computeIfAbsent(mine, key -> new HashMap<>());
        held.keySet().removeIf(worker -> !MineStoneLevels.isWorking(worker));
        for (Side side : sidesOf(shaft)) {
            if (held.entrySet().stream().anyMatch(
                    entry -> !entry.getKey().equals(workerId) && entry.getValue() == side)) {
                continue;
            }
            Optional<BlockPos> stone = MineRounds.nextInPieces(world, mine, piecesAt(mine, shaft.besideStep(step, side), side));
            if (stone.isPresent()) {
                MineClaims.release(workerId);
                held.put(workerId, side);
                return stone;
            }
        }
        held.remove(workerId);
        return Optional.empty();
    }

    private static List<Side> sidesOf(MineShaft shaft) {
        return List.of(shaft.descent().clockwise(), shaft.descent().clockwise().opposite());
    }

    /** Só com a descida reta inteira aberta: o degrau da sala é de onde se entra nela. */
    private static boolean isRunOpen(Mine mine, MineShaft top) {
        return top.straight() && top.run() > 0 && (!top.equals(mine.shaft())
                || mine.arm(0).cut() >= top.run() * MineShaft.STAIR_STEP_BLOCKS);
    }

    /** O degrau da sala: o que está gravado no mapa da mina, ou o que abre mais arenito; zero sem nenhum que valha. */
    private static int stepOf(ServerWorld world, Mine mine, MineShaft shaft) {
        Rooms known = CHOSEN.get(mine);
        long now = world.getTime();
        if (known != null && (known.step() > 0 || (now >= known.lookedAt() && now - known.lookedAt() < RETRY_TICKS))) {
            return known.step();
        }

        for (int step = 2; step < shaft.run(); step++) {
            for (Side side : sidesOf(shaft)) {
                if (mine.graph().roundAt(shaft.besideStep(step, side)).isPresent()) {
                    CHOSEN.put(mine, new Rooms(step, now));
                    return step;
                }
            }
        }

        int best = isLoaded(world, shaft) ? choose(world, mine, shaft) : 0;
        CHOSEN.put(mine, new Rooms(best, now));
        return best;
    }

    private static int choose(ServerWorld world, Mine mine, MineShaft shaft) {
        int best = 0;
        int most = WORTH_IT - 1;
        MineSpine.RowCheck free = MineRounds.rowsBesideTheStair(world, mine);
        List<MineRound> chosen = List.of();

        for (int step = 2; step < shaft.run(); step++) {
            List<MineRound> pieces = new ArrayList<>();
            for (Side side : sidesOf(shaft)) {
                pieces.addAll(MineSpine.plan(shaft.besideStep(step, side), side, free));
            }
            int sandstone = sandstoneIn(world, pieces);
            if (sandstone > most) {
                most = sandstone;
                best = step;
                chosen = pieces;
            }
        }

        if (best > 0) {
            chosen.forEach(mine.graph()::recordRound);
            VillageColonyMod.LOGGER.info("VC_MINE_SANDSTONE mine={} step={} feet={} sandstone={} pieces={} rule=782",
                    mine.id().toString().substring(0, 8), best, shaft.entry().y() - best, most, chosen.size());
        }
        return best;
    }

    private static int sandstoneIn(ServerWorld world, List<MineRound> pieces) {
        Set<ColonyPos> cells = new HashSet<>();
        for (MineRound piece : pieces) {
            for (MineRound.Gallery gallery : piece.galleries()) {
                for (int row = 1; row <= gallery.length(); row++) {
                    for (int lane = -1; lane <= 1; lane++) {
                        for (int height = 0; height < MineShaft.HEADROOM; height++) {
                            cells.add(gallery.cell(piece.feet(), row, lane, height));
                        }
                    }
                }
            }
        }
        int sandstone = 0;
        for (ColonyPos cell : cells) {
            if (world.getBlockState(MinecraftTypeAdapter.toBlockPos(cell)).isOf(Blocks.SANDSTONE)) {
                sandstone++;
            }
        }
        return sandstone;
    }

    private static List<MineRound> piecesAt(Mine mine, ColonyPos wall, Side side) {
        List<MineRound> pieces = new ArrayList<>();
        for (ColonyPos feet : MineSpine.pieceFeet(wall, side)) {
            mine.graph().roundAt(feet).ifPresent(pieces::add);
        }
        return pieces;
    }

    private static boolean isLoaded(ServerWorld world, MineShaft shaft) {
        ColonyPos mouth = shaft.entry();
        Side descent = shaft.descent();
        Side across = descent.clockwise();
        for (int along = -ALONG; along <= shaft.run() + ALONG; along += 8) {
            for (int out = -REACH - 8; out <= REACH + 8; out += 8) {
                int x = mouth.x() + descent.offsetX() * along + across.offsetX() * out;
                int z = mouth.z() + descent.offsetZ() * along + across.offsetZ() * out;
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    return false;
                }
            }
        }
        return true;
    }
}
