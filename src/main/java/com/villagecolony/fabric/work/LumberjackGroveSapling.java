package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.construction.model.Building;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.core.worker.model.ProfessionType;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.TreeSpecies;
import com.villagecolony.fabric.integration.VillageBiomes;
import com.villagecolony.fabric.integration.VillageForest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * O lenhador planta uma muda em volta da casa dele a cada sete dias — Regra 474. Uma muda por vez, de uma espécie do
 * bioma, num lugar sorteado do bosque ({@link LumberjackHomeFoundation#grovePlaces}) em que a árvore adulta cabe: chão
 * do bosque, copa livre e longe da casa, nenhum tronco ou muda a menos do espaçamento do bosque
 * ({@link LumberjackGrove#spacingFor}) e nenhuma folha a até um bloco da copa nova. A muda sai do baú quando há dela;
 * sem nenhuma, é plantada assim mesmo, como no plantio fora da borda ({@link OutskirtsPlanting}).
 */
public final class LumberjackGroveSapling {

    /** De quantos em quantos dias o lenhador planta. */
    static final int EVERY_DAYS = 7;

    private static final long DAY = 24_000;

    /** Até que altura acima do chão a copa e os troncos vizinhos são procurados. */
    private static final int CANOPY_HEIGHT = 16;

    private static final Map<UUID, Long> PLANTED_ON = new HashMap<>();

    static {
        ServerMemory.register(LumberjackGroveSapling.class, PLANTED_ON::clear);
    }

    private LumberjackGroveSapling() {
    }

    /** Se o dia do mundo é dia de plantio: o sétimo, o décimo quarto e assim por diante. */
    static boolean isPlantingDay(long day) {
        return day > 0 && day % EVERY_DAYS == 0;
    }

    /** No dia de plantio, uma muda em volta da casa do lenhador, se a vila tem lenhador; verdadeiro quando plantou. */
    public static boolean plantWeekly(ServerWorld world, Colony colony) {
        long day = world.getTimeOfDay() / DAY;

        if (!isPlantingDay(day) || Long.valueOf(day).equals(PLANTED_ON.get(colony.id()))) {
            return false;
        }

        Optional<Building> house = LumberjackGrove.homeOf(colony.id()).filter(Building::finished);
        boolean lumberjack = VillageColonyMod.WORKERS.ofColony(colony.id()).stream()
                .anyMatch(worker -> worker.profession().filter(ProfessionType.LUMBERJACK::equals).isPresent());

        if (house.isEmpty() || !lumberjack
                || !world.isChunkLoaded(MinecraftTypeAdapter.toBlockPos(LumberjackGrove.middleOf(house.get())))) {
            return false;
        }

        PLANTED_ON.put(colony.id(), day);
        Optional<BlockPos> planted = plantOne(world, colony, house.get(), world.getRandom());
        VillageColonyMod.LOGGER.info("VC_GROVE_SAPLING colony={} day={}: {}", colony.id().toString().substring(0, 8),
                day, planted.map(at -> "a sapling at " + at.toShortString()).orElse("no safe place around the home"));
        return planted.isPresent();
    }

    /**
     * Uma muda num lugar sorteado do bosque em que a árvore adulta cabe, fora do centro da vila (Regra 524: o que cresce
     * ali é cortado de novo); a posição da muda, ou vazio.
     */
    static Optional<BlockPos> plantOne(ServerWorld world, Colony colony, Building house, Random random) {
        List<TreeSpecies> species = VillageBiomes.forestSpeciesAt(world, colony.center()).orElse(List.of());

        if (species.isEmpty()) {
            return Optional.empty();
        }

        int canopy = LumberjackGrove.canopyOf(species);
        List<BlockPos> places = LumberjackHomeFoundation.grovePlaces(house, canopy).stream()
                .filter(at -> !TreeOrders.isCentral(colony.id(), at)).toList();

        return plantInVacancies(world, colony, species, places, 1, canopy, random).stream().findFirst();
    }

    /** Completa o bosque parcial com mudas nos mesmos lugares seguros do plantio semanal (Regra 473). */
    static int fillVacancies(ServerWorld world, Colony colony, List<TreeSpecies> species, List<BlockPos> places,
                              int count, int canopy, Random random) {
        return plantInVacancies(world, colony, species, places, count, canopy, random).size();
    }

    private static List<BlockPos> plantInVacancies(ServerWorld world, Colony colony, List<TreeSpecies> species,
            List<BlockPos> candidates, int count, int canopy, Random random) {
        int spacing = LumberjackGrove.spacingFor(canopy);
        List<BlockPos> places = new ArrayList<>(candidates);
        List<BlockPos> planted = new ArrayList<>(count);
        Collections.shuffle(places, new java.util.Random(random.nextLong()));

        for (BlockPos place : places) {
            Optional<BlockPos> ground = VillageForest.groveSaplingGround(world, place, canopy)
                    .filter(at -> clearOfTrees(world, at, spacing, canopy));

            if (ground.isEmpty()) {
                continue;
            }

            if (!world.getBlockState(ground.get()).isIn(BlockTags.DIRT)) {
                world.setBlockState(ground.get(), Blocks.ROOTED_DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            Block sapling = species.get(random.nextInt(species.size())).sapling();
            ColonyChests.withdraw(world, ColonyChests.nearestFirst(world, colony.id(), colony.center()),
                    sapling.asItem(), 1);
            world.setBlockState(ground.get().up(), sapling.getDefaultState(), Block.NOTIFY_ALL);
            planted.add(ground.get().up());
            if (planted.size() == count) {
                break;
            }
        }

        return planted;
    }

    /** Nenhum tronco ou muda a menos de {@code spacing} do chão e nenhuma folha a até um bloco da copa nova. */
    private static boolean clearOfTrees(ServerWorld world, BlockPos ground, int spacing, int canopy) {
        int reach = spacing - 1;

        for (BlockPos at : BlockPos.iterate(ground.add(-reach, -2, -reach), ground.add(reach, CANOPY_HEIGHT, reach))) {
            if (!world.isChunkLoaded(at)) {
                return false;
            }
            BlockState state = world.getBlockState(at);

            if (state.isIn(BlockTags.LOGS) || state.isIn(BlockTags.SAPLINGS)) {
                return false;
            }
            if (state.isIn(BlockTags.LEAVES) && Math.abs(at.getX() - ground.getX()) <= canopy + 1
                    && Math.abs(at.getZ() - ground.getZ()) <= canopy + 1) {
                return false;
            }
        }

        return true;
    }
}
