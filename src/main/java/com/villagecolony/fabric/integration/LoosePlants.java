package com.villagecolony.fabric.integration;

import net.minecraft.block.AttachedStemBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.LilyPadBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.StemBlock;

/**
 * O que é planta solta para o nivelamento — Regras 601 e 655: flor, baga, cogumelo, capim, arbusto seco e muda. A lavoura e a
 * planta de dentro d'água não são.
 */
public final class LoosePlants {

    private LoosePlants() {
    }

    public static boolean isLoose(BlockState state) {
        return state.getBlock() instanceof PlantBlock && !(state.getBlock() instanceof CropBlock)
                && !(state.getBlock() instanceof StemBlock) && !(state.getBlock() instanceof AttachedStemBlock)
                && !(state.getBlock() instanceof LilyPadBlock) && state.getFluidState().isEmpty();
    }
}
