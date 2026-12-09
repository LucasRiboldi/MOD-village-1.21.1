package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Map;
import java.util.function.IntFunction;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.gen.feature.LakeFeature;
import net.minecraft.world.gen.structure.Structure;

/**
 * Lava não nasce na área da vila, em nenhuma altura (Regra 424, ADR-075).
 *
 * <p>A área é a da geração: o chunk que tem referência a uma estrutura da tag {@code #minecraft:village}, ou seja, as
 * peças da vila mais {@link VillageGround#REACH} em volta ({@link VillageGround#referenceBox}). Vale a coluna inteira.
 * No fim do passo das cavernas, a lava do aquífero e das cavernas vira ar; o lago de lava da área não nasce; no fim do
 * passo de decoração, a lava que ainda cair na área (nascente, lago de fora, estrutura) vira pedra. Só chunks novos.
 */
public final class VillageLava {

    /** Abaixo disto a pedra da troca é ardósia, como a rocha em volta. */
    static final int DEEPSLATE_BELOW = 0;

    private VillageLava() {
    }

    /** O chunk é da área de uma vila: tem referência a uma estrutura da tag de vila. */
    public static boolean inArea(Chunk chunk, DynamicRegistryManager registries) {
        Map<Structure, LongSet> references = chunk.getStructureReferences();

        if (references.isEmpty()) {
            return false;
        }

        Registry<Structure> registry = registries.get(RegistryKeys.STRUCTURE);

        for (Map.Entry<Structure, LongSet> reference : references.entrySet()) {
            if (!reference.getValue().isEmpty() && registry.getEntry(reference.getKey()).isIn(StructureTags.VILLAGE)) {
                return true;
            }
        }

        return false;
    }

    /** Fim do passo das cavernas: a lava do aquífero e das cavernas da área vira ar; a caverna fica. */
    public static void clearCaves(Chunk chunk, DynamicRegistryManager registries) {
        if (inArea(chunk, registries)) {
            report(chunk, "carvers", replaceLava(chunk, y -> Blocks.AIR.getDefaultState()));
        }
    }

    /** Fim do passo de decoração: a lava que caiu nos 3×3 chunks escritos e que são da área vira pedra. */
    public static void sealFeatures(StructureWorldAccess world, Chunk center) {
        ChunkPos pos = center.getPos();
        DynamicRegistryManager registries = world.getRegistryManager();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Chunk chunk = world.getChunk(pos.x + dx, pos.z + dz);

                if (inArea(chunk, registries)) {
                    report(chunk, "features", replaceLava(chunk, VillageLava::rock));
                }
            }
        }
    }

    /** O lago de lava não nasce na área: sem ele, não fica a cova que a troca por pedra deixaria. */
    public static boolean skipsLake(StructureWorldAccess world, BlockPos origin, LakeFeature.Config config) {
        // Sorte de fora: a do Minecraft continua a mesma para os lagos que nascem.
        return config.fluid().get(Random.create(0L), origin).isOf(Blocks.LAVA)
                && inArea(world.getChunk(origin), world.getRegistryManager());
    }

    /** Troca toda lava do chunk pelo bloco que {@code replacement} dá para a altura; devolve quantos trocou. */
    static int replaceLava(Chunk chunk, IntFunction<BlockState> replacement) {
        ChunkSection[] sections = chunk.getSectionArray();
        ChunkPos pos = chunk.getPos();
        BlockPos.Mutable at = new BlockPos.Mutable();
        int replaced = 0;

        for (int index = 0; index < sections.length; index++) {
            ChunkSection section = sections[index];

            if (section.isEmpty() || !section.hasAny(state -> state.isOf(Blocks.LAVA))) {
                continue;
            }

            int bottom = ChunkSectionPos.getBlockCoord(chunk.sectionIndexToCoord(index));

            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (section.getBlockState(x, y, z).isOf(Blocks.LAVA)) {
                            at.set(pos.getStartX() + x, bottom + y, pos.getStartZ() + z);
                            chunk.setBlockState(at, replacement.apply(bottom + y), false);
                            replaced++;
                        }
                    }
                }
            }
        }

        return replaced;
    }

    static BlockState rock(int y) {
        return y < DEEPSLATE_BELOW ? Blocks.DEEPSLATE.getDefaultState() : Blocks.STONE.getDefaultState();
    }

    private static void report(Chunk chunk, String step, int replaced) {
        if (replaced > 0) {
            VillageColonyMod.LOGGER.info("VC_LAVA chunk={},{} step={} removed={} rule=424",
                    chunk.getPos().x, chunk.getPos().z, step, replaced);
        }
    }
}
