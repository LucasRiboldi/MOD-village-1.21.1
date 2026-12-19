package com.villagecolony.fabric.content;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineVolume;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.util.math.BlockPos;

/**
 * As minas da colônia vistas como volume — Regra 467, ADR-079 item 9: onde o anel de luz da tocha da colônia não põe
 * bloco de luz ({@link MineVolume#of}).
 */
public final class MineVolumes {

    private MineVolumes() {
    }

    /** Se {@code at} fica no volume planejado de alguma mina, com a casca de 1 bloco, ou em trecho que ela absorveu (Regra 558). */
    public static boolean inAnyMine(BlockPos at) {
        ColonyPos cell = MinecraftTypeAdapter.toColonyPos(at);

        for (Mine mine : VillageColonyMod.MINES.all()) {
            if (MineVolume.of(mine).contains(cell) || mine.graph().annexed(cell.x(), cell.y(), cell.z(), 1)) {
                return true;
            }
        }

        return false;
    }
}
