package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import net.minecraft.util.math.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * O alvo que a conferência recusou fica de lado — Regra 315, guarda contra laço.
 *
 * <p>Quando o fazendeiro larga um alvo porque deixou de valer ou de ser alcançável, aquele bloco fica de lado
 * por {@value #TICKS} tiques: a busca da roça e da vila não o devolve logo em seguida. Sem isso, uma discordância entre quem
 * escolhe o alvo e quem o confere prende o fazendeiro em silêncio, pegando e largando o mesmo bloco a cada tique. A
 * terceira recusa seguida do mesmo bloco sai no log. O alvo aonde os fazendeiros andaram {@value #WALKS} vezes sem chegar sai da lista
 * de todos por um dia ou mais (Regra 744).
 */
final class FarmerSetAside {

    static {
        ServerMemory.register(FarmerSetAside.class, FarmerSetAside::clearAll);
    }

    /** Quanto tempo o alvo recusado fica de lado: 30 segundos. */
    static final long TICKS = 600;

    /** Recusas seguidas do mesmo bloco antes da linha no log. */
    static final int LOG_AFTER = 3;

    /** Quantas caminhadas sem chegar, de qualquer fazendeiro, tiram o alvo da lista de todos (Regra 744). */
    static final int WALKS = 3;

    /** Um dia de jogo, em tiques. */
    static final long DAY = 24_000;

    private record Refused(BlockPos at, long until, int times) {
    }

    private static final Map<UUID, Refused> REFUSED = new HashMap<>();

    /** Os alvos aonde ninguém chegou, para todos os fazendeiros. */
    private static final Map<BlockPos, Refused> OUT_OF_REACH = new HashMap<>();

    private FarmerSetAside() {
    }

    /** Põe de lado o alvo que a conferência recusou agora. */
    static void refuse(UUID farmer, BlockPos at, long now) {
        Refused last = REFUSED.get(farmer);
        int times = last != null && last.at().equals(at) ? last.times() + 1 : 1;

        REFUSED.put(farmer, new Refused(at.toImmutable(), now + TICKS, times));

        if (times == LOG_AFTER) {
            VillageColonyMod.LOGGER.warn("Farmer {} refused the same target at {} {} times in a row — it sets it aside for {}"
                    + " ticks (Regra 315)", farmer.toString().substring(0, 8), at.toShortString(), times, TICKS);
        }
    }

    /** Se este bloco está de lado para este fazendeiro, por recusa dele ou porque ninguém chega lá. */
    static boolean isSetAside(UUID farmer, BlockPos at, long now) {
        Refused last = REFUSED.get(farmer);
        Refused everyone = OUT_OF_REACH.get(at);

        return (last != null && now < last.until() && last.at().equals(at)) || (everyone != null && now < everyone.until());
    }

    /**
     * O fazendeiro andou até o alvo e não chegou: na {@value #WALKS}ª vez, de quem quer que seja, ele sai da lista de todos por um
     * dia, e por mais um a cada falha seguinte (Regra 744).
     */
    static void outOfReach(UUID farmer, BlockPos at, long now) {
        refuse(farmer, at, now);

        int walks = OUT_OF_REACH.containsKey(at) ? OUT_OF_REACH.get(at).times() + 1 : 1;
        long days = Math.max(0, walks - WALKS + 1);

        OUT_OF_REACH.put(at.toImmutable(), new Refused(at.toImmutable(), now + days * DAY, walks));

        if (days > 0) {
            VillageColonyMod.LOGGER.info("VC_FARM_OUT_OF_REACH version=1 at={} walks={} days={} rule=744",
                    at.toShortString().replace(" ", ""), walks, days);
        }
    }

    /** Alguém alcançou o alvo: as falhas de antes não contam mais. */
    static void reached(BlockPos at) {
        OUT_OF_REACH.remove(at);
    }

    static boolean hasRefusal(UUID farmer, long now) {
        Refused last = REFUSED.get(farmer);
        return last != null && now < last.until();
    }

    static void clearAll() {
        REFUSED.clear();
        OUT_OF_REACH.clear();
    }
}
