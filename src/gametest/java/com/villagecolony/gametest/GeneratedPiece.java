package com.villagecolony.gametest;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePiecesList;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureKeys;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Uma peça de vila gerada registrada no mundo de teste, como o jogo a registra, até {@link #close}. */
public final class GeneratedPiece implements AutoCloseable {

    private final Chunk home;
    private final Map<Structure, StructureStart> starts;
    private final Map<Chunk, Map<Structure, LongSet>> references = new HashMap<>();

    /**
     * @param template o molde, como {@code village/savanna/houses/savanna_small_house_7}
     * @param box a caixa da peça; o canto de menor coordenada é onde o molde começa
     */
    public GeneratedPiece(ServerWorld world, String template, BlockBox box) {
        this(world, Map.of(template, box));
    }

    /** Várias peças da mesma vila, que podem se sobrepor: a caixa da rua passa por cima da casa. */
    public GeneratedPiece(ServerWorld world, Map<String, BlockBox> pieces) {
        var village = world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(StructureKeys.VILLAGE_SAVANNA);
        List<StructurePiece> children = new ArrayList<>();

        pieces.forEach((template, part) -> children.add(new PoolStructurePiece(world.getStructureTemplateManager(),
                StructurePoolElement.ofSingle("minecraft:" + template).apply(StructurePool.Projection.RIGID),
                new BlockPos(part.getMinX(), part.getMinY(), part.getMinZ()), 1, BlockRotation.NONE, part,
                StructureLiquidSettings.APPLY_WATERLOGGING)));

        BlockBox box = BlockBox.encompass(pieces.values()).orElseThrow();

        home = world.getChunk(new BlockPos(box.getMinX(), box.getMinY(), box.getMinZ()));
        starts = new HashMap<>(home.getStructureStarts());
        home.setStructureStart(village, new StructureStart(village, home.getPos(), 0, new StructurePiecesList(children)));

        for (int x = (box.getMinX() >> 4) - 1; x <= (box.getMaxX() >> 4) + 1; x++) {
            for (int z = (box.getMinZ() >> 4) - 1; z <= (box.getMaxZ() >> 4) + 1; z++) {
                Chunk chunk = world.getChunk(x, z);
                Map<Structure, LongSet> before = new HashMap<>(chunk.getStructureReferences());

                before.computeIfPresent(village, (key, kept) -> new LongOpenHashSet(kept));
                references.put(chunk, before);
                chunk.addStructureReference(village, home.getPos().toLong());
            }
        }
    }

    @Override
    public void close() {
        home.setStructureStarts(starts);
        references.forEach(Chunk::setStructureReferences);
    }
}
