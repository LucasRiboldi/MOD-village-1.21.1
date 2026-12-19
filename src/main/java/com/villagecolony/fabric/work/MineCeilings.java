package com.villagecolony.fabric.work;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.construction.model.Mine;
import com.villagecolony.core.construction.model.MineGraph;
import com.villagecolony.core.construction.model.MineShaft;
import com.villagecolony.core.type.ColonyPos;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.adapter.MinecraftTypeAdapter;
import com.villagecolony.core.construction.model.ColonyEdits;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * O teto e o chão da mina fecham também onde ela cruzou uma caverna — Regra 566. A casca (Regra 427) só vai em volta da
 * célula que o mineiro corta; a célula que já era vão nunca é cortada, e a fenda acima dela ficava aberta.
 *
 * <p>Só em cima e embaixo: a parede do salão é cavada de propósito por quem o alarga (Regra 193). Com um aldeão da mina
 * perdido a até {@value #NEAR} blocos, o vão espera ele voltar ({@link MineWalk#wayBack}).
 */
final class MineCeilings {

    /** Quantas células uma passagem confere; a conferência seguinte continua de onde esta parou. */
    static final int CELLS = 768;

    private static final int NEAR = 16;

    private record Span(MineShaft shaft, int from, int to) {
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
        for (int look = 0; look < looks; look++) {
            collect(world, cellAt(spans, (start + look) % total), holes);
        }
        CURSOR.put(mine, (start + looks) % total);
        if (holes.isEmpty() || (MineAnnexes.touch(world, mine, holes) > 0)) {
            return 0; // A estrutura encostada entrou no mapa (Regra 558): a próxima passagem confere de novo.
        }

        List<? extends VillagerEntity> lost = world.getEntitiesByType(EntityType.VILLAGER,
                villager -> MineWalk.isLost(world, mine, villager.getBlockPos()));
        int closed = 0;
        for (BlockPos at : holes) {
            var wall = MineShell.wallFor(world, at, world.getBlockState(at));
            if (wall.isEmpty() || lost.stream().anyMatch(villager -> villager.getBlockPos().isWithinDistance(at, NEAR))) {
                continue;
            }
            ColonyEdits.remember(MinecraftTypeAdapter.toColonyPos(at));
            world.setBlockState(at, wall.get().getDefaultState());
            closed++;
        }
        if (closed > 0) {
            VillageColonyMod.LOGGER.info("VC_MINE_CEILING mine={} closed={} first={} rule=566",
                    mine.id().toString().substring(0, 8), closed, holes.getFirst().toShortString());
        }
        return closed;
    }

    /** O vão em cima e embaixo de uma célula aberta da mina, quando ele é ar ou líquido. */
    private static void collect(ServerWorld world, ColonyPos cell, List<BlockPos> holes) {
        BlockPos at = MinecraftTypeAdapter.toBlockPos(cell);
        if (!world.isChunkLoaded(at) || !MineRock.isOpenSpace(world, at, world.getBlockState(at))) {
            return;
        }
        for (BlockPos near : List.of(at.up(), at.down())) {
            BlockState state = world.getBlockState(near);
            if ((state.isAir() || !state.getFluidState().isEmpty())
                    && MineShell.wallFor(world, near, state).isPresent()) {
                holes.add(near);
            }
        }
    }

    private static ColonyPos cellAt(List<Span> spans, int index) {
        int left = index;
        for (Span span : spans) {
            int size = span.to() - span.from();
            if (left < size) {
                return span.shaft().positionAt(span.from() + left);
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
            for (int side = 1; side < Mine.ARMS && MineGraph.isStoneLevel(stage); side++) {
                arm = arm.turned();
                spans.add(new Span(arm, arm.shared(), arm.armEnd()));
            }
        }
        if (mine.shaft().isCircle()) {
            for (var arm : mine.arms()) {
                MineShaft shaft = arm.shaft();
                int from = arm == mine.arm(0) ? belowTheRun(shaft) : shaft.shared();
                int to = Math.min(arm.cut(), shaft.armEnd());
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
