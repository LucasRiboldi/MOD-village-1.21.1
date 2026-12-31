package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceType;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineLighting;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * O pedregulho sai dos níveis de rocha comum — Regra 564: abaixo de y 0 a rocha é ardósia e não serve ao pedido. Com a
 * mina já nessa altura, o mineiro que tem pedido de pedregulho cava os quatro salões e as redes dos níveis circulares
 * de cima ({@link MineGraph#isStoneLevel}); o pedido de minério vai ao nível dele ({@link MineOreLevels}).
 *
 * <p>Cada salão é de um mineiro por vez. Acabados os salões, os corredores deles se alongam ({@link MineExtensions},
 * Regra 606); sem mais nada, o pedido volta à ordem de cavar do nível de agora.
 */
final class MineStoneLevels {

    /** O salão de cada mineiro, pelo piso do meio dele. Vale enquanto a tarefa dele está aberta. */
    private static final Map<Mine, Map<UUID, ColonyPos>> HALLS = new WeakHashMap<>();

    /** Por quanto tempo o salão em que não se achou pedra fica fora da busca (Regra 776). */
    static final int REST_TICKS = 1_200;

    /** Até quando cada salão sem pedra descansa, pelo piso do meio dele. */
    private static final Map<Mine, Map<ColonyPos, Long>> RESTING = new WeakHashMap<>();

    static {
        ServerMemory.register(MineStoneLevels.class, () -> {
            HALLS.clear();
            RESTING.clear();
        });
    }

    private MineStoneLevels() {
    }

    /** A próxima pedra dos níveis de rocha comum para este mineiro; vazio quando o pedido ou a mina não são desses. */
    static Optional<BlockPos> next(ServerWorld world, Mine mine, UUID workerId) {
        if (!asksForCobblestone(workerId) || mine.shaft().hallFloor().y() >= 0) {
            leaveHall(mine, workerId);
            return Optional.empty();
        }
        return dig(world, mine, workerId);
    }

    /** A próxima pedra dos níveis de rocha comum, qualquer que seja o pedido: é o que a mina esgotada embaixo ainda tem. */
    static Optional<BlockPos> dig(ServerWorld world, Mine mine, UUID workerId) {
        Optional<BlockPos> room = rooms(world, mine, workerId,
                mine.graph().previousStages().stream().filter(MineGraph::isStoneLevel).toList());
        if (room.isPresent()) {
            return room;
        }
        Optional<BlockPos> beyond = MineExtensions.inStoneLevels(world, mine, workerId);
        if (beyond.isPresent()) {
            MineClaims.release(workerId);
            MineGuard.check(world, mine);
        }
        return beyond;
    }

    /** O mineiro deixa o salão que tinha: ele foi para a escada ou para o nível de agora. */
    static void leaveHall(Mine mine, UUID workerId) {
        Map<UUID, ColonyPos> held = HALLS.get(mine);
        if (held != null) {
            held.remove(workerId);
        }
    }

    /** Destes níveis prontos, os que nenhum outro mineiro está cavando (Regra 837). */
    static List<MineShaft> freeOf(Mine mine, UUID workerId, List<MineShaft> stages) {
        Map<UUID, ColonyPos> held = HALLS.getOrDefault(mine, Map.of());

        return stages.stream().filter(stage -> held.entrySet().stream().noneMatch(entry -> !entry.getKey().equals(workerId)
                && isWorking(entry.getKey()) && entry.getValue().y() == stage.hallFloor().y())).toList();
    }

    /** A próxima pedra dos quatro salões destes níveis prontos e das redes deles, na ordem dada (Regras 564 e 693). */
    static Optional<BlockPos> rooms(ServerWorld world, Mine mine, UUID workerId, List<MineShaft> stages) {
        Map<UUID, ColonyPos> held = HALLS.computeIfAbsent(mine, key -> new HashMap<>());
        held.keySet().removeIf(worker -> !isWorking(worker));
        Map<ColonyPos, Long> resting = RESTING.computeIfAbsent(mine, key -> new HashMap<>());

        for (MineShaft stage : stages) {
            MineShaft arm = stage;
            for (int side = 0; side < Mine.ARMS; side++, arm = arm.turned()) {
                ColonyPos hall = arm.hallFloor();
                if (held.entrySet().stream().anyMatch(
                        entry -> !entry.getKey().equals(workerId) && entry.getValue().equals(hall))) {
                    continue;
                }
                if (rests(resting.getOrDefault(hall, Long.MIN_VALUE), world.getTime())) {
                    continue;
                }
                Optional<BlockPos> stone = inHall(world, mine, arm);
                ColonyPos center = new ColonyPos(hall.x(), hall.y() + 1, hall.z());
                if (stone.isEmpty() && MineRounds.isHallOpen(world, center)
                        && (side > 0 || MineBunkers.atMainHall(world, mine, center))) {
                    stone = MineRounds.hallNetwork(world, mine, center);
                }
                if (stone.isPresent()) {
                    claim(mine, workerId, held, hall);
                    MineGuard.check(world, mine);
                    return stone;
                }
                if (isLoaded(world, arm)) {
                    resting.put(hall, world.getTime() + REST_TICKS);
                }
            }
        }

        held.remove(workerId);
        return Optional.empty();
    }

    /**
     * Regra 776: o salão sem pedra não é relido a cada busca. A pedra que volta a servir, porque o prazo dela acabou ou porque
     * o chão assentou, é achada quando o descanso acaba.
     */
    static boolean rests(long until, long now) {
        return now < until && until <= now + REST_TICKS;
    }

    /** O salão com um pedaço descarregado não foi lido inteiro: não achar pedra nele não diz nada. */
    private static boolean isLoaded(ServerWorld world, MineShaft arm) {
        for (int index = arm.shared(); index < arm.armEnd(); index++) {
            if (!world.isChunkLoaded(MinecraftTypeAdapter.toBlockPos(arm.positionAt(index)))) {
                return false;
            }
        }
        return true;
    }

    /** O ramal do nível de agora fica livre para quem tem pedido de minério. */
    private static void claim(Mine mine, UUID workerId, Map<UUID, ColonyPos> held, ColonyPos hall) {
        MineClaims.release(workerId);
        if (!hall.equals(held.put(workerId, hall))) {
            VillageColonyMod.LOGGER.info("VC_MINE_STONE_LEVEL mine={} miner={} hall={} rule=564",
                    mine.id().toString().substring(0, 8), workerId.toString().substring(0, 8), hall);
        }
    }

    private static boolean asksForCobblestone(UUID workerId) {
        return isWorking(workerId) && MinerWork.JOBS.get(workerId).wanted == ResourceType.COBBLESTONE;
    }

    static boolean isWorking(UUID workerId) {
        MinerWork.Job job = MinerWork.JOBS.get(workerId);
        return job != null && MinerWork.isOngoing(job.task);
    }

    /** A passagem e o salão, da escada para fora; a tocha de chão do salão vai no que já está aberto (Regra 353). */
    private static Optional<BlockPos> inHall(ServerWorld world, Mine mine, MineShaft arm) {
        for (int index = arm.shared(); index < arm.armEnd(); index++) {
            BlockPos at = MinecraftTypeAdapter.toBlockPos(arm.positionAt(index));
            if (!world.isChunkLoaded(at)) {
                return Optional.empty();
            }
            if (MineRock.isDiggableRock(world, mine, at) && !MineMarks.isOutOfReach(world, at)
                    && !MineSettling.looseAbove(world, at) && !MineVein.nowhereToStand(world, at)) {
                return Optional.of(at);
            }
        }
        List<ColonyPos> spots = arm.lightSpots();
        spots.forEach(spot -> MineLighting.placeTorch(world, MinecraftTypeAdapter.toBlockPos(spot)));
        return Optional.empty();
    }
}
