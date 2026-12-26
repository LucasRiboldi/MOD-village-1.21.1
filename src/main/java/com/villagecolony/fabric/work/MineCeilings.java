package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.core.construction.model.ColonyEdits;

import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * O teto e o chão da mina fecham também onde ela cruzou uma caverna — Regra 566. A casca (Regra 427) só vai em volta da
 * célula que o mineiro corta; a célula que já era vão nunca é cortada, e a fenda acima dela ficava aberta.
 *
 * <p>A parede do salão fecha quando o vão dela dá numa caverna (Regra 659, {@link MineHallWalls}); a que foi cavada de
 * propósito por quem o alarga fica aberta (Regra 193). Com um aldeão da mina
 * perdido a até {@value #NEAR} blocos e com volta a pé, a parede e o teto esperam ele voltar ({@link MineWalk#wayBack}); o piso
 * não espera (Regra 748).
 */
final class MineCeilings {

    /** Quantas células uma passagem confere; a conferência seguinte continua de onde esta parou. */
    static final int CELLS = 768;

    private static final int NEAR = 16;

    private record Span(MineShaft shaft, int from, int to) {
    }

    private record Cell(MineShaft shaft, int index) {
    }

    private static final Map<Mine, Integer> CURSOR = new WeakHashMap<>();

    static {
        ServerMemory.register(MineCeilings.class, CURSOR::clear);
    }

    private MineCeilings() {
    }

    /** Uma passagem. Devolve quantos vãos fechou. */
    static int close(ServerWorld world, Mine mine) {
        List<Span> spans = spans(mine);
        int total = spans.stream().mapToInt(span -> span.to() - span.from()).sum();
        if (total == 0) {
            return 0;
        }

        int start = CURSOR.getOrDefault(mine, 0) % total;
        int looks = Math.min(CELLS, total);
        List<BlockPos> holes = new ArrayList<>();
        Set<BlockPos> floors = new HashSet<>();
        MineHallWalls walls = new MineHallWalls(world, mine);
        for (int look = 0; look < looks; look++) {
            collect(world, cellAt(spans, (start + look) % total), walls, holes, floors);
        }
        CURSOR.put(mine, (start + looks) % total);
        if (holes.isEmpty() || (MineAnnexes.touch(world, mine, holes) > 0)) {
            return 0; // A estrutura encostada entrou no mapa (Regra 558): a próxima passagem confere de novo.
        }

        List<? extends VillagerEntity> lost = lostOf(world, mine);
        int closed = 0;
        for (BlockPos at : holes) {
            var wall = MineShell.wallFor(world, at, world.getBlockState(at));
            if (wall.isEmpty() || (!floors.contains(at) && isNear(lost, at))
                    || !world.canPlace(wall.get().getDefaultState(), at, ShapeContext.absent())) {
                continue;
            }
            ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
            world.setBlockState(at, wall.get().getDefaultState());
            closed++;
        }
        if (closed > 0) {
            VillageColonyMod.LOGGER.info("VC_MINE_CEILING mine={} closed={} first={} rule=566,659",
                    mine.id().toString().substring(0, 8), closed, holes.getFirst().toShortString());
        }
        return closed;
    }

    /**
     * Os aldeões fora da mina, na fenda ou na caverna que ela cruzou, que ainda voltam a pé (Regra 565). Quem caiu onde não
     * há volta não segura o vão aberto, por onde os outros cairiam: ele sai cavando (Regra 680).
     */
    static List<? extends VillagerEntity> lostOf(ServerWorld world, Mine mine) {
        return world.getEntitiesByType(EntityType.VILLAGER, villager -> MineWalk.isLost(world, mine, villager.getBlockPos())
                && MineWalk.wayBack(world, mine, villager.getBlockPos()).isPresent());
    }

    static boolean isNear(List<? extends VillagerEntity> lost, BlockPos at) {
        return lost.stream().anyMatch(villager -> villager.getBlockPos().isWithinDistance(at, NEAR));
    }

    /** O vão em cima e embaixo de uma célula aberta da mina, quando ele é ar ou líquido, e o da parede do salão na caverna. */
    private static void collect(ServerWorld world, Cell cell, MineHallWalls walls, List<BlockPos> holes,
            Set<BlockPos> floors) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(cell.shaft().positionAt(cell.index()));
        if (!world.isChunkLoaded(at) || !MineRock.isOpenSpace(world, at, world.getBlockState(at))) {
            return;
        }
        for (BlockPos near : List.of(at.up(), at.down())) {
            BlockState state = world.getBlockState(near);
            if ((state.isAir() || !state.getFluidState().isEmpty())
                    && MineShell.wallFor(world, near, state).isPresent()) {
                holes.add(near);
                if (near.getY() < at.getY()) {
                    floors.add(near);
                }
            }
        }
        if (cell.index() >= cell.shaft().shared()) {
            walls.collect(at, cell.shaft().hallFloor(), holes);
        }
    }

    private static Cell cellAt(List<Span> spans, int index) {
        int left = index;
        for (Span span : spans) {
            int size = span.to() - span.from();
            if (left < size) {
                return new Cell(span.shaft(), span.from() + left);
            }
            left -= size;
        }
        throw new IllegalArgumentException("Index past the spans: " + index);
    }

    /** A escadaria e os salões circulares já cavados; a descida reta da boca, que pode ser a céu aberto, fica de fora. */
    private static List<Span> spans(Mine mine) {
        List<Span> spans = new ArrayList<>();
        for (MineShaft stage : mine.graph().previousStages()) {
            if (!stage.isCircle()) {
                continue;
            }
            spans.add(new Span(stage, belowTheRun(stage), stage.armEnd()));
            MineShaft arm = stage;
            for (int side = 1; side < Mine.ARMS && MineGraph.hasHalls(stage); side++) {
                arm = arm.turned();
                spans.add(new Span(arm, arm.shared(), arm.armEnd()));
            }
        }
        if (mine.shaft().isCircle()) {
            for (var arm : mine.arms()) {
                MineShaft shaft = arm.shaft();
                int from = arm == mine.arm(0) ? belowTheRun(shaft) : shaft.shared();
                int to = Math.min(arm.opened(), shaft.armEnd()); // Regra 748
                if (to > from) {
                    spans.add(new Span(shaft, from, to));
                }
            }
        }
        return spans;
    }

    private static int belowTheRun(MineShaft shaft) {
        return shaft.run() * MineShaft.STAIR_STEP_BLOCKS;
    }
}
