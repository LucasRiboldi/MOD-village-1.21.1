package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.ChunkPos;

/**
 * Se uma caixa encosta em obra ou casa da colônia, ou em peça da vila gerada, sem perguntar bloco a bloco (Regra 719).
 */
final class StructureBoxes {

    private StructureBoxes() {
    }

    static boolean overlaps(ServerWorld world, BlockBox box) {
        return VillageColonyMod.BUILDINGS.all().stream().anyMatch(building -> meets(building, box))
                || VillageColonyMod.CONSTRUCTIONS.all().stream().filter(project -> project.state().isOpen())
                        .map(Building::of).anyMatch(open -> meets(open, box))
                || touchesVillage(world, box);
    }

    private static boolean meets(Building building, BlockBox box) {
        return BlockBox.create(MinecraftTypeAdapter.toBlockPos(building.min()), MinecraftTypeAdapter.toBlockPos(building.max()))
                .intersects(box);
    }

    private static boolean touchesVillage(ServerWorld world, BlockBox box) {
        var structures = world.getRegistryManager().get(RegistryKeys.STRUCTURE);

        for (int x = box.getMinX() >> 4; x <= box.getMaxX() >> 4; x++) {
            for (int z = box.getMinZ() >> 4; z <= box.getMaxZ() >> 4; z++) {
                if (!world.isChunkLoaded(x, z)) {
                    continue;
                }

                for (StructureStart village : world.getStructureAccessor().getStructureStarts(new ChunkPos(x, z),
                        structure -> structures.getEntry(structure).isIn(StructureTags.VILLAGE))) {
                    if (village.getChildren().stream().anyMatch(piece -> piece.getBoundingBox().intersects(box))) {
                        return true;
                    }
                }
            }
        }

        return false;
    }
}
