package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A ronda segura ganha prioridade sobre o próximo painel da descida principal (ADR-042 D2 e D7). Ela sai das paredes
 * dos salões, nunca da escada, e fica a {@link MineStairZone#CLEARANCE} blocos dela (Regra 423).
 */
final class MineRounds {

    /** A resposta de {@link #stairIdles} por mina, válida no tique em que foi dada. */
    private static final Map<UUID, long[]> IDLE_ANSWERS = new HashMap<>();

    static {
        com.villagecolony.core.type.ServerMemory.register(MineRounds.class, IDLE_ANSWERS::clear);
    }

    private MineRounds() {
    }

    /**
     * Regra 423: cada salão aberto do ramal zero dá uma ronda por parede, de fora para dentro da ordem de
     * {@link Side#values()}; a galeria sai do meio da parede, para fora do salão.
     */
    static Optional<BlockPos> next(ServerWorld world, Mine mine, MineArm arm) {
        MineShaft shaft = arm.shaft();
        if (shaft.isRamp() || arm != mine.arm(0)) {
            return Optional.empty();
        }

        for (int[] hall : MineStairZone.halls()) {
            if (arm.cut() < hall[1]) {
                break;
            }
            ColonyPos center = MineStairZone.hallCenter(shaft, hall[0], hall[1]);
            if (!walkable(world, MinecraftTypeAdapter.toBlockPos(center))) {
                continue;
            }
            Optional<BlockPos> target = hallRound(world, mine, center);
            if (target.isPresent()) {
                return target;
            }
        }
        return Optional.empty();
    }

    private static Optional<BlockPos> hallRound(ServerWorld world, Mine mine, ColonyPos center) {
        int floorY = center.y() - 1;
        MineRound round = mine.graph().roundAt(floorY).orElse(null);
        Optional<Side> wall = round == null ? Optional.empty() : wallOf(center, round.feet());
        if (round != null && wall.isEmpty()) {
            // Ronda de outro desenho no mesmo piso: o salão começa do zero.
            round = null;
        }
        for (int tried = 0; tried <= Side.values().length; tried++) {
            if (round == null || round.closed()) {
                Optional<Side> side = nextWall(wall);
                if (side.isEmpty()) {
                    return Optional.empty();
                }
                wall = side;
                round = planAtWall(world, mine, center, side.get());
                mine.graph().recordRound(round);
                VillageColonyMod.LOGGER.info("VC_MINE_ROUND mine={} depth=hall at={} galleries={} pieces={} status={}"
                                + " rule=423", mine.id(), round.feet(), round.galleries().size(), round.galleries(),
                        round.galleries().isEmpty() ? "no_safe_wall" : "planned");
            }
            Optional<BlockPos> target = nextInRound(world, mine, round);
            if (target.isPresent()) {
                return target;
            }
            VillageColonyMod.LOGGER.info("VC_MINE_ROUND_END mine={} depth=hall at={} status={}", mine.id(),
                    round.feet(), complete(world, round) ? "complete" : "blocked");
            round = round.finish();
            mine.graph().recordRound(round);
        }
        return Optional.empty();
    }

    private static Optional<Side> wallOf(ColonyPos center, ColonyPos feet) {
        for (Side side : Side.values()) {
            if (feet.equals(atWall(center, side))) {
                return Optional.of(side);
            }
        }
        return Optional.empty();
    }

    private static Optional<Side> nextWall(Optional<Side> done) {
        List<Side> walls = List.of(Side.values());
        int next = done.map(side -> walls.indexOf(side) + 1).orElse(0);
        return next < walls.size() ? Optional.of(walls.get(next)) : Optional.empty();
    }

    private static ColonyPos atWall(ColonyPos center, Side side) {
        int half = MineShaft.HALL_SIDE / 2;
        return new ColonyPos(center.x() + side.offsetX() * half, center.y(), center.z() + side.offsetZ() * half);
    }

    /**
     * Regra 421 com a 423: com a escada esperando, o mineiro cava as rondas dos salões já abertos. A coleta de pedra
     * só fica suspensa se nenhum salão tem ronda com pedra.
     */
    static Optional<BlockPos> waiting(ServerWorld world, Mine mine, MineArm arm) {
        if (MineStairBypass.waitingIndex(mine).isEmpty()) {
            return Optional.empty();
        }
        return next(world, mine, arm);
    }

    /**
     * Se a escada desta mina espera e nenhuma ronda de salão tem pedra: só então a coleta de pedra fica suspensa
     * (Regra 421). A resposta vale pelo tique.
     */
    static boolean stairIdles(ServerWorld world, Mine mine) {
        if (!MineStairBypass.waits(world, mine)) {
            return false;
        }
        long now = world.getTime();
        long[] answer = IDLE_ANSWERS.get(mine.id());
        if (answer != null && answer[0] == now) {
            return answer[1] != 0;
        }
        boolean idles = waiting(world, mine, mine.arm(0)).isEmpty();
        IDLE_ANSWERS.put(mine.id(), new long[] {now, idles ? 1 : 0});
        return idles;
    }

    static MineRound planAtWall(ServerWorld world, Mine mine, ColonyPos center, Side side) {
        Set<ColonyPos> reservedCuts = new HashSet<>(mine.plannedCells());
        MineShaft next = mine.shaft().deepened();
        for (int index = 0; index < Mine.ARMS; index++) {
            reservedCuts.addAll(next.plannedCells());
            next = next.turned();
        }
        Set<ColonyPos> keepOut = protectedFloors(mine, reservedCuts);
        keepOut.addAll(MineStairZone.around(mine));
        ColonyPos feet = atWall(center, side);
        List<MineRound.Gallery> galleries = MineGalleryPlanner.plan(world, feet, keepOut, reservedCuts,
                MineGalleryPlanner.orePriority(world, mine), true, mine.id().getLeastSignificantBits(),
                EnumSet.of(side));
        return new MineRound(feet, galleries, false);
    }

    private static boolean walkable(ServerWorld world, BlockPos at) {
        return loaded(world, at) && loaded(world, at.down()) && loaded(world, at.up(2))
                && solid(world, at.down()) && open(world, at) && open(world, at.up()) && open(world, at.up(2));
    }

    private static Set<ColonyPos> protectedFloors(Mine mine, Set<ColonyPos> reservedCuts) {
        Set<ColonyPos> support = new HashSet<>(mine.graph().stairFloors());
        for (ColonyPos at : reservedCuts) {
            ColonyPos below = new ColonyPos(at.x(), at.y() - 1, at.z());
            if (!reservedCuts.contains(below)) {
                support.add(below);
            }
        }
        return support;
    }

    static List<MineRound.Gallery> plan(ServerWorld world, ColonyPos feet, Set<ColonyPos> protectedFloors) {
        return MineGalleryPlanner.plan(world, feet, protectedFloors, Set.of(), state -> 1, false, 0);
    }

    private static boolean complete(ServerWorld world, MineRound round) {
        for (MineRound.Gallery gallery : round.galleries()) {
            for (int row = 1; row <= gallery.length(); row++) {
                if (!safeRow(world, round.feet(), gallery, row, Set.of())
                        || !rowIsOpen(world, round.feet(), gallery, row)) {
                    return false;
                }
            }
        }
        return !round.galleries().isEmpty();
    }

    private static Optional<BlockPos> nextInRound(ServerWorld world, Mine mine, MineRound round) {
        for (MineRound.Gallery gallery : round.galleries()) {
            for (int row = 1; row <= gallery.length(); row++) {
                if (!safeRow(world, round.feet(), gallery, row, mine.graph().stairFloors())) {
                    break;
                }
                Optional<BlockPos> target = reachableRock(world, mine, round.feet(), gallery, row);
                if (target.isPresent()) {
                    return target;
                }
                if (!rowIsOpen(world, round.feet(), gallery, row)) {
                    break;
                }
            }
        }
        return Optional.empty();
    }

    private static Optional<BlockPos> reachableRock(
            ServerWorld world, Mine mine, ColonyPos feet, MineRound.Gallery gallery, int row) {
        for (int lane : new int[] {0, -1, 1}) {
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                BlockPos cell = MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, row, lane, height));
                if (MineRock.isDiggableRock(world, mine, cell) && !MineMarks.isOutOfReach(world, cell)
                        && !MineVein.nowhereToStand(world, cell)) {
                    return Optional.of(cell);
                }
            }
        }
        return Optional.empty();
    }

    private static boolean rowIsOpen(ServerWorld world, ColonyPos feet, MineRound.Gallery gallery, int row) {
        for (int lane = -1; lane <= 1; lane++) {
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                if (!open(world, MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, row, lane, height)))) {
                    return false;
                }
            }
        }
        return true;
    }

    static boolean safeRow(ServerWorld world, ColonyPos feet, MineRound.Gallery gallery,
                           int row, Set<ColonyPos> protectedFloors) {
        for (int lane = -1; lane <= 1; lane++) {
            BlockPos base = MinecraftTypeAdapter.toBlockPos(gallery.cell(feet, row, lane, 0));
            if (!loaded(world, base.down()) || !loaded(world, base.up(MineShaft.HEADROOM))
                    || !solid(world, base.down()) || !solid(world, base.up(MineShaft.HEADROOM))) {
                return false;
            }
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                ColonyPos planned = gallery.cell(feet, row, lane, height);
                BlockPos cell = base.up(height);
                if (protectedFloors.contains(planned) || !safeCell(world, cell)) {
                    return false;
                }
            }
        }
        return true;
    }

    static boolean safeCell(ServerWorld world, BlockPos cell) {
        for (Direction direction : Direction.Type.HORIZONTAL) {
            if (!loaded(world, cell.offset(direction))) {
                return false;
            }
        }
        return (open(world, cell) || MineRock.isDiggableRock(world, cell))
                && !MineFlooding.holdsBackFluid(world, cell) && !MineSettling.looseAbove(world, cell);
    }

    static boolean open(ServerWorld world, BlockPos cell) {
        BlockState state = world.getBlockState(cell);
        return state.getFluidState().isEmpty() && state.getCollisionShape(world, cell).isEmpty();
    }

    static boolean solid(ServerWorld world, BlockPos cell) {
        BlockState state = world.getBlockState(cell);
        return state.getFluidState().isEmpty() && state.isFullCube(world, cell);
    }

    static boolean loaded(ServerWorld world, BlockPos cell) {
        return world.isInBuildLimit(cell) && world.isChunkLoaded(cell);
    }
}
