package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MinePlan;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.type.Side;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.Heightmap;

import java.util.HashSet;
import java.util.Set;

/**
 * A cobertura do nível da escadaria circular — Regra 465, ADR-079: os salões só abrem com pelo menos
 * {@value MinePlan#COVER} blocos de rocha acima da altura livre em toda coluna das passagens e dos salões, pelo mapa de
 * alturas sem folhas. Sem isso o nível fica sem salões ({@link MineShaft.Form#CIRCLE_BARE}) e a escada desce direto.
 *
 * <p>O chunk fora de memória não é carregado (ADR-002): a conta espera a próxima volta do mineiro.
 */
final class MineCover {

    static {
        ServerMemory.register(MineCover.class, MineCover::clearAll);
    }

    /** Os níveis já conferidos, pela entrada: a conta é uma por nível. */
    private static final Set<ColonyPos> CHECKED = new HashSet<>();

    private MineCover() {
    }

    static void clearAll() {
        CHECKED.clear();
    }

    /**
     * A boca nova em {@code mouth} (Regra 468): a descida reta desce até a escadaria ficar coberta
     * ({@link MinePlan#run}). A coluna em chunk fora de memória conta como descoberta e não é carregada (ADR-002).
     */
    static MineShaft opening(ServerWorld world, ColonyPos mouth, Side descent) {
        MinePlan.Surface surface = (x, z) -> world.isChunkLoaded(x >> 4, z >> 4)
                ? world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1 : Integer.MIN_VALUE;
        return MineShaft.opening(mouth, descent, MinePlan.run(mouth, descent, surface));
    }

    /** Confere o nível de agora uma vez; tira os salões do nível descoberto. */
    static void check(ServerWorld world, Mine mine) {
        MineShaft shaft = mine.shaft();
        if (shaft.form() != MineShaft.Form.CIRCLE || CHECKED.contains(shaft.entry())) {
            return;
        }

        MinePlan.Surface surface = (x, z) -> world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        ColonyPos center = shaft.hallFloor();
        int landing = center.y() + 1;
        ColonyPos stair = new ColonyPos(center.x() - shaft.gallery().offsetX() * MinePlan.HALL_DISTANCE, landing,
                center.z() - shaft.gallery().offsetZ() * MinePlan.HALL_DISTANCE);
        for (Side side : Side.values()) {
            for (int[] column : MinePlan.columnsOf(side)) {
                int x = stair.x() + column[0];
                int z = stair.z() + column[1];
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    return;
                }
            }
        }

        CHECKED.add(shaft.entry());
        if (MinePlan.covered(stair, landing, surface)) {
            return;
        }

        mine.bareLevel();
        VillageColonyMod.LOGGER.info("VC_MINE_PLAN mine={} level={} halls=no cover<{}", mine.id().toString().substring(0, 8),
                landing, MinePlan.COVER);
    }
}
