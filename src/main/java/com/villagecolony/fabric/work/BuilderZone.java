package com.villagecolony.fabric.work;

import com.villagecolony.core.construction.model.ConstructionProject;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

import java.util.Optional;
import java.util.Set;

/** Chegada à área de onde o construtor pode assentar peças (Regra 446, ADR-037 B1). */
final class BuilderZone {

    private BuilderZone() {
    }

    /** Quantos blocos em volta da pegada da planta ainda são zona da obra (ADR-037 B1). */
    private static final int ZONE_MARGIN = 4;

    /**
     * Se o construtor está dentro da zona da obra — ADR-037 B1: dali ele põe
     * qualquer bloco da planta, sem subir nem ir até o lugar de cada um. A
     * zona é a pegada da planta mais {@link #ZONE_MARGIN} em volta, em
     * qualquer altura.
     */
    static boolean isInsideZone(ConstructionProject project, Vec3d worker) {
        int minX = project.origin().x() - ZONE_MARGIN;
        int minZ = project.origin().z() - ZONE_MARGIN;
        int maxX = project.origin().x() + project.blueprint().size().x() - 1 + ZONE_MARGIN;
        int maxZ = project.origin().z() + project.blueprint().size().z() - 1 + ZONE_MARGIN;

        return worker.x >= minX && worker.x < maxX + 1 && worker.z >= minZ && worker.z < maxZ + 1;
    }

    /**
     * O pé da peça ou, sem ele, a borda da zona — Regra 446: longe da obra, sem lugar de pé que a navegação aceite perto
     * da peça, o construtor tenta a zona (ADR-037 B1). A coluna sugerida na falta de piso também
     * respeita as recusas. Sem destino aceito, a peça fica de lado (A-6).
     */
    static Optional<BlockPos> footOrZone(ServerWorld world, ConstructionProject project, BlockPos target,
                                         Entity worker, Set<BlockPos> refused) {
        return BuilderApproach.footOf(world, project, target, worker.getBlockPos(), refused)
                .filter(foot -> !refused.contains(foot))
                .or(() -> towardTheZone(world, project, worker.getPos(), refused));
    }

    /** O lugar de pé na borda da zona mais perto de {@code worker}, fora dos recusados; vazio dentro da zona (Regra 446). */
    private static Optional<BlockPos> towardTheZone(ServerWorld world, ConstructionProject project, Vec3d worker,
                                            Set<BlockPos> refused) {
        if (isInsideZone(project, worker)) {
            return Optional.empty();
        }

        int minX = project.origin().x() - ZONE_MARGIN + 1;
        int minZ = project.origin().z() - ZONE_MARGIN + 1;
        int maxX = project.origin().x() + project.blueprint().size().x() - 1 + ZONE_MARGIN - 1;
        int maxZ = project.origin().z() + project.blueprint().size().z() - 1 + ZONE_MARGIN - 1;
        int x = Math.clamp((long) Math.floor(worker.x), minX, maxX);
        int z = Math.clamp((long) Math.floor(worker.z), minZ, maxZ);

        for (BlockPos column : BlockPos.iterateOutwards(new BlockPos(x, 0, z), ZONE_MARGIN, 0, ZONE_MARGIN)) {
            int candidateX = column.getX();
            int candidateZ = column.getZ();
            if (candidateX < minX || candidateX > maxX || candidateZ < minZ || candidateZ > maxZ
                    || !world.isChunkLoaded(candidateX >> 4, candidateZ >> 4)) {
                continue;
            }

            BlockPos top = column.withY(world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                    candidateX, candidateZ));
            Optional<BlockPos> spot = BuilderApproach.standingSpotNear(world, top).filter(at -> !refused.contains(at));
            if (spot.isPresent()) {
                return spot;
            }
        }

        return Optional.empty();
    }
}
