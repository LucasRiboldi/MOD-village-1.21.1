package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/**
 * O espaço que a muda precisa para a copa não entrar numa construção — Regra 826. Uma distância só para quem planta: o
 * replantio depois do corte, o bosque do lenhador e as mudas de fora da vila.
 */
public final class SaplingRoom {

    /** Até onde vai a copa da acácia e a do carvalho grande, em blocos a partir do tronco. */
    public static final int CLEARANCE = 5;

    /** Até quanto acima ou abaixo da construção a árvore ainda a alcança. */
    private static final int HEIGHT = 16;

    private SaplingRoom() {
    }

    /** Se a base fica a até {@link #CLEARANCE} de casa ou obra da colônia, ou de estrutura da vila gerada; rua não conta. */
    public static boolean isNearStructure(ServerWorld world, BlockPos base) {
        return VillageColonyMod.BUILDINGS.all().stream().anyMatch(building -> isNear(building.min(), building.max(), base))
                || VillageColonyMod.CONSTRUCTIONS.all().stream().filter(project -> project.state().isOpen()).map(Building::of)
                        .anyMatch(site -> isNear(site.min(), site.max(), base))
                || isNearVillage(world, base);
    }

    private static boolean isNearVillage(ServerWorld world, BlockPos base) {
        for (BlockPos at : new BlockPos[] {base, base.offset(Direction.WEST, CLEARANCE), base.offset(Direction.EAST, CLEARANCE),
                base.offset(Direction.NORTH, CLEARANCE), base.offset(Direction.SOUTH, CLEARANCE)}) {
            for (BlockBox box : GeneratedVillages.structuresAt(world, at.getX(), at.getZ())) {
                if (isNear(new ColonyPos(box.getMinX(), box.getMinY(), box.getMinZ()),
                        new ColonyPos(box.getMaxX(), box.getMaxY(), box.getMaxZ()), base)) {
                    return true;
                }
            }
        }

        return false;
    }

    /** Se a base fica a até {@link #CLEARANCE} desta caixa. */
    public static boolean isNear(ColonyPos min, ColonyPos max, BlockPos base) {
        return base.getX() >= min.x() - CLEARANCE && base.getX() <= max.x() + CLEARANCE
                && base.getZ() >= min.z() - CLEARANCE && base.getZ() <= max.z() + CLEARANCE
                && base.getY() >= min.y() - HEIGHT && base.getY() <= max.y() + HEIGHT;
    }
}
