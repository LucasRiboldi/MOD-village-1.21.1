package com.villagecolony.fabric.work;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;

/**
 * O bloco em que o bicho ou o pastor pisa dentro do curral — Regra 621. A terra arada e o caminho são um dezesseis avos
 * mais baixos que o bloco inteiro, e {@code getBlockPos} de quem está neles dá o próprio chão.
 */
final class PenFeet {

    private static final double LOW_GROUND = 0.1;

    private PenFeet() {
    }

    static BlockPos of(Entity entity) {
        return BlockPos.ofFloored(entity.getX(), entity.getY() + LOW_GROUND, entity.getZ());
    }
}
