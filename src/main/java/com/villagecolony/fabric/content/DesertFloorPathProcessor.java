package com.villagecolony.fabric.content;

import com.mojang.serialization.MapCodec;
import com.villagecolony.VillageColonyMod;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate.StructureBlockInfo;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ServerWorldAccess;

import java.util.ArrayList;
import java.util.List;

/**
 * Regra 438: a rua e a praça da vila do deserto nascem em caminho de areia ({@link SandPathBlock}). Troca o arenito liso
 * da camada de baixo do molde (y = 0) pelo caminho; a borda do poço, acima do piso, e o piso sobre a água ficam como estão.
 *
 * <p>A troca roda no {@link #reprocess}, depois que a projeção {@code terrain_matching} já pôs cada bloco na altura do
 * relevo: só aí a água embaixo é a do lugar certo. Os pools do deserto que o usam estão em
 * {@code data/minecraft/worldgen/template_pool/village/desert/}.
 */
public final class DesertFloorPathProcessor extends StructureProcessor {

    public static final DesertFloorPathProcessor INSTANCE = new DesertFloorPathProcessor();

    public static final MapCodec<DesertFloorPathProcessor> CODEC = MapCodec.unit(() -> INSTANCE);

    private static StructureProcessorType<DesertFloorPathProcessor> type;

    private DesertFloorPathProcessor() {
    }

    /** Registra o tipo {@code villagecolony:desert_floor_path}, antes de o servidor ler os pools. */
    static void register() {
        type = Registry.register(Registries.STRUCTURE_PROCESSOR, Identifier.of(VillageColonyMod.MOD_ID, "desert_floor_path"),
                () -> CODEC);
    }

    @Override
    public List<StructureBlockInfo> reprocess(ServerWorldAccess world, BlockPos pos, BlockPos pivot,
                                              List<StructureBlockInfo> originals, List<StructureBlockInfo> placed,
                                              StructurePlacementData data) {
        List<StructureBlockInfo> out = new ArrayList<>(placed.size());
        // A água do próprio molde, como a do poço da praça: o piso debaixo dela não é rua.
        java.util.Set<BlockPos> water = new java.util.HashSet<>();

        for (StructureBlockInfo info : placed) {
            if (info.state().getFluidState().isIn(FluidTags.WATER)) {
                water.add(info.pos());
            }
        }

        for (int i = 0; i < placed.size(); i++) {
            StructureBlockInfo original = originals.get(i);
            StructureBlockInfo current = placed.get(i);
            boolean floor = original.pos().getY() == 0 && current.state().isOf(Blocks.SMOOTH_SANDSTONE)
                    && !world.getFluidState(current.pos()).isIn(FluidTags.WATER)
                    && !water.contains(current.pos().up()) && !world.getFluidState(current.pos().up()).isIn(FluidTags.WATER);

            out.add(floor ? new StructureBlockInfo(current.pos(), ModContent.SAND_PATH.getDefaultState(), null) : current);
        }

        return out;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return type;
    }
}
