package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.ColonyChests;
import com.villagecolony.fabric.integration.OreVein;
import net.minecraft.block.BlockState;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.ToIntFunction;

/** Escolhe pecas da ronda entre paredes seguras, ponderadas pelo minerio encontrado (ADR-042 D2). */
final class MineGalleryPlanner {
    private static final int SHORT = 6;
    private static final int STANDARD = 10;
    private static final int MIN_STRAIGHT = 3;
    /** A galeria mais longa que a escolha por minério propõe. */
    private static final int LONGEST = 18;

    private record Candidate(MineRound.Gallery gallery, int oreWeight) {
        int weight() {
            return 1 + oreWeight;
        }
    }

    private MineGalleryPlanner() {
    }

    static ToIntFunction<BlockState> orePriority(ServerWorld world, Mine mine) {
        return VillageColonyMod.COLONIES.find(mine.colonyId()).map(colony -> {
            List<ColonyPos> chests = ColonyChests.nearestFirst(world, colony.id(), colony.center());
            boolean coal = ColonyChests.countIn(world, chests, Items.COAL) < MineOreHeading.COAL_WANTED;
            boolean iron = ColonyChests.countIn(world, chests, Items.RAW_IRON)
                    + ColonyChests.countIn(world, chests, Items.IRON_INGOT) < MineOreHeading.IRON_WANTED;
            ToIntFunction<BlockState> weight = state ->
                    (coal && state.isIn(BlockTags.COAL_ORES)) || (iron && state.isIn(BlockTags.IRON_ORES)) ? 4 : 1;
            return weight;
        }).orElse(state -> 1);
    }

    static List<MineRound.Gallery> plan(ServerWorld world, ColonyPos feet, Set<ColonyPos> protectedFloors,
            Set<ColonyPos> reservedCuts, ToIntFunction<BlockState> ores, boolean wide, long seed) {
        return plan(world, feet, protectedFloors, reservedCuts, ores, wide, seed, EnumSet.allOf(Side.class));
    }

    /** O mesmo plano, só nos rumos dados: a ronda do salão sai da parede para fora (Regra 423). */
    static List<MineRound.Gallery> plan(ServerWorld world, ColonyPos feet, Set<ColonyPos> protectedFloors,
            Set<ColonyPos> reservedCuts, ToIntFunction<BlockState> ores, boolean wide, long seed, Set<Side> sides) {
        List<Candidate> flat = new ArrayList<>();
        List<Candidate> down = new ArrayList<>();
        for (Side side : sides) {
            for (MineRound.Shape shape : MineRound.Shape.values()) {
                if (shape.descends() && !wide) {
                    continue;
                }
                Candidate candidate = probe(world, feet, side, shape, protectedFloors, reservedCuts, ores);
                if (candidate != null) {
                    (shape.descends() ? down : flat).add(candidate);
                }
            }
        }

        List<MineRound.Gallery> chosen = new ArrayList<>();
        Random random = new Random(seed ^ feet.hashCode());
        if (!down.isEmpty()) {
            choose(down, flat, chosen, feet, random);
        }
        while (!flat.isEmpty() && chosen.size() < 3) {
            if (chosen.size() >= 2) {
                flat.removeIf(candidate -> candidate.oreWeight() == 0);
                if (flat.isEmpty()) {
                    break;
                }
            }
            choose(flat, flat, chosen, feet, random);
        }
        return List.copyOf(chosen);
    }

    /**
     * Regra 422: a boca da galeria encosta inteira numa passagem do grafo da mina. Cada uma das 3 pistas da fileira de
     * saída tem 2 blocos de passagem de altura, com degrau de até 1 bloco, para o caminho novo nunca começar por um vão
     * de uma pista. Passagem é o que está aberto ou o que a mina já planejou abrir ({@code graph}).
     */
    static boolean flushMouth(ServerWorld world, ColonyPos feet, MineRound.Gallery gallery, Set<ColonyPos> graph) {
        for (int lane = -1; lane <= 1; lane++) {
            boolean passable = false;
            for (int low = -1; low <= 1 && !passable; low++) {
                passable = passage(world, gallery.cell(feet, 0, lane, low), graph)
                        && passage(world, gallery.cell(feet, 0, lane, low + 1), graph);
            }
            if (!passable) {
                return false;
            }
        }
        return true;
    }

    private static boolean passage(ServerWorld world, ColonyPos cell, Set<ColonyPos> graph) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
        return graph.contains(cell) || (MineRounds.loaded(world, at) && MineRounds.open(world, at));
    }

    private static @org.jspecify.annotations.Nullable Candidate probe(ServerWorld world, ColonyPos feet, Side side,
            MineRound.Shape shape, Set<ColonyPos> protectedFloors, Set<ColonyPos> reservedCuts,
            ToIntFunction<BlockState> ores) {
        int length = 0;
        int weight = 0;
        int lastOre = 0;
        int limit = switch (shape) {
            case TURN_LEFT, TURN_RIGHT -> 12;
            case DOWN_LEFT -> 16;
            case STRAIGHT, DOWN_RIGHT -> LONGEST;
        };
        MineRound.Gallery trial = new MineRound.Gallery(side, limit, shape);
        if (!flushMouth(world, feet, trial, reservedCuts)) {
            return null;
        }
        Set<ColonyPos> oreCells = new HashSet<>();

        for (int row = 1; row <= limit && MineRounds.safeRow(world, feet, trial, row, protectedFloors); row++) {
            if (touchesReservedCuts(feet, trial, row, reservedCuts)) {
                break;
            }
            length = row;
            for (int lane = -2; lane <= 2; lane++) {
                for (int height = 0; height < MineShaft.HEADROOM; height++) {
                    ColonyPos cell = trial.cell(feet, row, lane, height);
                    BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
                    if (!MineRounds.loaded(world, at) || !oreCells.add(cell)) {
                        continue;
                    }
                    BlockState state = world.getBlockState(at);
                    if (OreVein.isOre(state)) {
                        weight += ores.applyAsInt(state);
                        lastOre = row;
                    }
                }
            }
        }

        if (length < Math.max(MIN_STRAIGHT, shape.minLength())) {
            return null;
        }
        if (shape == MineRound.Shape.STRAIGHT) {
            int target = lastOre > STANDARD ? LONGEST : length < STANDARD ? SHORT : STANDARD;
            length = Math.min(length, Math.max(target, lastOre + 1));
        }
        return new Candidate(new MineRound.Gallery(side, length, shape), weight);
    }

    private static boolean touchesReservedCuts(ColonyPos feet, MineRound.Gallery gallery, int row,
            Set<ColonyPos> reservedCuts) {
        for (int lane = -1; lane <= 1; lane++) {
            if (reservedCuts.contains(gallery.cell(feet, row, lane, -1))
                    || reservedCuts.contains(gallery.cell(feet, row, lane, MineShaft.HEADROOM))) {
                return true;
            }
        }
        return false;
    }

    private static void choose(List<Candidate> from, List<Candidate> remaining, List<MineRound.Gallery> chosen,
            ColonyPos feet, Random random) {
        Map<Side, List<Candidate>> byWall = new EnumMap<>(Side.class);
        for (Candidate candidate : from) {
            byWall.computeIfAbsent(candidate.gallery().direction(), side -> new ArrayList<>()).add(candidate);
        }
        List<Candidate> perWall = new ArrayList<>();
        for (List<Candidate> wall : byWall.values()) {
            perWall.add(wall.get(pick(wall, random)));
        }
        MineRound.Gallery gallery = perWall.get(pick(perWall, random)).gallery();
        chosen.add(gallery);
        remaining.removeIf(candidate -> candidate.gallery().direction() == gallery.direction()
                || conflicts(feet, gallery, candidate.gallery()));
    }

    private static int pick(List<Candidate> candidates, Random random) {
        int total = candidates.stream().mapToInt(Candidate::weight).sum();
        int roll = random.nextInt(total);
        for (int index = 0; index < candidates.size() - 1; index++) {
            roll -= candidates.get(index).weight();
            if (roll < 0) {
                return index;
            }
        }
        return candidates.size() - 1;
    }

    private static boolean conflicts(ColonyPos feet, MineRound.Gallery first, MineRound.Gallery second) {
        return cutsSupport(feet, first, second) || cutsSupport(feet, second, first);
    }

    private static boolean cutsSupport(ColonyPos feet, MineRound.Gallery cut, MineRound.Gallery other) {
        MineRound passage = new MineRound(feet, List.of(other), false);
        for (int row = 1; row <= cut.length(); row++) {
            for (int lane = -1; lane <= 1; lane++) {
                for (int height = 0; height < MineShaft.HEADROOM; height++) {
                    if (passage.supports(cut.cell(feet, row, lane, height))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
