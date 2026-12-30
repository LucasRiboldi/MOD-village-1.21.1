package com.villagecolony.fabric.integration;

import com.villagecolony.VillageColonyMod;
import com.villagecolony.core.type.ServerMemory;
import com.villagecolony.fabric.brain.MineArea;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A cama de que um adulto sai a pé — Regra 779. A cama vale quando, dela ou de um lugar encostado nela, um corpo de dois blocos
 * chega ao ar livre a {@value #AWAY} blocos dali, passando por porta, portão, alçapão e escada de mão. A casa soterrada não
 * passa: a criança cabe no vão que sobrou, cresce ali e sufoca. A cama sem saída perde o dono, não recebe outro e sai da conta
 * de camas da vila. A do bunker é da mina e não entra (ADR-077).
 */
public final class BedExit {

    /** A que distância da cama o ar livre conta como saída: o buraco no telhado em cima dela não é. */
    static final int AWAY = 4;

    /** Quantos blocos livres, dos pés para cima, fazem o ar livre. */
    private static final int SKY = 6;

    /** Lugares olhados até se dar por certo que há saída: nenhuma casa fechada tem tantos. */
    static final int ENOUGH = 400;

    /** Por quanto tempo a resposta serve, em tiques; cada cama com o fim dela. */
    static final int KEEP = 1_200;

    /** A queda que o aldeão aceita num passo. */
    private static final int DROP = 3;

    private record Answer(boolean open, long at, long until) {
    }

    private static final Map<BlockPos, Answer> KNOWN = new HashMap<>();

    static {
        ServerMemory.register(BedExit.class, BedExit::clearAll);
    }

    private BedExit() {
    }

    /** Se um adulto sai a pé desta cama, pela cabeceira; o que não está carregado não se julga. */
    public static boolean isOpen(ServerWorld world, BlockPos head) {
        long now = world.getTime();
        Answer known = KNOWN.get(head);

        if (known != null && now >= known.at && now < known.until) {
            return known.open;
        }

        boolean open = MineArea.isBunkerBed(head) || walksOut(world, head);

        if (!open && (known == null || known.open)) {
            VillageColonyMod.LOGGER.info("VC_SEALED_BED bed={} event=NO_WAY_OUT rule=779", head.toShortString());
        }

        KNOWN.put(head.toImmutable(), new Answer(open, now, now + KEEP / 2 + Math.floorMod(head.hashCode(), KEEP / 2)));

        return open;
    }

    private static boolean walksOut(ServerWorld world, BlockPos head) {
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();

        for (BlockPos start : starts(world, head)) {
            if (!world.isChunkLoaded(start)) {
                return true;
            }
            if (stands(world, start) && seen.add(start)) {
                open.add(start);
            }
        }

        while (!open.isEmpty()) {
            BlockPos at = open.poll();

            if (seen.size() >= ENOUGH || (isAway(head, at) && isOutdoors(world, at))) {
                return true;
            }

            for (BlockPos next : steps(world, at)) {
                if (!world.isChunkLoaded(next)) {
                    return true;
                }
                if (!seen.contains(next) && stands(world, next)) {
                    seen.add(next);
                    open.add(next);
                }
            }
        }

        return false;
    }

    /** Em cima da cama e no chão encostado nas duas metades dela. */
    private static List<BlockPos> starts(ServerWorld world, BlockPos head) {
        List<BlockPos> starts = new ArrayList<>();
        BlockState bed = world.getBlockState(head);
        BlockPos foot = bed.getBlock() instanceof BedBlock ? head.offset(bed.get(BedBlock.FACING).getOpposite()) : head;

        for (BlockPos half : List.of(head, foot)) {
            starts.add(half.up());

            for (Direction side : Direction.Type.HORIZONTAL) {
                starts.add(half.offset(side));
                starts.add(half.offset(side).up());
            }
        }

        return starts;
    }

    private static List<BlockPos> steps(ServerWorld world, BlockPos at) {
        List<BlockPos> steps = new ArrayList<>();
        boolean headroom = passes(world, at.up(2));

        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos beside = at.offset(side);

            if (headroom) {
                steps.add(beside.up());
            }
            for (int drop = 0; drop <= DROP && passes(world, beside.down(drop)) && passes(world, beside.up()); drop++) {
                steps.add(beside.down(drop));
            }
        }

        if (isLadder(world, at) || isLadder(world, at.up())) {
            steps.add(at.up());
        }
        if (isLadder(world, at.down())) {
            steps.add(at.down());
        }

        return steps;
    }

    /** Se um adulto fica de pé aqui: dois blocos livres e secos, sobre chão ou numa escada de mão. */
    private static boolean stands(ServerWorld world, BlockPos at) {
        BlockPos floor = at.down();

        return passes(world, at) && passes(world, at.up()) && world.getFluidState(at).isEmpty()
                && (isLadder(world, at) || isLadder(world, floor)
                        || !world.getBlockState(floor).getCollisionShape(world, floor).isEmpty());
    }

    private static boolean passes(ServerWorld world, BlockPos at) {
        BlockState state = world.getBlockState(at);

        return state.getCollisionShape(world, at).isEmpty() || state.isIn(BlockTags.CLIMBABLE)
                || DoorBlock.canOpenByHand(state) || state.getBlock() instanceof FenceGateBlock
                || (state.getBlock() instanceof TrapdoorBlock && state.isIn(BlockTags.WOODEN_TRAPDOORS));
    }

    private static boolean isLadder(ServerWorld world, BlockPos at) {
        return world.getBlockState(at).isIn(BlockTags.CLIMBABLE);
    }

    private static boolean isAway(BlockPos head, BlockPos at) {
        return Math.max(Math.abs(at.getX() - head.getX()), Math.abs(at.getZ() - head.getZ())) >= AWAY;
    }

    /** Ao ar livre: nada sobre a cabeça, sem contar as folhas. O quarto e o vão da casa soterrada têm teto mais baixo. */
    private static boolean isOutdoors(ServerWorld world, BlockPos at) {
        for (int height = 2; height < SKY; height++) {
            BlockPos above = at.up(height);
            BlockState state = world.getBlockState(above);

            if (!state.isIn(BlockTags.LEAVES) && !state.getCollisionShape(world, above).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    /** A cama ou o chão em volta mudou: o teste lê de novo. */
    public static void clearAll() {
        KNOWN.clear();
    }
}
