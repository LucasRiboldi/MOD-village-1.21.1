package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.ConstructionProject;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Optional;
import java.util.UUID;

/**
 * Construção nova nasce a no mínimo {@link #GAP} blocos de qualquer outra construção — Regra 124
 * (decisão D1 do autor, 2026-10-27) —, inclusive das casas que o jogo gerou (Regra 704). O caminho pode encostar no lote:
 * só construção e boca de mina contam.
 */
public final class LotSpacing {

    /** Blocos livres entre a pegada do lote e a caixa de outra construção. */
    public static final int GAP = 3;

    /** Blocos em volta da boca da mina em que nenhum lote nasce: o arco, o pátio e a escada (Regra 562). */
    static final int MINE = WorldPathTerrain.MINE_CLEARANCE;

    private LotSpacing() {
    }

    /** Se a pegada que começa em {@code (originX, originZ)} fica a menos de {@link #GAP} de alguma construção ou na folga de uma mina. */
    public static boolean tooClose(UUID colonyId, int originX, int originZ, ColonyPos size) {
        int minX = originX - GAP;
        int minZ = originZ - GAP;
        int maxX = originX + size.x() - 1 + GAP;
        int maxZ = originZ + size.z() - 1 + GAP;

        for (BlockPos mouth : MineMouths.standing()) {
            if (overlaps(originX, originZ, originX + size.x() - 1, originZ + size.z() - 1,
                    MinecraftTypeAdapter.toColonyPos(mouth.add(-MINE, 0, -MINE)),
                    MinecraftTypeAdapter.toColonyPos(mouth.add(MINE, 0, MINE)))) {
                return true;
            }
        }

        for (Building building : VillageColonyMod.BUILDINGS.all()) {
            if (overlaps(minX, minZ, maxX, maxZ, building.min(), building.max())) {
                return true;
            }
        }

        Optional<ConstructionProject> open = VillageColonyMod.CONSTRUCTIONS.openOf(colonyId);

        return open.filter(project -> {
            ColonyPos origin = project.origin();
            ColonyPos box = project.blueprint().size();
            ColonyPos end = new ColonyPos(origin.x() + box.x() - 1, origin.y(), origin.z() + box.z() - 1);

            return !(origin.x() == originX && origin.z() == originZ) && overlaps(minX, minZ, maxX, maxZ, origin, end);
        }).isPresent();
    }

    /** Se a pegada fica a menos de {@link #GAP} de uma casa da vila gerada (Regra 704); rua, roça e enfeite não contam. */
    static boolean tooCloseToOriginal(ServerWorld world, int originX, int originZ, ColonyPos size) {
        int minX = originX - GAP;
        int minZ = originZ - GAP;
        int maxX = originX + size.x() - 1 + GAP;
        int maxZ = originZ + size.z() - 1 + GAP;

        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                if (GeneratedVillages.structuresAt(world, chunkX << 4, chunkZ << 4).stream()
                        .anyMatch(house -> house.intersectsXZ(minX, minZ, maxX, maxZ))) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean overlaps(int minX, int minZ, int maxX, int maxZ, ColonyPos min, ColonyPos max) {
        return minX <= max.x() && maxX >= min.x() && minZ <= max.z() && maxZ >= min.z();
    }
}
