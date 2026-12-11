package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.entity.passive.VillagerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O diário do Zelador no log — Regra 458 (G3 B do jogo da 0.4.209: 67% do tempo andando, 3% trabalhando): cada coluna
 * escolhida, com a distância até ela, e cada ócio, com o motivo, no máximo uma linha de ócio por minuto por Zelador.
 */
final class KeeperLog {

    /** Tiques entre duas linhas de ócio do mesmo Zelador. */
    static final long IDLE_EVERY = 1_200;

    /** Zelador → tique da última linha de ócio. */
    private static final Map<UUID, Long> LAST_IDLE = new HashMap<>();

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

    /** O Zelador livre não teve o que fazer no chão agora. */
    static void idle(UUID colonyId, VillagerEntity keeper, String reason, long now) {
        Long last = LAST_IDLE.get(keeper.getUuid());

        if (last != null && now - last < IDLE_EVERY) {
            return;
        }
        LAST_IDLE.put(keeper.getUuid(), now);
        VillageColonyMod.LOGGER.info("VC_KEEPER_IDLE colony={} keeper={} reason={} at={},{} rule=458",
                colonyId.toString().substring(0, 8), keeper.getUuid().toString().substring(0, 8), reason,
                keeper.getBlockX(), keeper.getBlockZ());
    }

    static void clearAll() {
        LAST_IDLE.clear();
    }
}
