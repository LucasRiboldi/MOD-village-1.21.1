package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineArm;
import com.villagecolony.core.construction.model.MineBunker;
import com.villagecolony.core.construction.model.MinePlan;
import com.villagecolony.core.construction.model.MineRound;
import com.villagecolony.core.construction.model.MineSpine;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.Side;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.fabric.content.ModContent;
import com.villagecolony.fabric.integration.MineFlooding;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * A ronda segura ganha prioridade sobre o próximo painel da descida principal (ADR-042 D2 e D7). Ela sai das paredes
 * dos salões, nunca da escada, e fica a {@link MineStairZone#CLEARANCE} blocos dela (Regra 423).
 */
final class MineRounds {

    /** A resposta de {@link #stairIdles} por mina, válida no tique em que foi dada. */
    private static final Map<UUID, long[]> IDLE_ANSWERS = new HashMap<>();

    static final int RETRY_TICKS = 100;
    private static final Map<Mine, Map<ColonyPos, Long>> NEXT_CHECK = new WeakHashMap<>();

    static {
        com.villagecolony.core.type.ServerMemory.register(MineRounds.class, () -> {
            IDLE_ANSWERS.clear();
            NEXT_CHECK.clear();
        });
    }

    private MineRounds() {
    }

    /**
     * Regras 423 e 425: cada salão aberto do ramal tem uma rede por parede ({@link MineSpine}), na ordem de
     * {@link Side#values()}: o corredor sai do meio da parede, para fora do salão, e as galerias saem do corredor. O
     * salão do nível é do ramal zero; o salão de cada ramal é dele.
     */
    static Optional<BlockPos> next(ServerWorld world, Mine mine, MineArm arm) {
        MineShaft shaft = arm.shaft();
        if (shaft.isRamp()) {
            return Optional.empty();
        }
        boolean armZero = arm == mine.arm(0);

        for (int[] hall : MineStairZone.halls(shaft)) {
            if (arm.cut() < hall[1]) {
                break;
            }
            if (!armZero && hall[0] < shaft.shared()) {
                continue;
            }
            ColonyPos center = MineStairZone.hallCenter(shaft, hall[0], hall[1]);
            if (armZero && hall[0] == shaft.carved() && !MineBunkers.atMainHall(world, mine, center)) {
                continue; // A rede espera a parede do bunker carregar (Regra 434).
            }
            if (mine.isDescending()) {
                continue; // Regra 692: a rede espera a escada chegar ao fundo.
            }
            Optional<BlockPos> target = hallNetwork(world, mine, center);
            if (target.isPresent()) {
                return target;
            }
        }
        return Optional.empty();
    }

    /** A rede do salão de centro {@code center}, no nível de agora ou num de cima (Regras 425 e 564). */
    static Optional<BlockPos> hallNetwork(ServerWorld world, Mine mine, ColonyPos center) {
        if (!isHallOpen(world, center)) {
            return Optional.empty();
        }
        for (Side side : Side.values()) {
            Optional<BlockPos> target = nextInPieces(world, mine, piecesFrom(mine, atWall(center, side), side));
            if (target.isPresent()) {
                return target;
            }
        }
        return Optional.empty();
    }

    /** Se dá para ficar de pé no meio do salão: é por ele que se chega à rede. */
    static boolean isHallOpen(ServerWorld world, ColonyPos center) {
        return walkable(world, MinecraftTypeAdapter.toBlockPos(center));
    }

    /** A próxima pedra destas peças, na ordem de cavar; a peça pronta fecha e a bloqueada espera. */
    static Optional<BlockPos> nextInPieces(ServerWorld world, Mine mine, List<MineRound> pieces) {
        long now = world.getTime();
        Map<ColonyPos, Long> checks = NEXT_CHECK.computeIfAbsent(mine, key -> new HashMap<>());
        for (MineRound round : pieces) {
            if (round.galleries().isEmpty() || now < checks.getOrDefault(round.feet(), Long.MIN_VALUE)) {
                continue;
            }
            // Saves anteriores podiam fechar uma ronda bloqueada. A primeira leitura confere o piso real.
            if (round.closed() && complete(world, round)) {
                checks.put(round.feet(), Long.MAX_VALUE);
                continue;
            }
            if (!isReached(world, pieces.getFirst(), round)) {
                continue; // Regra 632: a galeria espera o corredor chegar nela.
            }
            Optional<BlockPos> target = nextInRound(world, mine, round);
            if (target.isPresent()) {
                checks.remove(round.feet());
                if (round.closed()) {
                    mine.graph().recordRound(new MineRound(round.feet(), round.galleries(), false));
                }
                return target;
            }
            if (complete(world, round)) {
                VillageColonyMod.LOGGER.info("VC_MINE_ROUND_END mine={} depth=hall at={} status=complete",
                        mine.id(), round.feet());
                logShape(world, mine, round);
                mine.graph().recordRound(round.finish());
                checks.put(round.feet(), Long.MAX_VALUE);
            } else if (checks.put(round.feet(), now + RETRY_TICKS) == null) {
                VillageColonyMod.LOGGER.info("VC_MINE_ROUND_WAIT mine={} depth=hall at={} retry={} status=blocked",
                        mine.id(), round.feet(), RETRY_TICKS);
            }
        }
        return Optional.empty();
    }

    /**
     * Regra 632: a galeria lateral só é cavada depois que o corredor chegou até ela a pé. Cavada antes, de longe, ela
     * vira um bolsão fechado atrás da rocha, e o mineiro passa a mirar pedras que ninguém alcança.
     */
    private static boolean isReached(ServerWorld world, MineRound corridor, MineRound round) {
        if (corridor.feet().equals(round.feet()) || corridor.galleries().isEmpty()) {
            return true;
        }
        MineRound.Gallery main = corridor.galleries().getFirst();
        for (int row = 1; row <= main.length(); row++) {
            ColonyPos at = main.cell(corridor.feet(), row, 0, 0);
            if (!walkable(world, MinecraftTypeAdapter.toBlockPos(at))) {
                return false;
            }
            if (at.equals(round.feet())) {
                return true;
            }
        }
        return false;
    }

    /**
     * A rede gravada que sai de {@code wall} para {@code side}: da parede do salão, ou do fim do corredor que ela alonga
     * (Regra 606). A primeira vez, planejada e gravada inteira; sem espinha, fica uma peça vazia, para não ser planejada
     * de novo.
     */
    static List<MineRound> piecesFrom(Mine mine, ColonyPos wall, Side side) {
        if (mine.graph().roundAt(wall).isEmpty()) {
            List<MineRound> planned = MineSpine.plan(wall, side, freeRows(mine));
            if (planned.isEmpty()) {
                mine.graph().recordRound(new MineRound(wall, List.of(), true));
            }
            planned.forEach(mine.graph()::recordRound);
            VillageColonyMod.LOGGER.info("VC_MINE_SPINE mine={} at={} side={} main={} branches={} rule=425",
                    mine.id(), wall, side, planned.isEmpty() ? 0 : planned.getFirst().galleries().getFirst().length(),
                    Math.max(0, planned.size() - 1));
        }
        List<MineRound> pieces = new ArrayList<>();
        for (ColonyPos feet : MineSpine.pieceFeet(wall, side)) {
            mine.graph().roundAt(feet).ifPresent(pieces::add);
        }
        return pieces;
    }

    /**
     * Numa peça da rede gravada (Regra 425), não acima da entrada do nível: o mineiro e a pedra ali estão no nível,
     * mesmo além do alcance dele ({@code MineEntrance.LEVEL_REACH}).
     */
    static boolean inNetwork(Mine mine, BlockPos at, BlockPos levelEntry) {
        if (at.getY() > levelEntry.getY() + 2) {
            return false;
        }
        ColonyPos cell = MinecraftTypeAdapter.toColonyPos(at);
        return mine.graph().rounds().stream().anyMatch(round -> round.contains(cell));
    }

    static ColonyPos atWall(ColonyPos center, Side side) {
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

    /**
     * A espinha da parede {@code side} deste salão (Regra 425), cortada antes da escada (folga da Regra 423), de toda
     * célula planejada deste nível e do seguinte, e do piso que segura uma delas.
     */
    static List<MineRound> spineAtWall(ServerWorld world, Mine mine, ColonyPos center, Side side) {
        return MineSpine.plan(atWall(center, side), side, freeRows(mine));
    }

    private record Reservations(Set<ColonyPos> cuts, Set<ColonyPos> floors, Set<ColonyPos> clearance) { }

    /** A planta inteira do bunker respeita os cortes e apoios deste nível e do seguinte (Regra 434). */
    static boolean fits(Mine mine, MineBunker bunker) {
        Reservations space = reservations(mine);
        return bunker.volume().stream().noneMatch(cell -> space.cuts.contains(cell) || space.floors.contains(cell)
                || space.clearance.contains(cell));
    }

    /**
     * As fileiras da sala que sai da própria escada (Regra 782): as primeiras do corredor cruzam a folga dela, e todas têm
     * {@value MinePlan#COVER} blocos de chão por cima da altura livre.
     */
    static MineSpine.RowCheck rowsBesideTheStair(ServerWorld world, Mine mine) {
        Reservations space = reservations(mine);
        Set<ColonyPos> stair = MineStairZone.stairCells(mine);
        return (feet, gallery, row) -> isCovered(world, feet, gallery, row) && rowIsFree(feet, gallery, row, space.floors,
                stair.contains(feet) && row <= MineStairZone.CLEARANCE ? Set.of() : space.clearance, space.cuts);
    }

    private static boolean isCovered(ServerWorld world, ColonyPos feet, MineRound.Gallery gallery, int row) {
        for (int lane = -1; lane <= 1; lane++) {
            ColonyPos cell = gallery.cell(feet, row, lane, MineShaft.HEADROOM + MinePlan.COVER - 1);
            if (world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, cell.x(), cell.z()) - 1 < cell.y()) {
                return false;
            }
        }
        return true;
    }

    private static MineSpine.RowCheck freeRows(Mine mine) {
        Reservations space = reservations(mine);
        return (feet, gallery, row) -> rowIsFree(feet, gallery, row, space.floors, space.clearance, space.cuts);
    }

    private static Reservations reservations(Mine mine) {
        Set<ColonyPos> reservedCuts = new HashSet<>(mine.plannedCells());
        reservedCuts.addAll(mine.graph().previousCells());
        MineShaft next = mine.shaft().deepened();
        for (int index = 0; index < Mine.ARMS; index++) {
            reservedCuts.addAll(next.plannedCells());
            next = next.turned();
        }
        Set<ColonyPos> keepOut = MineStairZone.around(mine);
        // A rede passa a um bloco do bunker, nunca encostada (Regra 434): a casca dela não fecha a sala.
        for (MineBunker bunker : mine.graph().bunkers()) {
            keepOut.addAll(bunker.volume());
        }
        return new Reservations(reservedCuts, protectedFloors(mine, reservedCuts), keepOut);
    }

    private static boolean rowIsFree(ColonyPos feet, MineRound.Gallery gallery, int row, Set<ColonyPos> floors,
            Set<ColonyPos> keepOut, Set<ColonyPos> reservedCuts) {
        for (int lane = -1; lane <= 1; lane++) {
            if (reservedCuts.contains(gallery.cell(feet, row, lane, -1))
                    || reservedCuts.contains(gallery.cell(feet, row, lane, MineShaft.HEADROOM))) {
                return false;
            }
            for (int height = 0; height < MineShaft.HEADROOM; height++) {
                ColonyPos cell = gallery.cell(feet, row, lane, height);
                if (floors.contains(cell) || keepOut.contains(cell) || (row > 1 && reservedCuts.contains(cell))) {
                    return false;
                }
            }
        }
        return true;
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

    /**
     * A forma real da peça ao fechar (Regra 448): quantas fileiras ela planeja, quantas estão abertas em 3 x 3 e
     * quantas tochas de parede ela tem.
     */
    private static void logShape(ServerWorld world, Mine mine, MineRound round) {
        int rows = 0;
        int open = 0;

        for (MineRound.Gallery gallery : round.galleries()) {
            for (int row = 1; row <= gallery.length(); row++) {
                rows++;
                if (rowIsOpen(world, round.feet(), gallery, row)) {
                    open++;
                }
            }
        }

        long torches = round.lights().stream().filter(light -> world.getBlockState(
                MinecraftTypeAdapter.toBlockPos(light.at())).isOf(ModContent.COLONY_WALL_TORCH)).count();
        VillageColonyMod.LOGGER.info("VC_MINE_SHAPE mine={} at={} galleries={} rows={} open3x3={} torches={}/{} rule=448",
                mine.id(), round.feet(), round.galleries().size(), rows, open, torches, round.lights().size());
    }

    private static Optional<BlockPos> nextInRound(ServerWorld world, Mine mine, MineRound round) {
        MineCasing casing = new MineCasing(world, mine, 0);
        try {
            return nextInRound(world, mine, round, casing);
        } finally {
            casing.log("step");
        }
    }

    private static Optional<BlockPos> nextInRound(ServerWorld world, Mine mine, MineRound round, MineCasing casing) {
        for (MineRound.Gallery gallery : round.galleries()) {
            for (int row = 1; row <= gallery.length(); row++) {
                Set<ColonyPos> floors = mine.graph().stairFloors();
                if (!safeRow(world, round.feet(), gallery, row, floors)
                        && !(casing.around(round.feet(), gallery, row)
                        && safeRow(world, round.feet(), gallery, row, floors))) {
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
