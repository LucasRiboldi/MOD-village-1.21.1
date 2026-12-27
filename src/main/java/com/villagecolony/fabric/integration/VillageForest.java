package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.colony.model.Colony;
import com.villagecolony.core.colony.model.VillageBounds;
import com.villagecolony.core.coordination.ForestQuota;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

/**
 * As árvores da vila — ADR-037 F1, F2 e F3: cinco nas bordas para cada dez
 * aldeões, e uma árvore natural da espécie que a obra pede para cada cinco
 * aldeões. Nascem maduras, perto das bordas e longe das estruturas, sem
 * carregar chunk e sem tocar bloco protegido; capim, flor, samambaia e folha
 * natural cedem lugar.
 */
public final class VillageForest {

    static {
        ServerMemory.register(VillageForest.class, VillageForest::clearAll);
    }

    /** Quanto esperar para buscar lugar de novo depois de uma busca sem lugar (F13). */
    private static final int RETRY_TICKS = 6_000;

    /** Quando cada colônia pode buscar lugar para a árvore da dezena de novo. */
    private static final Map<UUID, Long> NEXT_TRY = new HashMap<>();

    /** Quando cada colônia pode buscar lugar para a árvore que a obra pede de novo. */
    private static final Map<UUID, Long> NEXT_REQUEST_TRY = new HashMap<>();

    private static int lastLooked;

    /** Esquece as esperas. Chamado ao parar o servidor. */
    public static void clearAll() {
        NEXT_TRY.clear();
        NEXT_REQUEST_TRY.clear();
        lastLooked = 0;
    }

    private static final int INNER_RADIUS = 48;
    private static final int OUTER_RADIUS = 56;

    /** As bordas: de 4 a 10 blocos fora da caixa da vila. */
    private static final int[] EDGE_GAPS = {4, 7, 10};

    private static final int EDGE_STEP = 3;
    private static final int CANOPY_RADIUS = 5;
    private static final int CANOPY_HEIGHT = 16;
    private static final int MIN_TREE_DISTANCE = 12;
    private static final int CANDIDATE_ANGLES = 64;

    private VillageForest() {
    }

    /** Resultado da tentativa de plantar as árvores de uma dezena populacional. */
    public enum PopulationPlanting {
        NOT_DUE,
        PLANTED,
        WAITING_FOR_SPACE,
        /** Sem lugar na última busca, e ainda dentro do intervalo de espera. */
        RESTING
    }

    /** As árvores da fundação: cinco por dezena de aldeões vivos ({@link ForestQuota}). */
    public static int seedInitial(ServerWorld world, Colony colony) {
        int adults = VillagerScanner.livingAdultPopulation(world, colony);
        int planted = VillageBiomes.forestSpeciesAt(world, colony.center())
                .map(species -> seedInitial(world, colony, species.getFirst(), species.getLast(),
                        ForestQuota.foundingTrees(adults)))
                .orElse(0);

        if (planted > 0 && ForestQuota.foundingMilestone(adults) > colony.forestPopulationMilestone()) {
            colony.markForestPopulationMilestone(ForestQuota.foundingMilestone(adults));
        }

        return planted;
    }

    /** Variante explícita para a fundação e os GameTests: as duas espécies alternadas. */
    public static int seedInitial(
            ServerWorld world, Colony colony, TreeSpecies first, TreeSpecies second, int count) {
        return plantAll(world, colony, first == second ? List.of(first) : List.of(first, second), count).size();
    }

    /**
     * Cinco árvores quando a população viva alcança a próxima dezena. O marco
     * só avança com ao menos uma árvore no mundo.
     */
    public static PopulationPlanting plantForPopulation(ServerWorld world, Colony colony, int livingAdults) {
        plantWhatTheConstructionRequested(world, colony, livingAdults);

        int nextMilestone = colony.forestPopulationMilestone() + 10;
        if (livingAdults < nextMilestone) {
            return PopulationPlanting.NOT_DUE;
        }

        Long nextTry = NEXT_TRY.get(colony.id());
        if (nextTry != null && world.getTime() < nextTry) {
            return PopulationPlanting.RESTING;
        }

        Optional<List<TreeSpecies>> available = VillageBiomes.forestSpeciesAt(world, colony.center());
        int planted = available
                .map(species -> seedInitial(world, colony, species.getFirst(), species.getLast(),
                        ForestQuota.TREES_PER_TEN))
                .orElse(0);

        if (planted == 0) {
            NEXT_TRY.put(colony.id(), world.getTime() + RETRY_TICKS);
            return PopulationPlanting.WAITING_FOR_SPACE;
        }

        NEXT_TRY.remove(colony.id());
        colony.markForestPopulationMilestone(nextMilestone);
        VillageColonyMod.LOGGER.info("Colony {} reached {} villagers and grew {} trees at its edges",
                colony.id().toString().substring(0, 8), nextMilestone, planted);
        return PopulationPlanting.PLANTED;
    }

    /** Obra esperando madeira: na vigésima espera, as árvores naturais da espécie pedida. */
    private static void plantWhatTheConstructionRequested(ServerWorld world, Colony colony, int livingAdults) {
        Long nextTry = NEXT_REQUEST_TRY.get(colony.id());
        if (nextTry != null && world.getTime() < nextTry) {
            return;
        }

        VillageColonyMod.CONSTRUCTIONS.openOf(colony.id())
                .filter(project -> project.state()
                        == com.villagecolony.core.construction.model.ConstructionState.WAITING_RESOURCES)
                .ifPresent(project -> {
                    Set<TreeSpecies> waitingFor = new LinkedHashSet<>();
                    project.remainingMaterials().keySet().stream()
                            .map(TreeSpecies::ofConstructionResource)
                            .flatMap(Optional::stream)
                            .forEach(waitingFor::add);

                    for (TreeSpecies species : waitingFor) {
                        if (!BiomeConstructionSupply.treeWaitReached(colony.id(), species)) {
                            continue;
                        }

                        if (plantRequestedTrees(world, colony, species, ForestQuota.requestedTrees(livingAdults)) > 0) {
                            BiomeConstructionSupply.treePlanted(colony.id(), species);
                        } else {
                            NEXT_REQUEST_TRY.put(colony.id(), world.getTime() + RETRY_TICKS);
                        }
                    }
                });
    }

    /**
     * As árvores naturais que a obra pede, maduras, nas bordas da vila.
     *
     * @return quantas nasceram
     */
    public static int plantRequestedTrees(ServerWorld world, Colony colony, TreeSpecies species, int count) {
        List<BlockPos> planted = plantAll(world, colony, List.of(species), count);

        if (!planted.isEmpty()) {
            VillageColonyMod.LOGGER.info(
                    "Colony {} grew {} natural {} tree(s) at its edges for the build waiting on wood",
                    colony.id().toString().substring(0, 8), planted.size(), species);
        }

        return planted.size();
    }

    /**
     * As árvores que faltam, numa passada só pelas bordas (Regra 719): o lugar recusado para uma árvore continua recusado
     * para a seguinte, e a busca sem lugar custa uma volta, e não uma por árvore. As espécies se alternam; o lugar que uma não
     * aceita é oferecido às outras.
     */
    private static List<BlockPos> plantAll(ServerWorld world, Colony colony, List<TreeSpecies> species, int count) {
        List<BlockPos> planted = new ArrayList<>(count);
        long start = System.nanoTime();
        int looked = 0;

        for (BlockPos candidate : candidates(colony, colony.id().hashCode() + species.getFirst().name().hashCode())) {
            if (planted.size() >= count) {
                break;
            }

            looked++;

            if (tooCloseTo(candidate, planted, MIN_TREE_DISTANCE)) {
                continue;
            }

            for (int turn = 0; turn < species.size(); turn++) {
                Optional<BlockPos> tree = generatorFor(species.get((planted.size() + turn) % species.size()))
                        .flatMap(generator -> plantAt(world, colony, generator, candidate, planted, MIN_TREE_DISTANCE,
                                CANOPY_RADIUS, false));

                if (tree.isPresent()) {
                    planted.add(tree.get());
                    break;
                }
            }
        }

        lastLooked = looked;
        VillageColonyMod.LOGGER.info("VC_FOREST_SEARCH colony={} planted={} of={} places={} ms={} rule=719",
                colony.id().toString().substring(0, 8), planted.size(), count, looked,
                (System.nanoTime() - start) / 1_000_000);

        return planted;
    }

    /** Quantos lugares a última busca olhou (Regra 719). */
    public static int lastLooked() {
        return lastLooked;
    }

    /**
     * O bosque do lenhador — Regra 409: nos lugares dados, na ordem, até {@code count} árvores das espécies dadas,
     * alternadas, cada uma a {@code spacing} blocos das outras e com {@code canopy} blocos livres de obra em volta.
     */
    public static List<BlockPos> plantGrove(ServerWorld world, Colony colony, List<TreeSpecies> species,
                                            List<BlockPos> places, int count, int spacing, int canopy) {
        List<BlockPos> planted = new ArrayList<>(count);
        for (BlockPos place : places) {
            if (planted.size() >= count || species.isEmpty()) {
                break;
            }
            generatorFor(species.get(planted.size() % species.size())).flatMap(generator ->
                    plantAt(world, colony, generator, place, planted, spacing, canopy, true))
                    .ifPresent(planted::add);
        }
        return planted;
    }

    /** Verifica o solo e a copa do bosque sem alterar o terreno. */
    public static boolean canPlantGroveAt(ServerWorld world, BlockPos candidate, int canopy) {
        return groveSaplingGround(world, candidate, canopy).isPresent();
    }

    /** O chão natural da coluna em que uma árvore do bosque cabe: solo do bosque e copa livre (Regras 409 e 474). */
    public static Optional<BlockPos> groveSaplingGround(ServerWorld world, BlockPos candidate, int canopy) {
        return naturalGroundAt(world, candidate)
                .filter(ground -> groveSoil(world, ground))
                .filter(ground -> hasClearableNaturalCanopy(world, ground, canopy));
    }

    private static boolean groveSoil(ServerWorld world, BlockPos ground) {
        BlockState state = world.getBlockState(ground);
        return !PlayerClearedPlants.isCleared(ground) && (state.isIn(BlockTags.DIRT) || drySand(state));
    }

    private static boolean drySand(BlockState state) {
        return (state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND)) && state.getFluidState().isEmpty();
    }

    /** Uma árvore madura no chão natural da coluna, com a copa livre; o mato da copa volta se o jogo não a gerar. */
    private static Optional<BlockPos> plantAt(ServerWorld world, Colony colony, SaplingGenerator generator,
            BlockPos candidate, List<BlockPos> avoid, int spacing, int canopy, boolean grove) {
        return plantAt(world, colony, generator, Blocks.AIR.getDefaultState(), candidate, avoid, spacing, canopy, grove);
    }

    /** O mesmo com a muda dada: o jogo só faz a árvore de tronco 2x2 quando há quatro blocos iguais a {@code seed}. */
    static Optional<BlockPos> plantAt(ServerWorld world, Colony colony, SaplingGenerator generator, BlockState seed,
            BlockPos candidate, List<BlockPos> avoid, int spacing, int canopy, boolean grove) {
        Optional<BlockPos> ground = naturalGroundAt(world, candidate);
        if (ground.isEmpty()
                || tooCloseTo(ground.get(), avoid, spacing)
                || (grove && !groveSoil(world, ground.get()))
                || !hasClearableNaturalCanopy(world, ground.get(), canopy)) {
            return Optional.empty();
        }
        BlockState soil = world.getBlockState(ground.get());
        boolean prepareSoil = grove && drySand(soil);
        if (prepareSoil) {
            world.setBlockState(ground.get(), Blocks.ROOTED_DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        Map<BlockPos, BlockState> cleared = clearNaturalCover(world, ground.get(), canopy);
        if (generator.generate(
                world,
                world.getChunkManager().getChunkGenerator(),
                ground.get().up(),
                seed,
                world.getRandom())) {
            VillageTrees.rememberTree(colony.id(), ground.get().up());
            PlacedLogs.scan(world, BlockBox.create(ground.get().add(-3, 1, -3),
                    ground.get().add(3, 16, 3)), grove ? "lumberjack_grove" : "village_tree");
            return Optional.of(ground.get().up());
        }
        if (!seed.isAir()) { // o jogo devolve a muda quando a árvore não nasce
            world.setBlockState(ground.get().up(), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        if (prepareSoil) {
            world.setBlockState(ground.get(), soil, Block.NOTIFY_LISTENERS);
        }
        restore(world, cleared);
        return Optional.empty();
    }

    static Optional<SaplingGenerator> generatorFor(TreeSpecies species) {
        return switch (species) {
            case OAK -> Optional.of(SaplingGenerator.OAK);
            case BIRCH -> Optional.of(SaplingGenerator.BIRCH);
            case SPRUCE -> Optional.of(SaplingGenerator.SPRUCE);
            case ACACIA -> Optional.of(SaplingGenerator.ACACIA);
            case JUNGLE -> Optional.of(SaplingGenerator.JUNGLE);
            case CHERRY -> Optional.of(SaplingGenerator.CHERRY);
            case MANGROVE -> Optional.of(SaplingGenerator.MANGROVE);
            case DARK_OAK -> Optional.of(SaplingGenerator.DARK_OAK);
            default -> Optional.empty();
        };
    }

    /** O chão natural e a terra enraizada que o plantio deixa na areia: cortada a árvore, o lugar vale de novo (Regra 712). */
    private static boolean isTreeGround(BlockState state) {
        return LotGround.isNaturalGround(state) || state.isOf(Blocks.ROOTED_DIRT);
    }

    /** O chão da coluna pelo mapa de altura sem folhas: o topo do terreno, não o primeiro sólido. */
    private static Optional<BlockPos> naturalGroundAt(ServerWorld world, BlockPos candidate) {
        WorldChunk chunk = loadedChunk(world, candidate.withY(world.getBottomY()));
        if (chunk == null) {
            return Optional.empty();
        }

        int top = chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, candidate.getX(), candidate.getZ());
        BlockPos ground = new BlockPos(candidate.getX(), top, candidate.getZ());

        if (!world.isInBuildLimit(ground)) {
            return Optional.empty();
        }

        BlockState state = chunk.getBlockState(ground);

        if (!isTreeGround(state)
                || !BlockProtection.mayBreak(world, ground, state)
                || BlockProtection.isColonyBuilt(ground)
                || BlockProtection.isVillageOriginal(world, ground)) {
            return Optional.empty();
        }

        return Optional.of(ground);
    }

    /**
     * Livre para a copa: só ar, folha ou planta natural acima do chão, e nenhuma
     * estrutura da vila ou da colônia no quadrado, nem rente ao chão. O chão natural um
     * bloco acima, fora do tronco, não atrapalha: a árvore do jogo só abre a partir do
     * segundo bloco (Regra 712). As caixas das construções são conferidas inteiras, e da coluna
     * só se lê o que fica abaixo do topo dela (Regra 719).
     */
    private static boolean hasClearableNaturalCanopy(ServerWorld world, BlockPos ground, int canopy) {
        if (StructureBoxes.overlaps(world, BlockBox.create(ground.add(-canopy, 0, -canopy),
                ground.add(canopy, CANOPY_HEIGHT, canopy)))) {
            return false;
        }

        for (int x = -canopy; x <= canopy; x++) {
            for (int z = -canopy; z <= canopy; z++) {
                BlockPos foot = ground.add(x, 0, z);
                WorldChunk chunk = loadedChunk(world, foot);

                if (chunk == null) {
                    return false;
                }

                int top = Math.min(CANOPY_HEIGHT,
                        chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, foot.getX(), foot.getZ()) - ground.getY());

                for (int y = 1; y <= top; y++) {
                    BlockPos position = foot.up(y);
                    BlockState state = chunk.getBlockState(position);
                    boolean step = y == 1 && (x != 0 || z != 0) && isTreeGround(state);
                    if (!step && !isEmpty(chunk, position) && !isClearableNatural(world, position, chunk, state)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static Map<BlockPos, BlockState> clearNaturalCover(ServerWorld world, BlockPos ground, int canopy) {
        Map<BlockPos, BlockState> cleared = new HashMap<>();
        for (int x = -canopy; x <= canopy; x++) {
            for (int z = -canopy; z <= canopy; z++) {
                for (int y = 1; y <= CANOPY_HEIGHT; y++) {
                    BlockPos position = ground.add(x, y, z);
                    WorldChunk chunk = loadedChunk(world, position);
                    if (chunk == null) {
                        continue;
                    }
                    BlockState state = chunk.getBlockState(position);
                    if (!state.isAir() && isClearableNatural(world, position, chunk, state)) {
                        world.setBlockState(position, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                        cleared.put(position, state);
                    }
                }
            }
        }
        return cleared;
    }

    private static void restore(ServerWorld world, Map<BlockPos, BlockState> cleared) {
        for (Map.Entry<BlockPos, BlockState> block : cleared.entrySet()) {
            world.setBlockState(block.getKey(), block.getValue(), Block.NOTIFY_LISTENERS);
        }
    }

    /** Folha natural ou planta que se substitui (capim, flor, samambaia, neve fina) — F3. */
    private static boolean isClearableNatural(ServerWorld world, BlockPos position, WorldChunk chunk, BlockState state) {
        boolean natural = state.isIn(BlockTags.LEAVES)
                || (state.isReplaceable() && state.getFluidState().isEmpty());

        return natural
                && chunk.getBlockEntity(position) == null
                && BlockProtection.mayBreak(world, position, state)
                && !BlockProtection.isColonyBuilt(position)
                && !BlockProtection.isVillageOriginal(world, position);
    }

    private static boolean isEmpty(WorldChunk chunk, BlockPos position) {
        BlockState state = chunk.getBlockState(position);
        return state.isAir() && chunk.getBlockEntity(position) == null;
    }

    private static WorldChunk loadedChunk(ServerWorld world, BlockPos position) {
        if (!world.isInBuildLimit(position)) {
            return null;
        }
        return world.getChunkManager().getWorldChunk(position.getX() >> 4, position.getZ() >> 4);
    }

    private static boolean tooCloseTo(BlockPos candidate, List<BlockPos> planted, int spacing) {
        return planted.stream().anyMatch(other -> {
            long dx = (long) candidate.getX() - other.getX();
            long dz = (long) candidate.getZ() - other.getZ();
            return dx * dx + dz * dz < (long) spacing * spacing;
        });
    }

    /** As bordas da caixa da vila; sem caixa medida, o anel de 48 a 56 em volta do centro. */
    private static List<BlockPos> candidates(Colony colony, int seed) {
        Set<BlockPos> unique = new LinkedHashSet<>();
        ColonyPos center = colony.center();
        Optional<VillageBounds> box = colony.bounds();

        if (box.isPresent()) {
            unique.addAll(OuterTreeBelt.around(box.get(), center.y(), EDGE_GAPS, EDGE_STEP));
        } else {
            for (int radius = INNER_RADIUS; radius <= OUTER_RADIUS; radius++) {
                for (int step = 0; step < CANDIDATE_ANGLES; step++) {
                    double angle = Math.PI * 2 * step / CANDIDATE_ANGLES;
                    int x = center.x() + (int) Math.round(Math.cos(angle) * radius);
                    int z = center.z() + (int) Math.round(Math.sin(angle) * radius);
                    unique.add(new BlockPos(x, center.y(), z));
                }
            }
        }

        List<BlockPos> ordered = new ArrayList<>(unique);
        Collections.shuffle(ordered, new Random(seed));
        return ordered;
    }
}
