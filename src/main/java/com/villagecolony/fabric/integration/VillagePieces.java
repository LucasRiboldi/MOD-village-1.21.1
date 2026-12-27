package com.villagecolony.fabric.integration;

import com.villagecolony.core.construction.model.VillageAprons;
import com.villagecolony.core.construction.model.VillageBlend;
import com.villagecolony.core.construction.model.VillageCore;
import com.villagecolony.core.construction.model.VillageSurface;
import com.villagecolony.core.construction.model.VillageTerraces;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.math.BlockBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * As peças rígidas da vila (casas, postes, enfeites) assentadas no solo suavizado — Regra 296.
 *
 * <p>Antes de a vila ser posta, cada peça rígida desce ou sobe até o piso que {@link VillageBlend#settle} dá a ela, e o
 * piso entra na conta do terreno como coluna fixa. O deslocamento vai para a própria peça ({@code translate}), que o
 * jogo grava no chunk: depois de reiniciar, a conta refeita sobre o mesmo ruído dá deslocamento zero.
 */
final class VillagePieces {

    /** A folga da casa no miolo: o patamar dela e mais dois blocos, onde o degrau de 1 começa (Regra 730). */
    static final int HOUSE_PAD = VillageAprons.WIDTH + 2;

    private VillagePieces() {
    }

    /**
     * Uma peça rígida da vila: a peça do jogo, a pegada na grade, o piso e quanto a rua dela fica acima do piso (Regra 731).
     */
    private record Rigid(PoolStructurePiece piece, VillageBlend.Area footprint, int floor, int rise, boolean house) {

        /** A altura do chão que a peça pede em volta. */
        int street() {
            return floor + rise;
        }
    }

    /**
     * Assenta as peças rígidas, marca o piso delas como fixo em {@code natural} e {@code kinds}, e devolve o trecho do
     * {@code VC_GROUND} com as caixas fixas e quanto as peças andaram.
     */
    static String settle(StructureStart start, int[][] natural, VillageSurface.Kind[][] kinds, VillageBlend.Area core,
                         VillageBlend.Area reach, int minX, int minZ) {
        return settle(start, natural, kinds, VillageCore.of(core, natural.length, natural[0].length), reach, minX, minZ,
                null, null, new java.util.HashMap<>(), new java.util.HashMap<>(), VillageTerraces.NONE);
    }

    /**
     * As caixas das peças nas coordenadas da grade, com folga para o miolo seco (Regra 347) ou sem folga
     * para calcular o contorno na água (ADR-063, decisão 4).
     */
    static List<VillageBlend.Area> footprints(StructureStart start, int minX, int minZ, int pad) {
        List<VillageBlend.Area> parts = new ArrayList<>();

        for (StructurePiece piece : start.getChildren()) {
            BlockBox box = piece.getBoundingBox();
            parts.add(new VillageBlend.Area(box.getMinX() - minX - pad, box.getMinZ() - minZ - pad,
                    box.getMaxX() - minX + pad, box.getMaxZ() - minZ + pad));
        }

        return parts;
    }

    /** O miolo da vila: cada peça com a folga dela (Regras 347 e 730), e o vão entre as casas (Regra 766). */
    static VillageCore coreOf(StructureStart start, int[][] natural, VillageSurface.Kind[][] kinds, int minX, int minZ,
                              net.minecraft.structure.StructureTemplateManager templates,
                              net.minecraft.registry.DynamicRegistryManager registries) {
        List<VillageBlend.Area> parts = footprints(start, minX, minZ, VillageGround.CORE_PAD);
        parts.addAll(houses(start, minX, minZ, HOUSE_PAD, templates, registries));

        parts.addAll(VillageAprons.gaps(natural, kinds, houses(start, minX, minZ, 0, templates, registries)));

        return VillageCore.of(parts, natural.length, natural[0].length);
    }

    /** As caixas das casas (peça rígida com porta) nas coordenadas da grade, com a folga {@code pad}. */
    static List<VillageBlend.Area> houses(StructureStart start, int minX, int minZ, int pad,
                                          net.minecraft.structure.StructureTemplateManager templates,
                                          net.minecraft.registry.DynamicRegistryManager registries) {
        List<VillageBlend.Area> houses = new ArrayList<>();

        for (StructurePiece piece : start.getChildren()) {
            if (piece instanceof PoolStructurePiece pool
                    && pool.getPoolElement().getProjection() == StructurePool.Projection.RIGID
                    && !DoorFronts.of(pool, templates, registries).isEmpty()) {
                BlockBox box = piece.getBoundingBox();
                houses.add(new VillageBlend.Area(box.getMinX() - minX - pad, box.getMinZ() - minZ - pad,
                        box.getMaxX() - minX + pad, box.getMaxZ() - minZ + pad));
            }
        }

        return houses;
    }

    /**
     * O mesmo, e a frente de cada porta das peças, fora delas, fica fixa no piso da porta e entra em {@code doorFronts}
     * (Regra 303); sem moldes ({@code templates} nulo), nenhuma porta é lida. Na vila em morro, a peça assenta num dos patamares de
     * {@code terraces} (Regra 747).
     */
    static String settle(StructureStart start, int[][] natural, VillageSurface.Kind[][] kinds, VillageCore core,
                         VillageBlend.Area reach, int minX, int minZ,
                         net.minecraft.structure.StructureTemplateManager templates,
                         net.minecraft.registry.DynamicRegistryManager registries, java.util.Map<Long, Integer> doorFronts,
                         java.util.Map<Long, Integer> aprons, VillageTerraces terraces) {
        List<Rigid> rigid = new ArrayList<>();

        for (StructurePiece piece : start.getChildren()) {
            if (piece instanceof PoolStructurePiece pool
                    && pool.getPoolElement().getProjection() == StructurePool.Projection.RIGID) {
                BlockBox box = piece.getBoundingBox();
                int floor = floorOf(pool);
                java.util.Map<Long, Integer> doors = templates == null ? java.util.Map.of()
                        : DoorFronts.of(pool, templates, registries);
                // Com degrau na porta, a rua fica um abaixo do piso, com a entrada (Regra 313); mais do que isso é porão.
                int street = Math.max(floor - 1, doors.values().stream().mapToInt(Integer::intValue).min().orElse(floor));
                rigid.add(new Rigid(pool, new VillageBlend.Area(box.getMinX() - minX, box.getMinZ() - minZ,
                        box.getMaxX() - minX, box.getMaxZ() - minZ), floor, street - floor, !doors.isEmpty()));
            }
        }

        // A casa assenta pela altura da rua dela, e não pela base (Regra 731).
        int[] streets = VillageBlend.settle(natural, kinds, core, reach, rigid.stream().map(Rigid::footprint).toList(),
                rigid.stream().mapToInt(Rigid::street).toArray(), attached(rigid),
                rigid.stream().mapToInt(one -> one.house() ? VillageAprons.LEAST : 0).toArray(), terraces);
        int moved = 0;
        int most = 0;

        for (int i = 0; i < rigid.size(); i++) {
            int shift = streets[i] - rigid.get(i).street();

            if (shift != 0) {
                rigid.get(i).piece().translate(0, shift, 0);
                moved++;
                most = Math.max(most, Math.abs(shift));
            }
        }

        // A maior marca o chão primeiro; a de dentro dela (o aldeão do molde) não sobrescreve o piso da casa.
        List<Integer> order = new ArrayList<>();

        for (int i = 0; i < rigid.size(); i++) {
            order.add(i);
        }

        order.sort(Comparator.comparingInt((Integer i) -> -cells(rigid.get(i).footprint())).thenComparingInt(i -> i));
        boolean[][] marked = new boolean[natural.length][natural[0].length];
        StringBuilder fixed = new StringBuilder();

        for (int i : order) {
            VillageBlend.Area area = rigid.get(i).footprint();

            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    if (!marked[x][z]) {
                        marked[x][z] = true;
                        natural[x][z] = streets[i] - rigid.get(i).rise();
                        kinds[x][z] = VillageSurface.Kind.FIXED;
                    }
                }
            }

            fixed.append(fixed.length() == 0 ? "" : ",").append('[').append(area.minX() + minX).append(',')
                    .append(area.minZ() + minZ).append(',').append(area.maxX() + minX).append(',')
                    .append(area.maxZ() + minZ).append(']');
        }

        int doors = 0;
        List<java.util.Map<Long, Integer>> entries = new ArrayList<>();

        for (int i = 0; templates != null && i < rigid.size(); i++) {
            entries.add(DoorFronts.of(rigid.get(i).piece(), templates, registries));
        }

        // Regras 305, 730 e 731: a casa (peça com porta) nasce com o chão em volta na altura da rua dela.
        List<VillageAprons.Piece> neighbours = new ArrayList<>();
        boolean[] held = attached(rigid);

        for (int i = 0; i < entries.size(); i++) {
            // O aldeão e o bicho do molde estão no chão de outra peça.
            if (rigid.get(i).house() || !held[i]) {
                neighbours.add(new VillageAprons.Piece(rigid.get(i).footprint(), streets[i], rigid.get(i).house()));
            }
        }

        yards(VillageAprons.of(natural, kinds, neighbours), natural, kinds, marked, minX, minZ, aprons);

        // A entrada de cada porta fica no piso, mesmo dentro da caixa do molde, e vale sobre o patamar (Regra 305).
        for (java.util.Map<Long, Integer> fronts : entries) {
            for (var front : fronts.entrySet()) {
                int x = com.villagecolony.core.construction.model.ColonyRoads.xOf(front.getKey()) - minX;
                int z = com.villagecolony.core.construction.model.ColonyRoads.zOf(front.getKey()) - minZ;

                if (x >= 0 && z >= 0 && x < natural.length && z < natural[0].length) {
                    natural[x][z] = front.getValue();
                    kinds[x][z] = VillageSurface.Kind.FIXED;
                    doorFronts.put(front.getKey(), front.getValue());
                    aprons.remove(front.getKey());
                    doors++;
                }
            }
        }

        long levels = java.util.stream.IntStream.range(0, streets.length).filter(i -> rigid.get(i).house()).map(i -> streets[i]).distinct()
                .count();

        return "\"levels\":" + levels + ",\"moved\":" + moved + ",\"most\":" + most + ",\"doors\":" + doors + ",\"fixed\":[" + fixed + "]";
    }

    /**
     * Quais peças nascem de outra peça rígida (o aldeão e o bicho do molde): todos os encaixes delas são com peça
     * rígida. A que nasce da rua tem um encaixe com peça que segue o terreno (Regra 538).
     */
    private static boolean[] attached(List<Rigid> rigid) {
        boolean[] attached = new boolean[rigid.size()];

        for (int i = 0; i < attached.length; i++) {
            attached[i] = rigid.get(i).piece().getJunctions().stream()
                    .noneMatch(junction -> junction.getDestProjection() == StructurePool.Projection.TERRAIN_MATCHING);
        }

        return attached;
    }

    /** O patamar das casas: fixo na conta e moldado até a altura dele; coluna de peça não entra. */
    private static void yards(int[][] levels, int[][] natural, VillageSurface.Kind[][] kinds, boolean[][] marked, int minX,
                              int minZ, java.util.Map<Long, Integer> aprons) {
        for (int x = 0; x < natural.length; x++) {
            for (int z = 0; z < natural[0].length; z++) {
                if (levels[x][z] != VillageAprons.NONE && !marked[x][z]) {
                    aprons.put(com.villagecolony.core.construction.model.ColonyRoads.column(x + minX, z + minZ), levels[x][z]);
                    natural[x][z] = levels[x][z];
                    kinds[x][z] = VillageSurface.Kind.FIXED;
                }
            }
        }
    }

    /** O piso da peça: o bloco de baixo do nível de chão dela. */
    private static int floorOf(PoolStructurePiece piece) {
        return piece.getBoundingBox().getMinY() + piece.getGroundLevelDelta() - 1;
    }

    private static int cells(VillageBlend.Area area) {
        return (area.maxX() - area.minX() + 1) * (area.maxZ() - area.minZ() + 1);
    }
}
