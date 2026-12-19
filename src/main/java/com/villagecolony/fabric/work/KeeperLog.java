package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.entity.passive.VillagerEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;

/**
 * O diário do Zelador no log — Regra 458 (G3 B do jogo da 0.4.209: 67% do tempo andando, 3% trabalhando): cada coluna
 * escolhida, com a distância até ela, e cada ócio, com o motivo, no máximo uma linha de ócio por minuto por Zelador.
 */
final class KeeperLog {

    /** Tiques entre duas linhas de ócio do mesmo Zelador. */
    static final long IDLE_EVERY = 1_200;

    /** A última linha de ócio por Zelador e motivo, e quantas passadas ela ainda não contou. */
    private static final Map<UUID, Map<String, long[]>> IDLE = new HashMap<>();

    /** Zelador → o que ele largou na passada em curso (Regra 570). */
    private static final Map<UUID, String> GAVE_UP = new HashMap<>();

    static {
        ServerMemory.register(KeeperLog.class, KeeperLog::clearAll);
    }

    private KeeperLog() {
    }

    /** O Zelador escolheu a coluna {@code (x, z)}; {@code left} colunas ainda na fila. */
    static void picked(UUID colonyId, VillagerEntity keeper, String kind, int x, int z, int left) {
        long dx = (long) x - keeper.getBlockX();
        long dz = (long) z - keeper.getBlockZ();

        VillageColonyMod.LOGGER.info("VC_KEEPER_PICK colony={} keeper={} kind={} column={},{} from={},{} distance={} left={}"
                        + " rule=458",
                colonyId.toString().substring(0, 8), keeper.getUuid().toString().substring(0, 8), kind, x, z,
                keeper.getBlockX(), keeper.getBlockZ(), (int) Math.round(Math.hypot((double) dx, (double) dz)), left);
    }

    /** Começa uma passada dele: o que ele largou na anterior não explica esta. */
    static void begins(UUID keeperId) {
        GAVE_UP.remove(keeperId);
    }

    /** Nesta passada ele largou uma coluna; se nada mais houver a fazer, é este o motivo da espera (Regra 570). */
    static void gaveUp(UUID keeperId, String what) {
        GAVE_UP.put(keeperId, what);
    }

    /** O que ele largou na passada em curso. */
    static Optional<String> gaveUpNow(UUID keeperId) {
        return Optional.ofNullable(GAVE_UP.get(keeperId));
    }

    /**
     * Por que a fila do nivelamento não deu coluna (Regra 570): nada fora da altura, tudo além da área ativa (Regra 567),
     * tudo largado hoje, ou só coluna que o terreno recusa (frente de porta, chão que não é natural).
     *
     * @param waiting as colunas da fila ainda fora da altura-alvo
     */
    static String gradeReason(List<int[]> waiting, Predicate<int[]> active, Set<Long> givenUp, ToLongFunction<int[]> column) {
        if (waiting.isEmpty()) {
            return "grade_no_column";
        }

        List<int[]> near = waiting.stream().filter(active).toList();

        if (near.isEmpty()) {
            return "grade_beyond_active_area";
        }

        return near.stream().allMatch(item -> givenUp.contains(column.applyAsLong(item))) ? "grade_given_up_today"
                : "grade_refused_by_terrain";
    }

    /**
     * Uma passada em que ele não trabalhou no chão, com o motivo — Regras 458 e 570. Cada motivo sai no máximo uma vez por
     * minuto, com {@code passes}: quantas passadas ele somou desde a última linha.
     *
     * @return quantas passadas este motivo soma ainda sem linha
     */
    static long idle(UUID colonyId, VillagerEntity keeper, String reason, long now) {
        long[] line = IDLE.computeIfAbsent(keeper.getUuid(), ignored -> new HashMap<>())
                .computeIfAbsent(reason, ignored -> new long[] {now - IDLE_EVERY, 0});

        line[1]++;

        if (now - line[0] < IDLE_EVERY) {
            return line[1];
        }

        VillageColonyMod.LOGGER.info("VC_KEEPER_IDLE colony={} keeper={} reason={} passes={} at={},{} rule=458",
                colonyId.toString().substring(0, 8), keeper.getUuid().toString().substring(0, 8), reason, line[1],
                keeper.getBlockX(), keeper.getBlockZ());
        line[0] = now;
        line[1] = 0;

        return 0;
    }

    static void clearAll() {
        IDLE.clear();
        GAVE_UP.clear();
    }
}
