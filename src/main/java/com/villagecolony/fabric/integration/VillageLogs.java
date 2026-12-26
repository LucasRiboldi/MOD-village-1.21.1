package com.villagecolony.fabric.integration;

import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.world.PieceTemplates;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.pool.FeaturePoolElement;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.math.BlockPos;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A tora que é da vila e a que é de árvore — Regra 502. A caixa de uma rua ou da praça cobre também as árvores que o
 * mundo plantou nela. Só é da vila a tora que está no molde da peça, naquela posição; peça de rua e peça de enfeite
 * (a árvore da própria vila) não têm tora de construção. Peça que não vem de molde continua protegida inteira.
 */
final class VillageLogs {

    static {
        ServerMemory.register(VillageLogs.class, VillageLogs::clearAll);
    }

    /** As toras do molde de cada peça, em posições do mundo. A peça sai da memória com o chunk dela. */
    private static final Map<StructurePiece, Set<BlockPos>> LOGS = new WeakHashMap<>();

    private VillageLogs() {
    }

    /** Se nenhuma peça desta vila que contém {@code pos} põe tora ali. */
    static boolean isTree(ServerWorld world, BlockPos pos, StructureStart village) {
        for (StructurePiece piece : village.getChildren()) {
            if (piece.getBoundingBox().contains(pos)
                    && (!(piece instanceof PoolStructurePiece pool) || logsOf(world, pool).contains(pos))) {
                return false;
            }
        }

        return true;
    }

    private static synchronized void clearAll() {
        LOGS.clear();
    }

    private static synchronized Set<BlockPos> logsOf(ServerWorld world, PoolStructurePiece piece) {
        return LOGS.computeIfAbsent(piece, ignored -> read(world, piece));
    }

    private static Set<BlockPos> read(ServerWorld world, PoolStructurePiece piece) {
        Set<BlockPos> logs = new HashSet<>();

        if (piece.getPoolElement() instanceof FeaturePoolElement
                || piece.getPoolElement().getProjection() != StructurePool.Projection.RIGID) {
            return logs;
        }

        Optional<StructureTemplate> template = PieceTemplates.templateOf(piece.getPoolElement(),
                world.getServer().getStructureTemplateManager(), world.getRegistryManager());

        if (template.isEmpty()) {
            BlockPos.stream(piece.getBoundingBox()).map(BlockPos::toImmutable).forEach(logs::add);
            return logs;
        }

        StructurePlacementData placement = new StructurePlacementData().setRotation(piece.getRotation());

        for (Block block : Registries.BLOCK) {
            if (block.getDefaultState().isIn(BlockTags.LOGS)) {
                template.get().getInfosForBlock(piece.getPos(), placement, block).forEach(info -> logs.add(info.pos()));
            }
        }

        // O encaixe do molde vira outro bloco na geração, e esse bloco pode ser tora.
        for (StructureTemplate.StructureBlockInfo info
                : template.get().getInfosForBlock(piece.getPos(), placement, Blocks.JIGSAW)) {
            String become = info.nbt() == null ? "" : info.nbt().getString("final_state");

            if (become.contains("_log") || become.contains("_wood")) {
                logs.add(info.pos());
            }
        }

        return logs;
    }
}
