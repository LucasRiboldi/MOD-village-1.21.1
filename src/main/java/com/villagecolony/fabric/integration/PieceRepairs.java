package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.BlueprintBlock;
import com.villagecolony.core.construction.model.TemplateRepairs;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.world.PieceTemplates;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.state.property.Properties;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * As mudanças de {@link TemplateRepairs} nas peças da vila gerada (Regras 540 e 541): calculadas uma vez por vila e
 * aplicadas a cada chunk no fim da decoração, quando as peças dele já estão postas.
 */
public final class PieceRepairs {

    static {
        ServerMemory.register(PieceRepairs.class, PieceRepairs::clearAll);
    }

    private static final Map<String, PieceRepairs> BY_VILLAGE = new LinkedHashMap<>(VillageGround.CACHED, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, PieceRepairs> eldest) {
            return size() > VillageGround.CACHED;
        }
    };

    /** Por chunk, o bloco novo de cada posição; água no mapa quer dizer "tire só a água deste bloco". */
    private final Map<Long, Map<BlockPos, BlockState>> byChunk;

    private PieceRepairs(Map<Long, Map<BlockPos, BlockState>> byChunk) {
        this.byChunk = byChunk;
    }

    /** Fim da decoração: conserta as peças das vilas postas neste chunk, já assentadas pelo {@link VillageGround}. */
    public static void repair(StructureWorldAccess world, Chunk chunk, StructureAccessor structures) {
        var registry = world.getRegistryManager().get(RegistryKeys.STRUCTURE);

        for (StructureStart start : structures.getStructureStarts(chunk.getPos(),
                structure -> registry.getEntry(structure).isIn(StructureTags.VILLAGE))) {
            if (!start.hasChildren()) {
                continue;
            }

            synchronized (BY_VILLAGE) {
                BY_VILLAGE.computeIfAbsent(world.getSeed() + "/" + start.getPos(), key -> of(start,
                        world.toServerWorld().getStructureTemplateManager(), world.getRegistryManager())).apply(chunk);
            }

            VillageWater.sealAtBirth(world, chunk, start); // Regra 722
        }
    }

    static void clearAll() {
        synchronized (BY_VILLAGE) {
            BY_VILLAGE.clear();
        }
    }

    static PieceRepairs of(StructureStart start, StructureTemplateManager templates, DynamicRegistryManager registries) {
        Map<Long, Map<BlockPos, BlockState>> byChunk = new HashMap<>();

        for (StructurePiece piece : start.getChildren()) {
            if (piece instanceof PoolStructurePiece pool) {
                PieceTemplates.locationOf(pool.getPoolElement(), registries).ifPresent(id -> templates.getTemplate(id)
                        .ifPresent(template -> add(pool, MinecraftTypeAdapter.toResourceId(id), template, byChunk)));
            }
        }

        return new PieceRepairs(byChunk);
    }

    private static void add(PoolStructurePiece piece, ResourceId id, StructureTemplate template,
                            Map<Long, Map<BlockPos, BlockState>> byChunk) {
        List<BlueprintBlock> blocks = StructureBlueprintReader.blocksOf(template);
        StructurePlacementData placement = new StructurePlacementData().setRotation(piece.getRotation());
        // O bloco encharcado (escada, cerca, alçapão) da estrutura que seca perde a água e fica onde está.
        if (TemplateRepairs.dries(id, blocks)) {
            blocks.forEach(block -> put(piece, placement, block.offset(), Blocks.WATER.getDefaultState(), byChunk));
        }

        TemplateRepairs.of(id, blocks, piece.getGroundLevelDelta() - 1).forEach((offset, block) -> put(piece, placement,
                offset, block.flatMap(MinecraftTypeAdapter::toBlock).orElse(Blocks.AIR).getDefaultState(), byChunk));
    }

    private static void put(PoolStructurePiece piece, StructurePlacementData placement, ColonyPos offset, BlockState state,
                            Map<Long, Map<BlockPos, BlockState>> byChunk) {
        BlockPos at = StructureTemplate.transform(placement, MinecraftTypeAdapter.toBlockPos(offset)).add(piece.getPos());
        byChunk.computeIfAbsent(ChunkPos.toLong(at), chunk -> new HashMap<>()).put(at, state);
    }

    /** Aplica ao chunk: só onde a peça pôs água, ar, planta ou pepino-do-mar; o resto do mundo fica como está. */
    void apply(Chunk chunk) {
        byChunk.getOrDefault(chunk.getPos().toLong(), Map.of()).forEach((at, wanted) -> {
            BlockState now = chunk.getBlockState(at);

            if (wanted.isOf(Blocks.WATER)) {
                if (now.contains(Properties.WATERLOGGED) && now.get(Properties.WATERLOGGED)) {
                    chunk.setBlockState(at, now.with(Properties.WATERLOGGED, false), false);
                }
            } else if (now.isOf(Blocks.WATER) || now.isAir() || now.isReplaceable() || now.isIn(BlockTags.FLOWERS)
                    || now.isOf(Blocks.SEA_PICKLE)) {
                chunk.setBlockState(at, wanted, false);
            }
        });
    }
}
