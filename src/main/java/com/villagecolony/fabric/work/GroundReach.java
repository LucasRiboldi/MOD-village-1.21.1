package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Até onde quem cuida do chão vai buscar serviço — Regra 770: com rua por arrumar, o Zelador só nivela o que está a até
 * {@value KeeperShift#BESIDE} blocos dele, e o resto do plano fica para quem está sem pedido (Regra 481). Quem não consegue
 * chegar a uma coluna larga também as que estão a até {@value #REGION} blocos dela, até o dia seguinte; os outros
 * continuam a poder pegá-las. Sem serviço nenhum por {@value #WAIT} tiques, ele deixa a rua de outro e vai nivelar longe
 * (Regra 802).
 */
final class GroundReach {

    /** Até onde da coluna inalcançável as outras também saem da vez de quem não chegou. */
    static final int REGION = 8;

    private record Left(long day, int x, int z) {
    }

    private static final Map<UUID, List<Left>> LEFT = new HashMap<>();

    /** Desde quando cada Zelador não acha serviço. */
    private static final Map<UUID, Long> IDLE = new HashMap<>();

    static {
        ServerMemory.register(GroundReach.class, () -> {
            LEFT.clear();
            IDLE.clear();
        });
    }

    /** Quantos tiques sem serviço ao lado antes de o Zelador deixar a rua de outro e ir nivelar longe (Regra 802). */
    static final long WAIT = 200;

    /** Por quantos tiques ele procura longe antes de voltar a esperar pela rua. */
    static final long FAR = 400;

    /** A passada deste Zelador terminou sem serviço nenhum. */
    static void nothingToDo(UUID worker, long now) {
        IDLE.merge(worker, now, (since, tick) -> tick - since > WAIT + FAR ? tick : since);
    }

    /** Ele tem serviço: a espera recomeça do zero na próxima passada vazia. */
    static void busy(UUID worker) {
        IDLE.remove(worker);
    }

    private static boolean hasWaited(UUID worker, long now) {
        long idle = now - IDLE.getOrDefault(worker, now);

        return idle >= WAIT && idle <= WAIT + FAR;
    }

    /** Para o teste: há quanto tempo ele está sem serviço. */
    static void idleSince(UUID worker, long tick) {
        IDLE.put(worker, tick);
    }

    private GroundReach() {
    }

    /** Este trabalhador não chegou à coluna (x, z) hoje. */
    static void leave(long day, UUID worker, int x, int z) {
        List<Left> regions = LEFT.computeIfAbsent(worker, ignored -> new ArrayList<>());

        regions.removeIf(region -> region.day() != day);
        regions.add(new Left(day, x, z));
    }

    /** Se (x, z) fica perto de uma coluna a que este trabalhador não chegou hoje. */
    static boolean isLeft(long day, UUID worker, int x, int z) {
        return LEFT.getOrDefault(worker, List.of()).stream().anyMatch(region -> region.day() == day
                && within(region.x(), region.z(), x, z, REGION));
    }

    /** Se este aldeão é Zelador e há rua a calçar ou caminho a trocar: ele não atravessa a vila para nivelar, salvo parado. */
    static boolean staysByTheStreet(ServerWorld world, UUID colonyId, VillagerEntity worker) {
        return !hasWaited(worker.getUuid(), world.getTime()) && VillageColonyMod.WORKERS.find(worker.getUuid()).filter(GroundKeeper::isKeeper).isPresent()
                && VillageColonyMod.COLONIES.find(colonyId).filter(colony -> hasStreetWork(world, colony)).isPresent();
    }

    static boolean hasStreetWork(ServerWorld world, Colony colony) {
        return PathLinks.planOf(colony.id()).isPresent() || PathTrim.hasPending(world, colony);
    }

    /**
     * Se o Zelador está ao lado da coluna: a até {@code REACH + 1} na horizontal, e a até o mesmo tanto acima ou abaixo, porque
     * o chão em volta da coluna a nivelar é de outra altura.
     */
    static boolean canTouch(BlockPos keeper, BlockPos column) {
        int reach = PathPaving.REACH + 1;
        long dx = (long) keeper.getX() - column.getX();
        long dz = (long) keeper.getZ() - column.getZ();

        return dx * dx + dz * dz <= (long) reach * reach && Math.abs(keeper.getY() - column.getY()) <= reach;
    }

    /** Se (x, z) está ao lado deste lugar. */
    static boolean isBeside(BlockPos at, int x, int z) {
        return within(at.getX(), at.getZ(), x, z, KeeperShift.BESIDE);
    }

    private static boolean within(int fromX, int fromZ, int x, int z, int reach) {
        return Math.max(Math.abs(x - fromX), Math.abs(z - fromZ)) <= reach;
    }
}
