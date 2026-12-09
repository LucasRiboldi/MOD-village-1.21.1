package com.villagecolony.fabric.mixin;

import com.villagecolony.fabric.integration.VillageLava;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.biome.source.BiomeAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.NoiseChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A caverna da área da vila nasce sem lava — {@link VillageLava} (Regra 424, ADR-075).
 *
 * <p>Injeção no fim do passo das cavernas: a lava do aquífero (abaixo de y=-54 e nos bolsões fundos) e a das cavernas
 * escavadas já estão no chunk, e nada mais escreve nele antes da decoração. Nada é cancelado; a decisão mora no
 * {@code VillageLava} (ADR-004, Regra 3).
 */
@Mixin(NoiseChunkGenerator.class)
public abstract class NoiseChunkGeneratorMixin {

    // Chamado pelo Mixin por injeção de bytecode; os argumentos vêm na assinatura do alvo.
    @SuppressWarnings({"UnusedMethod", "UnusedVariable"})
    @Inject(method = "carve", at = @At("TAIL"))
    private void villagecolony$clearVillageLava(ChunkRegion region, long seed, NoiseConfig noiseConfig,
                                                BiomeAccess biomeAccess, StructureAccessor structures, Chunk chunk,
                                                GenerationStep.Carver step, CallbackInfo info) {
        VillageLava.clearCaves(chunk, structures.getRegistryManager());
    }
}
