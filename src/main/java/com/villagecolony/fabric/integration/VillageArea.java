package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.coordination.VillageGrowth;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.world.GeneratedVillages;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A área da vila contém no mínimo toda estrutura que nasceu nela, vanilla e do mod — Regra 413 (ADR-069). Aqui ficam a
 * área de superfície da mina (o arco e o pátio), que faz a caixa crescer, e a conferência {@code VC_AREA} do fim da
 * fundação. A conferência olha só as colunas: a altura da caixa é a janela das camas ({@link VillageBounds#holdsBedAt}).
 */
public final class VillageArea {

    private VillageArea() {
    }

    /** O arco e o quadrado do pátio de raio {@link MineYard#RADIUS} em volta do meio do vão (Regra 293). */
    public static VillageBounds mineArea(BlockPos mouth, Direction descent) {
        BlockPos yard = MineYard.centerOf(mouth, descent);
        int discY = mouth.getY() - 1;
        VillageBounds area = new VillageBounds(yard.getX() - MineYard.RADIUS, discY, yard.getZ() - MineYard.RADIUS,
                yard.getX() + MineYard.RADIUS, discY, yard.getZ() + MineYard.RADIUS);

        for (BlockPos piece : MineGate.positions(mouth, descent)) {
            area = area.union(VillageBounds.block(MinecraftTypeAdapter.toColonyPos(piece)));
        }

        return area;
    }

    /** A caixa cresce até conter o arco e o pátio da mina (Regra 413); idempotente. */
    public static void growByMine(UUID colonyId, BlockPos mouth, Direction descent) {
        VillageColonyMod.reportGrowth(colonyId, VillageGrowth.byStructure(VillageColonyMod.COLONIES, colonyId,
                mineArea(mouth, descent)), "the mine arch and its yard");
    }

    /**
     * O que nasceu na vila e está fora da caixa dela, uma linha por estrutura: o sino, cada construção, o arco e o
     * pátio da mina, e as peças da vila gerada que alcança o sino. Vazio quando tudo cabe ou a vila não foi medida.
     */
    public static List<String> outside(ServerWorld world, Colony colony) {
        Optional<VillageBounds> measured = colony.bounds();

        if (measured.isEmpty()) {
            return List.of();
        }

        VillageBounds box = measured.get();
        List<String> outside = new ArrayList<>();
        ColonyPos center = colony.center();

        if (colony.isBellCenter() && !box.containsColumn(center.x(), center.z())) {
            outside.add("bell " + center.x() + "," + center.z());
        }

        for (Building building : VillageColonyMod.BUILDINGS.ofColony(colony.id())) {
            check(box, "building " + building.blueprint().path(), building.min(), building.max(), outside);
        }

        Optional<Mine> mine = VillageColonyMod.MINES.of(colony.id());

        if (mine.isPresent()) {
            VillageBounds area = mineArea(MinecraftTypeAdapter.toBlockPos(mine.get().shaft().entry()),
                    MinecraftTypeAdapter.toDirection(mine.get().shaft().descent()));
            check(box, "mine arch and yard", area, outside);
        }

        GeneratedVillages.boundsAt(world, center.x(), center.z())
                .ifPresent(village -> check(box, "generated village", village, outside));
        return outside;
    }

    /** Escreve a conferência da Regra 413: {@code VC_AREA}, com o que ficou fora. */
    public static void audit(ServerWorld world, Colony colony) {
        List<String> outside = outside(world, colony);
        String box = colony.bounds().map(VillageBounds::toString).orElse("none");
        String id = colony.id().toString().substring(0, 8);

        if (outside.isEmpty()) {
            VillageColonyMod.LOGGER.info("VC_AREA colony={} box={} outside=0 rule=413", id, box);
        } else {
            VillageColonyMod.LOGGER.warn("VC_AREA colony={} box={} outside={} items={} rule=413", id, box,
                    outside.size(), outside);
        }
    }

    private static void check(VillageBounds box, String what, VillageBounds area, List<String> outside) {
        check(box, what, area.minX(), area.minZ(), area.maxX(), area.maxZ(), outside);
    }

    private static void check(VillageBounds box, String what, ColonyPos min, ColonyPos max, List<String> outside) {
        check(box, what, min.x(), min.z(), max.x(), max.z(), outside);
    }

    private static void check(VillageBounds box, String what, int minX, int minZ, int maxX, int maxZ,
                              List<String> outside) {
        if (!box.containsColumn(minX, minZ) || !box.containsColumn(maxX, maxZ)) {
            outside.add(what + " " + minX + "," + minZ + ".." + maxX + "," + maxZ);
        }
    }
}
