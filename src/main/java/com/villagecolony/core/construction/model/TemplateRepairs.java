package com.villagecolony.core.construction.model;

import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ResourceId;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * O que muda no molde de uma estrutura da vila, na geração e na obra da colônia:
 *
 * <ul>
 *   <li><b>Cova de alçapões</b> (Regra 540): a célula pequena, aberta em cima, cercada de alçapões em pé prende quem cai
 *   nela. Ela é enchida com o bloco que está embaixo, e a planta de dentro fica em cima.</li>
 *   <li><b>Água</b> (Regra 541): a estrutura sem lavoura não tem água dentro. Até a altura do chão, a água vira chão;
 *   acima dele, sai.</li>
 * </ul>
 *
 * <p>Puro: recebe os blocos do molde e devolve só as posições que mudam.
 */
public final class TemplateRepairs {

    /** Quantas colunas tem, no máximo, a cova que prende. */
    static final int MAX_CELL = 6;

    private static final ResourceId WATER = ResourceId.vanilla("water");

    /** Só vive encharcado: na casa que seca, sai inteiro (Regra 541). */
    private static final ResourceId SEA_PICKLE = ResourceId.vanilla("sea_pickle");

    private static final ResourceId GRASS = ResourceId.vanilla("grass_block");

    private static final ResourceId FERN = ResourceId.vanilla("fern");

    private static final Set<String> SOIL = Set.of("grass_block", "dirt", "coarse_dirt", "podzol", "dirt_path", "sand",
            "gravel", "snow_block", "clay");

    private static final Set<String> TALL_PLANTS = Set.of("large_fern", "tall_grass");

    private static final Set<String> PLANTS = Set.of("short_grass", "fern", "dead_bush", "poppy", "dandelion",
            "large_fern", "tall_grass");

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private TemplateRepairs() {
    }

    /** Se a estrutura perde a água: casa da vila (praça, rua e poço não são casa) sem terra arada. */
    public static boolean dries(ResourceId structure, Collection<BlueprintBlock> blocks) {
        return structure.path().startsWith("village/") && structure.path().contains("/houses/")
                && blocks.stream().noneMatch(block -> block.block().path().equals("farmland"));
    }

    /**
     * As posições do molde que mudam, com o bloco novo; vazio é ar.
     *
     * @param ground a camada do molde que fica na altura do chão
     */
    public static Map<ColonyPos, Optional<ResourceId>> of(ResourceId structure, List<BlueprintBlock> blocks, int ground) {
        Map<ColonyPos, BlueprintBlock> at = new HashMap<>();
        blocks.forEach(block -> at.put(block.offset(), block));
        Map<ColonyPos, Optional<ResourceId>> changes = new HashMap<>();

        if (structure.path().startsWith("village/")) {
            fillCells(at, changes);
        }

        if (dries(structure, blocks)) {
            dry(structure, at, ground, changes);
        }

        return changes;
    }

    /** O molde com as mudanças aplicadas. */
    public static List<BlueprintBlock> applied(List<BlueprintBlock> blocks,
                                               Map<ColonyPos, Optional<ResourceId>> changes) {
        if (changes.isEmpty()) {
            return blocks;
        }

        List<BlueprintBlock> repaired = new java.util.ArrayList<>();
        blocks.stream().filter(block -> !changes.containsKey(block.offset())).forEach(repaired::add);
        changes.forEach((offset, block) -> block.ifPresent(name -> repaired.add(new BlueprintBlock(offset, name))));
        repaired.sort(BuildOrder.COMPARATOR);

        return List.copyOf(repaired);
    }

    private static void dry(ResourceId structure, Map<ColonyPos, BlueprintBlock> at, int ground,
                            Map<ColonyPos, Optional<ResourceId>> changes) {
        for (BlueprintBlock block : at.values()) {
            if (block.block().equals(WATER)) {
                changes.put(block.offset(), block.offset().y() > ground ? Optional.empty()
                        : Optional.of(bankOf(structure, at, block.offset().y())));
            } else if (block.block().equals(SEA_PICKLE)) {
                changes.put(block.offset(), Optional.empty());
            }
        }
    }

    /** O chão em volta da água da camada: solo do bioma se alguma beira é de solo; senão, a beira mais comum. */
    private static ResourceId bankOf(ResourceId structure, Map<ColonyPos, BlueprintBlock> at, int layer) {
        Map<ResourceId, Integer> banks = new java.util.TreeMap<>(java.util.Comparator.comparing(ResourceId::toString));
        boolean soil = false;

        for (BlueprintBlock block : at.values()) {
            if (block.offset().y() != layer || !block.block().equals(WATER)) {
                continue;
            }

            for (int[] side : SIDES) {
                BlueprintBlock next = at.get(new ColonyPos(block.offset().x() + side[0], layer, block.offset().z() + side[1]));

                if (next != null && !next.block().equals(WATER)) {
                    soil |= SOIL.contains(next.block().path());
                    banks.merge(next.block(), 1, Integer::sum);
                }
            }
        }

        if (soil || banks.isEmpty()) {
            return structure.path().startsWith("village/desert/") ? ResourceId.vanilla("sandstone") : GRASS;
        }

        return banks.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    private static void fillCells(Map<ColonyPos, BlueprintBlock> at, Map<ColonyPos, Optional<ResourceId>> changes) {
        Set<ColonyPos> seen = new HashSet<>();

        for (BlueprintBlock block : at.values()) {
            if (!isUprightTrapdoor(block)) {
                continue;
            }

            for (int[] side : SIDES) {
                ColonyPos start = new ColonyPos(block.offset().x() + side[0], block.offset().y(), block.offset().z() + side[1]);

                if (isOpen(at, start) && !seen.contains(start)) {
                    cellOf(at, start, seen).ifPresent(cell -> fill(at, cell, changes));
                }
            }
        }
    }

    /** A cova que começa em {@code start}: pequena, fechada, com metade da beira de alçapão em pé, aberta em cima. */
    private static Optional<Set<ColonyPos>> cellOf(Map<ColonyPos, BlueprintBlock> at, ColonyPos start, Set<ColonyPos> seen) {
        Set<ColonyPos> cell = new HashSet<>(Set.of(start));
        Set<ColonyPos> edge = new HashSet<>();
        ArrayDeque<ColonyPos> open = new ArrayDeque<>(cell);

        while (!open.isEmpty()) {
            ColonyPos here = open.poll();

            for (int[] side : SIDES) {
                ColonyPos next = new ColonyPos(here.x() + side[0], here.y(), here.z() + side[1]);

                if (!isOpen(at, next)) {
                    edge.add(next);
                } else if (cell.add(next)) {
                    open.add(next);
                }
            }

            if (cell.size() > MAX_CELL) {
                return Optional.empty();
            }
        }

        seen.addAll(cell);
        long upright = edge.stream().map(at::get).filter(TemplateRepairs::isUprightTrapdoor).count();
        boolean trap = upright * 2 >= edge.size() && cell.stream().allMatch(pos -> at.containsKey(below(pos))
                && !isOpen(at, below(pos)) && isOpen(at, above(pos)));

        return trap ? Optional.of(cell) : Optional.empty();
    }

    private static void fill(Map<ColonyPos, BlueprintBlock> at, Set<ColonyPos> cell,
                             Map<ColonyPos, Optional<ResourceId>> changes) {
        for (ColonyPos pos : cell) {
            Optional.ofNullable(at.get(below(pos))).map(BlueprintBlock::block)
                    .ifPresent(floor -> changes.put(pos, Optional.of(SOIL.contains(floor.path()) ? GRASS : floor)));
            BlueprintBlock plant = at.get(pos);

            if (plant != null) {
                changes.put(above(pos), Optional.of(TALL_PLANTS.contains(plant.block().path()) ? FERN : plant.block()));
            }
        }
    }

    private static boolean isOpen(Map<ColonyPos, BlueprintBlock> at, ColonyPos pos) {
        BlueprintBlock block = at.get(pos);

        return block == null || PLANTS.contains(block.block().path());
    }

    private static boolean isUprightTrapdoor(@Nullable BlueprintBlock block) {
        return block != null && block.block().path().endsWith("_trapdoor") && "true".equals(block.states().get("open"));
    }

    private static ColonyPos below(ColonyPos pos) {
        return new ColonyPos(pos.x(), pos.y() - 1, pos.z());
    }

    private static ColonyPos above(ColonyPos pos) {
        return new ColonyPos(pos.x(), pos.y() + 1, pos.z());
    }
}
