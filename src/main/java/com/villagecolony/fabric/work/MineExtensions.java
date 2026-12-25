package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.construction.model.MineSpine;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.type.Side;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * A mina que não desce mais cresce para os lados — Regra 606. Quando o corredor de uma parede de salão
 * ({@link MineSpine}) está pronto e tem o comprimento inteiro, ele segue por mais um corredor igual, com as galerias
 * dele, até {@value #GENERATIONS} vezes. No fundo, os salões e as redes que a descida deixou para trás vêm antes
 * (Regra 692); depois o pedido de minério alonga do nível mais fundo para cima, e o de pedregulho alonga os níveis de
 * rocha comum (Regra 564).
 *
 * <p>Cada parede é de um mineiro por vez. O desenho novo é gravado no mapa da mina como o primeiro.
 */
final class MineExtensions {

    /** Quantas vezes um corredor segue além do primeiro. */
    static final int GENERATIONS = 3;

    /** A parede de cada mineiro, pela célula de onde sai o primeiro corredor dela. Vale enquanto o trabalho dele corre. */
    private static final Map<Mine, Map<UUID, ColonyPos>> WALLS = new WeakHashMap<>();

    /** As minas em que ninguém achou mais pedra: nem embaixo, nem nos níveis de cima, nem alongando. */
    private static final Set<UUID> SPENT = new HashSet<>();

    static {
        ServerMemory.register(MineExtensions.class, () -> {
            WALLS.clear();
            SPENT.clear();
        });
    }

    private MineExtensions() {
    }

    /**
     * Se a mina se esgotou: ela não ganha mineiro novo e a vila pode abrir a segunda ({@link SecondMineCamp}). Volta a
     * não estar quando alguém acha pedra nela.
     */
    static boolean isSpent(Mine mine) {
        return SPENT.contains(mine.id());
    }

    /**
     * A próxima pedra da mina que chegou ao fundo, do nível de agora para cima; os níveis de rocha comum por último,
     * com os salões e as redes que ainda têm.
     */
    static Optional<BlockPos> atBottom(ServerWorld world, Mine mine, UUID workerId) {
        if (mine.shaft().isRamp() || mine.shaft().mayDeepen()) {
            return Optional.empty();
        }

        List<MineShaft> halls = new ArrayList<>(hallsOf(mine.shaft()));
        halls.addAll(deepHalls(mine));

        Optional<BlockPos> stone = deepRooms(world, mine, workerId)
                .or(() -> next(world, mine, workerId, halls))
                .or(() -> MineStoneLevels.dig(world, mine, workerId));
        if (stone.isPresent()) {
            SPENT.remove(mine.id());
        } else if (WALLS.get(mine).isEmpty() && isLoaded(world, mine, halls) && SPENT.add(mine.id())) {
            VillageColonyMod.LOGGER.info("VC_MINE_SPENT mine={} rule=606", mine.id());
        }
        return stone;
    }

    /** Os salões, as redes e os corredores dos níveis prontos de ardósia, do mais fundo para cima (Regra 669). */
    static Optional<BlockPos> inReadyLevels(ServerWorld world, Mine mine, UUID workerId) {
        return deepRooms(world, mine, workerId).or(() -> next(world, mine, workerId, deepHalls(mine)));
    }

    /** Os salões e as redes que a descida deixou para trás nos níveis de ardósia (Regra 692). */
    private static Optional<BlockPos> deepRooms(ServerWorld world, Mine mine, UUID workerId) {
        return MineStoneLevels.rooms(world, mine, workerId, deepStages(mine));
    }

    private static List<MineShaft> deepStages(Mine mine) {
        return List.copyOf(mine.graph().previousStages()).reversed().stream()
                .filter(stage -> MineGraph.hasHalls(stage) && !MineGraph.isStoneLevel(stage)).toList();
    }

    private static List<MineShaft> deepHalls(Mine mine) {
        return deepStages(mine).stream().flatMap(stage -> hallsOf(stage).stream()).toList();
    }

    /** Se o alcance inteiro destes salões e dos de rocha comum está carregado: sem isso, não achar pedra não diz nada. */
    private static boolean isLoaded(ServerWorld world, Mine mine, List<MineShaft> deep) {
        List<MineShaft> halls = new ArrayList<>(deep);
        mine.graph().previousStages().stream().filter(MineGraph::isStoneLevel)
                .forEach(stage -> halls.addAll(hallsOf(stage)));
        for (MineShaft hall : halls) {
            ColonyPos center = hall.hallFloor();
            for (Side side : Side.values()) {
                int whole = 0;
                while (whole < GENERATIONS && isWhole(mine, MineSpine.startOf(MineRounds.atWall(center, side), side, whole))) {
                    whole++;
                }
                ColonyPos end = MineSpine.startOf(MineRounds.atWall(center, side), side, whole + 1);
                if (!world.isChunkLoaded(center.x() >> 4, center.z() >> 4)
                        || (whole > 0 && !world.isChunkLoaded(end.x() >> 4, end.z() >> 4))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** A próxima pedra dos níveis de rocha comum, para o pedido de pedregulho. */
    static Optional<BlockPos> inStoneLevels(ServerWorld world, Mine mine, UUID workerId) {
        return next(world, mine, workerId, mine.graph().previousStages().stream().filter(MineGraph::isStoneLevel)
                .flatMap(stage -> hallsOf(stage).stream()).toList());
    }

    /** Os quatro salões do nível. */
    private static List<MineShaft> hallsOf(MineShaft stage) {
        List<MineShaft> halls = new ArrayList<>();
        MineShaft arm = stage;
        for (int side = 0; side < Mine.ARMS; side++, arm = arm.turned()) {
            if (!arm.isRamp() && arm.armEnd() > arm.shared()) {
                halls.add(arm);
            }
        }
        return halls;
    }

    private static Optional<BlockPos> next(ServerWorld world, Mine mine, UUID workerId, Collection<MineShaft> halls) {
        Map<UUID, ColonyPos> held = WALLS.computeIfAbsent(mine, key -> new HashMap<>());
        held.keySet().removeIf(worker -> !MineStoneLevels.isWorking(worker));

        for (MineShaft hall : halls) {
            ColonyPos floor = hall.hallFloor();
            ColonyPos center = new ColonyPos(floor.x(), floor.y() + 1, floor.z());

            if (!MineRounds.isHallOpen(world, center)) {
                continue;
            }
            for (Side side : Side.values()) {
                ColonyPos wall = MineRounds.atWall(center, side);
                if (held.entrySet().stream().anyMatch(
                        entry -> !entry.getKey().equals(workerId) && entry.getValue().equals(wall))) {
                    continue;
                }
                Optional<BlockPos> stone = beyond(world, mine, wall, side);
                if (stone.isPresent()) {
                    if (!wall.equals(held.put(workerId, wall))) {
                        VillageColonyMod.LOGGER.info("VC_MINE_EXTENSION mine={} miner={} wall={} side={} rule=606",
                                mine.id().toString().substring(0, 8), workerId.toString().substring(0, 8), wall, side);
                    }
                    return stone;
                }
            }
        }

        held.remove(workerId);
        return Optional.empty();
    }

    /** A pedra do primeiro corredor inacabado além do que já está pronto nesta parede. */
    private static Optional<BlockPos> beyond(ServerWorld world, Mine mine, ColonyPos wall, Side side) {
        for (int generation = 1; generation <= GENERATIONS; generation++) {
            if (!isWhole(mine, MineSpine.startOf(wall, side, generation - 1))) {
                return Optional.empty();
            }
            Optional<BlockPos> stone = MineRounds.nextInPieces(world, mine,
                    MineRounds.piecesFrom(mine, MineSpine.startOf(wall, side, generation), side));
            if (stone.isPresent()) {
                return stone;
            }
        }
        return Optional.empty();
    }

    /** Se o corredor que sai daqui está pronto e tem o comprimento inteiro: o cortado parou em outra obra da mina. */
    private static boolean isWhole(Mine mine, ColonyPos start) {
        return mine.graph().roundAt(start).filter(MineRound::closed).filter(round -> !round.galleries().isEmpty()
                && round.galleries().getFirst().length() == MineSpine.MAIN_LENGTH).isPresent();
    }
}
