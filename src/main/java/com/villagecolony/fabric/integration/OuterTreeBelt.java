package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/** As árvores de todas as espécies que nascem com a vila, para o lado de fora dela — Regra 649. */
public final class OuterTreeBelt {

    private OuterTreeBelt() {
    }

    /** As espécies do cinturão: todas as que nascem de muda (Regra 649). */
    public static final List<TreeSpecies> SPECIES = List.of(TreeSpecies.OAK, TreeSpecies.BIRCH, TreeSpecies.SPRUCE,
            TreeSpecies.JUNGLE, TreeSpecies.ACACIA, TreeSpecies.DARK_OAK, TreeSpecies.CHERRY, TreeSpecies.MANGROVE);

    /** Quantas árvores de cada espécie o cinturão tem. */
    private static final int PER_SPECIES = 2;

    /** A quantos blocos da borda da vila o cinturão fica: fora do bosque, das ruas e dos lotes de agora. */
    private static final int[] GAPS = {14, 20, 26};

    private static final int SPACING = 9;

    /** De quantos em quantos blocos se procura lugar no retângulo. */
    private static final int STEP = 3;

    private static final int CANOPY = 4;

    /**
     * O cinturão de fora — Regra 649 (autor 2026-12-24): a vila nasce com {@value #PER_SPECIES} árvores de cada
     * espécie, sorteadas em volta dela, para o lado de fora.
     *
     * @return quantas nasceram
     */
    public static int seed(ServerWorld world, Colony colony) {
        Optional<VillageBounds> box = colony.bounds();
        if (box.isEmpty()) {
            return 0;
        }

        List<BlockPos> places = new ArrayList<>(around(box.get(), colony.center().y(), GAPS, STEP));
        Collections.shuffle(places, new Random(world.getRandom().nextLong()));
        List<BlockPos> planted = new ArrayList<>();

        for (int index = 0; index < PER_SPECIES * SPECIES.size(); index++) {
            TreeSpecies species = SPECIES.get(index % SPECIES.size());
            // O carvalho escuro só existe com tronco de 2x2; das outras espécies nasce a árvore comum, e não a gigante.
            BlockState sapling = species == TreeSpecies.DARK_OAK ? Blocks.AIR.getDefaultState() : species.sapling().getDefaultState();

            for (BlockPos place : places) {
                Optional<BlockPos> tree = VillageForest.generatorFor(species).flatMap(generator ->
                        VillageForest.plantAt(world, colony, generator, sapling, place, planted, SPACING, CANOPY, true));
                if (tree.isPresent()) {
                    planted.add(tree.get());
                    break;
                }
            }
        }

        VillageColonyMod.LOGGER.info("VC_TREE_SPECIES colony={} planted={} of={} rule=649",
                colony.id().toString().substring(0, 8), planted.size(), PER_SPECIES * SPECIES.size());
        return planted.size();
    }

    /** Quantos pontos há em volta da vila medida, com estes vãos. */
    public static int placesAround(Colony colony, int[] gaps, int step) {
        return colony.bounds().map(box -> around(box, colony.center().y(), gaps, step).size()).orElse(0);
    }

    /** Os pontos dos retângulos a {@code gaps} blocos da caixa da vila, de {@code step} em {@code step}. */
    static Set<BlockPos> around(VillageBounds box, int y, int[] gaps, int step) {
        Set<BlockPos> points = new LinkedHashSet<>();
        for (int gap : gaps) {
            int minX = box.minX() - gap;
            int maxX = box.maxX() + gap;
            int minZ = box.minZ() - gap;
            int maxZ = box.maxZ() + gap;

            for (int x = minX; x <= maxX; x += step) {
                points.add(new BlockPos(x, y, minZ));
                points.add(new BlockPos(x, y, maxZ));
            }
            for (int z = minZ; z <= maxZ; z += step) {
                points.add(new BlockPos(minX, y, z));
                points.add(new BlockPos(maxX, y, z));
            }
        }
        return points;
    }
}
